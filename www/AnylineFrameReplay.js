var exec = require('cordova/exec');

var SERVICE = 'AnylineFrameReplay';

function call(action, args, onSuccess, onFailure) {
  return new Promise(function (resolve, reject) {
    exec(
      function () {
        if (typeof onSuccess === 'function') {
          onSuccess();
        }
        resolve();
      },
      function (error) {
        if (typeof onFailure === 'function') {
          onFailure(error);
        }
        reject(error instanceof Error ? error : new Error(typeof error === 'string' ? error : JSON.stringify(error)));
      },
      SERVICE,
      action,
      args
    );
  });
}

module.exports = {
  /**
   * Feeds every scan started after this call from the images in `config` instead of the camera, until `clear()`.
   * `config` is the SDK's FrameReplayCutoutSlideshowConfig; a relative image path is read from the app's `www/assets` folder.
   */
  set: function (config, onSuccess, onFailure) {
    if (!config || typeof config !== 'object') {
      var error = new Error('Invalid frame replay config');
      if (typeof onFailure === 'function') {
        onFailure(error.message);
      }
      return Promise.reject(error);
    }
    return call('set', [config], onSuccess, onFailure);
  },

  /** Brings the camera back for every scan started after this call. */
  clear: function (onSuccess, onFailure) {
    return call('clear', [], onSuccess, onFailure);
  },
};
