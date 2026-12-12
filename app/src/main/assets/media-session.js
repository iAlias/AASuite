/*
 * A WebView lacks the Media Session API, with which a page tells the browser
 * what is playing and how to skip to the next track. This supplies the part
 * the app needs, before any page script looks for it: now-playing.js reads
 * the metadata back, and WebMedia presses the buttons through __aaPress.
 */
(function () {
  'use strict';
  if (navigator.mediaSession) return;
  var handlers = {};
  Object.defineProperty(navigator, 'mediaSession', {
    value: {
      metadata: null,
      playbackState: 'none',
      setActionHandler: function (action, handler) { handlers[action] = handler; },
      setPositionState: function () {}
    }
  });
  window.MediaMetadata = function (init) {
    Object.assign(this, { title: '', artist: '', album: '', artwork: [] }, init);
  };
  /** Runs the page's own handler for [action]; false when it has none. */
  window.__aaPress = function (action) {
    if (!handlers[action]) return false;
    handlers[action]({ action: action });
    return true;
  };
})();
