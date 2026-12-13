// What the dashboards say of the weather. Run: node app/src/test/js/dashboard-weather.test.js
'use strict';
const assert = require('assert');
const fs = require('fs');
const path = require('path');
const vm = require('vm');

const script = path.join(__dirname, '../../main/assets/dashboard/common.js');
const context = vm.createContext({ location: { hash: '' }, matchMedia: () => ({ matches: false }) });
vm.runInContext(fs.readFileSync(script, 'utf8'), context);
const weather = r => {
  context.r = r;
  return vm.runInContext('(weather(r) || []).join(", ")', context);
};

assert.strictEqual(weather({ celsius: 21.6, sky: 0 }), '22 °C, sereno');
assert.strictEqual(weather({ celsius: 8, sky: 65 }), '8 °C, pioggia');
assert.strictEqual(weather({ celsius: 8, sky: 99 }), '8 °C, temporale');
assert.strictEqual(weather({ celsius: -0.4, sky: 3, ice: true }), '0 °C, ghiaccio?');
assert.strictEqual(weather({ kmh: 50 }), '');
console.log('ok');
