'use strict';
/*
 * The instruments alone, as on the display behind the wheel: no wheel, no
 * cabin. They fill whatever place they get: a strip under the map, the whole
 * screen, half of it, a corner. Each one is { name, ground, ink, dim, hot, line,
 * font, twin } with a dial or two, drawn in a square of 200 around 0,0:
 *   twin        two dials with the figures between them, or one in the middle
 *   back(w, h)  what lies behind everything, in pixels
 *   speed, eco  the dials: see gauge()
 */
const MONITORS = [];

{
  const OUT = 96; // the radius of a dial, of the 100 it has
  const glow = (id, colour, from = .35) => `<radialGradient id="${id}"><stop offset="${from}" stop-color="${colour}"/><stop offset="1" stop-color="${colour}" stop-opacity="0"/></radialGradient>`;
  const fall = (id, ...colours) => `<linearGradient id="${id}" x2="0" y2="1">${colours.map((c, i) =>
    `<stop offset="${i / (colours.length - 1)}" stop-color="${c}"/>`).join('')}</linearGradient>`;
  const METAL = `<linearGradient id="metal" x2=".4" y2="1"><stop stop-color="#fbfbfa"/><stop offset=".28" stop-color="#7d8186"/>
    <stop offset=".5" stop-color="#dfe1e2"/><stop offset=".62" stop-color="#4b4e52"/><stop offset="1" stop-color="#b9bcbf"/></linearGradient>`;

  /**
   * A dial. [from, to] and [max] are its scale, [step] and [half] its marks;
   * [face] and [rim] what it is made of, [arc] the band that fills up
   * { r, width, colour, track, dash }, [hand] the needle { path, hub },
   * [digits] the big figure { y, size } with its unit { below, small }, [extra] anything else that stays.
   */
  const gauge = look => {
    const g = { x: 0, y: 0, from: -135, to: 135, ...look };
    const { arc: band, digits, scale = { r: 66, size: 12 } } = g;
    const track = angle => `d="${arc(g, g.from, angle, band.r)}"`;
    return {
      ...g,
      still: (id, unit) => `${g.face ? `<circle r="${OUT}" fill="${g.face}"/>` : ''}
        ${g.rim ? `<circle r="${OUT - 1.5}" fill="none" stroke="${g.rim}" stroke-width="${g.rimWidth || 3}"/>` : ''}
        ${g.extra || ''}
        ${band ? `<path fill="none" stroke="${band.track}" stroke-width="${band.width}" ${band.dash ? `stroke-dasharray="${band.dash}"` : ''} ${track(g.to)}/>` : ''}
        ${g.red ? `<path fill="none" stroke="${g.red[1]}" stroke-width="3.5" d="${arc(g, angleOf(g, g.red[0]), g.to, g.tick - 1.7)}"/>` : ''}
        ${g.tick ? marks(g, g.half, g.tick, g.tick - 4.5, .8, g.faint) + marks(g, g.step, g.tick, g.tick - 9, 1.7, g.mark) : ''}
        ${scale.size ? numerals(g, g.step, scale.r, scale.size, 'scale') : ''}
        ${digits ? text(`${id}-digits`, 0, digits.y, digits.size, 'digits big', '', digits.room || 88) +
          text(`${id}-unit`, 0, digits.y + (digits.below || digits.size * .36), digits.small || 11, 'dim', unit, 80) : ''}`,
      moves: id => `${band ? (band.glow === false ? '' : `<path id="${id}-halo" fill="none" stroke="${band.colour}" stroke-width="${band.width * 2.4}" opacity=".16"/>`) +
          `<path id="${id}-arc" fill="none" stroke="${band.colour}" stroke-width="${band.width}" ${band.dash ? `stroke-dasharray="${band.dash}"` : ''}/>` : ''}
        ${g.hand ? `<g id="${id}-hand"><path fill="${g.hand.colour}" d="${g.hand.path}"/></g>${g.hand.hub || ''}` : ''}`,
      turn(id, value) {
        const angle = angleOf(g, value);
        if (band) for (const part of ['arc', 'halo']) {
          const it = $(`${id}-${part}`);
          if (it) it.setAttribute('d', angle > g.from + .1 ? arc(g, g.from, angle, band.r) : '');
        }
        if (g.hand) point(`${id}-hand`, g, value);
      },
    };
  };

  const SPEED = { max: 220, step: 20, half: 10 }, ECO = { max: 30, step: 5, half: 2.5 };
  /** A long needle from the middle, and a short one that only runs along the scale. */
  const needle = (colour, r, w, hub) => ({ colour, hub, path: `M${-w * .28} ${-r}h${w * .56}L${w} 16h${-2 * w}z` });
  const blade = (colour, from, to, w) => ({ colour, path: `M${-w * .35} ${-from}h${w * .7}L${w} ${-to}h${-2 * w}z` });
  const hub = (r, fill, edge) => `<circle r="${r}" fill="${fill}" stroke="${edge}" stroke-width="1.5"/>`;
  const pair = (look, eco = {}, speed = {}) => ({ speed: gauge({ ...look, ...SPEED, ...speed }), eco: gauge({ ...look, ...ECO, ...eco }) });

  MONITORS.push({
    name: 'Crossover', twin: true, ground: '#040a12', ink: '#f2f6fa', dim: '#8fa4ba', hot: '#4db4ff', line: '#1d3650', font: 'Barlow',
    defs: fall('cr-sky', '#0b2038', '#050d18', '#020509') + glow('cr-well', '#123357', .1),
    back: (w, h) => `<rect width="${w}" height="${h}" fill="url(#cr-sky)"/>`,
    ...pair({
      face: 'url(#cr-well)', tick: 80, faint: '#5b7189', mark: '#e4eef8', scale: { r: 59, size: 13 },
      arc: { r: 89, width: 7, colour: '#4db4ff', track: '#12283e' }, hand: blade('#fff', 94, 70, 2), digits: { y: 16, size: 50, room: 80 },
    }, { arc: { r: 89, width: 7, colour: '#4fe0a0', track: '#0f2c2b' } }),
  });

  /* The electric one: a bright screen, the speed over the car in its lane. */
  MONITORS.push({
    name: 'Elettrica', ground: '#eef0f2', ink: '#171a20', dim: '#646b75', hot: '#2f62e0', line: '#d3d7db', font: 'Jost', low: '#c2410c',
    defs: fall('el-floor', '#f7f8f9', '#d3d8dc') + '<linearGradient id="el-fade" x2="0" y2="1"><stop stop-color="#fff" stop-opacity="0"/><stop offset=".5" stop-color="#fff"/></linearGradient><mask id="el-ahead"><path fill="url(#el-fade)" d="M-100 0h200v100h-200z"/></mask>',
    back: (w, h) => `<rect width="${w}" height="${h}" fill="url(#el-floor)"/>`,
    speed: {
      still: id => `${text(`${id}-digits`, 0, -22, 82, 'big', '', 180)}${text(`${id}-unit`, 0, -4, 13, 'dim', 'km/h')}
        <g mask="url(#el-ahead)"><path fill="#2f62e0" d="M-15 4h2L-54 100h-7zM15 4h-2L54 100h7z"/>
          <path fill="none" stroke="#9aa1a9" stroke-width="2" stroke-dasharray="11 9" d="M-34 4L-112 100M34 4L112 100"/></g>
        <ellipse cy="87" rx="42" ry="6" opacity=".22"/><image href="auto.webp" x="-43" y="8" width="86" height="84"/>
        <path stroke="#c9ced3" stroke-width="3" stroke-linecap="round" d="M-80 -92H80"/>`,
      moves: id => `<path id="${id}-bar" stroke="#2f62e0" stroke-width="3" stroke-linecap="round"/>`,
      turn: (id, value) => $(`${id}-bar`).setAttribute('d', `M-80 -92H${(-80 + 160 * clamp(value / 220, 0, 1)).toFixed(1)}`),
    },
  });

  MONITORS.push({
    name: 'Rossa', ground: '#090303', ink: '#f7f4ef', dim: '#b3a49c', hot: '#ff3b2a', line: '#4a1a15', font: 'Barlow',
    defs: '<radialGradient id="ro-yellow"><stop offset=".45" stop-color="#ffdd3a"/><stop offset=".88" stop-color="#ffcb08"/><stop offset="1" stop-color="#d08f00"/></radialGradient>' +
      '<linearGradient id="ro-wing"><stop stop-color="#5a0d08"/><stop offset=".5" stop-color="#0c0303"/><stop offset="1" stop-color="#5a0d08"/></linearGradient>' + fall('ro-dark', '#0000', '#000c'),
    back: (w, h) => `<rect width="${w}" height="${h}" fill="url(#ro-wing)"/><rect width="${w}" height="${h}" fill="url(#ro-dark)"/>`,
    css: '#sheet .scale { fill: #17130a; font-weight: 600; font-style: italic; } #sheet .big { fill: #fff; } #sheet .dial .dim { fill: #17130a; }',
    speed: gauge({
      ...SPEED, half: 5, face: 'url(#ro-yellow)', rim: '#1a1512', rimWidth: 4, tick: 89, faint: '#17130a', mark: '#17130a', scale: { r: 67, size: 15 }, red: [130, '#e8190c'],
      extra: '<rect x="-30" y="26" width="60" height="37" rx="6" fill="#0b0b0c" stroke="#8a6a00"/>', digits: { y: 57, size: 34, room: 52, below: 16, small: 10 },
      hand: needle('#e8190c', 84, 4, hub(13, '#151515', '#6a645e')),
    }),
  });

  /* The Sixties: chromed instruments in green paint, nothing but hands, the trip on drums. */
  const DRUMS = ['#191613', '#f3ead2', '#e9dfc6', '#191613'];
  const sixties = {
    face: '#0d0c0b', rim: 'url(#metal)', rimWidth: 7, tick: 86, faint: '#c2b797', mark: '#f3ead2', from: -130, to: 130, scale: { r: 65, size: 15 },
    hand: needle('#f3ead2', 76, 2.4, `${hub(9, 'url(#metal)', '#2a2826')}<circle r="3.500" fill="#2a2826"/>`),
  };
  MONITORS.push({
    name: 'Spider', twin: true, ground: '#0f2a1c', ink: '#f3ead2', dim: '#c5bb9c', hot: '#f3ead2', line: '#35523f', font: 'Saira',
    defs: METAL + fall('sp-paint', '#1f4a33', '#14361f', '#0b2014'),
    back: (w, h) => `<rect width="${w}" height="${h}" fill="url(#sp-paint)"/>`,
    speed: gauge({ ...SPEED, ...sixties, half: 5, extra: text('', 0, -30, 12, 'dim', 'km/h') + text('', 0, 71, 11, 'dim', 'km') }),
    eco: gauge({ ...ECO, ...sixties, half: 1, extra: text('', 0, -30, 12, 'dim', 'km/l') + text('', 0, 71, 11, 'dim', 'euro') }),
    drums: true,
  });

  /* All edges: the speed lights a fan of blades around a six-sided display. */
  const LIME = '#a6f000', BLADES = 45;
  const fan = i => {
    const a = (-130 + 260 * i / (BLADES - 1)) * Math.PI / 180, spot = (r, d) => `${(r * Math.sin(a + d)).toFixed(1)} ${(-r * Math.cos(a + d)).toFixed(1)}`;
    return `M${spot(95, .012)}L${spot(95, .062)}L${spot(72, .02)}L${spot(72, -.03)}z`;
  };
  MONITORS.push({
    name: 'Toro', ground: '#070906', ink: '#f4f8ec', dim: '#9ca68e', hot: LIME, line: '#33421a', font: 'Barlow',
    defs: glow('to-lime', '#2b3d07', 0),
    back: (w, h) => `<rect width="${w}" height="${h}" fill="#070906"/><ellipse cx="${w / 2}" cy="${h / 2}" rx="${w * .5}" ry="${h * .8}" fill="url(#to-lime)"/>
      <path fill="none" stroke="#1d270e" stroke-width="2" d="M0 ${h * .3}L${w * .06} 0M${w} ${h * .3}L${w * .94} 0M0 ${h * .7}L${w * .06} ${h}M${w} ${h * .7}L${w * .94} ${h}"/>`,
    css: '#sheet text { font-style: italic; }',
    speed: {
      still: id => `<path fill="#222d13" d="${Array.from({ length: BLADES }, (_, i) => fan(i)).join('')}"/>
        <path fill="#0a0e05" stroke="${LIME}" stroke-width="2.5" d="M-32 -55H32L63 0L32 55H-32L-63 0z"/>
        ${text(`${id}-digits`, -2, 15, 62, 'digits big', '', 100)}${text(`${id}-unit`, 0, 38, 14, 'dim', 'km/h')}`,
      moves: id => Array.from({ length: BLADES }, (_, i) =>
        `<path id="${id}-${i}" fill="${i > 37 ? '#ff3b1f' : i > 28 ? '#ffb400' : LIME}" d="${fan(i)}"/>`).join(''),
      turn(id, value) {
        for (let i = 0; i < BLADES; i++) $(`${id}-${i}`).setAttribute('opacity', value > (i + .3) / BLADES * 220 ? 1 : 0);
      },
    },
  });

  MONITORS.push({
    name: 'Berlina', twin: true, ground: '#120c22', ink: '#f5f3ff', dim: '#a9a4c0', hot: '#9a7bff', line: '#3a3360', font: 'Jost',
    defs: '<linearGradient id="be-dawn" x2="1" y2=".4"><stop stop-color="#1b1238"/><stop offset=".5" stop-color="#3a2166"/><stop offset="1" stop-color="#171029"/></linearGradient>' + METAL,
    back: (w, h) => `<rect width="${w}" height="${h}" fill="url(#be-dawn)"/>`,
    ...pair({
      face: '#08060f', rim: 'url(#metal)', tick: 90, faint: '#7b7596', mark: '#f5f3ff', scale: { r: 70, size: 11.5 },
      arc: { r: 58, width: 4, colour: '#9a7bff', track: '#231c40' }, hand: blade('#fff', 88, 62, 1.8), digits: { y: 15, size: 44, room: 78 },
    }, { arc: { r: 58, width: 4, colour: '#ff8fb1', track: '#3a1c33' } }),
  });

  /* Ivory dials and blue steel hands in dark blue enamel. */
  MONITORS.push({
    name: 'Classica', twin: true, ground: '#101a2c', ink: '#f4efe2', dim: '#b3b9c6', hot: '#e0b565', line: '#33425e', font: 'Jost',
    defs: METAL + '<radialGradient id="cl-ivory"><stop offset=".55" stop-color="#fbf6e8"/><stop offset="1" stop-color="#ddd3ba"/></radialGradient>' + fall('cl-blue', '#22355a', '#101b30'),
    back: (w, h) => `<rect width="${w}" height="${h}" fill="url(#cl-blue)"/>`,
    css: '#sheet .scale, #sheet .big { fill: #1c2230; } #sheet .dial .dim { fill: #5a5f6b; }',
    ...pair({
      face: 'url(#cl-ivory)', rim: 'url(#metal)', rimWidth: 6, tick: 87, faint: '#1c2230', mark: '#1c2230', from: -130, to: 130, scale: { r: 65, size: 13 },
      hand: needle('#1f4fa8', 78, 2.6, hub(8, '#1f4fa8', '#0f2c63')), digits: { y: 52, size: 28, room: 50, below: 14, small: 11 },
    }, { half: 1 }),
  });

  /* Woven carbon, white scales, one red line. */
  MONITORS.push({
    name: 'Carbonio', twin: true, ground: '#101113', ink: '#ffffff', dim: '#a3a8ae', hot: '#ff4438', line: '#3a3d42', font: 'Saira',
    defs: '<pattern id="ca-weave" width="12" height="12" patternUnits="userSpaceOnUse"><path fill="#17181b" d="M0 0h12v12H0z"/><path fill="#24262a" d="M0 0h6v6H0zM6 6h6v6H6z"/><path fill="#1e2023" d="M0 0h6v3H0zM6 6h6v3H6z"/></pattern>' +
      METAL + fall('ca-shade', '#0000', '#000a') + '<radialGradient id="ca-face"><stop offset=".3" stop-color="#1d1f22"/><stop offset="1" stop-color="#050506"/></radialGradient>',
    back: (w, h) => `<rect width="${w}" height="${h}" fill="url(#ca-weave)"/><rect width="${w}" height="${h}" fill="url(#ca-shade)"/>`,
    ...pair({
      face: 'url(#ca-face)', rim: 'url(#metal)', rimWidth: 5, tick: 88, faint: '#8d9298', mark: '#fff', scale: { r: 66, size: 13 },
      hand: blade('#ff4438', 90, 44, 2.6), digits: { y: 17, size: 46, room: 76 }, extra: '<circle r="43" fill="#0a0a0b" stroke="#33363b"/>',
    }, {}, { red: [130, '#ff4438'] }),
  });

  /* A ring of light in the dark, cut in segments. */
  MONITORS.push({
    name: 'Futura', twin: true, ground: '#050914', ink: '#eafcff', dim: '#86a3b8', hot: '#19e3ff', line: '#173349', font: 'Saira',
    defs: glow('fu-a', '#0b4a63', 0) + glow('fu-b', '#5a1253', 0),
    back: (w, h) => `<rect width="${w}" height="${h}" fill="#050914"/><ellipse cx="${w * .15}" cy="${h * .5}" rx="${w * .35}" ry="${h * .9}" fill="url(#fu-a)"/><ellipse cx="${w * .85}" cy="${h * .5}" rx="${w * .35}" ry="${h * .9}" fill="url(#fu-b)"/>`,
    ...pair({
      from: -150, to: 150, arc: { r: 84, width: 15, colour: '#19e3ff', track: '#0f2a3a', dash: '6.200 2.600' }, scale: { size: 0 },
      extra: '<circle r="68" fill="none" stroke="#24506b" stroke-width="1"/>', digits: { y: 20, size: 66, room: 116, small: 13 },
    }, { arc: { r: 84, width: 15, colour: '#ff5fd2', track: '#33163a', dash: '6.200 2.600' } }),
  });

  /* Amber on black, thick figures to read at a glance. */
  MONITORS.push({
    name: 'Rally', ground: '#0a0805', ink: '#ffe9c9', dim: '#b79c74', hot: '#ff9a1f', line: '#46331a', font: 'Saira',
    defs: fall('ra-sky', '#1d140a', '#080603'),
    back: (w, h) => `<rect width="${w}" height="${h}" fill="url(#ra-sky)"/>`,
    speed: gauge({
      ...SPEED, from: -120, to: 120, tick: 78, faint: '#8a6a3c', mark: '#ffe9c9', scale: { r: 59, size: 12 }, red: [130, '#ff3d1f'],
      arc: { r: 89, width: 12, colour: '#ff9a1f', track: '#2c1f0f' }, digits: { y: 30, size: 68, room: 104, small: 14 },
    }),
  });

  /* Saving is the point: the consumption as large as the speed, in green. */
  MONITORS.push({
    name: 'Ibrida', twin: true, ground: '#06211f', ink: '#effffa', dim: '#94bdb3', hot: '#3fe0b0', line: '#1d4a45', font: 'Jost',
    defs: '<linearGradient id="ib-sea" x2="1" y2="1"><stop stop-color="#0c3b3a"/><stop offset="1" stop-color="#041413"/></linearGradient><linearGradient id="ib-leaf"><stop stop-color="#1fb6ff"/><stop offset="1" stop-color="#5dffb0"/></linearGradient>',
    back: (w, h) => `<rect width="${w}" height="${h}" fill="url(#ib-sea)"/>`,
    ...pair({
      from: -120, to: 120, arc: { r: 86, width: 14, colour: 'url(#ib-leaf)', track: '#0e3431' }, scale: { size: 0 }, tick: 74, faint: '#4d7a72', mark: '#bfe6dc',
      digits: { y: 20, size: 60, room: 106, small: 14 },
    }),
  });

  /* For the dark: one thin line and the speed, nothing that dazzles. */
  MONITORS.push({
    name: 'Notte', ground: '#000000', ink: '#d9dde2', dim: '#8a9098', hot: '#d9dde2', line: '#23262a', font: 'Barlow',
    defs: '', back: (w, h) => `<rect width="${w}" height="${h}" fill="#000"/>`,
    speed: gauge({
      ...SPEED, from: -140, to: 140, scale: { size: 0 }, arc: { r: 92, width: 3, colour: '#e05a3a', track: '#23262a' }, digits: { y: 28, size: 92, room: 150, small: 15 },
    }),
  });

  /** What fills the figures around the dials, most useful first; there are always enough. */
  const board = r => {
    const km = cost(r);
    const first = [[`${number(r.tripEuro || 0, 2)} €`, 'spesi'], [number(km.value, 1), km.now ? 'cent/km adesso' : 'cent al km'],
      [`${number(r.tripKm || 0, 1)} km`, 'percorsi'], [hours(r.tripMinutes || 0), 'in marcia']];
    return [...first, ...facts(r).filter(([, label]) => label !== 'ore in marcia'), [number(r.average, 1), 'km/l in media']];
  };

  /** Where everything goes in [w] by [h]: the dials, each with its size, and the boxes of figures. */
  const compose = (w, h, twin) => {
    const shape = w / h, pad = Math.min(w, h) * .03, boxes = [], dials = [];
    // Upright: the speed alone, and the figures below it.
    if (shape < 1.25) {
      const d = Math.min(w - 2 * pad, h * .58), rows = Math.max(1, Math.min(3, Math.floor((h - d) / (w * .2))));
      return { dials: [[w / 2, pad + d / 2, d]], boxes: [[pad, d + pad * 2, w - 2 * pad, h - d - pad * 3, 2, rows]] };
    }
    // The whole screen: one more row of figures at its foot.
    const foot = shape < 2.25 ? h * .2 : 0, high = h - foot;
    const d = Math.min(high - 2 * pad, w * (!twin ? .42 : foot ? .36 : .4));
    const y = pad + (high - pad) / 2;
    if (twin) {
      // Not farther apart than one can look at together.
      const gap = Math.min(w - 2 * d - 2 * pad, d * 2.5), x = (w - gap) / 2;
      dials.push([x - d / 2, y, d], [x + gap + d / 2, y, d]);
      const wide = gap > d * .95;
      boxes.push([x + pad, y - d * .43, gap - 2 * pad, d * .86, wide ? 2 : 1, 2]);
    } else {
      dials.push([w / 2, y, d]);
      const side = Math.min((w - d) / 2 - 2 * pad, d * 1.35), wide = side > d * .95;
      for (const x of [w / 2 - d / 2 - pad - side, w / 2 + d / 2 + pad]) boxes.push([x, y - d * .43, side, d * .86, wide ? 2 : 1, 2]);
    }
    if (foot) boxes.push([pad * 2, high, w - 4 * pad, foot - pad, 4, 1]);
    return { dials, boxes };
  };

  /** Turns one of them into what common.js draws, for a place [w] by [h] that starts at [left]. */
  MONITORS.build = (it, left, w, h) => {
    const { dials, boxes } = compose(w, h, it.twin);
    const names = dials.length > 1 ? ['speed', 'eco'] : ['speed'];
    const seat = (name, i, body) => `<g class="dial" transform="translate(${left + dials[i][0]} ${dials[i][1]}) scale(${dials[i][2] / 200})">${body}</g>`;
    const cells = [], lines = [];
    for (const [x, y, wide, high, columns, rows] of boxes) {
      const cw = wide / columns, ch = high / rows, size = Math.min(ch * .46, cw * (columns > 1 ? .27 : .3));
      for (let i = 0; i < columns * rows; i++) {
        const cx = left + x + (i % columns + .5) * cw, cy = y + (Math.floor(i / columns) + .5) * ch;
        cells.push({ x: cx, y: cy, size, room: cw * .9 });
      }
      for (let i = 1; i < rows; i++) lines.push(`M${left + x + wide * .06} ${y + i * ch}h${wide * .88}`);
      for (let i = 1; i < columns; i++) for (let j = 0; j < rows; j++) lines.push(`M${left + x + i * cw} ${y + (j + .22) * ch}v${ch * .56}`);
    }
    const roller = name => `${name}-drum`;
    return {
      name: it.name, ground: it.ground,
      hands: {
        speed: { max: 220, read: r => r.kmh }, eco: { max: 30, read: r => economy(r).value },
        ...it.drums && { km: { max: 99999, read: r => r.tripKm }, euro: { max: 99999, read: r => r.tripEuro } },
      },
      build: () => `<style>#sheet { color: ${it.ink}; } #sheet text { font-family: ${it.font}, sans-serif; } #sheet .dim { fill: ${it.dim}; }
          #sheet .low { fill: ${it.low || '#ffb020'}; } ${it.css || ''}</style>
        <defs>${it.defs}</defs>${it.back(innerWidth, innerHeight)}
        <path fill="none" stroke="${it.line}" stroke-width="${Math.max(1, h / 400)}" d="${lines.join('')}"/>
        ${cells.map((c, i) => text(`cell-${i}`, c.x, c.y + c.size * .18, c.size, 'digits', '', c.room) +
          text(`cell-${i}-label`, c.x, c.y + c.size * .72, c.size * .42, 'dim', '', c.room)).join('')}
        ${names.map((n, i) => seat(n, i, it[n].still(n, n === 'eco' ? 'km/l' : 'km/h'))).join('')}`,
      moving: () => names.map((n, i) => seat(n, i, (it.drums ? drums(roller(n), drumWidth(17) * 2.5, 36, 17, 5, n === 'eco' ? 2 : 1, DRUMS) : '') +
        it[n].moves(n))).join(''),
      figures(r) {
        const now = economy(r);
        if ($('speed-digits')) write('speed-digits', number(r.kmh));
        if ($('eco-digits')) {
          write('eco-digits', now.shown);
          write('eco-unit', now.now ? 'km/l adesso' : 'km/l');
        }
        // With one dial the consumption is a figure like the others, the first.
        const list = names.length > 1 ? board(r) : [[now.shown, now.now ? 'km/l adesso' : 'km/l'], ...board(r)];
        cells.forEach((_, i) => {
          const [value, label] = list[i] || ['', ''];
          write(`cell-${i}`, value);
          write(`cell-${i}-label`, label);
          $(`cell-${i}`).classList.toggle('low', reserve(r) && (label === 'autonomia' || label === 'carburante'));
        });
      },
      draw(now) {
        for (const n of names) it[n].turn(n, now[n]);
        if (!it.drums) return;
        roll(roller('speed'), now.km * 10, 5);
        if (names.length > 1) roll(roller('eco'), now.euro * 100, 5);
      },
    };
  };
}
