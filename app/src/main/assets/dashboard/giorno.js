'use strict';
/*
 * For the sun on the screen: black on light grey, two half circles one
 * inside the other, the speed outside and the economy inside.
 */
{
  const INK = '#16191b', GREY = '#5d676c', ORANGE = '#f08a00';
  let outer, inner;

  STYLES.push({
    name: 'Giorno',
    ground: '#dde2e4',
    tone: { font: 'Jost', ink: INK, dim: GREY, hot: ORANGE, face: '#eef1f2' },
    hands: {
      speed: { max: 200, read: r => r.kmh },
      eco: { max: 30, read: r => economy(r).value },
    },

    weather: w => [24, 44, 26, 'left grey'],

    build(w) {
      const r = Math.min(w / 2 - 24, 358), x = w / 2, y = r + 14;
      outer = { x, y, r, from: -90, to: 90, max: 200 };
      inner = { x, y, r: r * .5, from: -90, to: 90, max: 30 };
      const foot = [0, 1, 2, 3].map(i => {
        const fx = w / 2 + (i - 1.5) * Math.min(w * .24, 260);
        return text(`day-${i}`, fx, 438, 36) + text(`day-${i}-label`, fx, 463, 19, 'grey');
      }).join('');
      return `<style>.giorno { color: ${INK}; } .giorno text { font-family: Jost, sans-serif; }
          .giorno .grey { fill: ${GREY}; } .giorno .low { fill: #c81e1e; }</style>` +
        layer(w, `${marks(outer, 2, r, r - 12, 1.6)}${marks(outer, 10, r, r - 24, 3)}
          ${marks(outer, 20, r, r - 34, 7)}${numerals(outer, 20, r - 66, 36)}
          ${marks(inner, 1, r * .5, r * .5 - 8, 1.4, GREY)}${marks(inner, 5, r * .5, r * .5 - 16, 4)}
          ${numerals(inner, 5, r * .5 - 34, 22)}
          ${text('', x + r * .24, y - 6, 21, 'grey', 'km/l')}${text('', x, y - r * .59, 21, 'grey', 'km/h')}${foot}`) +
        layer(w, `<g id="day-eco"><path fill="${INK}" d="M-3 ${-r * .5 + 4}h6L5 0h-10z"/></g>
          <g id="day-speed"><path fill="${ORANGE}" d="M-3.5 ${-r + 4}h7L7 0h-14z"/></g>
          <circle cx="${x}" cy="${y}" r="17" fill="${INK}"/>`);
    },

    figures(r) {
      const km = cost(r);
      const last = known(r.fuel) ? [`${number(r.fuel)}%`, reserve(r) ? 'riserva' : 'carburante']
        : [hours(r.tripMinutes || 0), 'ore in marcia'];
      [
        [`${number(r.tripEuro || 0, 2)} €`, 'spesi'],
        [number(km.value, 1), km.now ? 'cent/km adesso' : 'cent al km'],
        [number(r.tripKm || 0, 1), 'km percorsi'],
        last,
      ].forEach(([value, label], i) => {
        write(`day-${i}`, value);
        write(`day-${i}-label`, label);
      });
      $('day-3').classList.toggle('low', reserve(r));
    },

    draw({ speed, eco }) {
      point('day-speed', outer, speed);
      point('day-eco', inner, eco);
    },
  });
}
