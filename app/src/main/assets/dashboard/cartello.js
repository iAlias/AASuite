'use strict';
/*
 * An Italian road sign, in the colour of the road: white in town, blue on
 * country roads, green on the motorway. Brown is for places, here the altitude.
 */
{
  const ROADS = [
    { above: 0, ground: '#f4f5f5', ink: '#111' },
    { above: 60, ground: '#0b4da2', ink: '#fff' },
    { above: 95, ground: '#00703c', ink: '#fff' },
  ];
  let road = 0, digits;

  /** Changes back only well below the border, or it would flicker at 60. */
  function paint(kmh) {
    if (known(kmh)) {
      while (road < 2 && kmh > ROADS[road + 1].above) road++;
      while (road > 0 && kmh < ROADS[road].above - 12) road--;
    }
    $('sign').style.fill = ROADS[road].ground;
    $('sheet').style.color = ROADS[road].ink;
  }

  STYLES.push({
    name: 'Cartello',
    ground: '#1b1e20',
    tone: { font: 'Overpass', ink: '#fff', dim: '#c3d6ee', hot: '#ffd23c', face: '#0b4da2' },

    weather: w => [(Math.round(w * .45) + 24) / 2, 78, 34],

    build(w) {
      const split = Math.round(w * .45), list = split + 16, end = w - 42, middle = (split + 24) / 2;
      digits = w < 900 ? 196 : 230;
      const rows = [0, 1, 2, 3].map(i => {
        const y = 86 + i * 76;
        const line = i ? `<line x1="${list}" x2="${end}" y1="${y - 52}" y2="${y - 52}"
          stroke="currentColor" stroke-width="2" opacity=".45"/>` : '';
        return line + text(`row-${i}-label`, list, y, 34, 'left') + text(`row-${i}`, end, y, 46, 'right');
      }).join('');
      const half = (end - list - 16) / 2, fuel = list + half + 16;
      const plate = (id, x, ground, inside) => `<g>
        <rect id="${id}" x="${x}" y="370" width="${half}" height="70" rx="9" fill="${ground}" stroke="#fff" stroke-width="3"/>
        ${inside}</g>`;
      return `<style>.cartello text { font-family: Overpass, sans-serif; }
          .cartello .plate { fill: #fff; } #sign { transition: fill .6s; }</style>` +
        layer(w, `<rect id="sign" x="8" y="8" width="${w - 16}" height="${H - 16}" rx="26"/>
          <rect x="17" y="17" width="${w - 34}" height="${H - 34}" rx="19" fill="none"
            stroke="currentColor" stroke-width="5"/>
          ${text('sign-speed', middle, 252, digits)}${text('', middle, 306, 40, '', 'km/h')}
          <g id="sign-way" transform="translate(${middle - 40} 400)">
            <path id="sign-arrow" fill="currentColor" d="M0 -30L22 4H8V30H-8V4H-22Z"/>
            ${text('sign-compass', 42, 16, 46, 'left')}</g>
          ${rows}
          ${plate('sign-height', list, '#7a3f16', text('sign-metres', list + half / 2, 417, 34, 'plate'))}
          ${plate('sign-fuel', fuel, '#0b4da2', `
            <path id="sign-pump" transform="translate(${fuel + 6} 382) scale(1.8)" fill="#fff" d="${PUMP}"/>
            ${text('sign-range', end - 14, 416, 31, 'plate right')}`)}`);
    },

    figures(r) {
      paint(r.kmh);
      const speed = number(r.kmh);
      write('sign-speed', speed);
      // Three figures need the room of two.
      $('sign-speed').setAttribute('font-size', digits * (speed.length > 2 ? .8 : 1));
      const eco = economy(r);
      [
        ['Spesa', `${number(r.tripEuro || 0, 2)} €`],
        ['Percorsi', `${number(r.tripKm || 0, 1)} km`],
        ['Media', `${number(r.average, 1)} km/l`],
        eco.now ? ['Adesso', `${eco.shown} km/l`] : ['In marcia', `${hours(r.tripMinutes || 0)} ore`],
      ].forEach(([label, value], i) => {
        write(`row-${i}-label`, label);
        write(`row-${i}`, value);
      });
      $('sign-way').style.display = known(r.bearing) ? '' : 'none';
      if (known(r.bearing)) {
        // As on a map, with the north up.
        $('sign-arrow').setAttribute('transform', `rotate(${Math.round(r.bearing)})`);
        write('sign-compass', compass(r.bearing));
      }
      // Without altitude or fuel the plates tell something else, in the sign's own colour.
      const high = known(r.altitude), fuel = known(r.rangeKm) || known(r.fuel);
      $('sign-height').style.opacity = high ? 1 : 0;
      write('sign-metres', high ? `${number(r.altitude)} m` : `${hours(r.tripMinutes || 0)} ore`);
      $('sign-fuel').style.opacity = $('sign-pump').style.opacity = fuel ? 1 : 0;
      write('sign-range', known(r.rangeKm) ? `${number(r.rangeKm)} km`
        : fuel ? `${number(r.fuel)}%` : `${number(cost(r).value, 1)} cent/km`);
      $('sign-metres').classList.toggle('plate', high);
      $('sign-range').classList.toggle('plate', fuel);
    },
  });
}
