/** One image of a slideshow, shown for `behavior.durationMs` before the next (0 keeps it for good). */
export interface FrameReplayImageInfo {
  /** Relative to the app's `www/assets` folder, or absolute. */
  imagePath: string;
  behavior?: { durationMs?: number };
}

/** The images for the cutout of one scan plugin, named by its `pluginId` in the scan view config. */
export interface FrameReplayCutoutImageConfig {
  pluginId: string;
  imageInfo: FrameReplayImageInfo[];
}

/** The Anyline SDK's FrameReplayCutoutSlideshowConfig. */
export interface FrameReplayCutoutSlideshowConfig {
  /** Hex colour without `#`, drawn around the image. */
  backgroundColor?: string;
  cutoutImageConfigs: FrameReplayCutoutImageConfig[];
}

export interface AnylineFrameReplayPlugin {
  set(config: FrameReplayCutoutSlideshowConfig, onSuccess?: () => void, onFailure?: (error: unknown) => void): Promise<void>;
  clear(onSuccess?: () => void, onFailure?: (error: unknown) => void): Promise<void>;
}

declare global {
  interface CordovaPlugins {
    anylineFrameReplay: AnylineFrameReplayPlugin;
  }
}
