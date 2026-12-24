import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';

import {
  MIN_DONE_WEIGHT,
  safeColorHex,
  finiteNumOr,
  dateToEpochDay,
  evalNumericStatus,
  computeHabitStats,
  buildBackupPayload,
  parseBackupPayload,
  mergeBackupData,
  reorderHabitInGroup
} from '../docs/js/domain.js';
import { translateSkipReason } from '../docs/js/i18n.js';

const swJs = fs.readFileSync(new URL('../docs/sw.js', import.meta.url), 'utf8');
const indexHtml = fs.readFileSync(new URL('../docs/index.html', import.meta.url), 'utf8');
const manifest = JSON.parse(fs.readFileSync(new URL('../docs/manifest.json', import.meta.url), 'utf8'));
const jsFiles = fs.readdirSync(new URL('../docs/js/', import.meta.url)).filter((f) => f.endsWith('.js'));

test('PWA security, offline assets & ES module precache checks', () => {
  assert.doesNotMatch(indexHtml, /fonts\.googleapis\.com/, 'No external Google Fonts CSS');
  assert.doesNotMatch(indexHtml, /fonts\.gstatic\.com/, 'No external Google Fonts binaries');
  assert.doesNotMatch(indexHtml, /user-scalable\s*=\s*no/i, 'Zoom must remain enabled (WCAG 1.4.4)');
  assert.match(indexHtml, /type="module"\s+src="js\/main\.js"/, 'Uses native ES module entrypoint');
  assert.match(swJs, /fonts\/montserrat_regular\.woff/, 'Service worker precaches local Montserrat');
  for (const f of jsFiles) {
    assert.ok(swJs.includes(`./js/${f}`), `Service worker precaches ./js/${f}`);
  }
  assert.equal(manifest.display, 'standalone');
});

test('safeColorHex blocks XSS payloads and preserves valid HEX', () => {
  assert.equal(safeColorHex('#00bfa5'), '#00BFA5');
  assert.equal(safeColorHex('#FF3366'), '#FF3366');
  assert.equal(safeColorHex('"><img src=x onerror=alert(1)>'), '#00BFA5');
  assert.equal(safeColorHex('javascript:alert(1)'), '#00BFA5');
  assert.equal(safeColorHex(''), '#00BFA5');
});

test('finiteNumOr preserves zero and handles empty/null', () => {
  assert.equal(finiteNumOr(0, 1), 0);
  assert.equal(finiteNumOr('0', 1), 0);
  assert.equal(finiteNumOr('', 1), 1);
  assert.equal(finiteNumOr(null, 1), 1);
  assert.equal(finiteNumOr(NaN, 1), 1);
});

test('AT_MOST target=0 evaluates cleanly', () => {
  assert.equal(evalNumericStatus('AT_MOST', 0, 0, null), 'DONE');
  assert.equal(evalNumericStatus('AT_MOST', 1, 0, null), 'MISSED');
  assert.equal(evalNumericStatus('AT_MOST', 1, 0, 1), 'MIN_DONE');
});

test('TIMES_PER_WEEK symmetric EMA and 100% completion rate via real computeHabitStats', () => {
  const start = dateToEpochDay(2026, 6, 1); // Monday
  const todayEp = start + 27; // 4 full weeks
  const habit = {
    id: 20,
    name: 'Gym 3x',
    type: 'BOOLEAN',
    goalType: 'AT_LEAST',
    targetValue: 1,
    minTargetValue: null,
    scheduleType: 'TIMES_PER_WEEK',
    scheduleParam: 3,
    createdEpochDay: start
  };
  const makeEntries = (offsets) => {
    const out = [];
    for (let w = 0; w < 4; w++) {
      for (const o of offsets) {
        out.push({ habitId: 20, epochDay: start + w * 7 + o, status: 'DONE', value: 1 });
      }
    }
    return out;
  };
  const monTueWed = computeHabitStats(habit, makeEntries([0, 1, 2]), [], todayEp);
  const monWedFri = computeHabitStats(habit, makeEntries([0, 2, 4]), [], todayEp);
  const friSatSun = computeHabitStats(habit, makeEntries([4, 5, 6]), [], todayEp);
  assert.equal(monTueWed.scorePct, monWedFri.scorePct);
  assert.equal(monTueWed.scorePct, friSatSun.scorePct);
  assert.equal(monTueWed.rate30, 100);
  assert.equal(friSatSun.rate30, 100);
});

