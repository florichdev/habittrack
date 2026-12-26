import test from 'node:test';
import assert from 'node:assert/strict';
import vm from 'node:vm';
import { readFileSync } from 'node:fs';

test('activation only drops obsolete HabitTrack caches', async () => {
  const handlers = {}, removed = [];
  const scope = 'https://example.org/habittrack/';
  const self = { registration: { scope }, location: new URL(scope),
    addEventListener(name, fn) { handlers[name] = fn; },
    clients: { claim() { assert.deepEqual(removed, ['habittrack-pwa-old']); } } };
  const context = vm.createContext({ self, URL, caches: {
    keys: async () => ['portfolio', 'habittrack-pwa-old', vm.runInContext('CACHE_NAME', context)],
    delete: async key => removed.push(key)
  } });
  vm.runInContext(readFileSync(new URL('../docs/sw.js', import.meta.url), 'utf8'), context);
  let pending;
  handlers.activate({ waitUntil(p) { pending = p; } });
  await pending;
  assert.deepEqual(removed, ['habittrack-pwa-old']);
  handlers.fetch({ request: { method: 'GET', url: 'https://example.org/logo.png' } });
});
