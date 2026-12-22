'use strict';
/*
 * The instruments alone, as on the display behind the wheel: no wheel, no
 * cabin. They fill whatever place they get: a strip under the map, the whole
 * screen, half of it, a corner. Each one is { name, ground, ink, dim, hot, line,
 * font, twin } with a dial or two, drawn in a square of 200 around 0,0:
 *   twin        two dials with the figures between them, or one in the middle
 *   back(w, h)  what lies behind everything, in pixels
 *   speed, eco  the dials: see gauge(); one of its own shape has still(id),
 *               moves(id), turn(id, value, all the hands) and figures(id, r)
 *   has         what else than the speed its dial tells, as the figures call it
 *   wide        how many times wider than high the only dial is, if not round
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

  /** Every reading that a dial of its own shows, with where to stop. */
  const HANDS = {
    speed: { max: 220, read: r => r.kmh },
    eco: { max: 30, read: r => economy(r).value },
    // What is left in the tank or, if the car keeps it to itself, the speed kept so far.
    tank: { max: 100, read: r => known(r.fuel) ? r.fuel : (r.averageKmh || 0) / 1.3 },
    // 50 is driving as usual, 100 spending half as much.
    saving: { max: 100, read: r => known(r.kmPerLitre) ? 100 * r.kmPerLitre / (r.kmPerLitre + (r.average || 15)) : 50 },
  };
  const tankName = r => known(r.fuel) ? 'carburante' : 'km/h medi';
  const tankShown = r => known(r.fuel) ? `${number(r.fuel)}%` : number(r.averageKmh || 0);
  const range = (n, f) => Array.from({ length: n }, (_, i) => f(i)).join('');
  /** Lights up the first ones of a row of [n] lamps. */
  const light = (id, n, share) => {
    for (let i = 0; i < n; i++) $(`${id}-${i}`).setAttribute('opacity', share > (i + .3) / n ? 1 : 0);
  };

  /* Three rings one inside the other: how fast, how thrifty, how much is left. */
  const RINGS = [['speed', 88, '#ff5d73', '#3a1620'], ['eco', 71, '#3ce8a4', '#0f3427'], ['tank', 54, '#4aa8ff', '#112a45']]
    .map(([name, r, colour, track]) => ({ x: 0, y: 0, from: 0, to: 270, r, name, colour, track, max: HANDS[name].max }));
  MONITORS.push({
    name: 'Orbita', ground: '#07080d', ink: '#ffffff', dim: '#9aa0b4', hot: '#ff5d73', line: '#262a3a', font: 'Barlow',
    defs: glow('or-core', '#232842', 0), back: (w, h) => `<rect width="${w}" height="${h}" fill="#07080d"/><ellipse cx="${w / 2}" cy="${h / 2}" rx="${w * .5}" ry="${h * .8}" fill="url(#or-core)"/>`,
    speed: {
      still: id => RINGS.map(g => `<path fill="none" stroke="${g.track}" stroke-width="13" stroke-linecap="round" d="${arc(g, 0, 270, g.r)}"/>`).join('') +
        ['km/h', 'km/l'].map((name, i) => `<text class="right" x="-12" y="${-RINGS[i].r + 4}" font-size="11.5" style="fill:${RINGS[i].colour}">${name}</text>`).join('') +
        `<text id="${id}-left" class="right" x="-12" y="${-RINGS[2].r + 4}" font-size="11.5" style="fill:${RINGS[2].colour}"></text>` +
        text(`${id}-digits`, 0, 16, 46, 'digits', '', 80) + text(`${id}-unit`, 0, 30, 11, 'dim', 'km/h'),
      moves: id => RINGS.map(g => `<path id="${id}-${g.name}" fill="none" stroke="${g.colour}" stroke-width="13" stroke-linecap="round"/>`).join(''),
      turn: (id, _, now) => RINGS.forEach(g => $(`${id}-${g.name}`).setAttribute('d', arc(g, 0, Math.max(.5, angleOf(g, now[g.name])), g.r))),
      figures: (id, r) => write(`${id}-left`, known(r.fuel) ? 'benzina' : 'media'),
    },
  });

  /* The speed as a bar that crosses the whole display, over figures one cannot miss. */
  const LAMPS = 44, lamp = i => `M${-184 + i * 8.4} 84l5-34h5.800l-5 34z`;
  MONITORS.push({
    name: 'Barra', wide: 1.95, has: ['km/l'], ground: '#0b0e12', ink: '#f5f9ff', dim: '#93a1b3', hot: '#35d0ff', line: '#263140', font: 'Saira',
    defs: fall('ba-sky', '#1a222d', '#080a0d'), back: (w, h) => `<rect width="${w}" height="${h}" fill="url(#ba-sky)"/>`,
    speed: {
      still: id => `${text(`${id}-digits`, 14, 24, 112, 'digits right', '', 200)}<text class="dim left" x="24" y="24" font-size="17">km/h</text>
        ${text(`${id}-eco`, 132, -28, 46, 'digits', '', 100)}${text(`${id}-eco-unit`, 132, -11, 13, 'dim', '', 100)}
        <path fill="#1c2632" d="${range(LAMPS, lamp)}"/>
        ${range(12, i => `<text class="dim" x="${-182 + i * 20 * 8.4 * LAMPS / 220}" y="98" font-size="11">${i * 20}</text>`)}`,
      moves: id => range(LAMPS, i => `<path id="${id}-${i}" fill="${i > 25 ? '#ff4d3d' : i > 17 ? '#ffc22e' : '#35d0ff'}" d="${lamp(i)}"/>`),
      turn: (id, value) => light(id, LAMPS, value / 220),
      figures(id, r) {
        const now = economy(r);
        write(`${id}-eco`, now.shown);
        write(`${id}-eco-unit`, now.now ? 'km/l adesso' : 'km/l');
      },
    },
  });

  /* Three columns that fill like glasses, the speed in the middle. */
  const COLUMNS = [['eco', -128, 62, '#7dffb2', '#1ea672'], ['speed', 0, 92, '#c9b6ff', '#6b4dff'], ['tank', 128, 62, '#ffd48a', '#ff8a2a']];
  MONITORS.push({
    name: 'Colonne', wide: 1.95, has: ['km/l', 'carburante'], ground: '#111018', ink: '#ffffff', dim: '#a7a3bb', hot: '#8f75ff', line: '#2f2c40', font: 'Jost',
    defs: fall('co-sky', '#201d30', '#0c0b12') + COLUMNS.map(([n, , , a, b]) => fall(`co-${n}`, a, b)).join('') +
      COLUMNS.map(([n, x, w]) => `<clipPath id="co-in-${n}"><rect x="${x - w / 2}" y="-96" width="${w}" height="164" rx="16"/></clipPath>`).join(''),
    back: (w, h) => `<rect width="${w}" height="${h}" fill="url(#co-sky)"/>`,
    speed: {
      still: () => COLUMNS.map(([, x, w]) => `<rect x="${x - w / 2}" y="-96" width="${w}" height="164" rx="16" fill="#242133"/>`).join(''),
      moves: id => COLUMNS.map(([n, x, w]) => `<g clip-path="url(#co-in-${n})"><rect id="${id}-${n}" x="${x - w / 2}" y="68" width="${w}" height="164" fill="url(#co-${n})"/></g>`).join('') +
        COLUMNS.map(([n, x, w]) => `<g style="paint-order:stroke" stroke="#111018" stroke-width="${n === 'speed' ? 7 : 5}" stroke-linejoin="round">${text(n === 'speed' ? `${id}-digits` : `${id}-${n}-value`, x, n === 'speed' ? 6 : 0, n === 'speed' ? 52 : 27, 'digits', '', w - 6)}</g>` +
          text(`${id}-${n}-name`, x, 88, 14, 'dim', n === 'speed' ? 'km/h' : '', 110)).join(''),
      turn: (id, _, now) => COLUMNS.forEach(([n]) => $(`${id}-${n}`).setAttribute('y', (68 - 164 * clamp(now[n] / HANDS[n].max, 0, 1)).toFixed(1))),
      figures(id, r) {
        const now = economy(r);
        write(`${id}-eco-value`, now.shown);
        write(`${id}-eco-name`, now.now ? 'km/l adesso' : 'km/l');
        write(`${id}-tank-value`, tankShown(r));
        write(`${id}-tank-name`, tankName(r));
      },
    },
  });

  /* Where one is heading: the rose turns, the car always points up. */
  const rose = { x: 0, y: 0, from: 0, to: 360, max: 360 };
  MONITORS.push({
    name: 'Bussola', ground: '#071a24', ink: '#f0fbff', dim: '#8fb0bf', hot: '#ff6b4a', line: '#1f4152', font: 'Barlow',
    defs: '<radialGradient id="bu-sea"><stop stop-color="#12465c"/><stop offset="1" stop-color="#06141c"/></radialGradient>',
    back: (w, h) => `<rect width="${w}" height="${h}" fill="url(#bu-sea)"/>`,
    speed: {
      still: id => `<circle r="94" fill="#04121a" stroke="#2c6079" stroke-width="2"/><circle r="53" fill="#0a2a39"/>
        ${text(`${id}-digits`, 0, 9, 48, 'digits', '', 92)}${text(`${id}-unit`, 0, 23, 11, 'dim', 'km/h')}
        ${text(`${id}-way`, 0, 42, 15, 'digits', '', 70)}`,
      moves: id => `<g id="${id}-rose" style="transition:transform .6s linear">${marks(rose, 10, 90, 84, 1.1, '#5f8ea3')}${marks(rose, 30, 90, 80, 2.2)}
        ${['N', '30', '60', 'E', '120', '150', 'S', '210', '240', 'O', '300', '330'].map((name, i) => `<text font-size="${i % 3 ? 10 : 20}" class="${i % 3 ? 'dim' : 'digits'}" ${i ? '' : 'style="fill:#ff6b4a"'}
          transform="rotate(${i * 30}) translate(0 ${i % 3 ? -68 : -62})">${name}</text>`).join('')}</g>
        <path fill="#ff6b4a" d="M0 -84l-8 -15h16z"/>`,
      turn() {},
      figures(id, r) {
        write(`${id}-way`, known(r.bearing) ? `${compass(r.bearing)} ${number(r.bearing)}°` : 'direzione –');
        if (!known(r.bearing)) return;
        const it = $(`${id}-rose`), old = +it.dataset.angle || 0;
        // The short way round, also across the north.
        const angle = old + ((-r.bearing - old) % 360 + 540) % 360 - 180;
        it.dataset.angle = angle;
        it.style.transform = `rotate(${angle.toFixed(1)}deg)`;
      },
    },
  });

  /* The last ten minutes, to see at once whether one is driving well. */
  MONITORS.push({
    name: 'Grafico', wide: 1.95, ground: '#0c1118', ink: '#f3f7fb', dim: '#94a3b5', hot: '#ffb52e', line: '#253142', font: 'Barlow',
    defs: fall('gr-sky', '#141d29', '#090d13'), back: (w, h) => `<rect width="${w}" height="${h}" fill="url(#gr-sky)"/>`,
    speed: {
      still: id => `<rect x="-28" y="-94" width="216" height="188" rx="14" fill="#ffffff0c"/>
        ${text(`${id}-digits`, -112, 22, 88, 'digits', '', 150)}${text(`${id}-unit`, -112, 44, 15, 'dim', 'km/h')}
        <text class="left" x="-14" y="-72" font-size="14">Consumo, ultimi 10 minuti</text>
        <path stroke="#ffffff22" d="M-14 70H174M-14 20H174M-14 -30H174"/>
        <path id="${id}-area" opacity=".22"/><path id="${id}-line" fill="none" stroke-width="3" stroke-linejoin="round" stroke-linecap="round"/>
        <text id="${id}-mean" class="left dim" x="-14" y="87" font-size="12.5" data-room="110"></text>
        <text id="${id}-now" class="right" x="174" y="87" font-size="12.5" data-room="80"></text>`,
      moves: () => '', turn() {},
      figures(id, r) {
        const mean = plot(id, { x: -14, y: -58, w: 188, h: 128 }, '#ffb52e');
        write(`${id}-mean`, `media ${number(mean, 1)} litri/ora`);
        write(`${id}-now`, `ora ${number(r.litresPerHour || 0, 1)}`);
      },
    },
  });

  /* The tank seen through a porthole: its level is what is left. */
  MONITORS.push({
    name: 'Energia', has: ['carburante'], ground: '#04141c', ink: '#ffffff', dim: '#93b7c2', hot: '#22d3c5', line: '#173b48', font: 'Jost',
    defs: fall('en-sky', '#0b2c3a', '#030d13') + fall('en-water', '#2ff0d2', '#0a7fa8') + '<clipPath id="en-glass"><circle r="84"/></clipPath>',
    back: (w, h) => `<rect width="${w}" height="${h}" fill="url(#en-sky)"/>`,
    speed: {
      still: () => '<circle r="95" fill="none" stroke="#1d5263" stroke-width="3"/><circle r="84" fill="#07202b"/>',
      moves: id => `<g clip-path="url(#en-glass)"><g id="${id}-level"><path fill="#22d3c5" opacity=".45" d="M-100 -4Q-75 -14 -50 -4T0 -4T50 -4T100 -4V190H-100z"/>
          <path fill="url(#en-water)" d="M-100 2Q-75 11 -50 2T0 2T50 2T100 2V190H-100z"/></g></g>
        <g style="paint-order:stroke" stroke="#04222d" stroke-width="7" stroke-linejoin="round">${text(`${id}-digits`, 0, 14, 72, 'digits', '', 130)}${text(`${id}-tank`, 0, 58, 19, 'digits', '', 110)}</g>
        <g style="paint-order:stroke" stroke="#04222d" stroke-width="4" stroke-linejoin="round">${text('', 0, 31, 13, '', 'km/h')}${text(`${id}-name`, 0, 72, 11, '', '', 80)}</g>`,
      turn: (id, _, now) => $(`${id}-level`).setAttribute('transform', `translate(0 ${(84 - 168 * now.tank / 100).toFixed(1)})`),
      figures(id, r) {
        write(`${id}-tank`, tankShown(r));
        write(`${id}-name`, tankName(r));
      },
    },
  });

  /* Green is money saved, red money burnt, against one's own average. */
  const purse = { x: 0, y: 0, from: -115, to: 115, max: 100 };
  const TINTS = ['#ff3b3b', '#ff7a2f', '#ffc02e', '#b7e234', '#3fd67a'];
  MONITORS.push({
    name: 'Risparmio', has: ['cent'], ground: '#0d120f', ink: '#f6fff9', dim: '#9db3a5', hot: '#3fd67a', line: '#26382d', font: 'Barlow',
    defs: glow('ri-leaf', '#1c4a30', 0), back: (w, h) => `<rect width="${w}" height="${h}" fill="#0d120f"/><ellipse cx="${w / 2}" cy="${h / 2}" rx="${w * .45}" ry="${h * .8}" fill="url(#ri-leaf)"/>`,
    speed: {
      still: id => TINTS.map((c, i) => `<path fill="none" stroke="${c}" stroke-width="16" d="${arc(purse, -115 + i * 46 + 1.2, -115 + (i + 1) * 46 - 1.2, 86)}"/>`).join('') +
        text(`${id}-digits`, 0, 14, 70, 'digits', '', 118) + text(`${id}-unit`, 0, 31, 13, 'dim', 'km/h') +
        text(`${id}-cost`, 0, 62, 26, 'digits', '', 120) + text(`${id}-cost-name`, 0, 76, 11.5, 'dim', '', 110) +
        '<text class="dim" x="-74" y="62" font-size="11">spendi</text><text class="dim" x="74" y="62" font-size="11">risparmi</text>',
      moves: id => `<g id="${id}-hand"><path fill="#fff" stroke="#0d120f" stroke-width="2" d="M0 -98l-8 24h16z" transform="rotate(180 0 -86)"/></g>`,
      turn: (id, _, now) => point(`${id}-hand`, purse, now.saving),
      figures(id, r) {
        const km = cost(r);
        write(`${id}-cost`, `${number(km.value, 1)} cent`);
        write(`${id}-cost-name`, km.now ? 'al km adesso' : 'al km');
      },
    },
  });

  /* A road of light towards the sunset: the faster, the farther it lights up. */
  const RUNGS = 9, rung = i => { const y = 14 + 82 * (1 - i / RUNGS) ** 2, half = 12 + (y - 8) * 1.05; return `M${-half.toFixed(1)} ${y.toFixed(1)}H${half.toFixed(1)}`; };
  MONITORS.push({
    name: 'Strada', wide: 1.95, ground: '#0a0420', ink: '#ffffff', dim: '#b9a6e6', hot: '#ff4fd8', line: '#3b2170', font: 'Saira', css: '#sheet .big { font-family: Michroma, sans-serif; }',
    defs: fall('st-sky', '#0a0420', '#2a0b52', '#0a0420') + fall('st-sun', '#ffd35c', '#ff4fa0') + '<clipPath id="st-all"><path d="M-190 0H190V100H-190z"/></clipPath><clipPath id="st-half"><path d="M-190 -100H190V6H-190z"/></clipPath>',
    back: (w, h) => `<rect width="${w}" height="${h}" fill="url(#st-sky)"/>`,
    speed: {
      still: id => `<g clip-path="url(#st-half)"><circle cy="4" r="94" fill="url(#st-sun)" opacity=".5"/>${range(5, i => `<path stroke="#1b0840" stroke-width="${1.5 + i}" d="M-100 ${-34 + i * 9}H100"/>`)}</g>
        <path stroke="#6a35c9" fill="none" clip-path="url(#st-all)" d="M-190 6H190${range(7, i => `M${(i + 1) * 12} 6L${(i + 1) * 62} 100M${-(i + 1) * 12} 6L${-(i + 1) * 62} 100`)}"/>
        <path fill="#0a0420" d="M-12 6H12L108 100H-108z"/><path fill="none" stroke="#35e7ff" stroke-width="2.5" d="M-12 6L-108 100M12 6L108 100"/>
        <g style="paint-order:stroke" stroke="#1b0840" stroke-width="8" stroke-linejoin="round">${text(`${id}-digits`, 0, -22, 62, 'big', '', 190)}</g>
        <text y="-3" font-size="12" style="paint-order:stroke" stroke="#1b0840" stroke-width="4">km/h</text>`,
      moves: id => range(RUNGS, i => `<path id="${id}-${i}" stroke="#ff4fd8" stroke-width="${(6.5 - i * .6).toFixed(1)}" d="${rung(i)}"/>`),
      turn: (id, value) => light(id, RUNGS, value / 150),
    },
  });

  /* Lamps in rows, as on the boards over the motorway. */
  const FONT = ['01110100011001110101110011000101110', '00100011000010000100001000010001110', '01110100010000100010001000100011111', '11111000100010000010000011000101110',
    '00010001100101010010111110001000010', '11111100001111000001000011000101110', '00110010001000011110100011000101110', '11111000010001000100010000100001000',
    '01110100011000101110100011000101110', '01110100011000101111000010001001100'];
  const DOT = 11.2, spot = (d, i) => [-154 + d * DOT * 6.6 + (i % 5) * DOT, -84 + Math.floor(i / 5) * DOT];
  MONITORS.push({
    name: 'Matrice', wide: 1.95, has: ['km/l'], ground: '#0b0b0c', ink: '#fff7ea', dim: '#aaa294', hot: '#ffd166', line: '#34322e', font: 'Saira',
    defs: '<pattern id="ma-net" width="9" height="9" patternUnits="userSpaceOnUse"><circle cx="4.5" cy="4.5" r="1.500" fill="#19191b"/></pattern>',
    back: (w, h) => `<rect width="${w}" height="${h}" fill="#0b0b0c"/><rect width="${w}" height="${h}" fill="url(#ma-net)"/>`,
    speed: {
      still: id => `<rect x="-188" y="-98" width="376" height="196" rx="12" fill="#0b0b0c" stroke="#34322e"/>
        ${range(105, i => { const [x, y] = spot(Math.floor(i / 35), i % 35); return `<circle id="${id}-dot-${i}" cx="${x.toFixed(1)}" cy="${y.toFixed(1)}" r="4.600" fill="#26251f"/>`; })}
        ${text(`${id}-unit`, 128, -62, 21, '', 'km/h')}${text(`${id}-eco`, 128, -20, 32, 'digits', '', 90)}${text(`${id}-eco-unit`, 128, -4, 12, 'dim', '', 90)}
        ${range(32, i => `<circle cx="${-172 + i * 11.1}" cy="32" r="4" fill="#26251f"/>`)}
        ${range(12, i => `<text class="dim" x="${(-172 + i * 20 / 220 * 31 * 11.1).toFixed(1)}" y="58" font-size="12">${i * 20}</text>`)}
        ${text(`${id}-sky`, 0, 85, 16, '', '', 350)}`,
      moves: id => range(32, i => `<circle id="${id}-${i}" cx="${-172 + i * 11.1}" cy="32" r="4.400" fill="${i > 18 ? '#ff5a3c' : '#ffd166'}"/>`),
      turn: (id, value) => light(id, 32, value / 220),
      figures(id, r) {
        const digits = known(r.kmh) ? String(Math.round(r.kmh)).padStart(3) : '   ', now = economy(r);
        for (let i = 0; i < 105; i++) {
          const n = digits[Math.floor(i / 35)];
          $(`${id}-dot-${i}`).setAttribute('fill', n !== ' ' && FONT[n][i % 35] === '1' ? '#fff3d6' : '#26251f');
        }
        write(`${id}-eco`, now.shown);
        write(`${id}-eco-unit`, now.now ? 'km/l adesso' : 'km/l');
        write(`${id}-sky`, [weather(r) && weather(r).join(', '), known(r.bearing) && `direzione ${compass(r.bearing)}`].filter(Boolean).join(', ') || 'Buon viaggio');
      },
    },
  });

  /** What fills the figures around the dials, most useful first; there are always enough. */
  const board = r => {
    const km = cost(r);
    const first = [[`${number(r.tripEuro || 0, 2)} €`, 'spesi'], [number(km.value, 1), km.now ? 'cent/km adesso' : 'cent al km'],
      [`${number(r.tripKm || 0, 1)} km`, 'percorsi'], [hours(r.tripMinutes || 0), 'in marcia']];
    return [...first, ...facts(r).filter(([, label]) => label !== 'ore in marcia'), [number(r.average, 1), 'km/l in media']];
  };

  /** Where everything goes in [w] by [h]: the dials, each with its size, and the boxes of figures. */
  const compose = (w, h, twin, wide = 1) => {
    const shape = w / h, pad = Math.min(w, h) * .03, boxes = [], dials = [];
    // A wide one takes the width, unless there is some to spare for figures beside it.
    if (wide > 1 && shape < 2.9) {
      const foot = shape > 2.25 ? h * .24 : h - Math.min(h * .58, (w - 2 * pad) / wide), columns = shape < 1.25 ? 2 : 4;
      const d = Math.min(h - foot - pad, (w - 2 * pad) / wide), room = h - d - pad * 2;
      const rows = clamp(Math.floor(room / (w / columns * .38)), 1, 3);
      return { dials: [[w / 2, pad + d / 2, d]], boxes: [[pad * 2, d + pad * 1.5, w - 4 * pad, room, columns, rows]] };
    }
    // Upright: the speed alone, and the figures below it.
    if (shape < 1.25) {
      const d = Math.min(w - 2 * pad, h * .58), rows = Math.max(1, Math.min(3, Math.floor((h - d) / (w * .2))));
      return { dials: [[w / 2, pad + d / 2, d]], boxes: [[pad, d + pad * 2, w - 2 * pad, h - d - pad * 3, 2, rows]] };
    }
    // The whole screen: one more row of figures at its foot.
    const foot = shape < 2.25 ? h * .2 : 0, high = h - foot;
    const d = Math.min(high - 2 * pad, w * (wide > 1 ? .55 / wide : !twin ? .42 : foot ? .36 : .4));
    const y = pad + (high - pad) / 2;
    if (twin) {
      // Not farther apart than one can look at together.
      const gap = Math.min(w - 2 * d - 2 * pad, d * 2.5), x = (w - gap) / 2;
      dials.push([x - d / 2, y, d], [x + gap + d / 2, y, d]);
      const columns = gap > d * .95 ? 2 : 1;
      boxes.push([x + pad, y - d * .43, gap - 2 * pad, d * .86, columns, 2]);
    } else {
      dials.push([w / 2, y, d]);
      const half = d * wide / 2, side = Math.min(w / 2 - half - 2 * pad, d * 1.35), columns = side > d * .95 ? 2 : 1;
      for (const x of [w / 2 - half - pad - side, w / 2 + half + pad]) boxes.push([x, y - d * .43, side, d * .86, columns, 2]);
    }
    if (foot) boxes.push([pad * 2, high, w - 4 * pad, foot - pad, 4, 1]);
    return { dials, boxes };
  };

  /** Turns one of them into what common.js draws, for a place [w] by [h] that starts at [left]. */
  MONITORS.build = (it, left, w, h) => {
    const { dials, boxes } = compose(w, h, it.twin, it.wide);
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
        ...HANDS,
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
        for (const n of names) if (it[n].figures) it[n].figures(n, r);
        // With one dial the consumption is a figure like the others, the first.
        const list = (names.length > 1 ? board(r) : [[now.shown, now.now ? 'km/l adesso' : 'km/l'], ...board(r)])
          // Not twice what the dial itself says; the average is something else.
          .filter(([, label]) => label === 'km/l in media' || !(it.has || []).some(own => label.startsWith(own)));
        cells.forEach((_, i) => {
          const [value, label] = list[i] || ['', ''];
          write(`cell-${i}`, value);
          write(`cell-${i}-label`, label);
          $(`cell-${i}`).classList.toggle('low', reserve(r) && (label === 'autonomia' || label === 'carburante'));
        });
      },
      draw(now) {
        for (const n of names) it[n].turn(n, now[n], now);
        if (!it.drums) return;
        roll(roller('speed'), now.km * 10, 5);
        if (names.length > 1) roll(roller('eco'), now.euro * 100, 5);
      },
    };
  };
}
