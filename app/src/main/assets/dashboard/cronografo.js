'use strict';
/*
 * A wrist chronograph: one turn of the long hand is 240 km/h, so 60 is at
 * three o'clock and 120 at six. The small dials are the economy, the cents
 * (one turn per euro) and the fuel.
 */
{
  const INK = '#15181c', BLUE = '#1f4d8f', RED = '#d3202c', PALE = '#c4ced8';
  let dials;

  const small = (g, step, names, label, id) => `<circle cx="${g.x}" cy="${g.y}" r="${g.r}" fill="#dfe3e3"/>
    <circle cx="${g.x}" cy="${g.y}" r="${g.r}" fill="none" stroke="#b4bbbf" stroke-width="1.5"/>
    ${marks(g, step / 2, g.r - 3, g.r - 8, 1.4, INK)}${marks(g, step, g.r - 3, g.r - 12, 2.4, INK)}
    ${numerals(g, step, g.r - 22, 13, 'ink', names)}${text(id, g.x, g.y + g.r * (label === 'cent' ? .32 : .78), 12.5, 'ink', label)}`;
  const leaf = (id, r, colour) => `<g id="${id}"><path fill="${colour}" d="M0 ${-r}L3.4 ${-r * .45}L2 12h-4L-3.4 ${-r * .45}z"/>
    <circle r="4.5" fill="${colour}"/></g>`;

  STYLES.push({
    name: 'Cronografo',
    ground: '#0f151c',
    tone: { font: 'Jost', ink: '#f3f5f4', dim: PALE, hot: RED, face: '#26313d' },
    hands: {
      speed: { max: 240, read: r => r.kmh },
      eco: { max: 30, read: r => economy(r).value },
      cents: { max: 100, read: r => ((r.tripEuro || 0) * 100) % 100 },
      fuel: { max: 100, read: r => known(r.fuel) ? r.fuel : (r.averageKmh || 0) / 1.6 },
      km: { max: 99999, read: r => r.tripKm },
    },

    build(w) {
      const x = w / 2, y = 240, r = 198, reach = 94;
      dials = {
        speed: { x, y, r, from: 0, to: 360, max: 240 },
        eco: { x: x - reach, y, r: 56, from: -140, to: 140, max: 30 },
        cents: { x: x + reach, y, r: 56, from: 0, to: 360, max: 100 },
        fuel: { x, y: y + reach, r: 56, from: -140, to: 140, max: 100 },
      };
      const { speed } = dials;
      const round = v => v === speed.max ? '' : v;
      const note = (id, nx, ny, kind) => text(id, nx, ny, 42, kind) + text(`${id}-label`, nx, ny + 27, 21, `pale ${kind}`);
      const side = Math.max(16, x - 420);
      return `<style>.cronografo { color: #f3f5f4;
            background: radial-gradient(90% 120% at 50% 50%, #26313d, #0f151c 75%); }
          .cronografo text { font-family: Jost, sans-serif; } .cronografo .ink { fill: ${INK}; }
          .cronografo .pale { fill: ${PALE}; } .cronografo .low { fill: ${RED}; }</style>` +
        layer(w, `<defs><radialGradient id="silver"><stop stop-color="#fbfcfb"/><stop offset="1" stop-color="#e1e5e5"/></radialGradient>
            <linearGradient id="steel" x2=".5" y2="1"><stop stop-color="#f7f9fa"/><stop offset=".35" stop-color="#7f8990"/>
              <stop offset=".6" stop-color="#dde2e5"/><stop offset="1" stop-color="#59626a"/></linearGradient></defs>
          <circle cx="${x}" cy="${y}" r="236" fill="url(#steel)"/><circle cx="${x}" cy="${y}" r="228" fill="#14181d"/>
          <circle cx="${x}" cy="${y}" r="${r}" fill="url(#silver)"/>
          ${numerals(speed, 20, 213, 16.5, '', round)}
          ${marks(speed, 2, r - 4, r - 11, 1.2, INK)}${marks(speed, 10, r - 4, r - 18, 2.2, INK)}
          ${marks(speed, 20, r - 4, r - 34, 7, INK)}
          ${text('', x, y - 112, 17, 'ink', 'km/h')}
          ${small(dials.eco, 10, v => v, 'km/l', '')}${small(dials.cents, 25, v => v === 100 ? '' : v, 'cent', '')}
          ${small(dials.fuel, 50, v => '', '', 'crono-fuel')}
          ${text('crono-low', x - 24, y + reach + 24, 13, 'ink')}${text('crono-high', x + 24, y + reach + 24, 13, 'ink')}
          <rect x="${x - 43}" y="${y - 88}" width="86" height="30" rx="3" fill="#15181c"/>
          ${note('crono-euro', side, 116, 'left')}${note('crono-cost', side, 388, 'left')}
          ${note('crono-average', w - side, 116, 'right')}${note('crono-last', w - side, 388, 'right')}`) +
        layer(w, `${drums('crono-km', x + 41, y - 86, 18.5, 5, 1, ['#15181c', '#fff', '#fff', '#15181c'])}
          ${leaf('crono-eco', 44, BLUE)}${leaf('crono-cents', 44, BLUE)}${leaf('crono-fuel-hand', 44, BLUE)}
          <g id="crono-speed"><path fill="${RED}" d="M-1.1 ${-r + 6}h2.2L3 60h-6z"/><circle cy="46" r="9" fill="${RED}"/>
            <circle r="8" fill="${RED}"/><circle r="3" fill="#f3f5f4"/></g>`);
    },

    figures(r) {
      write('crono-euro', `${number(r.tripEuro || 0, 2)} €`);
      write('crono-euro-label', 'spesi');
      const km = cost(r);
      write('crono-cost', number(km.value, 1));
      write('crono-cost-label', km.now ? 'cent/km adesso' : 'cent al km');
      write('crono-average', number(r.average, 1));
      write('crono-average-label', 'km/l in media');
      const [value, label] = known(r.rangeKm) ? [`${number(r.rangeKm)} km`, 'autonomia']
        : [hours(r.tripMinutes || 0), 'ore in marcia'];
      write('crono-last', value);
      write('crono-last-label', label);
      write('crono-fuel', known(r.fuel) ? reserve(r) ? 'riserva' : 'benzina' : 'media');
      write('crono-low', known(r.fuel) ? 'R' : '0');
      write('crono-high', known(r.fuel) ? '1/1' : '160');
      $('crono-fuel').classList.toggle('low', reserve(r));
    },

    draw({ speed, eco, cents, fuel, km }) {
      point('crono-speed', dials.speed, speed);
      point('crono-eco', dials.eco, eco);
      point('crono-cents', dials.cents, cents);
      point('crono-fuel-hand', dials.fuel, fuel);
      roll('crono-km', km * 10, 5);
    },
  });
}
