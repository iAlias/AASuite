'use strict';
/*
 * A Sixties roadster: chromed instruments in painted metal, behind a wooden
 * wheel. Nothing but hands, and the trip on mechanical counters.
 */
{
  const CREAM = '#f3ead2', FADED = '#c2b797';
  const DRUMS = ['#191613', CREAM, '#e9dfc6', '#191613'];
  const big = { y: 262, r: 86, from: -130, to: 130 }, little = { y: 262, r: 46, from: -110, to: 110 };
  const speed = { ...big, x: 613, max: 220 }, eco = { ...big, x: 827, max: 30 };
  const fuel = { ...little, x: 1105, max: 100 }, cents = { ...little, x: 1215, max: 40 }, air = { ...little, x: 1325, max: 60 };

  const face = g => `<circle cx="${g.x}" cy="${g.y}" r="${g.r - 1}" fill="url(#black)"/>`;
  const large = (g, step, half, name, below) => face(g) +
    marks(g, half, 80, 75, .9, FADED) + marks(g, step, 80, 71, 1.9) + numerals(g, step, 59, 12) +
    text('', g.x, g.y - 24, 10, 'faded', name) + text('', g.x, g.y + 62, 9.5, 'faded', below);
  const small = (g, step, shown, id) => face(g) + marks(g, step / 2, 41, 37, .9, FADED) + marks(g, step, 41, 34, 1.7) +
    numerals(g, step, 25.5, 10.5, '', shown) + text(id, g.x, g.y + 30, 9.5, 'faded', '', 52);
  const hand = (id, r) => `<g id="${id}-shade" opacity=".45"><path d="M-.7 ${-r * .84}h1.400L${r * .03} ${r * .2}h${-r * .06}z"/></g>
    <g id="${id}"><path fill="${CREAM}" d="M-.6 ${-r * .86}h1.200L${r * .026} ${r * .2}h${-r * .052}z"/>
    <circle r="${r * .105}" fill="url(#chrome)"/><circle r="${r * .05}" fill="#2a2826"/></g>`;
  const glass = g => `<path fill="#fff" opacity=".09"
    d="M${at(g, -72, g.r * .92)}A${g.r * .92} ${g.r * .92} 0 0 1 ${at(g, 46, g.r * .92)}Q${g.x} ${g.y - g.r * .34} ${at(g, -72, g.r * .92)}Z"/>`;
  const turn = (id, g, value) => {
    point(id, g, value);
    // The shadow falls a little lower on the face.
    point(`${id}-shade`, { ...g, x: g.x + 2, y: g.y + 3 }, value);
  };

  STYLES.push({
    name: 'Spider',
    ground: '#0d1a13',
    both: [500, 1390], one: [505, 935], middle: [262, 262],
    wheel: [720, 430], over: [63, 352],
    hands: {
      speed: { max: 220, read: r => r.kmh },
      eco: { max: 30, read: r => economy(r).value },
      fuel: { max: 100, read: r => known(r.fuel) ? r.fuel : (r.averageKmh || 0) / 1.6 },
      cents: { max: 40, read: r => cost(r).value },
      air: { max: 60, read: r => known(r.celsius) ? r.celsius + 20 : 0 },
      km: { max: 99999, read: r => r.tripKm },
      euro: { max: 99999, read: r => r.tripEuro },
    },

    build: () => `<style>.spider { color: ${CREAM}; } .spider text { font-family: Saira, sans-serif; }
        .spider .faded { fill: ${FADED}; } .spider .low { fill: #ff7a1a; }</style>
      <defs><radialGradient id="black"><stop offset=".6" stop-color="#12110f"/><stop offset=".93" stop-color="#0a0908"/><stop offset="1" stop-color="#000"/></radialGradient>
        <linearGradient id="chrome" x2=".35" y2="1"><stop stop-color="#fdfdfb"/><stop offset=".3" stop-color="#8d9094"/>
          <stop offset=".48" stop-color="#e8e9e8"/><stop offset=".56" stop-color="#4d4f52"/><stop offset="1" stop-color="#c9cbcc"/></linearGradient></defs>
      ${large(speed, 20, 5, 'km/h', 'km')}${large(eco, 5, 1, 'km/l', 'euro')}
      ${small(fuel, 50, () => '', 'spider-fuel')}${text('spider-low', fuel.x - 24, fuel.y + 14, 11)}${text('spider-high', fuel.x + 23, fuel.y + 14, 11)}
      ${small(cents, 20, v => v, 'spider-cents')}${small(air, 20, v => v - 20, 'spider-air')}`,
    moving: () => `${drums('spider-km', speed.x + drumWidth(12) * 2.5, speed.y + 31, 12, 5, 1, DRUMS)}
      ${drums('spider-euro', eco.x + drumWidth(12) * 2.5, eco.y + 31, 12, 5, 2, DRUMS)}
      ${hand('spider-speed', 86)}${hand('spider-eco', 86)}${hand('spider-tank', 46)}${hand('spider-cost', 46)}${hand('spider-out', 46)}
      ${[speed, eco, fuel, cents, air].map(glass).join('')}`,

    figures(r) {
      const tank = known(r.fuel);
      write('spider-fuel', tank ? 'benzina' : 'km/h medi');
      write('spider-low', tank ? 'R' : '0');
      write('spider-high', tank ? '1/1' : '160');
      write('spider-cents', 'cent/km');
      write('spider-air', '°C fuori');
      $('spider-low').classList.toggle('low', reserve(r));
    },
    draw(now) {
      turn('spider-speed', speed, now.speed);
      turn('spider-eco', eco, now.eco);
      turn('spider-tank', fuel, now.fuel);
      turn('spider-cost', cents, now.cents);
      turn('spider-out', air, now.air);
      roll('spider-km', now.km * 10, 5);
      roll('spider-euro', now.euro * 100, 5);
    },
  });
}
