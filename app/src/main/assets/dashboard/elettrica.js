'use strict';
/*
 * The screen of an electric car: the car in its lane under the speed, the
 * consumption of the last ten minutes beside it, and the trip in a card.
 */
{
  const INK = '#171a20', DIM = '#6a7079', BLUE = '#3e6ae1', GREEN = '#2fae5f', ORANGE = '#f07a24';
  const FLAT_OUT = 20;
  const CAR = `<ellipse cy="62" rx="108" ry="11" opacity=".16"/>
    <path fill="#23272c" d="M-90 26h32v30q0 8 -8 8h-16q-8 0 -8 -8zM90 26h-32v30q0 8 8 8h16q8 0 8 -8z"/>
    <path fill="url(#paint)" d="M-72 -8Q-60 -52 -42 -58Q0 -67 42 -58Q60 -52 72 -8z"/>
    <path fill="url(#glass)" d="M-58 -11Q-47 -46 -35 -50Q0 -57 35 -50Q47 -46 58 -11Q0 -19 -58 -11z"/>
    <path fill="url(#paint)" d="M-97 34Q-102 4 -82 -12Q0 -24 82 -12Q102 4 97 34Q95 51 79 51H-79Q-95 51 -97 34z"/>
    <path fill="#3a4047" d="M-66 35H66L58 51H-58z"/>
    <path fill="#c8151b" d="M-96 10Q-92 -4 -78 -7L-44 -5V3Q-72 1 -95 17zM96 10Q92 -4 78 -7L44 -5V3Q72 1 95 17z"/>
    <path fill="none" stroke="#fff" stroke-opacity=".55" stroke-width="1.5" d="M-76 -11Q0 -22 76 -11"/>
    <rect x="-20" y="13" width="40" height="11" rx="2" fill="#f7f8f8"/>`;
  let chart, bar;

  STYLES.push({
    name: 'Elettrica',
    ground: '#eff0f1',
    tone: { font: 'Jost', ink: INK, dim: DIM, hot: BLUE, face: '#fff' },
    hands: { flow: { max: FLAT_OUT, read: r => r.litresPerHour } },

    weather: w => [clamp(w * .42, 330, 480) / 2, 216, 20, 'dim'],

    build(w) {
      const side = clamp(w * .42, 330, 480), x = side / 2, edge = 16;
      const card = { x: side, w: w - side - edge };
      chart = { x: card.x + 20, y: 96, w: card.w - 40, h: 168 };
      bar = { x: 26, w: side - 52 };
      const lane = s => `<path fill="${BLUE}" d="M${x + s * 34} 232L${x + s * 37} 232L${x + s * 152} 480L${x + s * 138} 480z"/>`;
      const far = s => `<path fill="none" stroke="#b9bec4" stroke-width="3" stroke-dasharray="16 14"
        d="M${x + s * 84} 232L${x + s * (side / 2 + 60)} 412"/>`;
      const four = [0, 1, 2, 3].map(i => {
        const cx = card.x + card.w * (i + .5) / 4;
        return text(`volt-${i}`, cx, 396, Math.min(40, card.w * .077)) + text(`volt-${i}-label`, cx, 424, 18, 'dim');
      }).join('');
      return `<style>.elettrica { color: ${INK}; } .elettrica text { font-family: Jost, sans-serif; }
          .elettrica .dim { fill: ${DIM}; } .elettrica .low { fill: #d2500c; }
          .elettrica .card { fill: #fff; stroke: #dcdfe2; }</style>` +
        layer(w, `<defs>
            <radialGradient id="road" cy=".85"><stop stop-color="#cfd3d7"/><stop offset="1" stop-color="#eff0f1"/></radialGradient>
            <linearGradient id="paint" x2="0" y2="1"><stop stop-color="#e9ecee"/><stop offset="1" stop-color="#969da5"/></linearGradient>
            <linearGradient id="glass" x2="0" y2="1"><stop stop-color="#59626c"/><stop offset="1" stop-color="#242a30"/></linearGradient>
            <linearGradient id="use" gradientUnits="userSpaceOnUse" x1="0" x2="0" y1="${chart.y}" y2="${chart.y + chart.h}">
              <stop stop-color="${ORANGE}"/><stop id="volt-over" stop-color="${ORANGE}"/>
              <stop id="volt-under" stop-color="${GREEN}"/><stop offset="1" stop-color="${GREEN}"/></linearGradient>
          </defs>
          <path fill="url(#road)" d="M0 232H${side - 12}V480H0z"/>${far(-1)}${far(1)}
          <rect x="${side - 14}" width="${w}" height="${H}" fill="#eff0f1"/>${lane(-1)}${lane(1)}
          <g transform="translate(${x} 372) scale(1.06)">${CAR}</g>
          <rect x="${bar.x}" y="26" width="${bar.w}" height="5" rx="2.5" fill="#d3d7da"/>
          ${text('volt-speed', x, 152, 136)}${text('', x, 186, 25, 'dim', 'km/h')}
          <rect class="card" x="${card.x}" y="16" width="${card.w}" height="278" rx="14"/>
          ${text('volt-eco', chart.x, 66, 40, 'left')}${text('volt-eco-label', chart.x + chart.w, 62, 20, 'dim right')}
          <path id="volt-area" fill="url(#use)" opacity=".16"/>
          <path id="volt-line" fill="none" stroke="url(#use)" stroke-width="4" stroke-linejoin="round"/>
          <path id="volt-mean" fill="none" stroke="${DIM}" stroke-width="2" stroke-dasharray="4 6"/>
          ${text('', chart.x, 285, 17, 'dim left', 'Ultimi 10 minuti')}
          ${text('volt-mean-label', chart.x + chart.w, 285, 17, 'dim right')}
          <rect class="card" x="${card.x}" y="306" width="${card.w}" height="158" rx="14"/>
          ${text('', chart.x, 342, 20, 'dim left', 'Questo viaggio')}${text('volt-fuel', chart.x + chart.w, 342, 20, 'right')}${four}`) +
        layer(w, `<rect id="volt-bar" x="${bar.x}" y="26" width="0" height="5" rx="2.5" fill="${INK}"/>`);
    },

    figures(r) {
      const eco = economy(r), km = cost(r);
      write('volt-speed', number(r.kmh));
      write('volt-eco', `${eco.shown} km/l`);
      write('volt-eco-label', eco.now ? `${number(r.litresPerHour, 1)} litri/ora` : 'in media');
      write('volt-fuel', known(r.rangeKm) ? `${number(r.rangeKm)} km nel serbatoio`
        : known(r.fuel) ? `Serbatoio ${number(r.fuel)}%` : `${number(r.average, 1)} km/l in media`);
      $('volt-fuel').classList.toggle('low', reserve(r));
      [[number(r.tripEuro || 0, 2), 'euro'], [number(km.value, 1), 'cent/km'],
        [number(r.tripKm || 0, r.tripKm >= 1000 ? 0 : 1), 'km'], [hours(r.tripMinutes || 0), 'in marcia']].forEach(([value, label], i) => {
        write(`volt-${i}`, value);
        write(`volt-${i}-label`, label);
      });

      const mean = past.reduce((sum, v) => sum + v, 0) / (past.length || 1);
      const high = Math.max(8, ...past) * 1.05, foot = chart.y + chart.h;
      const height = v => foot - chart.h * v / high;
      const step = chart.w / 119, first = chart.x + chart.w - (past.length - 1) * step;
      const line = past.map((v, i) => `${(first + i * step).toFixed(1)} ${height(v).toFixed(1)}`).join('L');
      $('volt-line').setAttribute('d', past.length > 1 ? `M${line}` : '');
      $('volt-area').setAttribute('d', past.length > 1 ? `M${line}L${chart.x + chart.w} ${foot}L${first} ${foot}z` : '');
      $('volt-mean').setAttribute('d', `M${chart.x} ${height(mean)}h${chart.w}`);
      for (const id of ['volt-over', 'volt-under']) $(id).setAttribute('offset', 1 - mean / high);
      write('volt-mean-label', `media ${number(mean, 1)} litri/ora`);
    },

    draw({ flow }) { $('volt-bar').setAttribute('width', (bar.w * flow / FLAT_OUT).toFixed(1)); },
  });
}
