'use strict';
/* A race car's display: plain cells, and the shift lights telling how much fuel is going. */
{
  const LIGHTS = 15;
  /** l/h that light them all: a family car with the pedal down. */
  const FLAT_OUT = 20;
  const colour = i => i < 6 ? '#19e06a' : i < 11 ? '#ffd400' : '#ff2d2d';

  STYLES.push({
    name: 'GT',
    ground: '#000',
    tone: { font: 'Saira', ink: '#fff', dim: '#a6a6a6', hot: '#ffd400', face: '#111' },
    hands: { flow: { max: FLAT_OUT, read: r => r.litresPerHour } },

    build(w) {
      const side = clamp(w * .25, 200, 310), top = 78, foot = 396, row = (foot - top) / 3;
      const step = (w - 36) / LIGHTS, quarter = (w - 36) / 4;
      const cell = (id, x, y, width, height, label, size) => `
        <rect x="${x + 2}" y="${y + 2}" width="${width - 4}" height="${height - 4}" fill="none"
          stroke="#3a3a3a" stroke-width="2"/>
        ${text(`${id}-label`, x + 12, y + 26, 21, 'unit left', label)}
        ${text(id, x + width - 12, y + height - 13, size, 'right')}`;
      let out = '';
      for (let i = 0; i < LIGHTS; i++) {
        out += `<rect id="light-${i}" x="${18 + i * step + 3}" y="14" width="${step - 6}" height="46" rx="4"
          fill="${colour(i)}" opacity=".13"/>`;
      }
      [['now', 'km/l adesso'], ['average', 'km/l in media'], ['per-km', 'cent al km']].forEach(
        ([id, label], i) => { out += cell(`gt-${id}`, 18, top + i * row, side, row, label, 66); });
      [['euro', 'spesi'], ['km', 'km percorsi'], ['time', 'ore in marcia']].forEach(
        ([id, label], i) => { out += cell(`gt-${id}`, w - 18 - side, top + i * row, side, row, label, 66); });
      for (let i = 0; i < 4; i++) out += cell(`gt-foot-${i}`, 18 + i * quarter, foot, quarter, 74, '', 36);
      return `<style>.gt { color: #fff; } .gt text { font-family: Saira, sans-serif; }
          .gt .unit { fill: #a6a6a6; } #gt-euro { fill: #ffd400; }</style>` +
        layer(w, `${out}${text('gt-speed', w / 2, 316, w < 900 ? 236 : 270)}
          ${text('', w / 2, 368, 32, 'unit', 'km/h')}`);
    },

    figures(r) {
      write('gt-speed', number(r.kmh));
      const eco = economy(r);
      write('gt-now', eco.shown);
      write('gt-now-label', eco.now ? 'km/l adesso' : 'km/l');
      write('gt-average', number(r.average, 1));
      const km = cost(r);
      write('gt-per-km', number(km.value, 1));
      write('gt-per-km-label', km.now ? 'cent/km adesso' : 'cent al km');
      write('gt-euro', `${number(r.tripEuro || 0, 2)} €`);
      write('gt-km', number(r.tripKm || 0, 1));
      write('gt-time', hours(r.tripMinutes || 0));
      const list = facts(r).filter(([, label]) => label !== 'ore in marcia');
      for (let i = 0; i < 4; i++) {
        const [value, label] = list[i] || ['', ''];
        write(`gt-foot-${i}`, value);
        write(`gt-foot-${i}-label`, label);
      }
    },

    draw({ flow }) {
      const lit = Math.round(flow / FLAT_OUT * LIGHTS);
      for (let i = 0; i < LIGHTS; i++) $(`light-${i}`).setAttribute('opacity', i < lit ? 1 : .13);
    },
  });
}
