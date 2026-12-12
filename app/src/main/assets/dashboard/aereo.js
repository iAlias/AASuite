'use strict';
/*
 * The screen in front of a pilot: speed and altitude on moving tapes, the
 * heading at the bottom, and an horizon that tilts with the road, where the
 * ladder counts percent of slope.
 */
{
  const GREEN = '#35e05a', CYAN = '#4fd8ff', WHITE = '#f5f7f8';
  const TOP = 62, BOTTOM = 396, MID = (TOP + BOTTOM) / 2;
  /** Units for one km/h, one metre (or a tenth of km/l), one percent, one degree. */
  const PER_KMH = 4, PER_METRE = 1.6, PER_PERCENT = 13, PER_DEGREE = 4.2;
  let sides, middle, half, high;

  /** Figures sliding past a window: only the ones near [value] are drawn. */
  function tape(id, x, side, value, unit, step, shown) {
    let marks = '', out = '';
    const reach = (BOTTOM - TOP) / 2 / unit;
    for (let v = Math.ceil((value - reach) / step) * step; v <= value + reach; v += step) {
      if (v < 0) continue;
      const y = (MID - (v - value) * unit).toFixed(1);
      marks += `M${x} ${y}h${side * 12}`;
      // Not behind the window, where half of it would stick out.
      if (Math.round(v / step) % 2 === 0 && Math.abs(y - MID) > 36) {
        out += `<text class="${side > 0 ? 'left' : 'right'}" x="${x + side * 20}" y="${y}" dy=".36em" font-size="21">${shown(v)}</text>`;
      }
    }
    $(id).innerHTML = `<path stroke="${WHITE}" stroke-width="2.5" d="${marks}"/>${out}`;
  }

  STYLES.push({
    name: 'Aereo',
    ground: '#05070a',
    tone: { font: 'B612', ink: WHITE, dim: CYAN, hot: GREEN, face: '#10151b' },
    hands: {
      speed: { max: 260, read: r => r.kmh },
      height: { max: 4000, read: r => known(r.altitude) ? Math.max(r.altitude, 0) : economy(r).value * 10 },
      slope: { max: 30, read: r => 15 + clamp((r.slope || 0) * 100, -15, 15) },
    },

    build(w) {
      middle = w / 2;
      half = clamp(w / 2 - 124, 188, 340);
      sides = { left: middle - half - 12, right: middle + half + 12 };
      const ladder = [-15, -10, -5, 5, 10, 15].map(p => `<path stroke="${WHITE}" stroke-width="2.5"
        d="M${-(Math.abs(p) === 10 ? 62 : 40)} ${-p * PER_PERCENT}h${Math.abs(p) === 10 ? 124 : 80}"/>
        ${text('', Math.abs(p) === 10 ? 90 : 68, -p * PER_PERCENT + 6, 16, '', `${Math.abs(p)}%`)}`).join('');
      const tall = BOTTOM - TOP;
      const column = (id, x) => `<svg x="${x}" y="${TOP}" width="104" height="${tall}" viewBox="${x} ${TOP} 104 ${tall}">
        <rect x="${x}" y="${TOP}" width="104" height="${tall}" fill="#2b3640"/><g id="${id}"></g></svg>`;
      const pointer = (id, x, side) => `<path fill="#000" stroke="${WHITE}" stroke-width="2.5"
        d="M${x} ${MID}l${side * 12} -10v-18h${side * 92}v56h${-side * 92}v-18z"/>
        ${text(id, x + side * 58, MID + 12, 33)}`;
      const status = (id, x) => text(id, x, 26, 23, 'green') + text(`${id}-label`, x, 48, 15, 'cyan');
      const step = (2 * half + 90) / 3;
      return `<style>.aereo { color: ${WHITE}; } .aereo text { font-family: B612, sans-serif; }
          .aereo .green { fill: ${GREEN}; } .aereo .cyan { fill: ${CYAN}; } .aereo .low { fill: #ffb020; }</style>` +
        layer(w, `<svg x="${middle - half}" y="${TOP}" width="${2 * half}" height="${tall}"
            viewBox="${-half} ${-tall / 2} ${2 * half} ${tall}">
            <g id="horizon"><rect x="${-half}" y="-900" width="${2 * half}" height="900" fill="#1b78c8"/>
              <rect x="${-half}" width="${2 * half}" height="900" fill="#7d4d22"/>
              <path stroke="${WHITE}" stroke-width="3" d="M${-half} 0h${2 * half}"/>${ladder}</g>
            <path fill="#000" stroke="#ffd23c" stroke-width="3" d="M-104 -5h58v16h-10v-6h-48zM104 -5h-58v16h10v-6h48zM-6 -5h12v10h-12z"/></svg>
          ${column('air-speeds', sides.left - 104)}${column('air-heights', sides.right)}
          <svg x="${middle - half}" y="406" width="${2 * half}" height="64" viewBox="${-half} 0 ${2 * half} 64">
            <rect x="${-half}" width="${2 * half}" height="64" fill="#2b3640"/><g id="air-heading"></g>
            <path fill="#ffd23c" d="M-9 0h18L0 14z"/></svg>`) +
        layer(w, `${pointer('air-speed', sides.left, -1)}${pointer('air-height', sides.right, 1)}
          ${status('air-0', middle - 1.5 * step)}${status('air-1', middle - .5 * step)}
          ${status('air-2', middle + .5 * step)}${status('air-3', middle + 1.5 * step)}
          ${text('', sides.left - 52, 428, 19, 'cyan', 'km/h')}${text('air-height-unit', sides.right + 52, 428, 19, 'cyan')}
          ${text('air-left', sides.left - 52, 460, 22, 'green')}${text('air-right', sides.right + 52, 460, 22, 'green')}`);
    },

    figures(r) {
      high = known(r.altitude);
      const eco = economy(r), km = cost(r);
      [
        [`${number(r.tripEuro || 0, 2)} €`, 'spesi'],
        [number(km.value, 1), km.now ? 'cent/km adesso' : 'cent al km'],
        [eco.shown, eco.now ? 'km/l adesso' : 'km/l in media'],
        known(r.rangeKm) ? [`${number(r.rangeKm)} km`, 'autonomia'] : [hours(r.tripMinutes || 0), 'ore in marcia'],
      ].forEach(([value, label], i) => {
        write(`air-${i}`, value);
        write(`air-${i}-label`, label);
      });
      write('air-speed', number(r.kmh));
      write('air-height', high ? number(r.altitude) : number(eco.value, 1));
      write('air-height-unit', high ? 'metri' : 'km/l');
      write('air-left', `${number(r.tripKm || 0, r.tripKm >= 1000 ? 0 : 1)} km`);
      write('air-right', known(r.fuel) ? `${number(r.fuel)}%` : hours(r.tripMinutes || 0));
      $('air-right').classList.toggle('low', reserve(r));
      const from = known(r.bearing) ? r.bearing : null;
      let out = '';
      if (from !== null) {
        const reach = half / PER_DEGREE;
        for (let d = Math.ceil((from - reach) / 10) * 10; d <= from + reach; d += 10) {
          const x = ((d - from) * PER_DEGREE).toFixed(1), name = (d + 360) % 360;
          out += `<path stroke="${WHITE}" stroke-width="2.5" d="M${x} 0v${d % 30 ? 8 : 14}"/>`;
          if (d % 30 === 0) out += text('', x, 46, name % 90 ? 20 : 26, name % 90 ? '' : 'green', name % 90 ? name : compass(name));
        }
      }
      $('air-heading').innerHTML = out;
    },

    draw({ speed, height, slope }) {
      tape('air-speeds', sides.left, -1, speed, PER_KMH, 10, v => v);
      tape('air-heights', sides.right, 1, height, high === false ? PER_METRE * 2 : PER_METRE,
        10, high === false ? v => v / 10 : v => v);
      $('horizon').setAttribute('transform', `translate(0 ${((slope - 15) * PER_PERCENT).toFixed(1)})`);
    },
  });
}
