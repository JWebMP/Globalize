import test from 'node:test';
import assert from 'node:assert/strict';

const { openFixture, assertCleanLoad, closeBrowser } = await import(process.env.JWEBMP_BROWSER_HARNESS);
const dir = process.env.PLUGIN_DIR;

test.after(closeBrowser);

// The page framework script needs jQuery, which this plugin does not use: the runtime is standalone.
const open = (extra = {}) => openFixture(dir, 'globalize-runtime', { jwScript: false, ...extra });

const MODULES = {
  number: ['numberFormatter', 'numberParser', 'formatNumber', 'parseNumber'],
  date: ['dateFormatter', 'dateParser', 'formatDate', 'parseDate'],
  currency: ['currencyFormatter', 'formatCurrency'],
  message: ['messageFormatter', 'formatMessage'],
  plural: ['plural', 'pluralGenerator'],
  'relative-time': ['relativeTimeFormatter', 'formatRelativeTime'],
  unit: ['unitFormatter', 'formatUnit'],
};

test('all eight runtime scripts load in their declared order and every module extends the Globalize global', async () => {
  const f = await open();
  try {
    assertCleanLoad(f);
    const r = await f.page.evaluate((modules) => ({
      type: typeof window.Globalize,
      scripts: [...document.scripts].map((s) => s.getAttribute('src')).filter(Boolean),
      missing: Object.entries(modules).flatMap(([m, names]) => names.filter((n) => typeof Globalize[n] !== 'function' || typeof Globalize.prototype[n] !== 'function').map((n) => m + ':' + n)),
    }), MODULES);
    assert.equal(r.type, 'function');
    assert.equal(r.scripts.length, 8);
    assert.equal(r.scripts[0], '/node_modules/globalize/dist/globalize-runtime.js', 'the core runtime has to come first');
    assert.deepEqual(r.missing, [], 'a runtime module did not register its API on Globalize and Globalize.prototype');
  } finally { await f.close(); }
});

test('the default locale path: unset, set, read back, replaced and validated', async () => {
  const f = await open();
  try {
    assertCleanLoad(f);
    const r = await f.page.evaluate(() => {
      const out = {};
      out.initial = Globalize.locale();
      out.set = Globalize.locale('en-US');
      out.read = Globalize.locale();
      out.replaced = Globalize.locale('de');
      const codes = {};
      for (const [name, fn] of Object.entries({
        numberLocale: () => Globalize.locale(5),
        noLocale: () => Globalize(),
        badInstanceLocale: () => Globalize({}),
      })) { try { fn(); codes[name] = 'no error'; } catch (e) { codes[name] = e.code; } }
      out.codes = codes;
      out.instance = [Globalize('fr')._locale, new Globalize('pt-BR')._locale, Globalize.locale()];
      return out;
    });
    assert.deepEqual(r, {
      initial: undefined, set: 'en-US', read: 'en-US', replaced: 'de',
      codes: { numberLocale: 'E_INVALID_PAR_TYPE', noLocale: 'E_MISSING_PARAMETER', badInstanceLocale: 'E_INVALID_PAR_TYPE' },
      instance: ['fr', 'pt-BR', 'de'],
    }, 'instances keep their own locale and do not disturb the default');
    assert.deepEqual(f.pageErrors, []);
  } finally { await f.close(); }
});

test('parameters are validated by the runtime before it looks for compiled formatters', async () => {
  const f = await open();
  try {
    assertCleanLoad(f);
    const codes = await f.page.evaluate(() => {
      const g = Globalize('en');
      const attempt = (fn) => { try { fn(); return 'no error'; } catch (e) { return e.code || e.constructor.name; } };
      return {
        missingNumber: attempt(() => g.formatNumber()),
        stringNumber: attempt(() => g.formatNumber('12')),
        missingDate: attempt(() => g.formatDate()),
        parseNonString: attempt(() => g.parseNumber(12)),
      };
    });
    assert.deepEqual(codes, {
      missingNumber: 'E_MISSING_PARAMETER', stringNumber: 'E_INVALID_PAR_TYPE', missingDate: 'E_MISSING_PARAMETER',
      parseNonString: 'E_INVALID_PAR_TYPE',
    });
  } finally { await f.close(); }
});

