'use strict';
/*
 * A Seventies ribbon speedometer: the speed runs along a scale as wide as
 * the dash, over three smaller ones and the counters, all lit in amber.
 */
{
  const AMBER = '#ffb454', RED = '#ff4a1c', DRUMS = ['#1d140b', AMBER, AMBER, '#1d140b'];
  let tapes;

  const along = (t, value) => t.x + t.width * clamp(value / t.max, 0, 1);
  const scale = (t, step, y1, y2, width, colour = 'currentColor') => `<path stroke="${colour}" stroke-width="${width}"
    d="${steps(t.max, step).map(v => `M${along(t, v).toFixed(1)} ${y1}V${y2}`).join('')}"/>`;
  const names = (t, step, y, size) => steps(t.max, step)
    .map(v => text('', along(t, v).toFixed(1), y, size, '', v)).join('');
  const box = (x, y, width, height) => `<rect x="${x}" y="${y}" width="${width}" height="${height}" rx="5"
    fill="url(#lamp)" stroke="url(#trim)" stroke-width="3"/>`;

  STYLES.push({
    name: 'Nastro',
    ground: '#14100c',
    tone: { font: 'Saira', ink: AMBER, dim: '#a8733a', hot: RED, face: '#1d140b' },
    hands: {
      speed: { max: 200, read: r => r.kmh },
      eco: { max: 30, read: r => economy(r).value },
      cost: { max: 30, read: r => cost(r).value },
      fuel: { max: 100, read: r => known(r.fuel) ? r.fuel : (r.averageKmh || 0) / 1.5 },
      km: { max: 99999, read: r => r.tripKm },
      euro: { max: 99999, read: r => r.tripEuro },
    },

    build(w) {
      const gap = 18, third = (w - 4 * gap) / 3;
      const tape = (i, max) => ({ x: gap + i * (third + gap) + 24, width: third - 48, max });
      tapes = {
        speed: { x: 58, width: w - 116, max: 200 },
        eco: tape(0, 30), cost: tape(1, 30), fuel: tape(2, 100),
      };
      const small = (t, step, half, id, label) => `${box(t.x - 24, 258, third, 104)}
        ${scale(t, half, 306, 316, 1.6, '#a8733a')}${scale(t, step, 300, 316, 3)}
        ${text(id, t.x + t.width / 2, 350, 15, 'dim', label)}`;
      const drum = 33, counter = (id, x, places, decimals, label) =>
        `${drums(id, x, 392, drum, places, decimals, DRUMS)}
         ${text('', x - places * drumWidth(drum) / 2, 464, 14, 'dim', label)}`;
      return `<style>.nastro { color: ${AMBER}; } .nastro text { font-family: Michroma, sans-serif; }
          .nastro .dim { fill: #c98f4b; } .nastro .low { fill: ${RED}; }</style>` +
        layer(w, `<defs><linearGradient id="lamp" x2="0" y2="1"><stop stop-color="#2c1d0e"/><stop offset="1" stop-color="#150e08"/></linearGradient>
            <linearGradient id="trim" x2="0" y2="1"><stop stop-color="#e9e4da"/><stop offset=".5" stop-color="#6d675d"/>
              <stop offset="1" stop-color="#b9b2a5"/></linearGradient></defs>
          ${box(gap, 18, w - 2 * gap, 222)}
          <rect x="${tapes.speed.x}" y="42" width="${tapes.speed.width}" height="44" fill="#0a0604"/>
          ${scale(tapes.speed, 2, 98, 108, 1.5, '#a8733a')}${scale(tapes.speed, 10, 98, 122, 3)}
          ${scale(tapes.speed, 20, 98, 136, 5)}${names(tapes.speed, 20, 178, w < 900 ? 19.5 : 30)}
          ${text('', w / 2, 222, 16, 'dim', 'km/h')}
          ${small(tapes.eco, 10, 5, 'tape-eco', 'km/l')}${names(tapes.eco, 10, 288, 15)}
          ${small(tapes.cost, 10, 5, 'tape-cost', 'cent/km')}${names(tapes.cost, 10, 288, 15)}
          ${small(tapes.fuel, 50, 25, 'tape-fuel', '')}
          ${text('tape-low', tapes.fuel.x, 288, 15)}${text('tape-high', tapes.fuel.x + tapes.fuel.width, 288, 15)}`) +
        layer(w, `<rect id="ribbon" x="${tapes.speed.x}" y="42" width="0" height="44" fill="${RED}"/>
          ${counter('tape-euro', w / 2 - 34, 5, 2, 'euro spesi')}
          ${counter('tape-km', w / 2 + 34 + 5 * drumWidth(drum), 5, 1, 'km percorsi')}
          <path id="tape-speed-hand" fill="${RED}" d="M-3 34h6v108h-6z"/>
          ${['eco', 'cost', 'fuel'].map(id => `<path id="tape-${id}-hand" fill="${RED}" d="M-2 294h4v28h-4z"/>`).join('')}`);
    },

    figures(r) {
      const fuel = known(r.fuel);
      write('tape-fuel', fuel ? 'benzina' : 'velocità media');
      write('tape-low', fuel ? 'R' : '0');
      write('tape-high', fuel ? '1/1' : '150');
      $('tape-low').classList.toggle('low', reserve(r));
    },

    draw({ km, euro, ...along_ }) {
      for (const [id, value] of Object.entries(along_)) {
        $(`tape-${id}-hand`).setAttribute('transform', `translate(${along(tapes[id], value).toFixed(1)} 0)`);
      }
      $('ribbon').setAttribute('width', (along(tapes.speed, along_.speed) - tapes.speed.x).toFixed(1));
      roll('tape-euro', euro * 100, 5);
      roll('tape-km', km * 10, 5);
    },
  });
}
