'use strict';
/*
 * What every dashboard shares. By itself one is only its instruments, from
 * monitor.js; those in STYLES can also be seen inside their car. That is a
 * photograph of the interior, made in 3D by tools/cruscotti, live instruments where its dials and screens are, and the
 * steering wheel on top. Everything is drawn in the photograph's own units, a
 * thousandth of the interior's metre. Each one adds itself to STYLES with:
 *   name         shown in the gallery, and remembered by the app
 *   both, one    [from, to] across: what has to be seen, with the driver's
 *                instruments and the screen in the middle, or with one of them
 *   middle       [with both, with one]: the height to centre on
 *   wheel        [x, y] it turns around
 *   over         [top, foot] of what shows below the map: from the wheel's rim to the instruments
 *   build()      the SVG of what stays, moving() of what moves
 *   figures(r)   writes the readings, twice a second
 *   hands        what moves smoothly: name -> { max, read(r) }
 *   draw(hands)  puts the moving parts where they are now
 */
const W = 1600, H = 750;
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

const layer = (body, kind) => `<svg class="${kind}" viewBox="0 0 ${W} ${H}">${body}</svg>`;
/** [room] is the width it may take: longer ones are squeezed. */
const text = (id, x, y, size, kind = '', body = '', room = 0) =>
  `<text id="${id}" class="${kind}" x="${x}" y="${y}" font-size="${size}" data-room="${room}">${body}</text>`;
const write = (id, value) => {
  const it = $(id);
  if (it.textContent === value) return;
  it.textContent = value;
  const room = +it.dataset.room;
  if (!room) return;
  it.removeAttribute('textLength');
  if (it.getComputedTextLength() <= room) return;
  it.setAttribute('textLength', room);
  it.setAttribute('lengthAdjust', 'spacingAndGlyphs');
};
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
  weather(r),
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

/* ---- The screen in the middle of the car */

/**
 * The trip: the weather and the direction above, four figures, and with [graph]
 * the consumption of the last ten minutes below. [look] is { ink, dim, hot, line }.
 */
function trip(x, y, w, h, look, graph = false) {
  const pad = w * .055, top = h * .15, foot = graph ? h * .30 : h * .04;
  const cell = (h - top - foot) / 2, size = cell * .50;
  const chart = { x: x + pad, y: y + h - foot + h * .02, w: w - 2 * pad, h: foot - h * .07 };
  return {
    build: () => `${text('trip-sky', x + pad, y + h * .115, h * .078, 'left dim', '', w * .6)}
      ${text('trip-way', x + w - pad, y + h * .115, h * .078, 'right dim')}
      <path stroke="${look.line}" stroke-width="1" d="M${x + pad} ${y + top}h${w - 2 * pad}M${x + w / 2} ${y + top + cell * .16}v${cell * 2 - cell * .3}"/>
      ${[0, 1, 2, 3].map(i => {
        const cx = x + pad + (i % 2) * (w / 2 - pad * .1), cy = y + top + Math.floor(i / 2) * cell;
        return text(`trip-${i}`, cx, cy + cell * .56, size, 'digits left', '', w / 2 - pad * 1.5) +
          text(`trip-${i}-label`, cx, cy + cell * .84, cell * .22, 'dim left', '', w / 2 - pad * 1.5);
      }).join('')}
      ${graph ? '<path id="trip-area" opacity=".25"/><path id="trip-line" fill="none" stroke-width="2" stroke-linejoin="round"/>' : ''}`,
    figures(r) {
      const km = cost(r), way = known(r.bearing) ? compass(r.bearing) : '';
      write('trip-sky', (weather(r) || ['Questo viaggio']).join(', '));
      write('trip-way', known(r.altitude) ? `${way} ${number(r.altitude)} m`.trim() : way);
      [[`${number(r.tripEuro || 0, 2)} €`, 'spesi'], [number(km.value, 1), km.now ? 'cent/km adesso' : 'cent al km'],
        [`${number(r.tripKm || 0, 1)} km`, 'percorsi'], [hours(r.tripMinutes || 0), 'in marcia']].forEach(([value, label], i) => {
        write(`trip-${i}`, value);
        write(`trip-${i}-label`, label);
      });
      if (graph) plot('trip', chart, look.hot);
    },
  };
}

