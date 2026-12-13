'use strict';
/*
 * For the dark: only the stretch of scale around the current speed is lit.
 * Everything else stays off, and the fuel speaks up only in reserve.
 */
{
  const TOP = 24, RADIUS = 760;
  /** How far apart one km/h is from the next on the scale. */
  const DEGREES = .5;

  let middle;

  STYLES.push({
    name: 'Notte',
    ground: '#000',
    tone: { font: 'Barlow', ink: '#7dffb0', dim: '#4c9c6c', hot: '#ff6a1f', face: '#000' },
    hands: { speed: { max: 240, read: r => r.kmh } },

    weather: w => [w / 2, 470, 26, 'dim'],

    build(w) {
      const x = w / 2, y = TOP + RADIUS;
      middle = x;
      let scale = '';
      for (let v = 0; v <= 240; v += 2) {
        const ten = v % 10 === 0;
        scale += `<g transform="rotate(${v * DEGREES} ${x} ${y})">
          <line x1="${x}" x2="${x}" y1="${TOP}" y2="${TOP + (ten ? 26 : 13)}"
            stroke="currentColor" stroke-width="${ten ? 4 : 2}"/>
          ${ten ? text('', x, TOP + 66, 36, '', v) : ''}</g>`;
      }
      return `<style>.notte { color: #7dffb0; } .notte .dim { opacity: .66; }
          #night-reserve { fill: #ffb020; }
          #night-shade { position: absolute; inset: 0; background:
            linear-gradient(90deg, #000 14%, transparent 46%, transparent 54%, #000 86%); }</style>` +
        layer(w, `<g id="night-scale">${scale}</g>`) + '<div id="night-shade"></div>' +
        layer(w, `<path fill="#ff6a1f" d="M${x - 12} 4h24l-12 22z"/>
          ${text('night-speed', x, 330, 230)}${text('night-reserve', x, 440, 34)}
          ${text('night-euro', 28, 418, 48, 'left dim')}${text('night-average', 28, 454, 26, 'left dim')}
          ${text('night-km', w - 28, 418, 48, 'right dim')}${text('night-time', w - 28, 454, 26, 'right dim')}`);
    },

    figures(r) {
      write('night-speed', number(r.kmh));
      write('night-euro', `${number(r.tripEuro || 0, 2)} €`);
      write('night-average', `${number(r.average, 1)} km/l`);
      write('night-km', `${number(r.tripKm || 0, 1)} km`);
      write('night-time', `${hours(r.tripMinutes || 0)} ore`);
      write('night-reserve', reserve(r)
        ? `Riserva${known(r.rangeKm) ? `: ${number(r.rangeKm)} km` : ''}` : '');
    },

    draw({ speed }) {
      $('night-scale').setAttribute('transform',
        `rotate(${-speed * DEGREES} ${middle} ${TOP + RADIUS})`);
    },
  });
}
