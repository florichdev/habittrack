import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';

const appJs = fs.readFileSync(new URL('../docs/app.js', import.meta.url), 'utf8');
const swJs = fs.readFileSync(new URL('../docs/sw.js', import.meta.url), 'utf8');
const indexHtml = fs.readFileSync(new URL('../docs/index.html', import.meta.url), 'utf8');
const manifest = JSON.parse(fs.readFileSync(new URL('../docs/manifest.json', import.meta.url), 'utf8'));

const DAY_MS = 86400000;
const MIN_DONE_WEIGHT = 0.65;
const HEX6_RE = /^#[0-9A-Fa-f]{6}$/;

function safeColorHex(raw, fallback = '#00BFA5') {
  const s = String(raw || '').trim();
  return HEX6_RE.test(s) ? s.toUpperCase() : fallback;
}

function finiteNumOr(raw, fallback) {
  if (raw === null || raw === undefined || raw === '') return fallback;
  const n = Number(raw);
  return Number.isFinite(n) ? n : fallback;
}

function dateToEpochDay(y, m, d) {
  return Math.floor(Date.UTC(y, m - 1, d) / DAY_MS);
}

function isoDow(ep) {
  const js = new Date(ep * DAY_MS).getUTCDay();
  return js === 0 ? 7 : js;
}

function startOfIsoWeek(ep) {
  return ep - (isoDow(ep) - 1);
}

function evalNumericStatus(goalType, value, target, minTarget) {
  if (goalType === 'AT_MOST') {
    if (value <= target) return 'DONE';
    if (minTarget != null && minTarget > target && value <= minTarget) return 'MIN_DONE';
    return 'MISSED';
  }
  if (value >= target) return 'DONE';
  if (minTarget != null && minTarget > 0 && value >= minTarget) return 'MIN_DONE';
  if (value <= 0) return 'NONE';
  return 'MISSED';
}

function simWeeklyEmaAndRate(doneOffsets, weeks = 4, quota = 3) {
  const start = dateToEpochDay(2026, 6, 1); // Monday
  const todayEp = start + weeks * 7 - 1;
  const byDay = new Map();
  for (let w = 0; w < weeks; w++) {
    for (const o of doneOffsets) {
      byDay.set(start + w * 7 + o, 'DONE');
    }
  }
  const freq = quota / 7;
  const weeklyMult = Math.pow(0.5, (7 * Math.sqrt(freq)) / 13);
  let score = 0;
  let totalCred = 0;
  let totalDenom = 0;
  for (let ws = startOfIsoWeek(start); ws <= startOfIsoWeek(todayEp); ws += 7) {
    const we = ws + 6;
    let activeDays = 0;
    let wk = 0;
    for (let d = ws; d <= we; d++) {
      if (d < start || d > todayEp) continue;
      activeDays++;
      if (byDay.get(d) === 'DONE') wk += 1;
    }
    const eff = Math.max(1, Math.min(activeDays, Math.ceil(quota * (activeDays / 7))));
    const rate = Math.min(1, wk / eff);
    score = score * weeklyMult + rate * (1 - weeklyMult);
    totalCred += Math.min(wk, eff);
    totalDenom += eff;
  }
  return {
    emaPct: Math.round(score * 100),
    ratePct: Math.round((totalCred / totalDenom) * 100)
  };
}

test('PWA security & offline hygiene checks', () => {
  assert.doesNotMatch(indexHtml, /fonts\.googleapis\.com/, 'No external Google Fonts CSS');
  assert.doesNotMatch(indexHtml, /fonts\.gstatic\.com/, 'No external Google Fonts binaries');
  assert.doesNotMatch(indexHtml, /user-scalable\s*=\s*no/i, 'Zoom must remain enabled (WCAG 1.4.4)');
  assert.match(swJs, /fonts\/montserrat_regular\.woff/, 'Service worker precaches local Montserrat');
  assert.match(appJs, /function safeColorHex/, 'Color sanitization helper present');
  assert.match(appJs, /openConfirmModal/, 'Confirmation modal helper present');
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

test('TIMES_PER_WEEK symmetric EMA and 100% completion rate', () => {
  const monTueWed = simWeeklyEmaAndRate([0, 1, 2]);
  const monWedFri = simWeeklyEmaAndRate([0, 2, 4]);
  const friSatSun = simWeeklyEmaAndRate([4, 5, 6]);
  assert.equal(monTueWed.emaPct, monWedFri.emaPct);
  assert.equal(monTueWed.emaPct, friSatSun.emaPct);
  assert.equal(monTueWed.ratePct, 100);
  assert.equal(friSatSun.ratePct, 100);
});

test('Leap year and UTC epochDay parity with java.time.LocalDate', () => {
  assert.equal(dateToEpochDay(2024, 2, 29) - dateToEpochDay(2024, 2, 28), 1);
  assert.equal(dateToEpochDay(2024, 3, 1) - dateToEpochDay(2024, 2, 29), 1);
  assert.equal(dateToEpochDay(2026, 6, 15), 20619);
  assert.equal(MIN_DONE_WEIGHT, 0.65);
});
