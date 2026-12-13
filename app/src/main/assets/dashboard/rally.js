'use strict';
/*
 * The co-driver's side: a big rev-counter-like dial for the speed, and next
 * to it the trip computer with its grey liquid crystals, which also draws the
 * consumption of the last ten minutes.
 */
{
  const YELLOW = '#ffd814', LCD = '#aebd9f', DARK = '#1d2419';
  let dial, graph;

  STYLES.push({
    name: 'Rally',
    ground: '#17191b',
    tone: { font: 'Saira', ink: '#fff', dim: '#9aa1a6', hot: YELLOW, face: '#060607' },
    hands: { speed: { max: 220, read: r => r.kmh } },

    weather: w => [dial.x + dial.r + 42, 336, 20, 'dark left'],

    build(w) {
      const r = 222, x = Math.max(r + 14, w * .5 - 320);
      dial = { x, y: 240, r, from: -140, to: 110, max: 220 };
      const left = x + r + 26, right = Math.min(w - 16, left + 560), wide = right - left;
      const glass = (y, height) => `<rect x="${left}" y="${y}" width="${wide}" height="${height}" rx="8"
        fill="${LCD}" stroke="#050606" stroke-width="6"/>`;
      const size = Math.min(62, (wide * .62 - 20) / (5 * .72 + .12));
      const row = (id, y, label, places, decimals) =>
        text(`${id}-label`, left + 16, y + 42, 23, 'dark left', label) +
          display(id, right - 18, y + 34 - size / 2, size, places, decimals);
      graph = { left: left + 14, width: wide - 28, bottom: 452, height: 78 };
      return `<style>.rally { color: #fff; background: repeating-linear-gradient(90deg, #1b1d20 0 3px, #17191b 3px 6px); }
          .rally text { font-family: Saira, sans-serif; } .rally .grey { fill: #9aa1a6; } .rally .dark { fill: ${DARK}; }
          .rally #rally-lcd path { fill: #a2b193; } .rally #rally-lcd path.on { fill: ${DARK}; }
          .rally .low { fill: #ff5a1f; }</style>` +
        layer(w, `<circle cx="${x}" cy="240" r="${r + 10}" fill="#2c3034"/><circle cx="${x}" cy="240" r="${r}" fill="#060607"/>
          <path fill="none" stroke="#e0261b" stroke-width="12" d="${arc(dial, angleOf(dial, 130), 110, r - 12)}"/>
          ${marks(dial, 5, r - 6, r - 18, 2, '#9aa1a6')}${marks(dial, 10, r - 6, r - 24, 4)}
          ${marks(dial, 20, r - 6, r - 32, 7)}${numerals(dial, 20, r - 60, 35)}
          ${text('', x, 318, 24, 'grey', 'km/h')}${text('rally-fuel', x + 96, 400, 30)}
          ${text('rally-fuel-label', x + 96, 424, 18, 'grey')}`) +
        layer(w, `${glass(16, 236)}${glass(270, 194)}
          <g id="rally-lcd">${row('rally-euro', 27, 'Euro', 5, 2)}${row('rally-km', 101, 'Km', 5, 1)}
          ${row('rally-now', 175, 'km/l', 3, 1)}</g>
          ${text('', left + 16, 300, 21, 'dark left', 'Litri/ora, ultimi 10 minuti')}
          ${text('rally-cost', right - 16, 336, 27, 'dark right')}
          <path id="rally-graph" fill="${DARK}"/>`) +
        layer(w, `<g id="rally-hand"><path fill="${YELLOW}" d="M-3 ${-r + 12}h6L7 34h-14z"/><circle r="24" fill="#23262a"/>
          <circle r="9" fill="#4a4f55"/></g>`);
    },

    figures(r) {
      const eco = economy(r), km = cost(r);
      set('rally-euro', fixed(r.tripEuro, 2), 5);
      set('rally-km', fixed(r.tripKm, 1), 5);
      set('rally-now', fixed(eco.value, 1), 3);
      write('rally-now-label', eco.now ? 'km/l adesso' : 'km/l');
      write('rally-cost', `${number(km.value, 1)} cent/km`);
      const fuel = known(r.fuel);
      write('rally-fuel', fuel ? `${number(r.fuel)}%` : hours(r.tripMinutes || 0));
      write('rally-fuel-label', fuel ? reserve(r) ? 'riserva' : 'benzina' : 'ore');
      $('rally-fuel').classList.toggle('low', reserve(r));
      const bar = graph.width / 120;
      const top = Math.max(10, ...past);
      $('rally-graph').setAttribute('d', past.map((litres, i) => {
        const x = graph.left + (120 - past.length + i) * bar, high = Math.max(2, graph.height * litres / top);
        return `M${x.toFixed(1)} ${graph.bottom}v${-high.toFixed(1)}h${(bar * .72).toFixed(1)}v${high.toFixed(1)}z`;
      }).join(''));
    },

    draw({ speed }) { point('rally-hand', dial, speed); },
  });
}
