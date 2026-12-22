'use strict';
/* A supercar all edges: the speed lights a fan of blades over a six-sided display. */
{
  const LIME = '#a6f000', INK = '#f4f8ec', DIM = '#98a18c';
  const BLADES = 44, MAX = 220;
  const middle = trip(1090, 157, 286, 165, { ink: INK, dim: DIM, hot: LIME, line: '#34421a' });
  const colour = i => i > 36 ? '#ff3b1f' : i > 28 ? '#ffb400' : LIME;
  const blade = i => {
    // Along the upper edge of the display, bent like it.
    const t = i / (BLADES - 1) * 2 - 1, x = 720 + t * 172, y = 168 + Math.max(0, Math.abs(t) - .78) * 120;
    return `M${x.toFixed(1)} ${y.toFixed(1)}l5 0l-3.5 ${17 - 5 * Math.abs(t)}l-5 0z`;
  };
  const cell = (id, x, y) => text(id, x, y, 25, 'digits', '', 92) + text(`${id}-label`, x, y + 14, 12, 'dim', '', 92);

  STYLES.push({
    name: 'Toro',
    ground: '#0b0c0b',
    both: [450, 1386], one: [505, 935], middle: [235, 235],
    wheel: [720, 432], over: [37, 322],
    hands: { speed: { max: MAX, read: r => r.kmh } },

    build: () => `<style>.toro { color: ${INK}; } .toro text { font-style: italic; } .toro .dim { fill: ${DIM}; }
        .toro .low { fill: #ffb020; } .toro .hot { fill: ${LIME}; }</style>
      <defs><linearGradient id="deep" x2="0" y2="1"><stop stop-color="#131a08"/><stop offset="1" stop-color="#030402"/></linearGradient></defs>
      <path fill="url(#deep)" d="M555 160H885L919 211V271L885 304H555L521 271V211z"/>
      <path fill="#24301a" d="${Array.from({ length: BLADES }, (_, i) => blade(i)).join('')}"/>
      <path fill="#0a0e05" stroke="${LIME}" stroke-width="1.6" d="M682 194H758L784 244L758 296H682L656 244z"/>
      ${text('bull-speed', 717, 257, 56, 'digits', '', 92)}${text('', 719, 279, 13, 'dim', 'km/h')}
      <path fill="none" stroke="${LIME}" stroke-width="1.4" d="M652 244H642L628 224M642 244L628 264M788 244H798L812 224M798 244L812 264"/>
      ${cell('bull-0', 584, 220)}${cell('bull-1', 584, 270)}${cell('bull-2', 856, 220)}${cell('bull-3', 856, 270)}
      ${middle.build()}`,
    moving: () => Array.from({ length: BLADES }, (_, i) => `<path id="blade-${i}" fill="${colour(i)}" d="${blade(i)}"/>`).join(''),

    figures(r) {
      const now = economy(r);
      write('bull-speed', number(r.kmh));
      const tank = known(r.rangeKm) ? [`${number(r.rangeKm)} km`, 'autonomia']
        : known(r.fuel) ? [`${number(r.fuel)}%`, 'carburante'] : [`${number(r.maxKmh || 0)}`, 'km/h massimi'];
      [[now.shown, now.now ? 'km/l adesso' : 'km/l'], [number(r.average, 1), 'km/l in media'],
        [`${number(r.tripEuro || 0, 2)} €`, 'spesi'], tank].forEach(([value, label], i) => {
        write(`bull-${i}`, value);
        write(`bull-${i}-label`, label);
      });
      $('bull-3').classList.toggle('low', reserve(r));
      middle.figures(r);
    },
    draw({ speed }) {
      for (let i = 0; i < BLADES; i++) $(`blade-${i}`).setAttribute('opacity', speed > (i + .3) / BLADES * MAX ? 1 : 0);
    },
  });
}
