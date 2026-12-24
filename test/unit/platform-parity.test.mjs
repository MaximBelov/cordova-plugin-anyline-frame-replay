import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readdirSync, readFileSync } from 'node:fs';

const read = (path) => readFileSync(new URL(`../../${path}`, import.meta.url), 'utf8');

const actions = ['set', 'clear'];
const androidDir = 'src/android/io/github/maximbelov/anylineframereplay';

test('every JavaScript action has a native method on both platforms', () => {
  const js = read('www/AnylineFrameReplay.js');
  const java = read(`${androidDir}/AnylineFrameReplay.java`);
  const objc = read('src/ios/AnylineFrameReplay.m');
  for (const action of actions) {
    assert.match(js, new RegExp(`call\\('${action}'`), `JavaScript calls ${action}`);
    assert.match(java, new RegExp(`case "${action}":`), `Android handles ${action}`);
    assert.match(objc, new RegExp(`- \\(void\\)${action}:\\(CDVInvokedUrlCommand \\*\\)command`), `iOS handles ${action}`);
  }
});

test('plugin.xml, package.json and the Java class agree on names and version', () => {
  const xml = read('plugin.xml');
  const pkg = JSON.parse(read('package.json'));
  assert.match(xml, new RegExp(`id="${pkg.name}" version="${pkg.version.replaceAll('.', '\\.')}"`));
  assert.equal(pkg.cordova.id, pkg.name);
  assert.match(xml, /io\.github\.maximbelov\.anylineframereplay\.AnylineFrameReplay/);
  assert.match(xml, /<param name="ios-package" value="AnylineFrameReplay" \/>/);
});

test('plugin.xml installs every Java file', () => {
  const xml = read('plugin.xml');
  for (const file of readdirSync(new URL(`../../${androidDir}`, import.meta.url))) {
    assert.ok(xml.includes(`<source-file src="${androidDir}/${file}"`), `plugin.xml installs ${file}`);
  }
});

test('the Swift package takes the Anyline SDK from the package io-anyline-cordova uses', () => {
  assert.match(read('Package.swift'), /https:\/\/github\.com\/Anyline\/anyline-ocr-spm-module\.git/);
});

test('every action is documented in the README', () => {
  const readme = read('README.md');
  for (const action of actions) {
    assert.match(readme, new RegExp(`### \`${action}\\(`), `README documents ${action}`);
  }
});
