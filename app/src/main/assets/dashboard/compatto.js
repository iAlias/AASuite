'use strict';
/*
 * Any dashboard when another app takes part of the screen: a dial with the
 * speed and as many figures as fit below it, or, in a corner, the speed with
 * three figures next to it. The colours and the lettering stay its own.
 */
function compatto({ name, ground, tone }) {
  let dial = null, cells = 0, wide = 0;
  const things = r => {
    const eco = economy(r), km = cost(r);
    return [
      [`${number(r.tripEuro || 0, 2)} €`, 'spesi'],
      [eco.shown, eco.now ? 'km/l adesso' : 'km/l'],
      [number(km.value, 1), km.now ? 'cent/km adesso' : 'cent al km'],
      [`${number(r.tripKm || 0, 1)} km`, 'percorsi'],
      [number(r.average, 1), 'km/l in media'],
      ...facts(r),
    ];
  };

  /** Writes it, squeezed if it is longer than [room]. */
  const fit = (id, value, room) => {
    if ($(id).textContent === value) return;
    write(id, value);
    $(id).removeAttribute('textLength');
    if ($(id).getComputedTextLength() <= room) return;
    $(id).setAttribute('textLength', room);
    $(id).setAttribute('lengthAdjust', 'spacingAndGlyphs');
  };

  return {
    name: 'Compatto',
    ground,
    hands: { speed: { max: 220, read: r => r.kmh } },

    build(_, width, height) {
      const styles = `<style>.compatto { color: ${tone.ink}; }
        .compatto text { font-family: ${tone.font}, sans-serif; } .compatto .unit { fill: ${tone.dim}; }</style>`;
      const sheet = (w, h, body) => `${styles}<svg viewBox="0 0 ${w} ${h}">${body}</svg>`;
      const cell = (i, x, y, size, kind) => text(`thing-${i}`, x, y, size, `digits ${kind}`) +
        text(`thing-${i}-label`, x, y + size * .52, size * .45, `unit ${kind}`);

      if (width >= height * 1.25) {
        const h = 240, w = h * width / height;
        dial = null;
        cells = 3;
        wide = w * .4;
        const size = clamp(w * .3, 100, 150);
        return sheet(w, h, text('small-speed', w * .3, 118 + size * .3, size, 'digits') +
          text('', w * .3, 160 + size * .4, 28, 'unit', 'km/h') +
          [0, 1, 2].map(i => cell(i, w - 14, 50 + i * 76, 44, 'right')).join(''));
      }
      const w = 400, h = w * height / width, high = 92;
      const rows = clamp(Math.floor((h - 280) / high), 1, 4);
      cells = rows * 2;
      wide = 186;
      const r = Math.min(188, (h - rows * high - 12) / 1.66);
      dial = { x: w / 2, y: (h - rows * high - 1.6 * r) / 2 + r, r, from: -125, to: 125, max: 220 };
      const left = [...Array(cells).keys()].map(i =>
        cell(i, i % 2 ? w * .74 : w * .26, h - rows * high + 44 + Math.floor(i / 2) * high, 44, '')).join('');
      return sheet(w, h, `<path fill="${tone.face}" d="${arc(dial, -125, 125, r)}z"/>
        <path fill="none" stroke="${tone.dim}" stroke-opacity=".35" stroke-width="9" d="${arc(dial, -125, 125, r - 8)}"/>
        <path id="small-arc" fill="none" stroke="${tone.hot}" stroke-width="9"/>
        ${marks(dial, 10, r - 17, r - 24, 2, tone.dim)}${marks(dial, 20, r - 17, r - 30, 4)}
        ${numerals(dial, 40, r - 50, r * .135)}
        ${text('small-speed', dial.x, dial.y + r * .22, r * .68, 'digits')}
        ${text('', dial.x, dial.y + r * .42, r * .15, 'unit', 'km/h')}
        <g id="small-hand"><path fill="${tone.hot}" d="M-2 ${-r + 4}h4l3 30h-10z"/></g>${left}`);
    },

    figures(r) {
      fit('small-speed', number(r.kmh), dial ? dial.r : wide * 1.25);
      things(r).slice(0, cells).forEach(([value, label], i) => {
        fit(`thing-${i}`, value, wide);
        fit(`thing-${i}-label`, label, wide);
      });
    },

    draw({ speed }) {
      if (!dial) return;
      point('small-hand', dial, speed);
      const angle = angleOf(dial, speed);
      $('small-arc').setAttribute('d', angle > dial.from + .1 ? arc(dial, dial.from, angle, dial.r - 8) : '');
    },
  };
}