test('PausePeriod days count in totalFrozen and skipReasonTopDays picks dominant weekday', () => {
  const mon = dateToEpochDay(2026, 6, 1); // Monday = 0
  const habit = {
    id: 40,
    name: 'Run',
    type: 'BOOLEAN',
    goalType: 'AT_LEAST',
    targetValue: 1,
    scheduleType: 'DAILY',
    scheduleParam: 127,
    createdEpochDay: mon
  };
  const pauses = [{ id: 1, habitId: 40, startEpochDay: mon + 1, endEpochDay: mon + 3, reason: 'Trip' }];
  const entries = [
    { habitId: 40, epochDay: mon + 4, status: 'MISSED', value: 0, skipReason: 'Устал', note: '' }, // Fri = 4
    { habitId: 40, epochDay: mon + 11, status: 'MISSED', value: 0, skipReason: 'Устал', note: 'Busy evening' }, // Fri = 4
    { habitId: 40, epochDay: mon + 2, status: 'MISSED', value: 0, skipReason: 'Устал', note: '' }, // Wed = 2
    { habitId: 40, epochDay: mon, status: 'MISSED', value: 0, skipReason: 'Забыл', note: '' } // Mon = 0
  ];
  const stats = computeHabitStats(habit, entries, pauses, mon + 14);
  assert.equal(stats.totalFrozen, 3);
  assert.equal(stats.skipReasonTopDays.get('Устал'), 4);
  assert.equal(stats.skipReasonTopDays.get('Забыл'), 0);
  assert.equal(stats.recentNotes.length, 4);
  assert.equal(stats.recentNotes[0].epochDay, mon + 11);
  assert.equal(translateSkipReason('Устал', 'en'), 'Tired');
  assert.equal(translateSkipReason('Forgot', 'ru'), 'Забыл');
});

test('JSON backup preserves description & v1 compatibility, and mergeBackupData stays non-destructive', () => {
  const today = dateToEpochDay(2026, 6, 15);
  const current = {
    nextId: 105,
    habits: [
      { id: 1, name: 'Water', description: '', type: 'NUMERIC', goalType: 'AT_LEAST', targetValue: 2000, createdEpochDay: today, sortOrder: 0, archived: false }
    ],
    entries: [
      { habitId: 1, epochDay: today, status: 'MIN_DONE', value: 1000, targetSnapshot: 2000, minTargetSnapshot: 1000, skipReason: null, note: 'halfway' }
    ],
    pauses: [],
    skipReasons: ['Tired']
  };
  const payload = buildBackupPayload({
    habits: [
      { id: 50, name: 'water ', description: 'Drink 2L daily', type: 'NUMERIC', goalType: 'AT_LEAST', targetValue: 2000, stepValue: 250, unit: 'ml', createdEpochDay: today - 2, sortOrder: 0, colorHex: '#0EA5E9' },
      { id: 51, name: 'Read', description: '15 pages', type: 'BOOLEAN', goalType: 'AT_LEAST', targetValue: 1, createdEpochDay: today, sortOrder: 1, colorHex: '#A855F7' }
    ],
    entries: [
      { habitId: 50, epochDay: today, status: 'DONE', value: 2000, targetSnapshot: 2000, minTargetSnapshot: 1000, skipReason: null, note: '' },
      { habitId: 51, epochDay: today, status: 'DONE', value: 1, targetSnapshot: 1, minTargetSnapshot: null, skipReason: null, note: 'Great chapter' }
    ],
    pauses: [{ id: 1, habitId: null, startEpochDay: today - 5, endEpochDay: today - 4, reason: 'Travel' }],
    skipReasons: ['Sick']
  }, today);

  const parsed = parseBackupPayload(JSON.stringify(payload), today);
  assert.equal(parsed.habits[0].description, 'Drink 2L daily');
  const { nextState, importedCount } = mergeBackupData(current, parsed);
  assert.equal(importedCount, 2);
  assert.equal(nextState.habits.length, 2);
  assert.equal(nextState.habits[0].description, 'Drink 2L daily');
  assert.equal(nextState.habits[0].createdEpochDay, today - 2);
  const mergedWaterToday = nextState.entries.find((e) => e.habitId === 1 && e.epochDay === today);
  assert.equal(mergedWaterToday.status, 'DONE');
  assert.equal(mergedWaterToday.value, 2000);
  assert.equal(mergedWaterToday.note, 'halfway');
  assert.equal(nextState.pauses.length, 1);
  assert.deepEqual(nextState.skipReasons, ['Tired', 'Sick']);
});

test('reorderHabitInGroup swaps adjacent habits within same timeOfDay group', () => {
  const habits = [
    { id: 1, timeOfDay: 'MORNING', sortOrder: 0, archived: false },
    { id: 2, timeOfDay: 'DAY', sortOrder: 1, archived: false },
    { id: 3, timeOfDay: 'MORNING', sortOrder: 2, archived: false }
  ];
  assert.equal(reorderHabitInGroup(habits, 1, -1), false);
  assert.equal(reorderHabitInGroup(habits, 1, 1), true);
  assert.ok(habits[2].sortOrder < habits[0].sortOrder);
});

test('Leap year and UTC epochDay parity with java.time.LocalDate', () => {
  assert.equal(dateToEpochDay(2024, 2, 29) - dateToEpochDay(2024, 2, 28), 1);
  assert.equal(dateToEpochDay(2024, 3, 1) - dateToEpochDay(2024, 2, 29), 1);
  assert.equal(dateToEpochDay(2026, 6, 15), 20619);
  assert.equal(MIN_DONE_WEIGHT, 0.65);
});
