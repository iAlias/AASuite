'use strict';
/*
 * The dash of a Sixties roadster: red painted metal, chromed instruments,
 * and the trip on mechanical counters. Nothing but hands and drums.
 */
{
  const CREAM = '#f3ead2', FADED = '#b9ae93';
  const DRUMS = ['#191613', CREAM, '#e9dfc6', '#191613'];
  let dials;

  function place(w) {
    const r = Math.min(w / 4 - 10, 214), reach = Math.min(w / 4, 320);
    // The small ones go in the hollows between the big ones, as large as they fit.
    let small = 92;
    while (small > 48 && Math.hypot(reach, 232 - small) < r + small + 12) small--;
    const big = { y: 240, r, from: -130, to: 130 };
    const little = { x: w / 2, r: small, from: -110, to: 110 };
    return {
      speed: { ...big, x: w / 2 - reach, max: 220 },
      eco: { ...big, x: w / 2 + reach, max: 30 },
      fuel: { ...little, y: 8 + small, max: 100 },
      cost: { ...little, y: 468 - small, max: 40 },
    };
  }

  /** Chromed ring, black face, and the light on the glass. */
  const case_ = g => `<circle cx="${g.x}" cy="${g.y + 5}" r="${g.r + 7}" fill="#000" opacity=".45"/>
    <circle cx="${g.x}" cy="${g.y}" r="${g.r + 4}" fill="url(#chrome)"/>
    <circle cx="${g.x}" cy="${g.y}" r="${g.r - g.r * .045}" fill="#0c0b0a" stroke="#000" stroke-width="2"/>`;
  const glass = g => `<path fill="#fff" opacity=".055"
    d="M${at(g, -70, g.r * .9)}A${g.r * .9} ${g.r * .9} 0 0 1 ${at(g, 48, g.r * .9)}Q${g.x} ${g.y - g.r * .34} ${at(g, -70, g.r * .9)}Z"/>`;
  const hand = (id, r) => `<g id="${id}"><path fill="${CREAM}" d="M-1.2 ${-r * .86}h2.4L${r * .026} ${r * .2}h${-r * .052}z"/>
    <circle r="${r * .105}" fill="url(#chrome)"/><circle r="${r * .05}" fill="#2a2826"/></g>`;
  const words = (g, dy, size, body, id = '') => text(id, g.x, g.y + dy, size, 'faded', body);

  STYLES.push({
    name: 'Spider',
    ground: '#6e1310',
    tone: { font: 'Saira', ink: CREAM, dim: FADED, hot: CREAM, face: '#0c0b0a' },
    hands: {
      speed: { max: 220, read: r => r.kmh },
      eco: { max: 30, read: r => economy(r).value },
      fuel: { max: 100, read: r => known(r.fuel) ? r.fuel : (r.averageKmh || 0) / 1.6 },
      cost: { max: 40, read: r => cost(r).value },
      km: { max: 99999, read: r => r.tripKm },
      euro: { max: 99999, read: r => r.tripEuro },
    },

    weather: w => [w - 14, 30, 15, 'right faded'],

    build(w) {
      dials = place(w);
      const { speed, eco, fuel, cost } = dials;
      const size = speed.r * .088, drum = speed.r * .135;
      const counter = (id, g, decimals) =>
        drums(id, g.x + drumWidth(drum) * 2.5, g.y + speed.r * .34, drum, 5, decimals, DRUMS);
      const big = (g, step, half) => case_(g) +
        marks(g, half, g.r * .9, g.r * .84, 2, FADED) + marks(g, step, g.r * .9, g.r * .79, 3.5) +
        numerals(g, step, g.r * .655, size);
      const little = (g, step, names) => case_(g) + marks(g, step, g.r * .86, g.r * .72, 2.5) +
        numerals(g, step * 2, g.r * .52, g.r * .2, '', names);
      return `<style>.spider { color: ${CREAM};
            background: radial-gradient(120% 130% at 50% 0, #a8231c 0, #861811 45%, #5d0f0b 100%); }
          .spider text { font-family: Michroma, sans-serif; } .spider .faded { fill: ${FADED}; }
          .spider .low { fill: #ff7a1a; }</style>` +
        layer(w, `<defs><linearGradient id="chrome" x2=".35" y2="1"><stop stop-color="#fdfdfb"/>
            <stop offset=".3" stop-color="#8d9094"/><stop offset=".48" stop-color="#e8e9e8"/>
            <stop offset=".56" stop-color="#4d4f52"/><stop offset="1" stop-color="#c9cbcc"/></linearGradient></defs>
          ${big(speed, 20, 5)}${words(speed, -speed.r * .26, size * .85, 'km/h')}
          ${words(speed, speed.r * .66, size * .75, 'km')}
          ${big(eco, 5, 1)}${words(eco, -eco.r * .26, size * .85, 'km/l')}
          ${words(eco, eco.r * .66, size * .75, 'euro')}
          ${little(fuel, 25, v => '')}${words(fuel, fuel.r * .62, fuel.r * .2, '', 'spider-fuel')}
          ${text('spider-low', fuel.x - fuel.r * .56, fuel.y + fuel.r * .3, fuel.r * .26)}
          ${text('spider-high', fuel.x + fuel.r * .56, fuel.y + fuel.r * .3, fuel.r * .26)}
          ${little(cost, 10, v => v)}${words(cost, cost.r * .62, cost.r * .2, 'cent/km')}`) +
        layer(w, `${counter('spider-km', speed, 1)}${counter('spider-euro', eco, 2)}
          ${hand('spider-speed', speed.r)}${hand('spider-eco', eco.r)}
          ${hand('spider-fuel-hand', fuel.r)}${hand('spider-cost', cost.r)}
          ${[speed, eco, fuel, cost].map(glass).join('')}`);
    },

    figures(r) {
      const fuel = known(r.fuel);
      write('spider-fuel', fuel ? 'benzina' : 'media');
      write('spider-low', fuel ? 'R' : '0');
      write('spider-high', fuel ? '1/1' : '160');
      $('spider-low').classList.toggle('low', reserve(r));
    },

    draw({ speed, eco, fuel, cost, km, euro }) {
      point('spider-speed', dials.speed, speed);
      point('spider-eco', dials.eco, eco);
      point('spider-fuel-hand', dials.fuel, fuel);
      point('spider-cost', dials.cost, cost);
      roll('spider-km', km * 10, 5);
      roll('spider-euro', euro * 100, 5);
    },
  });
}
