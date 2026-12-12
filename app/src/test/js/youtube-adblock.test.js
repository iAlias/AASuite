// Self-check for the ad blocker. Run: node app/src/test/js/youtube-adblock.test.js
const assert = require('assert');
const fs = require('fs');
const path = require('path');

const pristineParse = JSON.parse;
const script = path.join(__dirname, '../../main/assets/youtube-adblock.js');
(0, eval)(fs.readFileSync(script, 'utf8'));
assert.notStrictEqual(JSON.parse, pristineParse, 'the script must hook JSON.parse');

const through = (value, ...rest) => JSON.parse(JSON.stringify(value), ...rest);

// Player response: the ad schedule goes, everything needed to play stays.
assert.deepStrictEqual(
  through({
    adPlacements: [{ adPlacementRenderer: {} }],
    adSlots: [{ adSlotRenderer: {} }],
    playerAds: [{}],
    playabilityStatus: { status: 'OK' },
    streamingData: { formats: [{ itag: 18 }] },
  }),
  {
    playabilityStatus: { status: 'OK' },
    streamingData: { formats: [{ itag: 18 }] },
  },
);

// The player response can also come nested or inside a list.
assert.deepStrictEqual(
  through([{ playerResponse: { adSlots: [{}], videoDetails: { videoId: 'a' } } }]),
  [{ playerResponse: { videoDetails: { videoId: 'a' } } }],
);

// Shelves: adjacent ads all go, and the videos keep their order.
assert.deepStrictEqual(
  through({
    items: [
      { adSlotRenderer: {} },
      { tvMastheadRenderer: {} },
      { tileRenderer: { id: 1 } },
      { adSlotRenderer: {} },
      { tileRenderer: { id: 2 } },
    ],
  }),
  { items: [{ tileRenderer: { id: 1 } }, { tileRenderer: { id: 2 } }] },
);

// Shorts: only the entry flagged as an ad goes.
const short = (isAd) => ({ command: { reelWatchEndpoint: { adClientParams: { isAd } } } });
assert.deepStrictEqual(through({ entries: [short(true), short(false)] }), { entries: [short(false)] });

// Anything else parses exactly as before, arguments and errors included.
for (const value of [null, 0, '', 'adSlots', [], { title: 'adSlots' }, [null, { a: null }]]) {
  assert.deepStrictEqual(through(value), value);
}
assert.deepStrictEqual(through({ a: 1 }, (k, v) => (k === 'a' ? v + 1 : v)), { a: 2 });
assert.throws(() => JSON.parse('{'), SyntaxError);

console.log('youtube-adblock: ok');
