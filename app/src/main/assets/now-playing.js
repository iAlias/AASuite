/*
 * What the page is playing, for the car's media card and wheel buttons.
 * Muted videos are previews and adverts, so they never count as playing.
 */
(function () {
  'use strict';
  var media = Array.prototype.filter.call(
    document.querySelectorAll('video,audio'),
    function (m) { return m.currentSrc || m.srcObject; }
  );
  var current = media.filter(function (m) { return !m.paused && !m.ended && !m.muted; })[0];
  var shown = current || media.filter(function (m) { return m.currentTime > 0 && !m.muted; })[0];
  if (!shown) return null;
  var info = (navigator.mediaSession && navigator.mediaSession.metadata) || {};
  var art = info.artwork && info.artwork.length ? info.artwork[info.artwork.length - 1].src : '';
  return {
    playing: Boolean(current),
    title: info.title || document.title || location.hostname,
    artist: info.artist || '',
    art: art,
    position: Math.round(shown.currentTime * 1000),
    duration: isFinite(shown.duration) ? Math.round(shown.duration * 1000) : -1
  };
})()
