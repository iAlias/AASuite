'use strict';
/* Three round dials: economy, speed, and the money, whose hand goes round once per euro. */
{
  const THIRSTY = 10;
  const [ORANGE, GREEN, AMBER, GOLD] = ['255,106,31', '63,214,160', '255,176,32', '240,200,90'];
  let dials, sheetWidth, brush;

  /** Where every dial goes on a sheet [w] units wide. */
  function place(w) {
    // Narrow screens tuck the side dials under the big one, wide ones free them.
    const reach = clamp(w / 2 - 150, 250, 336);
    const hidden = Math.round((336 - reach) / 7);
    const side = { y: 252, r: 142, track: 8, tick: 11, text: 22 };
    return {
      speed: { x: w / 2, y: 212, r: 200, from: -125, to: 125, max: 220, label: 20, minor: 10,
        track: 10, tick: 14, text: 24 },
      eco: { ...side, x: w / 2 - reach, from: 195, to: 374, max: 30, label: 5, minor: 2.5,
        shift: -hidden },
      cents: { ...side, x: w / 2 + reach, from: 165, to: -14, max: 100, label: 20, minor: 10,
        shift: hidden },
    };
  }

  function dial(g) {
    const rim = g.r - 8 - g.track / 2;
    const tickTop = rim - g.track / 2 - 5;
    let out = `<circle cx="${g.x}" cy="${g.y}" r="${g.r + 22}" fill="url(#shade)"/>
      <circle cx="${g.x}" cy="${g.y}" r="${g.r}" fill="url(#face)" stroke="url(#bezel)" stroke-width="3"/>
      <path fill="none" stroke="#1a2433" stroke-width="${g.track}" d="${arc(g, g.from, g.to, rim)}"/>`;
    for (let v = 0; v <= g.max + .01; v += g.minor) {
      const major = Math.abs(v / g.label - Math.round(v / g.label)) < .01;
      const a = angleOf(g, v);
      const [x1, y1] = at(g, a, tickTop);
      const [x2, y2] = at(g, a, tickTop - (major ? g.tick : g.tick * .55));
      out += `<line stroke="${major ? '#f2ede1' : '#8fa3b8'}" stroke-width="${major ? 3 : 1.5}"
        x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}"/>`;
      if (major) {
        // As far in as the number's own width and height ask for.
        const turn = a * Math.PI / 180;
        const room = g.text *
          (.25 * String(v).length * Math.abs(Math.sin(turn)) + .36 * Math.abs(Math.cos(turn)));
        const [x, y] = at(g, a, tickTop - g.tick - 6 - room);
        out += `<text font-size="${g.text}" x="${x}" y="${y}" dy=".35em">${v}</text>`;
      }
    }
    return out;
  }

  /**
   * What moves on a dial: the needle and the lit arc behind it, which fades
   * with the distance. The needle stops short of the numbers, which it would hide.
   */
  function hand(g, value, colour) {
    const angle = angleOf(g, value);
    const rim = g.r - 8 - g.track / 2;
    const rad = a => (a - 90) * Math.PI / 180;
    const swept = Math.abs(angle - g.from);
    if (swept > .1) {
      const clockwise = angle > g.from;
      const light = brush.createConicGradient(rad(clockwise ? g.from : angle), g.x, g.y);
      for (const behind of [0, 12, 28, 64, 360]) {
        const back = Math.min(behind, swept);
        const glow = .32 + .68 * Math.max(1 - back / 64, 0) ** 1.6;
        light.addColorStop((clockwise ? swept - back : back) / 360, `rgba(${colour},${glow})`);
      }
      brush.strokeStyle = light;
      brush.lineWidth = g.track;
      brush.beginPath();
      brush.arc(g.x, g.y, rim, rad(g.from), rad(angle), !clockwise);
      brush.stroke();
    }
    const root = rim - g.track / 2 - 5 - g.tick - 4;
    brush.save();
    brush.translate(g.x, g.y);
    brush.rotate(angle * Math.PI / 180);
    brush.fillStyle = `rgb(${ORANGE})`;
    brush.beginPath();
    for (const [x, y] of [[-1.5, g.r - 4], [1.5, g.r - 4], [5, root], [-5, root]]) brush.lineTo(x, -y);
    brush.fill();
    brush.restore();
  }

  STYLES.push({
    name: 'Quadranti',
    ground: '#06090f',
    tone: { font: 'Barlow', ink: '#f2ede1', dim: '#8fa3b8', hot: '#ff6a1f', face: '#101826' },
    hands: {
      speed: { max: 220, read: r => r.kmh },
      eco: { max: 30, read: r => economy(r).value },
      cents: { max: 100, read: r => ((r.tripEuro || 0) * 100) % 100 },
    },

    build(w, width, height) {
      sheetWidth = w;
      dials = place(w);
      const { speed, eco, cents } = dials;
      const edge = Math.max(24, eco.x - eco.r);
      const left = eco.x + eco.shift, right = cents.x + cents.shift;
      const unit = (x, y, size, body) => text('', x, y, size, 'unit', body);
      const foot = (i, x, side) => `<g id="foot-${i}">${text(`foot-${i}-value`, x, 446, 28, `digits ${side}`)}
        ${text(`foot-${i}-label`, x, 467, 18, `unit ${side}`)}</g>`;
      return `<style>.quadranti { color: #f2ede1; } .quadranti .unit { fill: #8fa3b8; }
          .quadranti .low { color: #ffb020; }</style>` +
        layer(w, `<defs>
          <radialGradient id="face"><stop offset=".45" stop-color="#16202f"/>
            <stop offset="1" stop-color="#0a0f18"/></radialGradient>
          <radialGradient id="shade"><stop offset=".86" stop-color="#000" stop-opacity=".75"/>
            <stop offset="1" stop-color="#000" stop-opacity="0"/></radialGradient>
          <linearGradient id="bezel" x2="0" y2="1"><stop stop-color="#b9c7d6"/>
            <stop offset=".4" stop-color="#3c4a5c"/><stop offset="1" stop-color="#1b2533"/></linearGradient>
          </defs>${dial(eco)}${dial(cents)}${dial(speed)}
          ${unit(speed.x, speed.y + 66, 24, 'km/h')}${unit(speed.x, speed.y + 159, 18, 'percorsi')}
          ${unit(right, cents.y + 14, 20, '€ spesi')}${unit(right, cents.y + 66, 17, 'cent/km')}
          ${unit(left, eco.y + 66, 17, 'in media')}`) +
        `<canvas id="needles" width="${width * devicePixelRatio}" height="${height * devicePixelRatio}"></canvas>` +
        layer(w, `${text('eco-value', left, eco.y - 10, 48, 'digits')}
          ${text('eco-unit', left, eco.y + 14, 20, 'unit')}${text('average', left, eco.y + 48, 26, 'digits')}
          ${text('speed-value', speed.x, speed.y + 38, 124, 'digits')}
          ${text('trip-km', speed.x, speed.y + 136, 30, 'digits')}
          ${text('euro', right, cents.y - 10, 46, 'digits')}${text('per-km', right, cents.y + 48, 26, 'digits')}
          ${foot(0, edge, 'left')}${foot(1, edge + 124, 'left')}
          ${foot(2, w - edge - 142, 'right')}${foot(3, w - edge, 'right')}`);
    },

    figures(r) {
      const eco = economy(r);
      write('speed-value', number(r.kmh));
      write('eco-value', eco.shown);
      write('eco-unit', eco.now ? 'km/l adesso' : 'km/l');
      write('average', number(r.average, 1));
      write('trip-km', `${number(r.tripKm || 0, 1)} km`);
      write('euro', number(r.tripEuro || 0, 2));
      $('euro').setAttribute('font-size', r.tripEuro >= 100 ? 38 : 46);
      write('per-km', number(cost(r).value, 1));
      const list = facts(r);
      for (let i = 0; i < 4; i++) {
        const [value, label] = list[i] || ['', ''];
        write(`foot-${i}-value`, value);
        write(`foot-${i}-label`, label);
      }
      $('foot-0').classList.toggle('low', reserve(r));
    },

    draw(now) {
      const canvas = $('needles');
      const { width, height } = canvas;
      const unit = Math.min(width / sheetWidth, height / H);
      brush = canvas.getContext('2d');
      brush.setTransform(1, 0, 0, 1, 0, 0);
      brush.clearRect(0, 0, width, height);
      brush.setTransform(unit, 0, 0, unit, (width - unit * sheetWidth) / 2, (height - unit * H) / 2);
      hand(dials.eco, now.eco, economy(latest).value < THIRSTY ? AMBER : GREEN);
      hand(dials.cents, now.cents, GOLD);
      hand(dials.speed, now.speed, ORANGE);
    },
  });
}