/** The consumption of the last ten minutes, in the box { x, y, w, h }. Returns its average. */
function plot(id, box, colour) {
  const mean = past.reduce((sum, v) => sum + v, 0) / (past.length || 1);
  const high = Math.max(8, ...past) * 1.05, foot = box.y + box.h, step = box.w / 119;
  const first = box.x + box.w - (past.length - 1) * step;
  const line = past.map((v, i) => `${(first + i * step).toFixed(1)} ${(foot - box.h * v / high).toFixed(1)}`).join('L');
  $(`${id}-line`).setAttribute('d', past.length > 1 ? `M${line}` : '');
  $(`${id}-line`).setAttribute('stroke', colour);
  $(`${id}-area`).setAttribute('d', past.length > 1 ? `M${line}L${box.x + box.w} ${foot}L${first} ${foot}z` : '');
  $(`${id}-area`).setAttribute('fill', colour);
  return mean;
}

/* ---- The hands: each one chases its reading, and rests once it got there. */

const [, TASK, NAME, CAR] = /^#(prova|scegli)=([^&]*)(&auto)?/.exec(decodeURIComponent(location.hash)) || [];
/** One picture of the gallery: it never moves. */
const STILL = TASK === 'prova';
const SWEEP_MS = 1500;
const CALM = STILL || matchMedia('(prefers-reduced-motion: reduce)').matches;
let latest = {}, style = null, hands = {}, layoutKey, digitsAt = 0;
let steer = 0, steerTo = 0, heading = null, headingAt = 0;
let started = false, lastFrame = 0, running = false, sweepStart = 0;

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
  if (Math.abs(steerTo - steer) > .2) {
    steer += (steerTo - steer) * (1 - Math.exp(-dt / 350));
    moving = true;
  }
  style.draw(hands);
  if ($('wheel')) $('wheel').style.transform = `rotate(${steer.toFixed(1)}deg)`;
  running = moving;
  if (moving) requestAnimationFrame(frame);
}

function move() {
  if (running) return;
  running = true;
  lastFrame = performance.now();
  requestAnimationFrame(frame);
}

