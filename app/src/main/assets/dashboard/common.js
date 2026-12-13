'use strict';
/*
 * What every dashboard shares. Each one adds itself to STYLES with:
 *   name         shown in the gallery, and remembered by the app
 *   ground       the colour around it
 *   tone         { font, ink, dim, hot, face }, for the small version
 *   build(w)     the HTML of a sheet w units wide and H high
 *   figures(r)   writes the readings, twice a second
 *   hands        what moves smoothly: name -> { max, read(r) }
 *   draw(hands)  puts the moving parts where they are now
 *   weather(w)   [x, y, size, kind] of the line with the weather; without it
 *                the weather is one of the facts
 */
const H = 480;
/** Percent of fuel under which a car turns its light on. */
const RESERVE = 12;
const STYLES = [];

const $ = id => document.getElementById(id);
const known = v => v !== undefined && v !== null;
const clamp = (v, low, high) => Math.min(Math.max(v, low), high);
const number = (v, digits = 0) => known(v)
  ? v.toLocaleString('it-IT', { minimumFractionDigits: digits, maximumFractionDigits: digits })
  : '–';
const hours = minutes =>
  `${Math.floor(minutes / 60)}:${String(Math.floor(minutes % 60)).padStart(2, '0')}`;
const compass = degrees =>
  ['N', 'NE', 'E', 'SE', 'S', 'SO', 'O', 'NO'][Math.round(degrees / 45) % 8];

const layer = (w, body, id = '') => `<svg id="${id}" viewBox="0 0 ${w} ${H}">${body}</svg>`;
const text = (id, x, y, size, kind = '', body = '') =>
  `<text id="${id}" class="${kind}" x="${x}" y="${y}" font-size="${size}">${body}</text>`;
const write = (id, value) => { if ($(id).textContent !== value) $(id).textContent = value; };
const PUMP = 'M19.77 7.23l.01-.01-3.72-3.72L15 4.56l2.11 2.11c-.94.36-1.61 1.26-1.61 2.33a2.5 2.5 0 0 0 2.5 2.5c.36 0 .69-.08 1-.21v7.21c0 .55-.45 1-1 1s-1-.45-1-1V14c0-1.1-.9-2-2-2h-1V5c0-1.1-.9-2-2-2H6c-1.1 0-2 .9-2 2v16h10v-7.5h1.5v5a2.5 2.5 0 0 0 5 0V9c0-.69-.28-1.32-.73-1.77zM12 10H6V5h6v5z';

/* ---- What the readings mean */

/** The economy of this moment, or the average while standing, when there is none. */
function economy(r) {
  const now = known(r.kmPerLitre);
  const value = now ? r.kmPerLitre : r.average;
  return { now, value, shown: now && value >= 30 ? '30+' : number(value, 1) };
}

/** Cents a kilometre costs at this moment, or on average while standing. */
function cost(r) {
  const now = known(r.euroPerKmNow);
  return { now, value: (now ? r.euroPerKmNow : r.euroPerKm || 0) * 100 };
}

/** By the car's own light, or by the level if it does not tell. */
const reserve = r => known(r.fuelLow) ? r.fuelLow : known(r.fuel) && r.fuel <= RESERVE;

/** From which code of the World Meteorological Organization on the sky is so. */
const SKIES = [[95, 'temporale'], [85, 'neve'], [80, 'rovesci'], [71, 'neve'], [61, 'pioggia'],
  [51, 'pioviggine'], [45, 'nebbia'], [3, 'coperto'], [2, 'nuvoloso'], [0, 'sereno']];
const weather = r => known(r.celsius) && [`${number(Math.round(r.celsius) || 0)} °C`,
  r.ice ? 'ghiaccio?' : SKIES.find(([from]) => r.sky >= from)[1]];

/**
 * The other things worth knowing, most useful first; only those there are,
 * and never fewer than four.
 */
const facts = r => [
  known(r.fuel) && [`${number(r.fuel)}%`, 'carburante'],
  known(r.rangeKm) && [`${number(r.rangeKm)} km`, 'autonomia'],
  !style.weather && weather(r),
  [hours(r.tripMinutes || 0), 'ore in marcia'],
  known(r.averageKmh) && [`${number(r.averageKmh)} km/h`, 'velocità media'],
  known(r.altitude) && [`${number(r.altitude)} m`, 'quota'],
  known(r.bearing) && [compass(r.bearing), 'direzione'],
  // The "|| 0" keeps a flat road from being shown as -0.
  known(r.slope) && [`${number(Math.round(r.slope * 100) || 0)}%`, 'pendenza'],
  known(r.fillEuro) && [`${number(r.fillEuro)} €`, 'per il pieno'],
  known(r.odometerKm) && [`${number(r.odometerKm)} km`, 'contachilometri'],
  [`${number(r.maxKmh || 0)} km/h`, 'velocità massima'],
  [`${number(r.tripLitres || 0, 1)} l`, 'consumati'],
  [`${number(r.euroPerLitre || 0, 2)} €`, 'al litro'],
  [`${number((r.euroPerKm || 0) * 100, 2)} €`, 'ogni 100 km'],
].filter(Boolean);

