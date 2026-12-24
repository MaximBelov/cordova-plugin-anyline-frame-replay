package io.github.maximbelov.anylineframereplay;

import android.os.Build;

import org.apache.cordova.CallbackContext;
import org.apache.cordova.CordovaPlugin;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import io.anyline.test.config.FrameReplayCutoutSlideshowConfig;
import io.anyline2.di.camera.CustomCameraInterfaceProvider;
import io.anyline2.sdk.extension.test.FrameReplayCutoutSlideshowConfigExtensionKt;

/**
 * Replaces the device camera with the Anyline SDK's frame replay camera, and brings it back.
 *
 * Both calls set a static of the SDK, so every scan view io-anyline-cordova creates after them picks the change up. The SDK reads an
 * image path from the APK assets, under the folder io-anyline-cordova initialises it with ("www/assets"), e.g. "fixtures/tag.png".
 */
public class AnylineFrameReplay extends CordovaPlugin {

    @Override
    public boolean execute(String action, JSONArray args, CallbackContext callbackContext) throws JSONException {
        switch (action) {
            case "set":
                set(args.optJSONObject(0), callbackContext);
                return true;
            case "clear":
                CustomCameraInterfaceProvider.Factory.setInstance(null);
                callbackContext.success();
                return true;
            default:
                return false;
        }
    }

    private void set(JSONObject configJson, CallbackContext callbackContext) {
        if (configJson == null) {
            callbackContext.error("Invalid frame replay config");
            return;
        }
        try {
            FrameReplayCutoutSlideshowConfig config =
                    FrameReplayCutoutSlideshowConfigExtensionKt.getFrameReplayCutoutSlideshowConfigFromJsonObject(configJson);
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                CustomCameraInterfaceProvider.Factory.setInstance((context, lifecycle) -> new CanvasReplayCamera(context, config));
            } else {
                CustomCameraInterfaceProvider.Factory.setFrameReplayCutoutSlideshowCustomCameraInstance(config);
            }
            callbackContext.success();
        } catch (Exception e) {
            callbackContext.error(e.getMessage() != null ? e.getMessage() : e.toString());
        }
    }
}
