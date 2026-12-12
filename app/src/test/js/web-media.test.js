/* Run: node app/src/test/js/web-media.test.js */
'use strict';
const assert = require('assert');
const fs = require('fs');
const path = require('path');
const vm = require('vm');

const asset = name =>
  fs.readFileSync(path.join(__dirname, '../../main/assets', name), 'utf8');

function page(media) {
  const context = vm.createContext({
    navigator: {}, location: { hostname: 'example.com' },
    document: { title: 'Page title', querySelectorAll: () => media },
  });
  context.window = context;
  vm.runInContext(asset('media-session.js'), context);
  return context;
}
const playing = context => vm.runInContext(asset('now-playing.js'), context);
const media = options => Object.assign(
  { currentSrc: 'x', paused: false, ended: false, muted: false, currentTime: 5, duration: 60 },
  options);

// The page's own details win over its title.
let p = page([media()]);
assert.strictEqual(playing(p).title, 'Page title');
vm.runInContext(
  "navigator.mediaSession.metadata = new MediaMetadata({ title: 'Song', artist: 'Band'," +
  " artwork: [{ src: 'small' }, { src: 'big' }] })", p);
let now = playing(p);
assert.deepStrictEqual([now.title, now.artist, now.art, now.playing], ['Song', 'Band', 'big', true]);
assert.deepStrictEqual([now.position, now.duration], [5000, 60000]);

// Muted previews do not count; a paused video does, as paused.
assert.strictEqual(playing(page([media({ muted: true })])), null);
assert.strictEqual(playing(page([media({ muted: true }), media({ paused: true })])).playing, false);
assert.strictEqual(playing(page([media({ duration: Infinity })])).duration, -1);

// Buttons reach the page's handler, and say so when there is none.
assert.strictEqual(p.__aaPress('nexttrack'), false);
vm.runInContext("navigator.mediaSession.setActionHandler('nexttrack', d => { pressed = d.action })", p);
assert.strictEqual(p.__aaPress('nexttrack'), true);
assert.strictEqual(p.pressed, 'nexttrack');
vm.runInContext("navigator.mediaSession.setActionHandler('nexttrack', null)", p);
assert.strictEqual(p.__aaPress('nexttrack'), false);

console.log('ok');
