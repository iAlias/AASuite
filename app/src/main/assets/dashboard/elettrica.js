'use strict';
/*
 * An electric car: nothing in front of the driver, everything on one bright
 * screen. The car in its lane under the speed, the consumption beside it.
 */
{
  const INK = '#171a20', DIM = '#6a7079', BLUE = '#2f62e0', LINE = '#dfe2e5';
  const S = { x: 945, y: 114, w: 450, h: 262 }, side = 168, mid = S.x + side / 2;
  const card = { x: S.x + side + 8, y: S.y + 30, w: S.w - side - 18 };
  const chart = { x: card.x + 10, y: card.y + 42, w: card.w - 20, h: 58 };
  const FLAT_OUT = 20;

  STYLES.push({
    name: 'Elettrica',
    ground: '#1a1c1f',
    both: [400, 1412], one: [925, 1415], middle: [245, 245],
    wheel: [555, 445], over: [76, 384],
    hands: { flow: { max: FLAT_OUT, read: r => r.litresPerHour } },

    build: () => `<style>.elettrica { color: ${INK}; } .elettrica text { font-family: Jost, sans-serif; }
        .elettrica .dim { fill: ${DIM}; } .elettrica .low { fill: #d2500c; }</style>
      <defs><linearGradient id="floor" x2="0" y2="1"><stop stop-color="#f4f5f6"/><stop offset="1" stop-color="#d5d9dc"/></linearGradient>
        <linearGradient id="fade" x2="0" y2="1"><stop stop-color="#fff" stop-opacity="0"/><stop offset=".5" stop-color="#fff"/></linearGradient>
        <mask id="ahead"><path fill="url(#fade)" d="M${S.x} ${S.y + 112}h${side}v150h-${side}z"/></mask>
        <clipPath id="glass"><rect x="${S.x}" y="${S.y}" width="${S.w}" height="${S.h}" rx="8"/></clipPath></defs>
      <g clip-path="url(#glass)">
        <rect x="${S.x}" y="${S.y}" width="${S.w}" height="${S.h}" fill="#f4f5f6"/>
        <rect x="${S.x}" y="${S.y + 110}" width="${side}" height="152" fill="url(#floor)"/>
        <g mask="url(#ahead)"><path fill="${BLUE}" d="M${mid - 17} ${S.y + 112}h2L${mid - 58} ${S.y + 262}h-7zM${mid + 17} ${S.y + 112}h-2L${mid + 58} ${S.y + 262}h7z"/>
          <path fill="none" stroke="#a7adb4" stroke-width="2" stroke-dasharray="11 9"
            d="M${mid - 44} ${S.y + 112}L${mid - 150} ${S.y + 262}M${mid + 44} ${S.y + 112}L${mid + 150} ${S.y + 262}"/></g>
        <ellipse cx="${mid}" cy="${S.y + 236}" rx="42" ry="6" opacity=".22"/>
        <image href="auto.webp" x="${mid - 45}" y="${S.y + 152}" width="90" height="88"/>
        <path fill="#fff" d="M${S.x + side} ${S.y}h${S.w}v${S.h}h-${S.w}z"/>
        <path stroke="${LINE}" d="M${S.x + side + .5} ${S.y}v${S.h}"/>
        <rect x="${S.x + 14}" y="${S.y + 10}" width="${side - 28}" height="3" rx="1.5" fill="#d3d7da"/>
        ${text('volt-speed', mid, S.y + 78, 74)}${text('', mid, S.y + 97, 14, 'dim', 'km/h')}
        ${text('volt-sky', card.x + 10, S.y + 21, 13, 'left', '', 160)}${text('volt-way', card.x + card.w - 10, S.y + 21, 13, 'right dim')}
        <path stroke="${LINE}" d="M${S.x + side} ${S.y + 30.5}h${S.w}"/>
        ${text('volt-eco', chart.x, card.y + 29, 25, 'left')}${text('volt-now', chart.x + chart.w, card.y + 27, 13, 'right dim')}
        <path id="volt-area" opacity=".14"/><path id="volt-line" fill="none" stroke-width="2" stroke-linejoin="round"/>
        <path id="volt-mean" stroke="${DIM}" stroke-width="1" stroke-dasharray="3 4"/>
        ${text('', chart.x, chart.y + chart.h + 14, 11, 'dim left', 'Ultimi 10 minuti')}
        ${text('volt-mean-label', chart.x + chart.w, chart.y + chart.h + 14, 11, 'dim right')}
        <path stroke="${LINE}" d="M${chart.x} ${chart.y + chart.h + 23.5}h${chart.w}"/>
        ${[0, 1, 2, 3].map(i => {
          const x = chart.x + (i % 2) * (chart.w / 2 + 4), y = chart.y + chart.h + 48 + Math.floor(i / 2) * 38;
          return text(`volt-${i}`, x, y, 23, 'left', '', chart.w / 2 - 10) + text(`volt-${i}-label`, x, y + 13, 11, 'dim left', '', chart.w / 2 - 10);
        }).join('')}
      </g>`,
    moving: () => `<rect id="volt-bar" x="${S.x + 14}" y="${S.y + 10}" width="0" height="3" rx="1.5" fill="${INK}"/>`,

    figures(r) {
      const eco = economy(r), km = cost(r);
      write('volt-speed', number(r.kmh));
      write('volt-sky', (weather(r) || ['Questo viaggio']).join(', '));
      write('volt-way', known(r.bearing) ? compass(r.bearing) : '');
      write('volt-eco', `${eco.shown} km/l`);
      write('volt-now', eco.now ? `${number(r.litresPerHour, 1)} litri/ora` : 'in media');
      const tank = known(r.rangeKm) ? [`${number(r.rangeKm)} km`, 'autonomia']
        : known(r.fuel) ? [`${number(r.fuel)}%`, 'carburante'] : [hours(r.tripMinutes || 0), 'in marcia'];
      [[`${number(r.tripEuro || 0, 2)} €`, 'spesi'], [`${number(r.tripKm || 0, 1)} km`, 'percorsi'],
        [number(km.value, 1), km.now ? 'cent/km adesso' : 'cent al km'], tank].forEach(([value, label], i) => {
        write(`volt-${i}`, value);
        write(`volt-${i}-label`, label);
      });
      $('volt-3').classList.toggle('low', reserve(r));
      const mean = plot('volt', chart, BLUE);
      $('volt-mean').setAttribute('d', `M${chart.x} ${chart.y + chart.h * (1 - mean / (Math.max(8, ...past) * 1.05))}h${chart.w}`);
      write('volt-mean-label', `media ${number(mean, 1)} litri/ora`);
    },

    draw({ flow }) { $('volt-bar').setAttribute('width', Math.max(0, (side - 28) * flow / FLAT_OUT).toFixed(1)); },
  });
}