/** The wheel turns as much as the road bends: the tighter the bend for the speed, the more. */
function turnWheel(r, now) {
  if (CALM || !$('wheel') || !known(r.bearing)) return;
  if (heading === null || r.kmh < 4 || !known(r.kmh)) {
    heading = r.bearing;
    headingAt = now;
    steerTo = 0;
    return;
  }
  // The direction comes about once a second: in between there is nothing to learn.
  if (now - headingAt < 950) return;
  const turned = (r.bearing - heading + 540) % 360 - 180;
  const metres = r.kmh / 3.6 * (now - headingAt) / 1000;
  steerTo = Math.abs(turned) < 1.5 ? 0 : clamp(turned / metres * 14, -100, 100);
  heading = r.bearing;
  headingAt = now;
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

/** What shows through the windscreen without a map behind it: a road at dusk, out of focus. */
const OUTSIDE = `<svg id="outside" viewBox="0 0 1600 300" preserveAspectRatio="none"><defs>
  <linearGradient id="dusk" x2="0" y2="1"><stop stop-color="#27405f"/><stop offset=".5" stop-color="#8b98ab"/><stop offset=".8" stop-color="#f0c79a"/></linearGradient>
  <filter id="far" x="-10%" width="120%"><feGaussianBlur stdDeviation="5"/></filter></defs>
  <path fill="url(#dusk)" d="M0 0H1600V300H0z"/><g filter="url(#far)">
  <path fill="#5d6a80" d="M-40 178Q160 120 330 160T700 150T1050 165T1400 128T1640 170V300H-40z"/>
  <path fill="#3c4650" d="M-40 196Q300 172 640 192T1640 184V300H-40z"/>
  <path fill="#4e545c" d="M700 192h44L1500 300H-60z"/><path fill="#e9e4d8" d="M720 194h4L744 300H700z"/></g></svg>`;

function use(chosen) {
  style = chosen;
  hands = Object.fromEntries(Object.keys(style.hands).map(name => [name, hands[name] || 0]));
  document.body.style.background = style.ground;
}

/** No car around them: the instruments fill the place, down to the pixel. */
function onlyInstruments(chosen, left, width, height) {
  use(MONITORS.build(chosen, left, width, height));
  const sheet = $('sheet'), page = (body, kind) =>
    `<svg class="${kind}" viewBox="0 0 ${innerWidth} ${innerHeight}">${body}</svg>`;
  sheet.className = '';
  sheet.style.cssText = 'width:100%;height:100%;left:0;top:0';
  sheet.innerHTML = page(style.build(), 'still') + page(style.moving(), 'moves');
}

function layout() {
  const [left, width, height] = room();
  const named = list => list.find(s => s.name === latest.style);
  const inside = latest.interior && named(STYLES);
  const chosen = inside || named(MONITORS) || MONITORS[0];
  const key = [innerWidth, innerHeight, width, height, left, chosen.name, !!inside, latest.over].join();
  if (key === layoutKey || width <= 0 || height <= 0) return;
  layoutKey = key;
  digitsAt = 0;
  if (!inside) return onlyInstruments(chosen, left, width, height);
  // In a tall or a small place only one thing can be big enough to read.
  const alone = width < height * 1.3 || width < 620;
  const [from, to] = alone ? chosen.one : chosen.both, [top, foot] = chosen.over;
  // On a wide screen the height is what is short: the instruments have to fit in it.
  const scale = Math.max(innerHeight / H, innerWidth / W,
    latest.over ? Math.min(width / (to - from), innerHeight / (foot - top)) : width / (to - from));
  const x = clamp(left + width / 2 - (from + to) / 2 * scale, innerWidth - W * scale, 0);
  // Below the map the picture starts from the wheel, elsewhere it centres on what is to be read.
  const y = latest.over ? Math.max(-top * scale, innerHeight - H * scale)
    : clamp(height / 2 - chosen.middle[+alone] * scale, innerHeight - H * scale, 0);
  use(chosen);
  if (latest.over) document.body.style.background = 'none';
  const sheet = $('sheet'), file = style.name.toLowerCase();
  sheet.className = file;
  sheet.style.cssText = `width:${W * scale}px;height:${H * scale}px;left:${x}px;top:${y}px`;
  const [cx, cy] = style.wheel;
  sheet.innerHTML = `${latest.over ? '' : OUTSIDE}<img src="${file}-plancia.webp">
    ${layer(style.build(), 'still')}${layer(style.moving(), 'moves')}
    <img id="wheel" src="${file}-volante.webp" style="transform-origin:${cx / W * 100}% ${cy / H * 100}%">`;
}

function show(readings) {
  if (!started) return; // the app may call before every script is here
  latest = readings;
  const now = performance.now();
  remember(readings, now);
  turnWheel(readings, now);
  if ($('gallery').firstChild) return;
  layout();
  if (!style) return;
  move();
  // Figures that jump five times a second cannot be read.
  write('banner', readings.notice || '');
  if (digitsAt && now - digitsAt < 480) return;
  digitsAt = now;
  style.figures(readings);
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
  const opening = !box.firstChild;
  // The car makes room for them, and hands over the drags.
  if (car.choosing) car.choosing(opening);
  if (opening) return fillGallery();
  box.replaceChildren();
  show(latest);
}

function fillGallery(from = 0) {
  const box = $('gallery');
  write('banner', '');
  const phone = TASK === 'scegli', inside = !!latest.interior, chosen = latest.style || NAME;
  const [left, width, height] = room();
  const bar = clamp(width * .075, 44, 76), gap = Math.max(8, width * .014), name = clamp(width * .032, 20, 30);
  // Two in a row on a phone, three on the car's wider screen: big enough to tell one from the other.
  const columns = width > height * 1.2 && width > 600 ? 3 : 2;
  const scale = (width - gap * (columns + 1)) / columns / 800, high = 400 * scale + name;
  const shown = inside ? STYLES : MONITORS;
  const rows = Math.ceil(shown.length / columns), all = rows * (high + gap) + gap;
  box.style.cssText = `left:${left * +!phone}px;width:${width}px;height:${phone ? bar + all : height}px;font-size:${bar * .34}px`;
  box.innerHTML = `<div id="bar" style="height:${bar}px"><button data-inside="">Solo cruscotto</button>
      <button data-inside="1">Con sterzo e abitacolo</button><i></i>
      ${phone ? '' : `<button data-go="-1" aria-label="Su">▲</button><button data-go="1" aria-label="Giù">▼</button>
      <button data-close="1" aria-label="Chiudi">✕</button>`}</div>
    <div id="list" style="top:${bar}px"><div style="height:${all}px"></div></div>`;
  const list = $('list');
  for (const button of $('bar').querySelectorAll('button')) {
    const { inside: want, go } = button.dataset;
    if (want !== undefined) button.classList.toggle('chosen', !!want === inside);
    button.onclick = () => {
      if (go) list.scrollBy({ top: go * (high + gap), behavior: CALM ? 'auto' : 'smooth' });
      else if (want === undefined) gallery();
      else {
        latest = { ...latest, interior: !!want };
        car.interior(!!want);
        fillGallery();
      }
    };
  }
  shown.forEach((one, i) => {
    const tile = document.createElement('button');
    tile.className = one.name === chosen ? 'tile chosen' : 'tile';
    tile.style.cssText = `left:${gap + (i % columns) * (800 * scale + gap)}px;width:${800 * scale}px;height:${high}px;` +
      `top:${gap + Math.floor(i / columns) * (high + gap)}px;font-size:${name * .74}px`;
    tile.innerHTML = `<iframe tabindex="-1" loading="lazy" style="transform:scale(${scale})"
      src="index.html#prova=${one.name}${inside ? '&auto' : ''}"></iframe><span>${one.name}</span>`;
    tile.onclick = () => {
      car.pick(one.name);
      latest = { ...latest, style: one.name };
      if (!phone) return gallery();
      for (const other of list.querySelectorAll('.tile')) other.classList.toggle('chosen', other === tile);
    };
    list.firstChild.append(tile);
  });
  list.scrollTop = from;
  if (phone) car.height(bar + all);
}

function start() {
  started = true;
  if (TASK === 'scegli') {
    latest = { interior: !!CAR, style: NAME };
    fillGallery();
    let width = innerWidth;
    addEventListener('resize', () => {
      // Its own height changing is only the app making room.
      if (innerWidth === width) return;
      width = innerWidth;
      fillGallery();
    });
    return;
  }
  addEventListener('resize', () => {
    if (!$('gallery').firstChild) return show(latest);
    fillGallery($('list').scrollTop);
  });
  if (STILL) {
    for (let i = 0; i < 120; i++) past.push(6 + 3 * Math.sin(i / 5) + 3 * Math.sin(i / 1.7));
    show({ ...SAMPLE, style: NAME, interior: !!CAR });
    return;
  }
  // After a crash the page starts over, with no list open.
  if (window.car && car.choosing) car.choosing(false);
  // The needles salute once, as they do when the ignition goes on.
  if (!CALM) sweepStart = performance.now() + 250;
}
