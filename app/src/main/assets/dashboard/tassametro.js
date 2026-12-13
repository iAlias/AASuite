'use strict';
/* A taximeter: the fare in big red segments, and the speed next to it. */
STYLES.push({
  name: 'Tassametro',
  ground: '#17181a',
  tone: { font: 'Barlow', ink: '#ff5a48', dim: '#c9cbd0', hot: '#ff3220', face: '#0d0403' },

  weather: w => [16 + Math.round((w - 48) * .58) - 16, 61, 24, 'right name'],

  build(w) {
    const gap = 16, fareBox = Math.round((w - 3 * gap) * .58), speedBox = w - 3 * gap - fareBox;
    const glass = (x, y, width, height, label) => `
      <rect x="${x}" y="${y}" width="${width}" height="${height}" rx="10" fill="#0d0403"
        stroke="#34363a" stroke-width="3"/>${text('', x + 16, y + 33, 24, 'left name', label)}`;
    const small = (w - 5 * gap) / 4, y = 318;
    const pane = (i, id, label, places, decimals, mark) => {
      const x = gap + i * (small + gap);
      const size = Math.min(76, (small - 40) / (places * .72 + .12));
      return glass(x, y, small, 146, label) +
        display(id, x + small - 22, y + 128 - size, size, places, decimals, mark);
    };
    const fare = Math.min(196, (fareBox - 56) / (5 * .72 + .12));
    const speed = Math.min(196, (speedBox - 56) / (3 * .72 - .1));
    let checks = '';
    for (let i = 0; i * 12 < w; i++) checks += `<rect x="${i * 12}" y="${i % 2 ? 6 : 0}" width="12" height="6"/>`;
    return `<style>.tassametro .name { fill: #c9cbd0; }
        .tassametro path { fill: #2b0906; } .tassametro path.on { fill: #ff3220; }
        #meter-speed path { fill: #261a07; } #meter-speed path.on { fill: #ffb42e; }</style>` +
      layer(w, `<g fill="#ffd21f">${checks}</g>
        ${glass(gap, 28, fareBox, 274, 'Spesa del viaggio, €')}
        ${display('meter-euro', gap + fareBox - 26, 182 - fare / 2, fare, 5, 2)}
        ${glass(2 * gap + fareBox, 28, speedBox, 274, 'Velocità, km/h')}
        ${display('meter-speed', w - gap - 26, 182 - speed / 2, speed, 3)}
        ${pane(0, 'meter-km', 'Percorsi, km', 4, 1)}${pane(1, 'meter-time', 'In marcia, ore', 3, 2, ':')}
        ${pane(2, 'meter-average', 'Media, km/l', 3, 1)}${pane(3, 'meter-per-km', 'Al km, cent', 3, 1)}`);
  },

  figures(r) {
    set('meter-euro', fixed(r.tripEuro, 2), 5);
    set('meter-speed', known(r.kmh) ? fixed(r.kmh, 0) : '--', 3);
    set('meter-km', fixed(r.tripKm, 1), 4);
    set('meter-time', hours(r.tripMinutes || 0).replace(':', ''), 3);
    set('meter-average', fixed(r.average, 1), 3);
    set('meter-per-km', fixed(cost(r).value, 1), 3);
  },
});
