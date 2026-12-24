import { safeColorHex, finiteNumOr, evalNumericStatus, logicalTodayEpoch } from './domain.js';
import { resolveSystemLang } from './i18n.js';

export const STORAGE_KEY = 'habittrack_pwa_state_v1';

export function defaultState() {
  const navLang = typeof navigator !== 'undefined' ? navigator.language : 'en';
  const sysLang = resolveSystemLang(navLang);
  return {
    nextId: 100,
    habits: [],
    entries: [],
    pauses: [],
    skipReasons: sysLang === 'en'
      ? ['Tired', 'Sick', 'Forgot', 'No time']
      : ['Устал', 'Болел', 'Забыл', 'Не было времени'],
    settings: {
      themeMode: 'SYSTEM',
      amoledBlack: false,
      accentHex: '#00BFA5',
      glassIntensity: 0.6,
      uiScale: 1,
      cornerRadius: 24,
      language: sysLang,
      dayCutoffHour: 0,
      viewMode: 'WEEK',
      iosBannerDismissed: false,
      lastBackupEpochDay: null
    }
  };
}

export function loadState() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return defaultState();
    const parsed = JSON.parse(raw);
    const def = defaultState();
    const merged = {
      ...def,
      ...parsed,
      settings: { ...def.settings, ...(parsed.settings || {}) }
    };
    merged.settings.accentHex = safeColorHex(merged.settings.accentHex, '#00BFA5');
    merged.habits = Array.isArray(merged.habits) ? merged.habits.map((h) => ({
      ...h,
      description: String(h.description || '').slice(0, 200),
      colorHex: safeColorHex(h.colorHex, '#00BFA5')
    })) : [];
    merged.entries = Array.isArray(merged.entries) ? merged.entries : [];
    merged.pauses = Array.isArray(merged.pauses) ? merged.pauses : [];
    return merged;
  } catch (_) {
    return defaultState();
  }
}

export let state = loadState();
let storageErrorShown = false;
let toastHandler = () => {};

export function setStorageToastHandler(fn) {
  toastHandler = fn || (() => {});
}

export function replaceState(nextState) {
  state = nextState;
}

export function saveState() {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    storageErrorShown = false;
    return true;
  } catch (_) {
    if (!storageErrorShown) {
      storageErrorShown = true;
      const msg = state.settings.language === 'en'
        ? 'Storage full or unavailable — export a JSON backup!'
        : 'Хранилище заполнено или недоступно — сохраните JSON-бэкап!';
      toastHandler(msg);
    }
    return false;
  }
}

export function upsertEntry(habit, ep, status, value, skipReason, note) {
  let shiftedCreated = false;
  if (ep < habit.createdEpochDay && status !== 'NONE') {
    habit.createdEpochDay = ep;
    shiftedCreated = true;
  }
  const idx = state.entries.findIndex((e) => e.habitId === habit.id && e.epochDay === ep);
  const cleanReason = skipReason && skipReason.trim() ? skipReason.trim() : null;
  const cleanNote = (note || '').trim();
  if (status === 'NONE' && value === 0 && !cleanReason && !cleanNote) {
    if (idx >= 0) state.entries.splice(idx, 1);
  } else {
    const prev = idx >= 0 ? state.entries[idx] : null;
    const obj = {
      habitId: habit.id,
      epochDay: ep,
      status,
      value,
      targetSnapshot: prev ? prev.targetSnapshot : habit.targetValue,
      minTargetSnapshot: prev ? prev.minTargetSnapshot : habit.minTargetValue,
      skipReason: cleanReason,
      note: cleanNote
    };
    if (idx >= 0) state.entries[idx] = obj;
    else state.entries.push(obj);
  }
  saveState();
  return shiftedCreated;
}

export function quickTapDayMutation(habitId, ep) {
  const todayEp = logicalTodayEpoch(state.settings.dayCutoffHour);
  if (ep > todayEp) return false;
  const habit = state.habits.find((h) => h.id === habitId);
  if (!habit) return false;
  const existing = state.entries.find((e) => e.habitId === habitId && e.epochDay === ep);
  if (habit.type === 'BOOLEAN') {
    const nextStatus = existing && existing.status === 'DONE' ? 'NONE' : 'DONE';
    upsertEntry(habit, ep, nextStatus, nextStatus === 'DONE' ? habit.targetValue : 0, null, existing?.note || '');
  } else {
    const nextVal = Math.max(0, (existing?.value || 0) + (habit.stepValue || 1));
    const effTarget = existing ? finiteNumOr(existing.targetSnapshot, habit.targetValue) : habit.targetValue;
    const effMin = existing && existing.minTargetSnapshot !== undefined ? existing.minTargetSnapshot : habit.minTargetValue;
    const status = evalNumericStatus(habit.goalType, nextVal, effTarget, effMin);
    upsertEntry(habit, ep, status, nextVal, (status === 'DONE' || status === 'MIN_DONE') ? null : existing?.skipReason, existing?.note || '');
  }
  return true;
}

export function addStarterTemplateMutation(idx) {
  const isEn = state.settings.language === 'en';
  const todayEp = logicalTodayEpoch(state.settings.dayCutoffHour);
  const templates = [
    { name: isEn ? 'Drink water' : 'Пить воду', description: '', type: 'NUMERIC', goalType: 'AT_LEAST', targetValue: 2000, minTargetValue: 1000, stepValue: 250, unit: isEn ? 'ml' : 'мл', timeOfDay: 'DAY', category: isEn ? 'Health' : 'Здоровье', colorHex: '#0EA5E9' },
    { name: isEn ? 'Read a book' : 'Чтение книги', description: '', type: 'NUMERIC', goalType: 'AT_LEAST', targetValue: 20, minTargetValue: 5, stepValue: 5, unit: isEn ? 'min' : 'мин', timeOfDay: 'EVENING', category: isEn ? 'Study' : 'Учёба', colorHex: '#A855F7', progressionEnabled: true, progressionStep: 5, progressionThreshold: 14 },
    { name: isEn ? 'Outdoor walk' : 'Прогулка на воздухе', description: '', type: 'NUMERIC', goalType: 'AT_LEAST', targetValue: 30, minTargetValue: 10, stepValue: 10, unit: isEn ? 'min' : 'мин', timeOfDay: 'ANYTIME', category: isEn ? 'Health' : 'Здоровье', colorHex: '#00BFA5' },
    { name: isEn ? 'No added sugar' : 'Без сладкого', description: '', type: 'BOOLEAN', goalType: 'AT_MOST', targetValue: 1, minTargetValue: null, minGoalLabel: isEn ? 'Max 1 small treat' : 'Максимум 1 долька', stepValue: 1, unit: '', timeOfDay: 'ANYTIME', category: isEn ? 'Quit' : 'Отказ', colorHex: '#EC4899' }
  ];
  const tpl = templates[idx] || templates[0];
  state.habits.push({
    id: ++state.nextId,
    scheduleType: 'DAILY',
    scheduleParam: 127,
    minGoalLabel: '',
    sortOrder: state.habits.length,
    archived: false,
    createdEpochDay: todayEp,
    progressionEnabled: false,
    progressionStep: 1,
    progressionThreshold: 14,
    progressionBaselineEpochDay: todayEp,
    ...tpl
  });
  saveState();
}
