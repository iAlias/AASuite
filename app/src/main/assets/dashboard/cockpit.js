'use strict';
/*
 * Two angular scales facing each other, the speed on the left and the economy
 * on the right, with the figures inside them and the money in between.
 */
{
  const INK = '#eef3f6', DIM = '#8b99a5', RED = '#ff3d2e', ICE = '#7fd0ff';
  let tracks;

  /** A scale bent like a bracket; [side] is 1 when it opens to the right. */
  function track(x, side, max) {
    const corners = [[190, 446], [64, 446], [0, 340], [0, 140], [64, 34], [250, 34]]
      .map(([dx, y]) => [x + side * dx, y]);
    const lengths = corners.slice(1).map(([px, py], i) => Math.hypot(px - corners[i][0], py - corners[i][1]));
    return { corners, lengths, total: lengths.reduce((a, b) => a + b), max, side };
  }
  /** The point of the scale at [value], and the way to its inside. */
  function spot(t, value) {
    let left = clamp(value / t.max, 0, 1) * t.total, i = 0;
    while (i < t.lengths.length - 1 && left > t.lengths[i]) left -= t.lengths[i++];
    const [[x1, y1], [x2, y2]] = [t.corners[i], t.corners[i + 1]];
    const part = left / t.lengths[i];
    const [ux, uy] = [(x2 - x1) / t.lengths[i], (y2 - y1) / t.lengths[i]];
    return { x: x1 + (x2 - x1) * part, y: y1 + (y2 - y1) * part, nx: -uy * t.side, ny: ux * t.side };
  }
  const line = t => `M${t.corners.map(c => c.join(' ')).join('L')}`;
  const notches = (t, step, from, to, width, colour) => `<path stroke="${colour}" stroke-width="${width}" d="${
    steps(t.max, step).map(v => {
      const p = spot(t, v);
      return `M${p.x + p.nx * from} ${p.y + p.ny * from}L${p.x + p.nx * to} ${p.y + p.ny * to}`;
    }).join('')}"/>`;
  const names = (t, step, off) => steps(t.max, step).map(v => {
    const p = spot(t, v);
    return `<text font-size="21" x="${p.x + p.nx * off}" y="${p.y + p.ny * off}" dy=".35em">${v}</text>`;
  }).join('');

  STYLES.push({
    name: 'Cockpit',
    ground: '#0b0f13',
    tone: { font: 'Saira', ink: INK, dim: DIM, hot: RED, face: '#151b21' },
    hands: {
      speed: { max: 220, read: r => r.kmh },
      eco: { max: 30, read: r => economy(r).value },
    },

    weather: w => [w / 2, 34, 22, 'dim'],

    build(w) {
      const edge = Math.max(16, (w - 1180) / 2);
      tracks = { speed: track(edge, 1, 220), eco: track(w - edge, -1, 30) };
      const middle = w / 2, reach = clamp(w * .235, 188, 300);
      const scale = (id, t, step, half, colour) => `
        <path d="${line(t)}" fill="none" stroke="#232c34" stroke-width="13" stroke-linejoin="round"/>
        ${notches(t, half, 10, 18, 2, DIM)}${notches(t, step, 10, 25, 4, INK)}${names(t, step, 46)}
        <path id="${id}-light" d="${line(t)}" fill="none" stroke="${colour}" stroke-width="13" stroke-linejoin="round"
          stroke-dasharray="0 9999"/>`;
      const big = (id, x, label) => text(`${id}-value`, x, 262, 112) + text(`${id}-unit`, x, 300, 24, 'dim', label);
      const rows = ['euro', 'cost', 'km', 'time'].map((id, i) => {
        const y = 98 + i * 88;
        return text(`pit-${id}`, middle, y, i ? 42 : 56) + text(`pit-${id}-label`, middle, y + 25, 20, 'dim');
      }).join('');
      return `<style>.cockpit { color: ${INK}; background: linear-gradient(#141a20, #0b0f13 60%); }
          .cockpit text { font-family: Saira, sans-serif; } .cockpit .dim { fill: ${DIM}; }
          .cockpit .low { fill: #ffb020; }</style>` +
        layer(w, `${scale('pit-speed', tracks.speed, 40, 10, RED)}${scale('pit-eco', tracks.eco, 5, 2.5, ICE)}
          ${big('pit-speed', middle - reach - 22, 'km/h')}${big('pit-eco', middle + reach + 22, '')}${rows}
          <rect x="${middle - 80}" y="424" width="160" height="9" rx="4" fill="#232c34"/>
          <rect id="pit-fuel" x="${middle - 80}" y="424" width="0" height="9" rx="4" fill="${INK}"/>
          ${text('pit-fuel-label', middle, 462, 21, 'dim')}`);
    },

    figures(r) {
      const eco = economy(r), km = cost(r), low = reserve(r);
      write('pit-speed-value', number(r.kmh));
      write('pit-eco-value', eco.shown);
      write('pit-eco-unit', eco.now ? 'km/l adesso' : 'km/l in media');
      write('pit-euro', `${number(r.tripEuro || 0, 2)} €`);
      write('pit-euro-label', 'spesi');
      write('pit-cost', number(km.value, 1));
      write('pit-cost-label', km.now ? 'cent/km adesso' : 'cent al km');
      write('pit-km', number(r.tripKm || 0, 1));
      write('pit-km-label', 'km percorsi');
      write('pit-time', hours(r.tripMinutes || 0));
      write('pit-time-label', 'ore in marcia');
      $('pit-fuel').setAttribute('width', 1.6 * (r.fuel || 0));
      $('pit-fuel').classList.toggle('low', low);
      $('pit-fuel-label').classList.toggle('low', low);
      write('pit-fuel-label', known(r.rangeKm) ? `${low ? 'riserva, ' : ''}${number(r.rangeKm)} km`
        : known(r.fuel) ? `${number(r.fuel)}%` : `media ${number(r.average, 1)} km/l`);
    },

    draw(now) {
      for (const id of ['speed', 'eco']) {
        const t = tracks[id];
        $(`pit-${id}-light`).setAttribute('stroke-dasharray', `${t.total * now[id] / t.max} 9999`);
      }
    },
  });
}
