'use strict';
/*
 * An Italian supercar's cluster: one big yellow dial between two dark screens.
 * The knob on the left tells how the car is being driven, from the fuel it
 * takes compared with its average.
 */
{
  const YELLOW = '#ffd21a', RED = '#e0160c', INK = '#f6f3ee', DIM = '#a39c94';
  const FACE = 222;
  let dial, cells;

  /** Where the knob points, in degrees, and what it says. */
  function driving(r) {
    if (!known(r.kmPerLitre)) return [-75, 'Sosta'];
    const ratio = r.kmPerLitre / (r.average || 15);
    return ratio > 1.15 ? [-25, 'Eco'] : ratio > .8 ? [25, 'Strada'] : [75, 'Sport'];
  }

  STYLES.push({
    name: 'Rossa',
    // Carbon fibre, also behind what the car keeps for itself.
    ground: 'repeating-conic-gradient(#1b1b1e 0 25%, #121214 0 50%) 0 0/8px 8px',
    tone: { font: 'Barlow', ink: YELLOW, dim: DIM, hot: RED, face: '#1f0f0d' },
    hands: { speed: { max: 220, read: r => r.kmh } },

    weather: w => [Math.max(10, w / 2 - 600) + 14, 42, 26, 'left dim'],

    build(w) {
      dial = { x: w / 2, y: 240, r: FACE, from: -130, to: 130, max: 220 };
      const edge = Math.max(10, w / 2 - 600), room = w / 2 - FACE - 12 - edge;
      const columns = room > 290 ? 2 : 1, wide = room / columns;
      cells = 0;
      const screen = side => {
        const x = v => w / 2 + side * v, far = w / 2 - edge;
        return `<path fill="#08080a" stroke="#3a3836" stroke-width="2" d="M${x(120)} 62H${x(far - 54)}
          Q${x(far)} 62 ${x(far)} 116V364Q${x(far)} 418 ${x(far - 54)} 418H${x(120)}z"/>`;
      };
      // From the dial outwards, top to bottom; the knob takes the last place on the left.
      const column = (side, n) => {
        const x = w / 2 + side * (FACE + 12 + wide * (n + .5));
        return [0, 1, 2].map(row => {
          const y = 144 + row * 106;
          if (side < 0 && n === 0 && row === 2) {
            return `<g transform="translate(${x} ${y - 24})"><circle r="27" fill="#1a1a1c" stroke="#55504b" stroke-width="2"/>
              <g id="red-knob"><circle r="20" fill="${RED}"/><path fill="#fff" d="M-3 -24h6v20h-6z"/></g></g>
              ${text('red-style', x, y + 30, 27, 'digits')}`;
          }
          const id = `red-${cells++}`;
          return text(id, x, y, 46, 'digits') + text(`${id}-label`, x, y + 26, 20, 'dim');
        }).join('');
      };
      const columnsOf = side => [...Array(columns).keys()].map(n => column(side, n)).join('');
      return `<style>.rossa { color: ${INK}; } .rossa .dim { fill: ${DIM}; } .rossa .low { fill: #ffb020; }
          .rossa .scale { fill: #17130a; font-weight: 600; font-style: italic; }</style>` +
        layer(w, `<defs>
            <radialGradient id="yellow"><stop offset=".55" stop-color="${YELLOW}"/><stop offset="1" stop-color="#f2ac00"/></radialGradient>
            <linearGradient id="ring" x2="0" y2="1"><stop stop-color="#77716b"/><stop offset=".5" stop-color="#1c1b1a"/>
              <stop offset="1" stop-color="#4a4642"/></linearGradient>
          </defs>
          ${screen(-1)}${screen(1)}
          ${columnsOf(-1)}${columnsOf(1)}
          <circle cx="${dial.x}" cy="${dial.y}" r="${FACE + 12}" fill="url(#ring)"/>
          <circle cx="${dial.x}" cy="${dial.y}" r="${FACE}" fill="url(#yellow)"/>
          <path fill="none" stroke="${RED}" stroke-width="12" d="${arc(dial, angleOf(dial, 130), 130, FACE - 12)}"/>
          <g color="#17130a">${marks(dial, 5, FACE - 6, FACE - 18, 2)}${marks(dial, 10, FACE - 6, FACE - 26, 4)}
            ${marks(dial, 20, FACE - 6, FACE - 34, 7)}</g>
          ${numerals(dial, 20, FACE - 62, 37, 'scale')}
          <rect x="${dial.x - 84}" y="308" width="168" height="90" rx="12" fill="#0b0b0c" stroke="#8a6a00" stroke-width="2"/>
          ${text('red-speed', dial.x, 382, 82, 'digits')}${text('', dial.x, 428, 24, 'scale', 'km/h')}`) +
        layer(w, `<g id="red-hand"><path fill="#000" opacity=".25" d="M-3 ${-FACE + 34}h10l5 ${FACE + 14}h-20z"/>
            <path fill="${RED}" d="M-2.5 ${-FACE + 26}h5l6 ${FACE + 22}h-17z"/></g>
          <circle cx="${dial.x}" cy="${dial.y}" r="30" fill="#141414" stroke="#4a4642" stroke-width="3"/>`);
    },

    figures(r) {
      const eco = economy(r), km = cost(r), [turn, name] = driving(r);
      write('red-speed', number(r.kmh));
      write('red-style', name);
      $('red-knob').setAttribute('transform', `rotate(${turn})`);
      const list = facts(r);
      const left = [[number(r.tripEuro || 0, 2), 'euro spesi'],
        [number(km.value, 1), km.now ? 'cent/km adesso' : 'cent al km']];
      const right = [[eco.shown, eco.now ? 'km/l adesso' : 'km/l'], [number(r.average, 1), 'km/l in media'],
        [number(r.tripKm || 0, 1), 'km percorsi']];
      const shown = cells > 5 ? [...left, ...list.slice(0, 3), ...right, ...list.slice(3, 6)] : [...left, ...right];
      shown.forEach(([value, label], i) => {
        write(`red-${i}`, value);
        write(`red-${i}-label`, label);
        $(`red-${i}`).classList.toggle('low', label === 'carburante' && reserve(r));
      });
    },

    draw({ speed }) { point('red-hand', dial, speed); },
  });
}
