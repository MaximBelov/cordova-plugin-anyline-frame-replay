# cordova-plugin-anyline-frame-replay

Feeds the scanner of [io-anyline-cordova](https://github.com/Anyline/anyline-ocr-cordova-module) from images instead of the camera, so
a scan can be tested without a camera or a real barcode, tag or document: on a simulator, an emulator, a device farm or a phone on a
desk.

It uses the Anyline SDK's own test feature, **Frame Replay**, which io-anyline-cordova does not expose. The plugin is an add-on: it
calls the SDK's static Frame Replay entry points, and every scan view io-anyline-cordova creates afterwards picks them up. Nothing
changes until `set()` is called.

| Platform | SDK call                                                                        |
| -------- | ------------------------------------------------------------------------------- |
| Android  | `CustomCameraInterfaceProvider.Factory.setFrameReplayCutoutSlideshowCustomCameraInstance` |
| iOS      | `ALFrameReplayCustomCamera setInstanceWithConfig:imageLoader:`                  |

## Requirements

- `io-anyline-cordova` 56.x or 57.x, which brings the SDK. This plugin declares it as a dependency without a version, so the app's own pin is
  the one used.
- cordova-ios 8 (the plugin is a Swift package and takes the SDK from the same SPM package as io-anyline-cordova) and cordova-android 14
  or newer.
- iOS 15 or newer.

### Android 10 and older

The SDK's replay camera crashes the app there when a scan starts, so the plugin feeds the scanner from a camera of its own. It shows the
same images in the same cutouts for the same `durationMs`, but without the transitions, and it ignores `flashVisibility`.

## Install

```bash
cordova plugin add cordova-plugin-anyline-frame-replay
```

Frame Replay is a test feature: add the plugin to test builds only, or make sure nothing calls `set()` in a production build.

## Images

A relative `imagePath` is read from the app's `www/assets` folder, on both platforms: on Android the SDK prepends the folder
io-anyline-cordova initialises it with, and on iOS the plugin resolves it against `www/assets` in the app bundle. An absolute path is
used as given on iOS. So `fixtures/code128.png` is the file `www/assets/fixtures/code128.png`.

## API

The plugin is `cordova.plugins.anylineFrameReplay`. Both calls return a promise and also take optional success and failure callbacks.

### `set(config, onSuccess?, onFailure?)`

Replaces the camera with the images in `config` for every scan started after the call, until `clear()`. `config` is the SDK's
`FrameReplayCutoutSlideshowConfig`: for each scan plugin (`pluginId`, as named in the scan view config), the images to show in its cutout,
each for `behavior.durationMs` (`0` keeps one image for good).

```js
await cordova.plugins.anylineFrameReplay.set({
  backgroundColor: '000000',
  cutoutImageConfigs: [
    {
      pluginId: 'barcode',
      imageInfo: [{ imagePath: 'fixtures/code128.png', behavior: { durationMs: 0 } }],
    },
  ],
});
// then start a scan with io-anyline-cordova as usual: it reads the image
```

An invalid config is refused with the SDK's message.

### `clear(onSuccess?, onFailure?)`

Brings the camera back for every scan started after the call.

```js
await cordova.plugins.anylineFrameReplay.clear();
```

## Tests

```bash
npm test
```

The Node tests check the JavaScript API and that the two platforms, `plugin.xml` and this README agree.

## Licence

Apache-2.0. The Anyline SDK itself is licensed by Anyline; Frame Replay runs under the same licence key as the rest of the SDK.