/* ---- Round instruments: g = { x, y, r, from, to, max }, in degrees clockwise from the top. */

const at = (g, angle, r) => {
  const a = angle * Math.PI / 180;
  return [g.x + r * Math.sin(a), g.y - r * Math.cos(a)].map(v => v.toFixed(2));
};
const arc = (g, from, to, r) =>
  `M${at(g, from, r)}A${r} ${r} 0 ${+(Math.abs(to - from) > 180)} ${+(to > from)} ${at(g, to, r)}`;
const angleOf = (g, value) => g.from + (g.to - g.from) * clamp(value / g.max, 0, 1);
const steps = (max, step) => Array.from({ length: Math.floor(max / step + .01) + 1 }, (_, i) => i * step);

/** A mark every [step], from one radius to another. */
const marks = (g, step, outer, inner, width, colour = 'currentColor') =>
  `<path fill="none" stroke="${colour}" stroke-width="${width}" d="${steps(g.max, step)
    .map(v => `M${at(g, angleOf(g, v), outer)}L${at(g, angleOf(g, v), inner)}`).join('')}"/>`;
/** A number every [step]; [shown] turns a value into what is written, '' for nothing. */
const numerals = (g, step, r, size, kind = '', shown = v => v) => steps(g.max, step).map(v => {
  const [x, y] = at(g, angleOf(g, v), r);
  return `<text class="${kind}" font-size="${size}" x="${x}" y="${y}" dy=".35em">${shown(v)}</text>`;
}).join('');
/** Turns a hand, drawn pointing up from 0,0, to [value]. */
const point = (id, g, value) => $(id).setAttribute('transform',
  `translate(${g.x} ${g.y}) rotate(${angleOf(g, value).toFixed(2)})`);

/* ---- A mechanical counter: drums with the figures around them. */

const drumWidth = size => size * .8;
/** [places] drums ending at [right], the last [decimals] in the other colours. */
function drums(id, right, y, size, places, decimals, [ground, ink, ground2, ink2]) {
  const width = drumWidth(size), height = size * 1.42;
  let out = '<defs><linearGradient id="drum" x2="0" y2="1"><stop stop-opacity=".75"/>' +
    '<stop offset=".35" stop-opacity="0"/><stop offset=".65" stop-opacity="0"/>' +
    '<stop offset="1" stop-opacity=".75"/></linearGradient></defs>';
  for (let i = 0; i < places; i++) {
    const last = i >= places - decimals;
    const figures = Array.from({ length: 12 }, (_, n) =>
      `<text class="drum" x="${width / 2 - 1}" y="${(n - .5) * height}" dy=".36em" font-size="${size}"
        style="fill:${last ? ink2 : ink}">${(n + 9) % 10}</text>`).join('');
    out += `<svg x="${right - (places - i) * width}" y="${y}" width="${width - 2}" height="${height}">
      <rect width="100%" height="100%" fill="${last ? ground2 : ground}"/>
      <g id="${id}-${i}" data-height="${height}">${figures}</g>
      <rect width="100%" height="100%" fill="url(#drum)"/></svg>`;
  }
  return out;
}

/** [value] counted in units of the last drum, the only one that turns all the time. */
function roll(id, value, places) {
  let turn = value % 10 ** places, carry = null;
  for (let i = places - 1; i >= 0; i--) {
    const digit = turn % 10;
    // A drum moves on while the one to its right goes from 9 to 0.
    const shown = carry === null ? digit : Math.floor(digit + 1e-9) + carry;
    carry = Math.max(0, shown - 9);
    turn /= 10;
    const drum = $(`${id}-${i}`);
    drum.setAttribute('transform', `translate(0 ${-shown * drum.dataset.height})`);
  }
}

/* ---- Figures made of seven segments */

