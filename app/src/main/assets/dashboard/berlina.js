'use strict';
/* A German saloon: one sheet of glass from the driver to the middle of the car. */
{
  const INK = '#f5f3ff', DIM = '#a39fb8', VIOLET = '#9a7bff', ROSE = '#ff8fb1';
  const speed = { x: 600, y: 238, r: 66, from: -135, to: 135, max: 220 };
  const eco = { x: 840, y: 238, r: 66, from: -135, to: 135, max: 30 };
  const middle = trip(1080, 152, 340, 166, { ink: INK, dim: DIM, hot: VIOLET, line: '#39345a' }, true);
  const dial = (g, step, half) => `<circle cx="${g.x}" cy="${g.y}" r="70" fill="#07060d" stroke="url(#rim)" stroke-width="2"/>
    ${marks(g, half, 65, 61, .9, DIM)}${marks(g, step, 65, 57, 1.8)}${numerals(g, step, 47, step > 9 ? 9.4 : 11, '')}`;

  STYLES.push({
    name: 'Berlina',
    ground: '#120d0a',
    both: [480, 1440], one: [505, 935], middle: [235, 235],
    wheel: [720, 425], over: [41, 324],
    hands: { speed: { max: 220, read: r => r.kmh }, eco: { max: 30, read: r => economy(r).value } },

    build: () => `<style>.berlina { color: ${INK}; } .berlina text { font-family: Jost, sans-serif; }
        .berlina .dim { fill: ${DIM}; } .berlina .low { fill: #ffb020; }</style>
      <defs><linearGradient id="rim" x2=".4" y2="1"><stop stop-color="#e9e6f5"/><stop offset=".5" stop-color="#55506e"/><stop offset="1" stop-color="#b9b3d6"/></linearGradient>
        <linearGradient id="dawn"><stop stop-color="#1a1233"/><stop offset=".5" stop-color="#2a1a4a"/><stop offset="1" stop-color="#140f24"/></linearGradient></defs>
      <rect x="514" y="153" width="912" height="164" rx="21" fill="url(#dawn)"/>
      ${dial(speed, 20, 10)}${dial(eco, 5, 1)}
      ${text('ber-speed', speed.x, speed.y + 40, 17, '')}${text('', speed.x, speed.y + 52, 10.5, 'dim', 'media')}
      ${text('ber-eco', eco.x, eco.y + 40, 17, '')}${text('', eco.x, eco.y + 52, 10.5, 'dim', 'km/l')}
      ${text('ber-big', 720, 226, 46, '', '', 88)}${text('', 720, 243, 12, 'dim', 'km/h')}
      ${text('ber-tank', 720, 279, 21, '', '', 88)}${text('ber-tank-label', 720, 294, 11.5, 'dim', '', 88)}
      ${middle.build()}`,
    moving: () => ['speed', 'eco'].map(n => `<path id="ber-${n}-arc" fill="none" stroke="${n === 'eco' ? ROSE : VIOLET}" stroke-width="3" opacity=".9"/>
      <g id="ber-${n}-hand"><path fill="${n === 'eco' ? ROSE : VIOLET}" d="M-.7 -63h1.400l1.5 60h-4.400z"/><circle r="7" fill="#1a1726" stroke="#8d87a8"/></g>`).join(''),

    figures(r) {
      const now = economy(r);
      write('ber-speed', number(r.averageKmh || 0));
      write('ber-big', number(r.kmh));
      write('ber-eco', now.shown);
      const tank = known(r.rangeKm) ? [`${number(r.rangeKm)} km`, 'autonomia']
        : known(r.fuel) ? [`${number(r.fuel)}%`, 'carburante'] : [`${number(r.tripEuro || 0, 2)} €`, 'spesi'];
      write('ber-tank', tank[0]);
      write('ber-tank-label', tank[1]);
      $('ber-tank').classList.toggle('low', reserve(r));
      middle.figures(r);
    },
    draw(now) {
      for (const [name, g] of [['speed', speed], ['eco', eco]]) {
        const angle = angleOf(g, now[name]);
        point(`ber-${name}-hand`, g, now[name]);
        $(`ber-${name}-arc`).setAttribute('d', angle > g.from + .1 ? arc(g, g.from, angle, 68) : '');
      }
    },
  });
}
