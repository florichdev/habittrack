export const MAX_IMPORT_BYTES = 5 * 1024 * 1024;
export const DAY_MS = 86400000;
export const MIN_DONE_WEIGHT = 0.65;
export const MIN_EPOCH_DAY = 10957; // 2000-01-01
export const MAX_EPOCH_DAY = 54787; // 2120-01-01
export const MAX_LOOKBACK_DAYS = 36500;
export const HEX6_RE = /^#[0-9A-Fa-f]{6}$/;

export const PRESET_COLORS = [
  '#00BFA5', '#0EA5E9', '#6366F1', '#A855F7',
  '#EC4899', '#F97316', '#22C55E', '#EAB308'
];

export function safeColorHex(raw, fallback = '#00BFA5') {
  const s = String(raw || '').trim();
  return HEX6_RE.test(s) ? s.toUpperCase() : fallback;
}

export function finiteNumOr(raw, fallback) {
  if (raw === null || raw === undefined || raw === '') return fallback;
  const n = Number(raw);
  return Number.isFinite(n) ? n : fallback;
}

export function isValidEpochDay(ep) {
  return Number.isInteger(ep) && ep >= MIN_EPOCH_DAY && ep <= MAX_EPOCH_DAY;
}

export function escHtml(s) {
  return String(s || '').replace(/[&<>"']/g, (m) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[m]));
}

// --- Date Helpers (UTC epochDay exact parity with java.time.LocalDate.toEpochDay()) ---
export function dateToEpochDay(y, m, d) {
  return Math.floor(Date.UTC(y, m - 1, d) / DAY_MS);
}

export function epochDayToDateObj(ep) {
  const dt = new Date(ep * DAY_MS);
  return { y: dt.getUTCFullYear(), m: dt.getUTCMonth() + 1, d: dt.getUTCDate(), dt };
}

export function epochDayToIsoDate(ep) {
  return new Date(ep * DAY_MS).toISOString().slice(0, 10);
}

export function isoDateToEpochDay(isoStr, fallback) {
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(String(isoStr || '').trim());
  if (!m) return fallback;
  const ep = dateToEpochDay(Number(m[1]), Number(m[2]), Number(m[3]));
  return isValidEpochDay(ep) ? ep : fallback;
}

export function logicalTodayEpoch(cutoffHour) {
  const now = new Date();
  const d = new Date(now.getFullYear(), now.getMonth(), now.getDate());
  if (now.getHours() < Math.max(0, Math.min(5, cutoffHour || 0))) {
    d.setDate(d.getDate() - 1);
  }
  return dateToEpochDay(d.getFullYear(), d.getMonth() + 1, d.getDate());
}

export function isoDow(ep) {
  // Mon=1 .. Sun=7
  const js = new Date(ep * DAY_MS).getUTCDay();
  return js === 0 ? 7 : js;
}

export function startOfIsoWeek(ep) {
  return ep - (isoDow(ep) - 1);
}

export function fmtCisDate(ep) {
  const { y, m, d } = epochDayToDateObj(ep);
  return `${String(d).padStart(2, '0')}.${String(m).padStart(2, '0')}.${y}`;
}

export function fmtHeroDate(ep, lang) {
  const { dt } = epochDayToDateObj(ep);
  const loc = lang === 'en' ? 'en-US' : 'ru-RU';
  const str = dt.toLocaleDateString(loc, { weekday: 'long', day: 'numeric', month: 'long', timeZone: 'UTC' });
  return str.charAt(0).toUpperCase() + str.slice(1);
}

export function fmtWeekRange(monEp, lang) {
  const loc = lang === 'en' ? 'en-US' : 'ru-RU';
  const a = new Date(monEp * DAY_MS).toLocaleDateString(loc, { day: 'numeric', month: 'short', timeZone: 'UTC' });
  const b = new Date((monEp + 6) * DAY_MS).toLocaleDateString(loc, { day: 'numeric', month: 'short', timeZone: 'UTC' });
  return `${a} – ${b}`;
}

export function fmtNum(v) {
  if (!Number.isFinite(v)) return '0';
  return v % 1 === 0 ? String(Math.round(v)) : v.toFixed(1);
}

// --- Color Utilities ---
export function hexToRgb(hex) {
  const c = String(hex || '').replace('#', '').trim();
  const n = parseInt(c.length === 6 ? c : '00BFA5', 16);
  return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
}

export function argbLongToHex(argb) {
  const rgb = (Number(argb) >>> 0) & 0xFFFFFF;
  return '#' + rgb.toString(16).padStart(6, '0').toUpperCase();
}

export function hexToArgbLong(hex) {
  const [r, g, b] = hexToRgb(hex);
  return (0xFF000000 + (r << 16) + (g << 8) + b);
}

export function contrastText(hex) {
  const [r, g, b] = hexToRgb(hex);
  const lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255;
  return lum > 0.56 ? '#071215' : '#FFFFFF';
}

export function rgbToHsv(r, g, b) {
  r /= 255; g /= 255; b /= 255;
  const max = Math.max(r, g, b), min = Math.min(r, g, b), d = max - min;
  let h = 0;
  if (d !== 0) {
    if (max === r) h = ((g - b) / d + (g < b ? 6 : 0)) * 60;
    else if (max === g) h = ((b - r) / d + 2) * 60;
    else h = ((r - g) / d + 4) * 60;
  }
  return [h, max === 0 ? 0 : d / max, max];
}

export function hsvToHex(h, s, v) {
  const c = v * s;
  const x = c * (1 - Math.abs(((h / 60) % 2) - 1));
  const m = v - c;
  let r = 0, g = 0, b = 0;
  if (h < 60) [r, g, b] = [c, x, 0];
  else if (h < 120) [r, g, b] = [x, c, 0];
  else if (h < 180) [r, g, b] = [0, c, x];
  else if (h < 240) [r, g, b] = [0, x, c];
  else if (h < 300) [r, g, b] = [x, 0, c];
  else [r, g, b] = [c, 0, x];
  const to2 = (u) => Math.round((u + m) * 255).toString(16).padStart(2, '0').toUpperCase();
  return `#${to2(r)}${to2(g)}${to2(b)}`;
}

// --- Domain Math (Exact parity with Kotlin domain/logic) ---
export function isScheduledOn(habit, ep) {
  if (ep < habit.createdEpochDay) return false;
  switch (habit.scheduleType) {
    case 'DAILY': return true;
    case 'WEEKDAYS': {
      const mask = habit.scheduleParam > 0 ? habit.scheduleParam : 127;
      return (mask & (1 << (isoDow(ep) - 1))) !== 0;
    }
    case 'TIMES_PER_WEEK': return true;
    case 'EVERY_N_DAYS': {
      const step = Math.max(2, habit.scheduleParam || 2);
      const diff = ep - habit.createdEpochDay;
      return diff >= 0 && diff % step === 0;
    }
    default: return true;
  }
}

export function scheduledDaysPerWeek(habit) {
  switch (habit.scheduleType) {
    case 'DAILY': return 7;
    case 'WEEKDAYS': {
      let m = (habit.scheduleParam > 0 ? habit.scheduleParam : 127) & 127, cnt = 0;
      while (m) { cnt += m & 1; m >>= 1; }
      return Math.max(1, cnt);
    }
    case 'TIMES_PER_WEEK': return Math.max(1, Math.min(7, habit.scheduleParam || 3));
    case 'EVERY_N_DAYS': return 7 / Math.max(2, habit.scheduleParam || 2);
    default: return 7;
  }
}

export function isCoveredByPause(pauses, habitId, ep) {
  return (pauses || []).some((p) => (p.habitId == null || p.habitId === habitId) && ep >= p.startEpochDay && ep <= p.endEpochDay);
}

export function evalNumericStatus(goalType, value, target, minTarget) {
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

export function resolveDayStatus(habit, ep, entry, pauses = []) {
  if (entry) {
    if (entry.status === 'FROZEN' || entry.status === 'DONE' || entry.status === 'MIN_DONE' || entry.status === 'MISSED') {
      return entry.status;
    }
    if (habit.type === 'NUMERIC' && entry.value > 0) {
      return evalNumericStatus(habit.goalType, entry.value, entry.targetSnapshot ?? habit.targetValue, entry.minTargetSnapshot ?? habit.minTargetValue);
    }
  }
  if (isCoveredByPause(pauses, habit.id, ep)) return 'FROZEN';
  return 'NONE';
}

export function computeHabitStats(habit, entries, pauses, todayEp) {
  const byDay = new Map();
  for (const e of entries) byDay.set(e.epochDay, e);

  let earliest = habit.createdEpochDay;
  for (const ep of byDay.keys()) if (ep < earliest) earliest = ep;
  const boundedEarliest = Math.max(earliest, todayEp - MAX_LOOKBACK_DAYS);

  // 1. Habit Strength EMA (0..100%)
  let score = 0;
  if (boundedEarliest <= todayEp) {
    const simStart = Math.max(boundedEarliest, todayEp - 365);
    const freq = Math.max(0.05, Math.min(1, scheduledDaysPerWeek(habit) / 7));
    const m = Math.pow(0.5, Math.sqrt(freq) / 13);
    if (habit.scheduleType === 'TIMES_PER_WEEK') {
      const quota = Math.max(1, Math.min(7, habit.scheduleParam || 3));
      const weeklyMult = Math.pow(0.5, (7 * Math.sqrt(freq)) / 13);
      const firstWs = startOfIsoWeek(simStart);
      const curWs = startOfIsoWeek(todayEp);
      for (let ws = firstWs; ws <= curWs; ws += 7) {
        const we = ws + 6;
        let activeDays = 0, wk = 0;
        for (let d = ws; d <= we; d++) {
          if (d < simStart || d > todayEp) continue;
          const st = resolveDayStatus(habit, d, byDay.get(d), pauses);
          if (st === 'FROZEN') continue;
          activeDays++;
          if (st === 'DONE') wk += 1;
          else if (st === 'MIN_DONE') wk += MIN_DONE_WEIGHT;
        }
        if (activeDays > 0) {
          let effQuota;
          if (we < todayEp) {
            effQuota = Math.max(1, Math.min(activeDays, Math.ceil(quota * (activeDays / 7))));
          } else {
            const remaining = Math.max(1, Math.min(7, we - Math.max(ws, simStart) + 1));
            const totalInWeek = Math.max(1, Math.min(7, Math.min(we, todayEp) - Math.max(ws, simStart) + 1));
            const frozenCnt = Math.max(0, totalInWeek - activeDays);
            const available = Math.max(activeDays, remaining - frozenCnt);
            effQuota = Math.max(1, Math.min(quota, Math.ceil(quota * (available / 7))));
          }
          const weekRate = Math.max(0, Math.min(1, wk / effQuota));
          if (we < todayEp) {
            score = score * weeklyMult + weekRate * (1 - weeklyMult);
          } else if (wk > 0) {
            const cand = score * weeklyMult + weekRate * (1 - weeklyMult);
            score = wk >= effQuota ? cand : Math.max(score, cand);
          }
        }
      }
    } else {
      for (let d = simStart; d <= todayEp; d++) {
        const st = resolveDayStatus(habit, d, byDay.get(d), pauses);
        if (st === 'DONE') score = score * m + (1 - m);
        else if (st === 'MIN_DONE') score = score * m + MIN_DONE_WEIGHT * (1 - m);
        else if (st === 'FROZEN') {}
        else if (st === 'MISSED' || (isScheduledOn(habit, d) && d < todayEp)) score *= m;
      }
    }
  }
  const scorePct = Math.max(0, Math.min(100, Math.round(score * 100)));

  // 2. Streaks
  let streak = { current: 0, best: 0, inWeeks: habit.scheduleType === 'TIMES_PER_WEEK' };
  if (boundedEarliest <= todayEp) {
    if (habit.scheduleType === 'TIMES_PER_WEEK') {
      const quota = Math.max(1, Math.min(7, habit.scheduleParam || 3));
      const curWs = startOfIsoWeek(todayEp);
      let run = 0, best = 0;
      for (let ws = startOfIsoWeek(boundedEarliest); ws <= curWs; ws += 7) {
        let comp = 0, active = 0, rem = 0;
        for (let d = ws; d <= ws + 6; d++) {
          if (d < boundedEarliest) continue;
          const st = resolveDayStatus(habit, d, byDay.get(d), pauses);
          if (st === 'FROZEN') continue;
          active++;
          if (st === 'DONE' || st === 'MIN_DONE') comp++;
          else if (ws === curWs && d >= todayEp && st !== 'MISSED') rem++;
        }
        if (active === 0) continue;
        const eff = Math.max(1, Math.min(active, Math.ceil(quota * (active / 7))));
        if (comp >= eff) { run++; if (run > best) best = run; }
        else if (ws === curWs) { if (comp + rem < eff) run = 0; }
        else run = 0;
      }
      streak = { current: run, best, inWeeks: true };
    } else {
      let run = 0, best = 0;
      for (let d = boundedEarliest; d <= todayEp; d++) {
        const st = resolveDayStatus(habit, d, byDay.get(d), pauses);
        if (st === 'DONE' || st === 'MIN_DONE') { run++; if (run > best) best = run; }
        else if (st === 'FROZEN') {}
        else if (st === 'MISSED' || (isScheduledOn(habit, d) && d < todayEp)) run = 0;
      }
      streak = { current: run, best, inWeeks: false };
    }
  }

  // 3. Completion rates 7/30/90
  const calcRate = (days) => {
    const start = Math.max(habit.createdEpochDay, todayEp - (days - 1));
    if (start > todayEp) return 0;
    if (habit.scheduleType === 'TIMES_PER_WEEK') {
      const quota = Math.max(1, Math.min(7, habit.scheduleParam || 3));
      const firstWs = startOfIsoWeek(start);
      const curWs = startOfIsoWeek(todayEp);
      let totalCred = 0, totalDenom = 0;
      for (let ws = firstWs; ws <= curWs; ws += 7) {
        const we = ws + 6;
        let activeDays = 0, cred = 0;
        for (let d = Math.max(ws, start); d <= Math.min(we, todayEp); d++) {
          const st = resolveDayStatus(habit, d, byDay.get(d), pauses);
          if (st === 'FROZEN') continue;
          activeDays++;
          if (st === 'DONE') cred += 1;
          else if (st === 'MIN_DONE') cred += MIN_DONE_WEIGHT;
        }
        if (activeDays > 0) {
          const exp = Math.max(1, Math.min(activeDays, Math.ceil(quota * (activeDays / 7))));
          if (we < todayEp || cred > 0) {
            totalCred += Math.min(cred, exp);
            totalDenom += exp;
          }
        }
      }
      return totalDenom === 0 ? 0 : Math.max(0, Math.min(100, Math.round((totalCred / totalDenom) * 100)));
    }
    let cred = 0, den = 0;
    for (let d = start; d <= todayEp; d++) {
      const st = resolveDayStatus(habit, d, byDay.get(d), pauses);
      if (st === 'FROZEN') continue;
      if (st === 'DONE') { cred += 1; den += 1; }
      else if (st === 'MIN_DONE') { cred += MIN_DONE_WEIGHT; den += 1; }
      else if (st === 'MISSED' || (isScheduledOn(habit, d) && d < todayEp)) den += 1;
    }
    return den === 0 ? 0 : Math.max(0, Math.min(100, Math.round((cred / den) * 100)));
  };

  // 4. Totals, weekdays, skip reasons & weekday skip correlation, recent notes feed
  let totalDone = 0, totalMin = 0;
  const frozenDays = new Set();
  const reasonMap = new Map();
  const reasonByDay = new Map();
  for (const e of entries) {
    if (e.status === 'DONE') totalDone++;
    else if (e.status === 'MIN_DONE') totalMin++;
    else if (e.status === 'FROZEN') frozenDays.add(e.epochDay);
    if (e.skipReason && e.skipReason.trim()) {
      const r = e.skipReason.trim();
      reasonMap.set(r, (reasonMap.get(r) || 0) + 1);
      const wd = isoDow(e.epochDay) - 1;
      let arr = reasonByDay.get(r);
      if (!arr) { arr = [0, 0, 0, 0, 0, 0, 0]; reasonByDay.set(r, arr); }
      arr[wd]++;
    }
  }
  for (const p of (pauses || [])) {
    if (p.habitId != null && p.habitId !== habit.id) continue;
    const ps = Math.max(p.startEpochDay, boundedEarliest);
    const pe = Math.min(p.endEpochDay, todayEp);
    if (ps <= pe && (pe - ps) <= 3650) {
      for (let d = ps; d <= pe; d++) frozenDays.add(d);
    }
  }
  const totalFrozen = frozenDays.size;

  const wdDone = Array(7).fill(0), wdTot = Array(7).fill(0);
  const winStart = Math.max(habit.createdEpochDay, todayEp - 89);
  for (let d = winStart; d <= todayEp; d++) {
    const st = resolveDayStatus(habit, d, byDay.get(d), pauses);
    if (st === 'FROZEN') continue;
    const wd = isoDow(d) - 1;
    if (st === 'DONE' || st === 'MIN_DONE') { wdDone[wd]++; wdTot[wd]++; }
    else if (habit.scheduleType !== 'TIMES_PER_WEEK' && isScheduledOn(habit, d) && (d < todayEp || st === 'MISSED')) wdTot[wd]++;
    else if (habit.scheduleType === 'TIMES_PER_WEEK' && st === 'MISSED') wdTot[wd]++;
  }
  const weekdayRates = wdDone.map((v, i) => (wdTot[i] === 0 ? 0 : v / wdTot[i]));
  const skipReasons = [...reasonMap.entries()].sort((a, b) => b[1] - a[1]);
  const skipReasonTopDays = new Map();
  for (const [r, arr] of reasonByDay.entries()) {
    let bestIdx = 0;
    for (let i = 1; i < 7; i++) if (arr[i] > arr[bestIdx]) bestIdx = i;
    if (arr[bestIdx] > 0) skipReasonTopDays.set(r, bestIdx);
  }

  const recentNotes = entries
    .filter((e) => (e.note && e.note.trim()) || (e.skipReason && e.skipReason.trim()))
    .sort((a, b) => b.epochDay - a.epochDay)
    .slice(0, 10);

  // 5. Smart Progression
  let progression = null;
  if (habit.progressionEnabled && habit.type === 'NUMERIC' && habit.progressionStep > 0 && habit.progressionThreshold > 0) {
    const cnt = entries.filter((e) => e.epochDay >= (habit.progressionBaselineEpochDay || habit.createdEpochDay) && e.status === 'DONE').length;
    if (cnt >= habit.progressionThreshold) {
      const nextTarget = habit.goalType === 'AT_MOST'
        ? Math.max(0, habit.targetValue - habit.progressionStep)
        : habit.targetValue + habit.progressionStep;
      if (nextTarget !== habit.targetValue) {
        progression = { habitId: habit.id, habitName: habit.name, currentTarget: habit.targetValue, suggestedTarget: nextTarget, unit: habit.unit || '', count: cnt };
      }
    }
  }

  return {
    scorePct, streak, rate7: calcRate(7), rate30: calcRate(30), rate90: calcRate(90),
    totalDone, totalMin, totalFrozen, weekdayRates, skipReasons, skipReasonTopDays,
    recentNotes, progression, byDay, _reasonByDay: reasonByDay
  };
}

export function computeGlobalStats(activeItems) {
  const rMap = new Map();
  const rByDay = new Map();
  for (const x of activeItems) {
    for (const [r, c] of x.stats.skipReasons) {
      rMap.set(r, (rMap.get(r) || 0) + c);
    }
    for (const [r, arr] of x.stats._reasonByDay.entries()) {
      let cur = rByDay.get(r);
      if (!cur) { cur = [0, 0, 0, 0, 0, 0, 0]; rByDay.set(r, cur); }
      for (let i = 0; i < 7; i++) cur[i] += arr[i];
    }
  }
  const topReasons = [...rMap.entries()].sort((a, b) => b[1] - a[1]);
  const skipReasonTopDays = new Map();
  for (const [r, arr] of rByDay.entries()) {
    let bestIdx = 0;
    for (let i = 1; i < 7; i++) if (arr[i] > arr[bestIdx]) bestIdx = i;
    if (arr[bestIdx] > 0) skipReasonTopDays.set(r, bestIdx);
  }
  return { topReasons, skipReasonTopDays };
}

// --- Android-Compatible JSON Backup, Merge & Excel CSV ---
export function buildBackupPayload(state, exportedAtEpochDay = logicalTodayEpoch(0)) {
  return {
    schemaVersion: 1,
    exportedAtEpochDay,
    habits: state.habits.map((h) => ({
      id: h.id,
      name: h.name,
      description: String(h.description || '').slice(0, 200),
      type: h.type,
      goalType: h.goalType,
      targetValue: h.targetValue,
      minTargetValue: h.minTargetValue,
      minGoalLabel: h.minGoalLabel || '',
      stepValue: h.stepValue || 1,
      unit: h.unit || '',
      scheduleType: h.scheduleType || 'DAILY',
      scheduleParam: h.scheduleParam || 127,
      timeOfDay: h.timeOfDay || 'ANYTIME',
      category: h.category || '',
      colorArgb: hexToArgbLong(h.colorHex || '#00BFA5'),
      sortOrder: h.sortOrder || 0,
      archived: !!h.archived,
      createdEpochDay: h.createdEpochDay,
      ...(h.reminderHour != null ? { reminderHour: h.reminderHour } : {}),
      ...(h.reminderMinute != null ? { reminderMinute: h.reminderMinute } : {}),
      progressionEnabled: !!h.progressionEnabled,
      progressionStep: h.progressionStep || 1,
      progressionThreshold: h.progressionThreshold || 14,
      progressionBaselineEpochDay: h.progressionBaselineEpochDay || h.createdEpochDay
    })),
    entries: state.entries,
    pauses: state.pauses,
    skipReasons: state.skipReasons
  };
}

export function parseBackupPayload(rawJson, todayDef = logicalTodayEpoch(0)) {
  const root = JSON.parse(String(rawJson || ''));
  if (!root || root.schemaVersion !== 1 || !Array.isArray(root.habits)) {
    throw new Error('Invalid schema');
  }
  const idMap = new Map();
  const habits = [];
  let nid = 100;
  for (const h of root.habits) {
    if (!h || !h.name || !String(h.name).trim()) continue;
    const id = ++nid;
    if (h.id != null && !idMap.has(Number(h.id))) idMap.set(Number(h.id), id);
    const rawTarget = finiteNumOr(h.targetValue, 1);
    const rawMin = h.minTargetValue != null ? finiteNumOr(h.minTargetValue, null) : null;
    const rawCreated = Math.trunc(finiteNumOr(h.createdEpochDay, todayDef));
    const safeCreated = isValidEpochDay(rawCreated) ? rawCreated : todayDef;
    const rawBase = Math.trunc(finiteNumOr(h.progressionBaselineEpochDay, safeCreated));
    const safeBase = isValidEpochDay(rawBase) ? rawBase : safeCreated;
    const rawHex = h.colorArgb != null ? argbLongToHex(h.colorArgb) : h.colorHex;
    habits.push({
      id,
      name: String(h.name).trim().slice(0, 100),
      description: String(h.description || '').trim().slice(0, 200),
      type: h.type === 'NUMERIC' ? 'NUMERIC' : 'BOOLEAN',
      goalType: h.goalType === 'AT_MOST' ? 'AT_MOST' : 'AT_LEAST',
      targetValue: rawTarget >= 0 ? rawTarget : 1,
      minTargetValue: rawMin != null && rawMin >= 0 ? rawMin : null,
      minGoalLabel: String(h.minGoalLabel || '').slice(0, 100),
      stepValue: finiteNumOr(h.stepValue, 1) > 0 ? finiteNumOr(h.stepValue, 1) : 1,
      unit: String(h.unit || '').slice(0, 24),
      scheduleType: ['DAILY', 'WEEKDAYS', 'TIMES_PER_WEEK', 'EVERY_N_DAYS'].includes(h.scheduleType) ? h.scheduleType : 'DAILY',
      scheduleParam: Math.max(1, Math.min(365, Math.trunc(finiteNumOr(h.scheduleParam, 127)))),
      timeOfDay: ['MORNING', 'DAY', 'EVENING', 'ANYTIME'].includes(h.timeOfDay) ? h.timeOfDay : 'ANYTIME',
      category: String(h.category || '').slice(0, 32),
      colorHex: safeColorHex(rawHex, '#00BFA5'),
      sortOrder: Math.trunc(finiteNumOr(h.sortOrder, habits.length)),
      archived: !!h.archived,
      createdEpochDay: safeCreated,
      reminderHour: h.reminderHour != null && Number.isFinite(Number(h.reminderHour)) ? Math.max(0, Math.min(23, Math.trunc(Number(h.reminderHour)))) : null,
      reminderMinute: h.reminderMinute != null && Number.isFinite(Number(h.reminderMinute)) ? Math.max(0, Math.min(59, Math.trunc(Number(h.reminderMinute)))) : null,
      progressionEnabled: !!h.progressionEnabled,
      progressionStep: finiteNumOr(h.progressionStep, 1) > 0 ? finiteNumOr(h.progressionStep, 1) : 1,
      progressionThreshold: Math.max(1, Math.min(365, Math.trunc(finiteNumOr(h.progressionThreshold, 14)))),
      progressionBaselineEpochDay: safeBase
    });
  }
  const entries = (root.entries || []).map((e) => {
    if (!e) return null;
    const mapped = idMap.get(Number(e.habitId));
    const ep = Math.trunc(Number(e.epochDay));
    if (!mapped || !isValidEpochDay(ep)) return null;
    const tSnap = finiteNumOr(e.targetSnapshot, 1);
    const mSnap = e.minTargetSnapshot != null ? finiteNumOr(e.minTargetSnapshot, null) : null;
    return {
      habitId: mapped,
      epochDay: ep,
      status: ['NONE', 'DONE', 'MIN_DONE', 'FROZEN', 'MISSED'].includes(e.status) ? e.status : 'NONE',
      value: Math.max(0, finiteNumOr(e.value, 0)),
      targetSnapshot: tSnap >= 0 ? tSnap : 1,
      minTargetSnapshot: mSnap != null && mSnap >= 0 ? mSnap : null,
      skipReason: e.skipReason ? String(e.skipReason).trim().slice(0, 60) || null : null,
      note: String(e.note || '').slice(0, 400)
    };
  }).filter(Boolean);
  const pauses = (root.pauses || []).map((p) => {
    if (!p) return null;
    const mapped = p.habitId != null ? idMap.get(Number(p.habitId)) : null;
    if (p.habitId != null && !mapped) return null;
    const s = Math.trunc(Number(p.startEpochDay));
    const en = Math.trunc(Number(p.endEpochDay));
    if (!isValidEpochDay(s) || !isValidEpochDay(en) || s > en) return null;
    return { id: ++nid, habitId: mapped, startEpochDay: s, endEpochDay: en, reason: String(p.reason || '').slice(0, 80) };
  }).filter(Boolean);
  const skipReasons = Array.isArray(root.skipReasons)
    ? root.skipReasons.map((r) => String(r || '').trim().slice(0, 60)).filter(Boolean)
    : [];
  return { habits, entries, pauses, skipReasons, maxId: nid };
}

function statusMergeRank(status) {
  switch (status) {
    case 'DONE': return 4;
    case 'MIN_DONE': return 3;
    case 'FROZEN': return 2;
    case 'MISSED': return 1;
    default: return 0;
  }
}

/**
 * Pure non-destructive merge matching HabitRepository.mergeJson:
 * deduplicates habits by normalized (name, type), merges entries keeping richer status/notes,
 * unions pauses by (habitId, startEpochDay, endEpochDay) and unions skipReasons.
 */
export function mergeBackupData(currentState, parsed) {
  let nid = Math.max(currentState.nextId || 100, parsed.maxId || 100);
  const habits = currentState.habits.map((h) => ({ ...h }));
  const entries = currentState.entries.map((e) => ({ ...e }));
  const pauses = currentState.pauses.map((p) => ({ ...p }));
  const skipReasons = [...(currentState.skipReasons || [])];

  const existingByKey = new Map();
  let maxSort = -1;
  for (const h of habits) {
    const key = `${h.name.trim().toLowerCase()}|${h.type}`;
    if (!existingByKey.has(key)) existingByKey.set(key, h);
    if ((h.sortOrder || 0) > maxSort) maxSort = h.sortOrder || 0;
  }
  let nextSort = maxSort + 1;
  const idMap = new Map();
  for (const inc of parsed.habits) {
    const key = `${inc.name.trim().toLowerCase()}|${inc.type}`;
    const match = existingByKey.get(key);
    if (match) {
      if (!idMap.has(inc.id)) idMap.set(inc.id, match.id);
      if (!String(match.description || '').trim() && String(inc.description || '').trim()) {
        match.description = inc.description;
      }
      if (inc.createdEpochDay < match.createdEpochDay) {
        match.createdEpochDay = inc.createdEpochDay;
      }
    } else {
      const assignedId = ++nid;
      const cloned = { ...inc, id: assignedId, sortOrder: nextSort++ };
      habits.push(cloned);
      existingByKey.set(key, cloned);
      if (!idMap.has(inc.id)) idMap.set(inc.id, assignedId);
    }
  }

  const entryIndex = new Map();
  entries.forEach((e, i) => entryIndex.set(`${e.habitId}|${e.epochDay}`, i));
  for (const e of parsed.entries) {
    const mappedId = idMap.get(e.habitId);
    if (!mappedId) continue;
    const ek = `${mappedId}|${e.epochDay}`;
    const idx = entryIndex.get(ek);
    if (idx === undefined) {
      entryIndex.set(ek, entries.length);
      entries.push({ ...e, habitId: mappedId });
    } else {
      const local = entries[idx];
      const localRank = statusMergeRank(local.status);
      const incRank = statusMergeRank(e.status);
      const preferIncoming = incRank > localRank || (incRank === localRank && e.value > local.value);
      const winner = preferIncoming ? e : local;
      const mergedNote = (local.note && local.note.trim()) ? local.note : (e.note || '');
      const mergedReason = local.skipReason || e.skipReason || null;
      if (winner !== local || mergedNote !== (local.note || '') || mergedReason !== (local.skipReason || null)) {
        entries[idx] = {
          ...local,
          status: winner.status,
          value: winner.value,
          targetSnapshot: winner.targetSnapshot,
          minTargetSnapshot: winner.minTargetSnapshot != null ? winner.minTargetSnapshot : local.minTargetSnapshot,
          skipReason: mergedReason,
          note: mergedNote
        };
      }
    }
  }

  const pauseKeys = new Set(pauses.map((p) => `${p.habitId ?? 'all'}|${p.startEpochDay}|${p.endEpochDay}`));
  for (const p of parsed.pauses) {
    const mappedId = p.habitId != null ? idMap.get(p.habitId) : null;
    if (p.habitId != null && !mappedId) continue;
    const pk = `${mappedId ?? 'all'}|${p.startEpochDay}|${p.endEpochDay}`;
    if (!pauseKeys.has(pk)) {
      pauseKeys.add(pk);
      pauses.push({ ...p, id: ++nid, habitId: mappedId });
    }
  }

  const reasonSet = new Set(skipReasons);
  for (const r of (parsed.skipReasons || [])) {
    if (!reasonSet.has(r)) {
      reasonSet.add(r);
      skipReasons.push(r);
    }
  }

  return {
    nextState: { ...currentState, nextId: nid + 10, habits, entries, pauses, skipReasons },
    importedCount: parsed.habits.length
  };
}

/**
 * Reorders an active habit up (-1) or down (+1) within its timeOfDay group.
 */
export function reorderHabitInGroup(habits, habitId, direction) {
  const target = habits.find((h) => h.id === habitId);
  if (!target || target.archived) return false;
  const tod = target.timeOfDay || 'ANYTIME';
  const group = habits
    .filter((h) => !h.archived && (h.timeOfDay || 'ANYTIME') === tod)
    .sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
  const idx = group.findIndex((h) => h.id === habitId);
  const swapIdx = idx + direction;
  if (idx < 0 || swapIdx < 0 || swapIdx >= group.length) return false;
  // Ensure strict monotonic distinct sortOrder before swapping so ties don't no-op
  group.forEach((h, i) => { h.sortOrder = i * 10; });
  const a = group[idx], b = group[swapIdx];
  const tmp = a.sortOrder;
  a.sortOrder = b.sortOrder;
  b.sortOrder = tmp;
  return true;
}

export function buildCsvContent(habits, entries) {
  const hMap = new Map(habits.map((h) => [h.id, h]));
  const esc = (raw) => {
    let s = String(raw ?? '').replace(/\r?\n|\r/g, ' ');
    if (s && /^[=+\-@\t\r]/.test(s)) s = "'" + s;
    return /[;",]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
  };
  const lines = ['Date;Habit;Category;Status;Value;Target;MinTarget;Unit;SkipReason;Note'];
  const sorted = [...entries].sort((a, b) => b.epochDay - a.epochDay || a.habitId - b.habitId);
  for (const e of sorted) {
    const h = hMap.get(e.habitId);
    if (!h) continue;
    const iso = epochDayToIsoDate(e.epochDay);
    lines.push([iso, h.name, h.category, e.status, fmtNum(e.value), fmtNum(e.targetSnapshot ?? h.targetValue), e.minTargetSnapshot != null ? fmtNum(e.minTargetSnapshot) : '', h.unit || '', e.skipReason || '', e.note || ''].map(esc).join(';'));
  }
  return '\uFEFF' + lines.join('\r\n');
}