const { display, set, fixed } = (() => {
  /** Which of the seven segments each figure lights: the top, then clockwise, the middle last. */
  const LIT = {
    0: 'abcdef', 1: 'bc', 2: 'abged', 3: 'abgcd', 4: 'fgbc', 5: 'afgcd', 6: 'afgedc',
    7: 'abc', 8: 'abcdefg', 9: 'abcdfg', '-': 'g', ' ': '',
  };
  const W = 56, T = 100, B = 11; // a figure's width and height, a segment's thickness
  const STEP = W + 16;
  const half = B / 2;
  const across = y => `M${half + 1} ${y}l${half} ${-half}h${W - 2 * B - 2}l${half} ${half}` +
    `l${-half} ${half}h${-(W - 2 * B - 2)}z`;
  const down = (x, y) => `M${x} ${y + 1}l${half} ${half}v${T / 2 - 1.5 * B - 2}l${-half} ${half}` +
    `l${-half} ${-half}v${-(T / 2 - 1.5 * B - 2)}z`;
  const SEGMENTS = {
    a: across(half), g: across(T / 2), d: across(T - half),
    f: down(half, half), b: down(W - half, half),
    e: down(half, T / 2), c: down(W - half, T / 2),
  };

  return {
    /** [places] figures ending at [right], with a mark before the last [decimals]. */
    display(id, right, y, height, places, decimals = 0, mark = ',') {
      let out = '';
      for (let i = 0; i < places; i++) {
        const before = decimals && i < places - decimals;
        const x = -(places - i) * STEP - (before ? 18 : 0) + 16;
        out += `<g transform="translate(${x} 0)">${Object.entries(SEGMENTS)
          .map(([s, d]) => `<path id="${id}-${i}${s}" d="${d}"/>`).join('')}</g>`;
      }
      if (decimals) {
        const x = -decimals * STEP - 4;
        out += mark === ':'
          ? `<path class="on" d="M${x} 28h10v10h-10zM${x} 62h10v10h-10z"/>`
          : `<path class="on" d="M${x} ${T - 10}h10v10l-6 11h-5l3 -11h-2z"/>`;
      }
      return `<g id="${id}" transform="translate(${right} ${y}) skewX(-6) scale(${height / T})">${out}</g>`;
    },

    set(id, digits, places) {
      // Too big to fit shows all nines, as meters do, rather than a wrong figure.
      const shown = digits.length > places ? '9'.repeat(places) : digits.padStart(places, ' ');
      for (let i = 0; i < places; i++) {
        for (const s of 'abcdefg') $(`${id}-${i}${s}`).classList.toggle('on', LIT[shown[i]].includes(s));
      }
    },

    fixed: (v, decimals) =>
      String(Math.round((v || 0) * 10 ** decimals)).padStart(decimals + 1, '0'),
  };
})();

/* ---- The hands: each one chases its reading, and rests once it got there. */

const [, TASK, NAME] = /^#(prova|scegli)=(.*)/.exec(decodeURIComponent(location.hash)) || [];
/** One picture of the gallery: it never moves. */
const STILL = TASK === 'prova';
const SWEEP_MS = 1500;
const CALM = STILL || matchMedia('(prefers-reduced-motion: reduce)').matches;
let latest = {}, style = null, hands = {}, layoutKey, digitsAt = 0;
let lastFrame = 0, running = false, sweepStart = 0;

function frame(now) {
  const dt = Math.min(now - lastFrame, 100);
  lastFrame = now;
  const sweep = sweepStart ? (now - sweepStart) / SWEEP_MS : 1;
  if (sweep >= 1) sweepStart = 0;
  let moving = sweep < 1;
  for (const [name, { max, read }] of Object.entries(style.hands || {})) {
    const target = clamp(read(latest) || 0, 0, max);
    const gap = target - hands[name];
    if (sweep < 1) {
      hands[name] = max * Math.sin(Math.PI * Math.max(sweep, 0)) ** 2;
    } else if (STILL || Math.abs(gap) < max / 2000) {
      hands[name] = target;
    } else {
      hands[name] += gap * (1 - Math.exp(-dt / 160));
      moving = true;
    }
  }
  if (style.draw) style.draw(hands);
  running = moving;
  if (moving) requestAnimationFrame(frame);
}

function move() {
  if (running) return;
  running = true;
  lastFrame = performance.now();
  requestAnimationFrame(frame);
}

/* ---- Consumption over the last ten minutes, for who draws it */

const PAST_MS = 5000;
const past = [];
let pastAt = 0;

function remember(r, now) {
  if (pastAt && now - pastAt < PAST_MS) return;
  pastAt = now;
  past.push(known(r.kmh) ? r.litresPerHour || 0 : 0);
  if (past.length > 120) past.shift();
}

/* ---- Readings */

/** Where to draw: left, width and height, clear of what the car keeps for itself. */
function room() {
  const [left, right, bottom] = latest.inset || [0, 0, 0];
  return [innerWidth * left, innerWidth * (1 - left - right), innerHeight * (1 - bottom)];
}

