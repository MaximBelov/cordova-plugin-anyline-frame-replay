package io.github.maximbelov.anylineframereplay;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.media.Image;
import android.media.ImageReader;
import android.os.SystemClock;
import android.util.Pair;
import android.util.Size;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import io.anyline.plugin.config.ViewPluginConfig;
import io.anyline.test.config.FrameReplayCutoutImageConfig;
import io.anyline.test.config.FrameReplayCutoutSlideshowConfig;
import io.anyline.test.config.FrameReplayImageBehavior;
import io.anyline.test.config.FrameReplayImageInfo;
import io.anyline2.AnylineSdk;
import io.anyline2.camera.CustomCameraInterface;
import io.anyline2.camera.ImageReceiverConfigFormat;

/**
 * Frame Replay for Android 10 and older.
 *
 * The SDK's own replay camera hands its frames over through an ImageWriter. Before Android 11 an ImageWriter cannot open an RGBA image,
 * and the failure is in native code, so it ends the app. This camera draws each frame on the ImageReader's surface instead.
 */
class CanvasReplayCamera extends CustomCameraInterface {

    private static final int FRAME_INTERVAL_MS = 33;
    private static final int MAX_IMAGES = 3;
    private static final int ROW_ALIGNMENT = 64;

    private final Context context;
    private final FrameReplayCutoutSlideshowConfig config;
    private final SurfaceView preview;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Map<String, Bitmap> bitmaps = new HashMap<>();

    private volatile List<? extends Pair<ViewPluginConfig, Rect>> cutouts = Collections.emptyList();
    private ScheduledExecutorService frames;
    private ImageReader reader;

    CanvasReplayCamera(Context context, FrameReplayCutoutSlideshowConfig config) {
        super(ImageReceiverConfigFormat.RGB.INSTANCE, new DefaultCustomCameraFeatures());
        this.context = context;
        this.config = config;
        preview = new SurfaceView(context);
    }

    @Override
    public View onCreatePreviewView() {
        return preview;
    }

    @Override
    public void onCutoutChanged(List<? extends Pair<ViewPluginConfig, Rect>> cutouts) {
        this.cutouts = cutouts;
    }

    @Override
    public void onFlashModeRequest(boolean on) {}

    @Override
    public synchronized boolean onOpenCameraRequest(int width, int height) {
        onCloseCameraRequest();
        try {
            loadBitmaps();
        } catch (Exception e) {
            getCameraConnector().reportError(e);
            return false;
        }
        Size size = frameSize(width, height);
        getCameraConnector().onImageAttributesChanged(new ImageAttributes(0, size));

        ImageReader opened = ImageReader.newInstance(size.getWidth(), size.getHeight(), PixelFormat.RGBA_8888, MAX_IMAGES);
        long openedAt = SystemClock.uptimeMillis();
        reader = opened;
        frames = Executors.newSingleThreadScheduledExecutor();
        frames.scheduleWithFixedDelay(
                () -> showFrame(opened, SystemClock.uptimeMillis() - openedAt), 0, FRAME_INTERVAL_MS, TimeUnit.MILLISECONDS);
        return true;
    }

    @Override
    public synchronized void onCloseCameraRequest() {
        if (frames == null) {
            return;
        }
        // On the frames' own thread, so that the reader is never closed under a frame being drawn.
        frames.execute(reader::close);
        frames.shutdown();
        frames = null;
    }

    /** The SDK reads the pixels as if rows had no padding, so the width has to be one the graphics buffer does not pad. */
    private Size frameSize(int width, int height) {
        boolean landscape = context.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        int across = landscape ? Math.max(width, height) : Math.min(width, height);
        int down = landscape ? Math.min(width, height) : Math.max(width, height);
        int aligned = across - across % ROW_ALIGNMENT;
        return new Size(aligned, down * aligned / across);
    }

