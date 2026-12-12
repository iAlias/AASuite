/*
 * Injected into youtube.com before any page script runs (see WebDisplay).
 *
 * YouTube schedules its ads in the same JSON that describes the content, and
 * the page reads that JSON with JSON.parse. Dropping the ad entries on the
 * way through means the player never learns there was an ad to play, so
 * there is nothing to skip and no gap in the video.
 *
 * ponytail: ads YouTube stitches into the video stream itself on the server
 * are not listed in the JSON and get through.
 */
(function () {
  'use strict';

  // Schedules of the ad breaks, in the player response.
  var AD_FIELDS = ['adPlacements', 'adSlots', 'playerAds'];
  // Entries of a list (home shelves, search results) that are an ad.
  var AD_ITEMS = ['adSlotRenderer', 'tvMastheadRenderer'];
  // Walking every response would be wasteful: most mention none of these.
  var AD_HINT = /"(?:adPlacements|adSlots|playerAds|adSlotRenderer|tvMastheadRenderer|isAd)"/;

  function isAd(item) {
    if (!item || typeof item !== 'object') return false;
    if (AD_ITEMS.some(function (key) { return key in item; })) return true;
    // Shorts are a list of commands, and the ads among them are flagged.
    var reel = item.command && item.command.reelWatchEndpoint;
    return Boolean(reel && reel.adClientParams && reel.adClientParams.isAd);
  }

  function prune(node) {
    if (Array.isArray(node)) {
      for (var i = node.length - 1; i >= 0; i--) {
        if (isAd(node[i])) node.splice(i, 1);
        else prune(node[i]);
      }
    } else if (node && typeof node === 'object') {
      Object.keys(node).forEach(function (key) {
        if (AD_FIELDS.indexOf(key) >= 0) delete node[key];
        else prune(node[key]);
      });
    }
  }

  var parse = JSON.parse;
  JSON.parse = function (text) {
    var value = parse.apply(this, arguments);
    try {
      if (typeof text === 'string' && AD_HINT.test(text)) prune(value);
    } catch (e) {
      // An ad getting through beats a page that does not load.
      console.warn('aa-adblock', e);
    }
    return value;
  };
})();
