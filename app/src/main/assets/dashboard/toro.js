'use strict';
/*
 * All edges: the speed lights a band of blades that grows as it climbs, and
 * every figure sits in a hexagon. The gaps between them glow in the shape of a Y.
 */
{
  const GREEN = '#9be800', INK = '#f2f6ea', DIM = '#8d9683';
  const BLADES = 44, TOP = 220, MIDDLE = 300;
  const colour = i => i < 18 ? GREEN : i < 26 ? '#ffd500' : i < 34 ? '#ff8a00' : '#ff2a1a';
  const hexagon = (x, y, r) => `M${[0, 60, 120, 180, 240, 300].map(a =>
    `${(x + r * Math.cos(a * Math.PI / 180)).toFixed(1)} ${(y + r * Math.sin(a * Math.PI / 180)).toFixed(1)}`).join('L')}z`;
  let cells;

  STYLES.push({
    name: 'Toro',
    ground: '#0a0c07 url("data:image/svg+xml,%3Csvg xmlns=\'http://www.w3.org/2000/svg\' width=\'42\' height=\'24.25\'%3E' +
      '%3Cpath fill=\'none\' stroke=\'%23171c10\' stroke-width=\'1.5\' d=\'M0 12.12h7l7-12.12h14l7 12.12h7M7 12.12l7 12.13h14l7-12.13\'/%3E%3C/svg%3E")',
    tone: { font: 'Saira', ink: INK, dim: DIM, hot: GREEN, face: '#151a0d' },
    hands: { speed: { max: TOP, read: r => r.kmh } },

    weather: w => [20, 36, 22, 'left dim'],

    build(w) {
      /** The lower edge of the band, and the upper one, [t] of the way along. */
      const low = t => [20 + (w - 70) * t, 158 - 100 * Math.sin(Math.PI * t)];
      const high = t => { const [x, y] = low(t), tall = 12 + 46 * t; return [x + tall * .45, y - tall]; };
      let band = '';
      for (let i = 0; i < BLADES; i++) {
        const [from, to] = [i / BLADES, (i + .74) / BLADES];
        band += `<path id="blade-${i}" fill="${colour(i)}" opacity=".14"
          d="M${[low(from), low(to), high(to), high(from)].map(p => p.map(v => v.toFixed(1)).join(' ')).join('L')}z"/>`;
      }
      for (let v = 0; v <= TOP; v += 20) {
        const [x, y] = low(v / TOP);
        band += `<text class="${v % 40 ? 'dim' : ''}" font-size="21" x="${x}" y="${y + 24}">${v}</text>`;
      }
      const places = [[-180, -104, 70], [-180, 104, 70], [-302, 0, 80], [180, -104, 70], [180, 104, 70], [302, 0, 80]];
      if (w > 1060) places.push([-440, 86, 76], [440, 86, 76], [-440, -80, 76], [440, -80, 76]);
      cells = places.length;
      const boxes = places.map(([dx, dy, r], i) => {
        const x = w / 2 + dx, y = MIDDLE + dy;
        return `<path class="box" d="${hexagon(x, y, r)}"/>` +
          text(`bull-${i}`, x, y + 9, r * .62) + text(`bull-${i}-label`, x, y + 33, 18, 'dim');
      }).join('');
      const why = side => {
        const x = v => w / 2 + side * v;
        return `M${x(170)} ${MIDDLE}H${x(203)}M${x(258)} ${MIDDLE - 90}L${x(203)} ${MIDDLE}L${x(258)} ${MIDDLE + 90}`;
      };
      return `<style>.toro { color: ${INK}; } .toro text { font-family: Saira, sans-serif; font-style: italic; }
          .toro .dim { fill: ${DIM}; } .toro .low { fill: #ffb020; } .toro .money { fill: ${GREEN}; }
          .toro .box { fill: #12160c; stroke: #3b4530; stroke-width: 2; }</style>` +
        layer(w, `<defs><radialGradient id="pit"><stop stop-color="#1d2512"/><stop offset="1" stop-color="#0d1008"/></radialGradient></defs>
          ${band}${boxes}
          <path fill="none" stroke="${GREEN}" stroke-opacity=".25" stroke-width="13" stroke-linejoin="round" d="${why(-1)}${why(1)}"/>
          <path fill="none" stroke="${GREEN}" stroke-width="4" stroke-linejoin="round" d="${why(-1)}${why(1)}"/>
          <path d="${hexagon(w / 2, MIDDLE, 160)}" fill="url(#pit)" stroke="${GREEN}" stroke-width="5"/>
          <path d="${hexagon(w / 2, MIDDLE, 149)}" fill="none" stroke="#3b4530" stroke-width="2"/>
          ${text('bull-speed', w / 2 - 4, MIDDLE + 38, 142)}${text('', w / 2, MIDDLE + 76, 26, 'dim', 'km/h')}
          ${text('bull-fuel', w / 2, MIDDLE + 110, 22)}`);
    },

    figures(r) {
      const eco = economy(r), km = cost(r), list = facts(r);
      const fuel = known(r.fuel) || known(r.rangeKm);
      write('bull-speed', number(r.kmh));
      write('bull-fuel', known(r.rangeKm) ? `${number(r.rangeKm)} km` : known(r.fuel) ? `${number(r.fuel)}%` : '');
      $('bull-fuel').classList.toggle('low', reserve(r));
      const rest = list.filter(([, label]) => label !== 'ore in marcia' && !(fuel && label === 'autonomia'));
      [
        [eco.shown, eco.now ? 'km/l adesso' : 'km/l'],
        [number(km.value, 1), 'cent/km'],
        [number(r.average, 1), 'km/l medi'],
        [number(r.tripEuro || 0, 2), 'euro'],
        [number(r.tripKm || 0, 1), 'km'],
        [hours(r.tripMinutes || 0), 'in marcia'],
        // Narrower than these words: only the figure and a short name.
        ...rest.map(([value, label]) => [value.replace(' km/h', ''), label.replace('velocità ', 'km/h ')]),
      ].slice(0, cells).forEach(([value, label], i) => {
        write(`bull-${i}`, value);
        write(`bull-${i}-label`, label);
        $(`bull-${i}`).classList.toggle('money', i === 3);
      });
    },

    draw({ speed }) {
      for (let i = 0; i < BLADES; i++) {
        $(`blade-${i}`).setAttribute('opacity', (.14 + .86 * clamp(speed / TOP * BLADES - i, 0, 1)).toFixed(2));
      }
    },
  });
}