test('the plugin ships the runtime only: no CLDR loader, so a culture cannot be loaded or formatted in the browser without compiled formatters', async () => {
  const f = await open();
  try {
    assertCleanLoad(f);
    const r = await f.page.evaluate(() => {
      const attempt = (fn) => { try { fn(); return 'no error'; } catch (e) { return e.constructor.name + ':' + (e.code || ''); } };
      return {
        load: typeof Globalize.load,
        cldr: typeof Globalize.cldr,
        // 0.x style API that jQuery UI's spinner calls when its numberFormat/culture options are set
        legacyCulture: typeof Globalize.culture,
        legacyParseFloat: typeof Globalize.parseFloat,
        legacyFormat: typeof Globalize.format,
        formatWithoutCompiledData: attempt(() => Globalize('en').formatNumber(1234.5)),
      };
    });
    assert.deepEqual(r, {
      load: 'undefined', cldr: 'undefined', legacyCulture: 'undefined', legacyParseFloat: 'undefined', legacyFormat: 'undefined',
      formatWithoutCompiledData: 'TypeError:',
    });
  } finally { await f.close(); }
});

test('runtime keys are deterministic per function, locale and options, which is what compiled formatters are looked up by', async () => {
  const f = await open();
  try {
    assertCleanLoad(f);
    const keys = await f.page.evaluate(() => ({
      a: Globalize._runtimeKey('numberFormatter', 'en', [{}]),
      b: Globalize._runtimeKey('numberFormatter', 'en', [{}]),
      otherLocale: Globalize._runtimeKey('numberFormatter', 'de', [{}]),
      otherFn: Globalize._runtimeKey('dateFormatter', 'en', [{}]),
      otherOptions: Globalize._runtimeKey('numberFormatter', 'en', [{ style: 'percent' }]),
    }));
    assert.match(keys.a, /^[ab]\d+$/);
    assert.equal(keys.a, keys.b);
    assert.equal(new Set([keys.a, keys.otherLocale, keys.otherFn, keys.otherOptions]).size, 4);
  } finally { await f.close(); }
});

test('a registered compiled formatter is what the runtime formats with, for the locale it was compiled for only', async () => {
  const f = await open();
  try {
    assertCleanLoad(f);
    const r = await f.page.evaluate(() => {
      // the globalize compiler emits `Globalize[<runtime key>] = <formatter function>` for each locale and option set it was asked for
      const key = Globalize._runtimeKey('numberFormatter', 'en', [{}]);
      Globalize[key] = (value) => 'EN:' + value;
      const attempt = (fn) => { try { return fn(); } catch (e) { return 'threw ' + e.constructor.name; } };
      return {
        compiled: Globalize('en').formatNumber(3),
        viaDefault: (Globalize.locale('en'), Globalize.formatNumber(4)),
        otherLocale: attempt(() => Globalize('de').formatNumber(3)),
      };
    });
    assert.deepEqual(r, { compiled: 'EN:3', viaDefault: 'EN:4', otherLocale: 'threw TypeError' });
  } finally { await f.close(); }
});

test('without the core runtime script the module scripts fail loudly (regression guard for the script order)', async () => {
  const f = await open({
    extraRoutes: { '/node_modules/globalize/dist/globalize-runtime.js': (req, res) => { res.writeHead(404); res.end('gone'); return true; } },
  });
  try {
    assert.ok(f.pageErrors.length >= 7, 'each of the seven module scripts needs the core runtime: ' + JSON.stringify(f.pageErrors));
    assert.equal(await f.page.evaluate(() => typeof window.Globalize), 'undefined');
  } finally { await f.close(); }
});

test('without one module script the others still load and only that API is missing', async () => {
  const f = await open({
    extraRoutes: { '/node_modules/globalize/dist/globalize-runtime/number.js': (req, res) => { res.writeHead(200, { 'content-type': 'text/javascript' }); res.end('/* withheld */'); return true; } },
  });
  try {
    const r = await f.page.evaluate(() => ({ number: typeof Globalize.formatNumber, date: typeof Globalize.formatDate, unit: typeof Globalize.formatUnit }));
    assert.deepEqual(r, { number: 'undefined', date: 'function', unit: 'function' });
  } finally { await f.close(); }
});