function layout() {
  const [left, width, height] = room();
  const chosen = STYLES.find(s => s.name === latest.style) || STYLES.find(s => s.name === 'Quadranti');
  if (!chosen) return; // the app may call before every style is here
  // Next to another app there is no room for everything.
  const small = !STILL && (width < height * 1.25 || height < 260);
  const key = [width, height, left, chosen.name].join();
  if (key === layoutKey || width <= 0 || height <= 0) return;
  layoutKey = key;
  style = small ? compatto(chosen) : chosen;
  hands = Object.fromEntries(Object.keys(style.hands || {}).map(name => [name, hands[name] || 0]));
  document.body.style.background = style.ground;
  const sheet = $('sheet');
  sheet.className = style.name.toLowerCase();
  sheet.style.cssText = `left:${left}px;width:${width}px;height:${height}px`;
  const w = Math.max(Math.round(H * width / height), 790);
  sheet.innerHTML = style.build(w, width, height) +
    (style.weather ? layer(w, text('weather', ...style.weather(w))) : '');
  digitsAt = 0;
}

function show(readings) {
  latest = readings;
  const now = performance.now();
  remember(readings, now);
  if ($('gallery').firstChild) return;
  layout();
  if (!style) return;
  move();
  // Figures that jump five times a second cannot be read.
  write('banner', readings.notice || '');
  if (digitsAt && now - digitsAt < 480) return;
  digitsAt = now;
  style.figures(readings);
  if (style.weather) write('weather', (weather(readings) || []).join(', '));
}

/* ---- All the dashboards at once, to choose one */

const SAMPLE = {
  kmh: 87, kmPerLitre: 18.4, litresPerHour: 4.7, average: 15.2, euroPerKm: .115, euroPerKmNow: .095,
  tripKm: 45.2, tripEuro: 5.42, tripLitres: 3, euroPerLitre: 1.75, tripMinutes: 42, averageKmh: 64,
  maxKmh: 131, fuel: 63, rangeKm: 410, fillEuro: 34, altitude: 312, slope: .02, bearing: 310,
  celsius: 12, sky: 0,
};

/** Opens them, or closes them without choosing. */
function gallery() {
  const box = $('gallery');
  if (box.firstChild) {
    box.replaceChildren();
    show(latest);
    return;
  }
  write('banner', '');
  const [left, width, height] = room();
  box.style.cssText = `left:${left}px;width:${width}px;height:${height}px`;
  const gap = Math.max(8, width * .014), name = clamp(height * .05, 18, 30);
  // As many columns as make the pictures biggest.
  const { columns, scale } = [1, 2, 3, 4, 6].map(columns => {
    const rows = Math.ceil(STYLES.length / columns);
    return { columns, scale: Math.min(
      (width - gap * (columns + 1)) / columns / 800,
      ((height - gap * (rows + 1)) / rows - name) / H,
    ) };
  }).reduce((best, next) => next.scale > best.scale ? next : best);
  const rows = Math.ceil(STYLES.length / columns);
  const wide = 800 * scale, high = H * scale + name;
  const x0 = (width - columns * wide - (columns - 1) * gap) / 2;
  const y0 = (height - rows * high - (rows - 1) * gap) / 2;
  STYLES.forEach((one, i) => {
    const tile = document.createElement('button');
    tile.className = one.name === (latest.style || NAME) ? 'chosen' : '';
    tile.style.cssText = `left:${x0 + (i % columns) * (wide + gap)}px;width:${wide}px;height:${high}px;` +
      `top:${y0 + Math.floor(i / columns) * (high + gap)}px;font-size:${name * .74}px`;
    tile.innerHTML = `<iframe tabindex="-1" style="transform:scale(${scale})"
      src="index.html#prova=${one.name}"></iframe><span>${one.name}</span>`;
    tile.onclick = () => {
      car.pick(one.name);
      if (TASK === 'scegli') {
        for (const other of box.children) other.classList.toggle('chosen', other === tile);
      } else {
        latest = { ...latest, style: one.name };
        gallery();
      }
    };
    box.append(tile);
  });
}

function start() {
  if (TASK === 'scegli') {
    gallery();
    addEventListener('resize', () => { $('gallery').replaceChildren(); gallery(); });
    return;
  }
  addEventListener('resize', () => {
    if (!$('gallery').firstChild) return show(latest);
    gallery();
    gallery();
  });
  if (STILL) {
    for (let i = 0; i < 120; i++) past.push(6 + 3 * Math.sin(i / 5) + 3 * Math.sin(i / 1.7));
    show({ ...SAMPLE, style: NAME });
    return;
  }
  // The needles salute once, as they do when the ignition goes on.
  if (!CALM) sweepStart = performance.now() + 250;
}