    private void showFrame(ImageReader reader, long elapsedMs) {
        CustomCameraConnector connector = getCameraConnector();
        if (connector == null) {
            return;
        }
        try {
            drawPreview(elapsedMs);
            Surface surface = reader.getSurface();
            Canvas canvas = surface.lockCanvas(null);
            try {
                drawFrame(canvas, elapsedMs);
            } finally {
                surface.unlockCanvasAndPost(canvas);
            }
            try (Image image = reader.acquireLatestImage()) {
                if (image != null) {
                    connector.sendImage(image);
                }
            }
        } catch (Exception e) {
            connector.reportError(e);
        }
    }

    private void drawPreview(long elapsedMs) {
        SurfaceHolder holder = preview.getHolder();
        Canvas canvas = holder.lockCanvas();
        if (canvas == null) {
            return;
        }
        try {
            drawFrame(canvas, elapsedMs);
        } finally {
            holder.unlockCanvasAndPost(canvas);
        }
    }

    /** Draws the image each cutout shows now. The SDK gives the cutouts in the coordinates of the preview. */
    private void drawFrame(Canvas canvas, long elapsedMs) {
        canvas.drawColor(backgroundColor());
        if (preview.getWidth() == 0 || preview.getHeight() == 0) {
            return;
        }
        canvas.scale((float) canvas.getWidth() / preview.getWidth(), (float) canvas.getHeight() / preview.getHeight());
        for (Pair<ViewPluginConfig, Rect> cutout : cutouts) {
            List<FrameReplayImageInfo> images = imagesOf(cutout.first);
            if (!images.isEmpty()) {
                Bitmap bitmap = bitmaps.get(imageAt(images, elapsedMs).getImagePath());
                Matrix fit = new Matrix();
                fit.setRectToRect(
                        new RectF(0, 0, bitmap.getWidth(), bitmap.getHeight()), new RectF(cutout.second), Matrix.ScaleToFit.CENTER);
                canvas.drawBitmap(bitmap, fit, paint);
            }
        }
    }

    private int backgroundColor() {
        String color = config.getBackgroundColor();
        return color == null || color.isEmpty() ? Color.BLACK : Color.parseColor(color.startsWith("#") ? color : "#" + color);
    }

    private List<FrameReplayImageInfo> imagesOf(ViewPluginConfig viewPlugin) {
        if (viewPlugin != null && viewPlugin.getPluginConfig() != null) {
            for (FrameReplayCutoutImageConfig cutoutImages : config.getCutoutImageConfigs()) {
                if (cutoutImages.getPluginId().equals(viewPlugin.getPluginConfig().getId())) {
                    return cutoutImages.getImageInfo();
                }
            }
        }
        return Collections.emptyList();
    }

    /** The images take turns, each for its duration; one without a duration stays for good. */
    private FrameReplayImageInfo imageAt(List<FrameReplayImageInfo> images, long elapsedMs) {
        long remainingMs = elapsedMs;
        for (int i = 0; ; i = (i + 1) % images.size()) {
            int durationMs = durationOf(images.get(i));
            if (durationMs <= 0 || remainingMs < durationMs) {
                return images.get(i);
            }
            remainingMs -= durationMs;
        }
    }

    private int durationOf(FrameReplayImageInfo image) {
        FrameReplayImageBehavior behavior = image.getBehavior() != null ? image.getBehavior() : config.getDefaultBehavior();
        return behavior == null || behavior.getDurationMs() == null ? 0 : behavior.getDurationMs();
    }

    private void loadBitmaps() throws IOException {
        String prefix = AnylineSdk.INSTANCE.getAssetPathPrefix();
        String folder = prefix == null || prefix.isEmpty() ? "" : prefix + "/";
        for (FrameReplayCutoutImageConfig cutoutImages : config.getCutoutImageConfigs()) {
            for (FrameReplayImageInfo image : cutoutImages.getImageInfo()) {
                try (InputStream asset = context.getAssets().open(folder + image.getImagePath())) {
                    Bitmap bitmap = BitmapFactory.decodeStream(asset);
                    if (bitmap == null) {
                        throw new IOException("Not an image: " + image.getImagePath());
                    }
                    bitmaps.put(image.getImagePath(), bitmap);
                }
            }
        }
    }
}
