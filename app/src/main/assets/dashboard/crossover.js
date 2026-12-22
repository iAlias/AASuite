'use strict';
/* A Japanese crossover: two dials on a display from side to side, with the trip between them. */
{
  const INK = '#f2f6fa', DIM = '#93a5b8', BLUE = '#4db4ff', GREEN = '#4fe0a0';
  const speed = { x: 612, y: 235, r: 64, from: -140, to: 140, max: 220 };
  const eco = { x: 828, y: 235, r: 64, from: -140, to: 140, max: 30 };
  const middle = trip(1083, 146, 314, 178, { ink: INK, dim: DIM, hot: BLUE, line: '#24405c' }, true);
  const dial = (g, step, half, colour) => `<circle cx="${g.x}" cy="${g.y}" r="70" fill="url(#well)"/>
    <path fill="none" stroke="#1d3044" stroke-width="6" d="${arc(g, g.from, g.to, 65)}"/>
    ${marks(g, half, 59, 56, 1, DIM)}${marks(g, step, 59, 53, 2)}${numerals(g, step, 43.5, 10.5, 'dim')}`;

  STYLES.push({
    name: 'Crossover',
    ground: '#0b0d10',
    both: [450, 1410], one: [505, 935], middle: [235, 235],
    wheel: [720, 425], over: [38, 322],
    hands: { speed: { max: 220, read: r => r.kmh }, eco: { max: 30, read: r => economy(r).value } },

    build: () => `<style>.crossover { color: ${INK}; } .crossover .dim { fill: ${DIM}; } .crossover .low { fill: #ffb020; }</style>
      <defs><radialGradient id="well"><stop offset=".3" stop-color="#0f2236"/><stop offset="1" stop-color="#03070c"/></radialGradient>
        <linearGradient id="sheet-blue" x2="0" y2="1"><stop stop-color="#071524"/><stop offset="1" stop-color="#02060b"/></linearGradient></defs>
      <rect x="535" y="162" width="370" height="146" rx="20" fill="url(#sheet-blue)"/>
      ${dial(speed, 40, 20)}${dial(eco, 5, 2.5)}
      ${text('nip-speed', speed.x, speed.y + 14, 42, 'digits', '', 62)}${text('', speed.x, speed.y + 30, 12, 'dim', 'km/h')}
      ${text('nip-eco', eco.x, eco.y + 10, 32, 'digits', '', 62)}${text('nip-eco-label', eco.x, eco.y + 27, 11.5, 'dim', '', 66)}
      ${[0, 1].map(i => text(`nip-${i}`, 720, 206 + i * 46, 24, 'digits', '', 80) + text(`nip-${i}-label`, 720, 221 + i * 46, 12, 'dim', '', 80)).join('')}
      <path stroke="#24405c" d="M690 228.500h60"/>
      ${middle.build()}`,
    moving: () => `<path id="nip-speed-arc" fill="none" stroke="${BLUE}" stroke-width="6"/><path id="nip-eco-arc" fill="none" stroke="${GREEN}" stroke-width="6"/>
      <g id="nip-speed-hand"><path fill="#fff" d="M-1.3 -69h2.600l1 17h-4.600z"/></g><g id="nip-eco-hand"><path fill="#fff" d="M-1.3 -69h2.600l1 17h-4.600z"/></g>`,

    figures(r) {
      const now = economy(r);
      write('nip-speed', number(r.kmh));
      write('nip-eco', now.shown);
      write('nip-eco-label', now.now ? 'km/l adesso' : 'km/l');
      const list = [known(r.rangeKm) && [`${number(r.rangeKm)} km`, 'autonomia'], known(r.fuel) && [`${number(r.fuel)}%`, 'carburante'],
        [`${number(r.tripEuro || 0, 2)} €`, 'spesi'], [number(r.average, 1), 'km/l in media']].filter(Boolean);
      list.slice(0, 2).forEach(([value, label], i) => {
        write(`nip-${i}`, value);
        write(`nip-${i}-label`, label);
        $(`nip-${i}`).classList.toggle('low', reserve(r) && label !== 'spesi' && !label.startsWith('km/l'));
      });
      middle.figures(r);
    },
    draw(now) {
      for (const [name, g] of [['speed', speed], ['eco', eco]]) {
        const angle = angleOf(g, now[name]);
        point(`nip-${name}-hand`, g, now[name]);
        $(`nip-${name}-arc`).setAttribute('d', angle > g.from + .1 ? arc(g, g.from, angle, 65) : '');
      }
    },
  });
}
