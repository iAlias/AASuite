'use strict';
/*
 * An Italian supercar: one yellow dial between two dark displays. The word on
 * the left tells how it is being driven, from the fuel it takes against its average.
 */
{
  const YELLOW = '#ffcf0d', RED = '#e8190c', INK = '#f7f4ef', DIM = '#a8a19a';
  const dial = { x: 720, y: 229, r: 71, from: -130, to: 130, max: 220 };
  const middle = trip(1090, 161, 270, 158, { ink: INK, dim: DIM, hot: RED, line: '#4a2320' });
  const driving = r => {
    if (!known(r.kmPerLitre)) return 'Sosta';
    const ratio = r.kmPerLitre / (r.average || 15);
    return ratio > 1.15 ? 'Eco' : ratio > .8 ? 'Strada' : 'Sport';
  };
  const cell = (id, x, y, size = 27) => text(id, x, y, size, 'digits', '', 88) + text(`${id}-label`, x, y + 15, 12.5, 'dim', '', 88);

  STYLES.push({
    name: 'Rossa',
    ground: '#0d0c0d',
    both: [450, 1378], one: [505, 935], middle: [235, 235],
    wheel: [720, 435], over: [40, 322],
    hands: { speed: { max: 220, read: r => r.kmh } },

    build: () => `<style>.rossa { color: ${INK}; } .rossa .dim { fill: ${DIM}; } .rossa .low { fill: #ffb020; }
        .rossa .scale { fill: #17130a; font-weight: 600; font-style: italic; }</style>
      <defs><radialGradient id="yellow"><stop offset=".5" stop-color="#ffd829"/><stop offset=".9" stop-color="${YELLOW}"/><stop offset="1" stop-color="#d99a00"/></radialGradient>
        <linearGradient id="wing"><stop stop-color="#3b0a07"/><stop offset=".6" stop-color="#120505"/><stop offset="1" stop-color="#000"/></linearGradient></defs>
      <path fill="url(#wing)" opacity=".75" d="M590 158H680V306H590Q524 306 524 232T590 158z"/>
      <path fill="url(#wing)" opacity=".75" transform="matrix(-1 0 0 1 1440 0)" d="M590 158H680V306H590Q524 306 524 232T590 158z"/>
      ${cell('red-euro', 590, 214)}${text('red-style', 590, 262, 22, 'digits')}${text('', 590, 277, 12.5, 'dim', 'guida')}
      ${cell('red-eco', 850, 214)}${cell('red-tank', 850, 262, 22)}
      <circle cx="${dial.x}" cy="${dial.y}" r="${dial.r}" fill="url(#yellow)"/>
      <path fill="none" stroke="${RED}" stroke-width="5" d="${arc(dial, angleOf(dial, 130), 130, 67)}"/>
      <g color="#17130a">${marks(dial, 5, 69, 65, .9)}${marks(dial, 10, 69, 62, 1.6)}${marks(dial, 20, 69, 59, 2.6)}</g>
      ${numerals(dial, 20, 48.5, 12, 'scale')}
      <rect x="690" y="246" width="60" height="35" rx="5" fill="#0b0b0c" stroke="#8a6a00"/>
      ${text('red-speed', 720, 276, 34, 'digits')}${text('', 720, 293, 10, 'scale', 'km/h')}
      ${middle.build()}`,
    moving: () => `<g id="red-hand"><path opacity=".28" d="M0 -60h3.4l2 75h-6.500z"/>
        <path fill="${RED}" d="M-.9 -64h1.800l2.2 78h-6.200z"/></g>
      <circle cx="720" cy="229" r="10.5" fill="#141414" stroke="#6a645e" stroke-width="1.5"/>
      <path fill="#fff" opacity=".10" d="M653 214A70 70 0 0 1 781 196Q722 186 653 214z"/>`,

    figures(r) {
      const eco = economy(r);
      write('red-speed', number(r.kmh));
      write('red-style', driving(r));
      const tank = known(r.rangeKm) ? [`${number(r.rangeKm)} km`, 'autonomia']
        : known(r.fuel) ? [`${number(r.fuel)}%`, 'carburante'] : [number(r.average, 1), 'km/l in media'];
      for (const [id, [value, label]] of Object.entries({
        'red-euro': [`${number(r.tripEuro || 0, 2)} €`, 'spesi'],
        'red-eco': [eco.shown, eco.now ? 'km/l adesso' : 'km/l'], 'red-tank': tank })) {
        write(id, value);
        write(`${id}-label`, label);
      }
      $('red-tank').classList.toggle('low', reserve(r));
      middle.figures(r);
    },
    draw({ speed }) { point('red-hand', dial, speed); },
  });
}
