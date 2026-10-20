import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createRequire } from 'node:module';
import Module from 'node:module';

const require = createRequire(import.meta.url);

/** Loads www/AnylineFrameReplay.js with `cordova/exec` replaced by `exec`. */
function load(exec) {
  const originalResolve = Module._resolveFilename;
  Module._resolveFilename = function (request, ...rest) {
    return request === 'cordova/exec' ? 'cordova/exec' : originalResolve.call(this, request, ...rest);
  };
  require.cache['cordova/exec'] = { id: 'cordova/exec', filename: 'cordova/exec', loaded: true, exports: exec };
  const path = require.resolve('../../www/AnylineFrameReplay.js');
  delete require.cache[path];
  try {
    return require(path);
  } finally {
    Module._resolveFilename = originalResolve;
    delete require.cache['cordova/exec'];
  }
}

const config = { cutoutImageConfigs: [{ pluginId: 'barcode', imageInfo: [{ imagePath: 'fixtures/code.png' }] }] };

test('set passes the config to the native set action and resolves on success', async () => {
  const calls = [];
  const plugin = load((onSuccess, _onFailure, service, action, args) => {
    calls.push({ service, action, args });
    onSuccess();
  });
  let callbackCalled = false;
  await plugin.set(config, () => (callbackCalled = true));
  assert.deepEqual(calls, [{ service: 'AnylineFrameReplay', action: 'set', args: [config] }]);
  assert.equal(callbackCalled, true);
});

test('set rejects with the native message and calls the failure callback with it', async () => {
  const plugin = load((_onSuccess, onFailure) => onFailure('bad config'));
  let received;
  await assert.rejects(plugin.set(config, undefined, (error) => (received = error)), { message: 'bad config' });
  assert.equal(received, 'bad config');
});

test('set refuses a missing config without reaching native code', async () => {
  let reached = false;
  const plugin = load(() => (reached = true));
  await assert.rejects(plugin.set(undefined), { message: 'Invalid frame replay config' });
  assert.equal(reached, false);
});

test('clear calls the native clear action with no arguments', async () => {
  const calls = [];
  const plugin = load((onSuccess, _onFailure, service, action, args) => {
    calls.push({ service, action, args });
    onSuccess();
  });
  await plugin.clear();
  assert.deepEqual(calls, [{ service: 'AnylineFrameReplay', action: 'clear', args: [] }]);
});
