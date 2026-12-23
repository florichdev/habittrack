(() => {
  'use strict';

  const STORAGE_KEY = 'habittrack_pwa_state_v1';
  const MAX_IMPORT_BYTES = 5 * 1024 * 1024;
  const DAY_MS = 86400000;
  const MIN_DONE_WEIGHT = 0.65;
  const MIN_EPOCH_DAY = 10957; // 2000-01-01
  const MAX_EPOCH_DAY = 54787; // 2120-01-01
  const MAX_LOOKBACK_DAYS = 36500;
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

  function isValidEpochDay(ep) {
    return Number.isInteger(ep) && ep >= MIN_EPOCH_DAY && ep <= MAX_EPOCH_DAY;
  }

  const PRESET_COLORS = [
    '#00BFA5', '#0EA5E9', '#6366F1', '#A855F7',
    '#EC4899', '#F97316', '#22C55E', '#EAB308'
  ];

  const I18N = {
    ru: {
      appTitle: 'Трекер привычек',
      tabToday: 'Привычки',
      tabStats: 'Статистика',
      tabVacation: 'Паузы',
      tabSettings: 'Настройки',
      todayProgress: 'Выполнено сегодня',
      addHabit: 'Новая привычка',
      editHabit: 'Редактировать',
      save: 'Сохранить',
      cancel: 'Отмена',
      delete: 'Удалить',
      archive: 'В архив',
      restore: 'Вернуть',
      week: 'Неделя',
      year: 'Год',
      all: 'Все',
      returnToday: 'Сегодня',
      hint: 'Нажмите на день — отметить · ПКМ или долгое нажатие — минимум, пауза или причина',
      emptyTitle: 'Добавьте первую привычку',
      emptySub: 'Отмечайте выполнение в одно нажатие. Удержание (или правый клик на ПК) открывает мини-цель, паузу и заметку.',
      templatesTitle: 'Быстрые примеры',
      morning: 'Утро',
      day: 'День',
      evening: 'Вечер',
      anytime: 'В любое время',
      weekdays: ['Пн', 'Вт', 'Ср', 'Чт', 'Пт', 'Сб', 'Вс'],
      months: ['Январь', 'Февраль', 'Март', 'Апрель', 'Май', 'Июнь', 'Июль', 'Август', 'Сентябрь', 'Октябрь', 'Ноябрь', 'Декабрь'],
      defaultCats: ['Здоровье', 'Спорт', 'Учёба', 'Режим', 'Отказ'],
      done: 'Выполнено',
      minDone: 'Минимум',
      frozen: 'Пауза',
      missed: 'Пропуск',
      clear: 'Сбросить',
      skipReasons: 'Причина пропуска (1 тап)',
      customReason: 'Своя причина...',
      note: 'Заметка за день',
      value: 'Значение',
      name: 'Название привычки',
      type: 'Формат учёта',
      typeBool: 'Да / Нет',
      typeNum: 'Счётчик (число)',
      goalDir: 'Тип цели',
      atLeast: 'Выполнить (≥ цели)',
      atMost: 'Ограничить / Отказ (≤ лимита)',
      target: 'Основная цель',
      minTarget: 'Мини-цель («без сил»)',
      minLabel: 'Мини-версия (например: 2 минуты)',
      step: 'Шаг +кнопки',
      unit: 'Единица (мл, мин)',
      schedule: 'Повторение (Пн – Вс)',
      schedDaily: 'Каждый день',
      schedWeekdays: 'Дни недели',
      schedTimes: 'N раз в нед.',
      schedEveryN: 'Каждые N дн.',
      timeOfDay: 'Время суток',
      category: 'Категория',
      color: 'Цвет привычки',
      progression: 'Умная прогрессия цели',
      progStep: 'Шаг роста (+)',
      progAfter: 'После N выполнений',
      progBanner: 'Пора повысить цель?',
      progAccept: 'Повысить',
      progDismiss: 'Оставить',
      strength: 'Сила привычки',
      streakCur: 'Текущая серия',
      streakBest: 'Лучшая серия',
      daysShort: 'дн.',
      weeksShort: 'нед.',
      r7: '7 дней',
      r30: '30 дней',
      r90: '90 дней',
      avgStrength: 'Средняя сила',
      activeCount: 'Активных',
      weekdayChart: 'Выполнение по дням недели (Пн – Вс)',
      skipChart: 'Частые причины пропусков',
      noSkip: 'Пропусков с причинами пока нет',
      vacationTitle: 'Отпуск и паузы',
      vacationSub: 'Заморозьте привычки на время болезни или поездки — серии и сила привычки сохранятся.',
      addPause: 'Добавить паузу',
      allHabits: 'Все привычки',
      pauseReason: 'Причина (Отпуск, Болезнь...)',
      pauseStart: 'Начало',
      pauseDays: 'Длительность',
      noPauses: 'Пауз пока нет',
      settingsTitle: 'Настройки',
      appearance: 'Внешний вид и Liquid Glass',
      theme: 'Тема',
      themeSys: 'Системная',
      themeLight: 'Светлая',
      themeDark: 'Тёмная',
      amoled: 'AMOLED чёрный фон (#000000)',
      glass: 'Эффект стекла (Liquid Glass)',
      glassOff: 'Выкл',
      glassLight: 'Лёгкое',
      glassMed: 'Стекло',
      glassMax: 'Макс',
      palette: 'Цветовая палитра',
      customHex: 'Свой цвет / HEX',
      pickColor: 'Выбор цвета',
      uiScale: 'Размер интерфейса',
      scaleSm: 'Компакт',
      scaleMd: 'Обычный',
      scaleLg: 'Крупный',
      corners: 'Скругление карточек',
      cornerSharp: 'Строгие',
      cornerRound: 'Округлые',
      cornerSoft: 'Мягкие',
      langAndCal: 'Язык и календарь',
      language: 'Язык',
      cutoff: 'Сдвиг конца дня',
      cutoffDesc: 'До выбранного часа после полуночи отметки идут за вчерашний день.',
      backupTitle: 'Резервная копия (совместима с Android)',
      exportJson: 'Сохранить бэкап (JSON)',
      importJson: 'Восстановить из JSON',
      exportCsv: 'Экспорт таблицы (CSV / Excel)',
      archived: 'Архив привычек',
      noArchived: 'Архив пуст',
      iosInstall: 'Установите на iPhone: нажмите «Поделиться» (↑) внизу Safari → «На экран „Домой“».',
      backupSaved: 'Бэкап JSON сохранён',
      csvSaved: 'CSV-файл сохранён',
      importedPrefix: 'Восстановлено привычек: ',
      importErr: 'Ошибка чтения файла'
    },
    en: {
      appTitle: 'HabitTrack',
      tabToday: 'Habits',
      tabStats: 'Stats',
      tabVacation: 'Pauses',
      tabSettings: 'Settings',
      todayProgress: 'Completed today',
      addHabit: 'New Habit',
      editHabit: 'Edit Habit',
      save: 'Save',
      cancel: 'Cancel',
      delete: 'Delete',
      archive: 'Archive',
      restore: 'Restore',
      week: 'Week',
      year: 'Year',
      all: 'All',
      returnToday: 'Today',
      hint: 'Click a day to check off · Right-click or long-press for Mini-goal, Freeze, or Note',
      emptyTitle: 'Add your first habit',
      emptySub: 'Tap a day to mark done. Long-press (or right-click on PC) for Mini-goal, Freeze pause, or Note.',
      templatesTitle: 'Starter examples',
      morning: 'Morning',
      day: 'Day',
      evening: 'Evening',
      anytime: 'Anytime',
      weekdays: ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'],
      months: ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'],
      defaultCats: ['Health', 'Fitness', 'Study', 'Routine', 'Quit'],
      done: 'Done',
      minDone: 'Minimum',
      frozen: 'Pause',
      missed: 'Missed',
      clear: 'Clear',
      skipReasons: 'Skip reason (1 tap)',
      customReason: 'Custom reason...',
      note: 'Daily note',
      value: 'Value',
      name: 'Habit name',
      type: 'Tracking format',
      typeBool: 'Yes / No',
      typeNum: 'Counter (number)',
      goalDir: 'Goal type',
      atLeast: 'Build (≥ target)',
      atMost: 'Limit / Quit (≤ limit)',
      target: 'Main target',
      minTarget: 'Mini-goal (low-energy)',
      minLabel: 'Mini version (e.g. 2 min)',
      step: 'Quick +step',
      unit: 'Unit (ml, min)',
      schedule: 'Schedule (Mon – Sun)',
      schedDaily: 'Daily',
      schedWeekdays: 'Weekdays',
      schedTimes: 'N / week',
      schedEveryN: 'Every N days',
      timeOfDay: 'Time of day',
      category: 'Category',
      color: 'Habit color',
      progression: 'Smart target progression',
      progStep: 'Increase (+)',
      progAfter: 'After N completions',
      progBanner: 'Ready to level up?',
      progAccept: 'Level up',
      progDismiss: 'Keep',
      strength: 'Habit strength',
      streakCur: 'Current streak',
      streakBest: 'Best streak',
      daysShort: 'd',
      weeksShort: 'w',
      r7: '7 days',
      r30: '30 days',
      r90: '90 days',
      avgStrength: 'Avg strength',
      activeCount: 'Active',
      weekdayChart: 'Completion by weekday (Mon – Sun)',
      skipChart: 'Top skip reasons',
      noSkip: 'No skip reasons logged yet',
      vacationTitle: 'Vacation & Pauses',
      vacationSub: 'Freeze habits during travel or illness — streaks and Habit Strength stay intact.',
      addPause: 'Add pause',
      allHabits: 'All habits',
      pauseReason: 'Reason (Vacation, Sick...)',
      pauseStart: 'Start date',
      pauseDays: 'Duration',
      noPauses: 'No pauses yet',
      settingsTitle: 'Settings',
      appearance: 'Appearance & Liquid Glass',
      theme: 'Theme',
      themeSys: 'System',
      themeLight: 'Light',
      themeDark: 'Dark',
      amoled: 'AMOLED pure black (#000000)',
      glass: 'Liquid Glass effect',
      glassOff: 'Off',
      glassLight: 'Soft',
      glassMed: 'Glass',
      glassMax: 'Max',
      palette: 'Color palette',
      customHex: 'Custom / HEX',
      pickColor: 'Pick a color',
      uiScale: 'UI size',
      scaleSm: 'Compact',
      scaleMd: 'Normal',
      scaleLg: 'Large',
      corners: 'Card roundness',
      cornerSharp: 'Sharp',
      cornerRound: 'Rounded',
      cornerSoft: 'Soft',
      langAndCal: 'Language & Calendar',
      language: 'Language',
      cutoff: 'Day cutoff hour',
      cutoffDesc: 'Before this hour after midnight, check-ins still count for yesterday.',
      backupTitle: 'Backup & Export (Android compatible)',
      exportJson: 'Save backup (JSON)',
      importJson: 'Restore from JSON',
      exportCsv: 'Export spreadsheet (CSV)',
      archived: 'Archived habits',
      noArchived: 'No archived habits',
      iosInstall: 'Install on iPhone: tap Share (↑) in Safari → Add to Home Screen.',
      backupSaved: 'JSON backup saved',
      csvSaved: 'CSV file saved',
      importedPrefix: 'Habits restored: ',
      importErr: 'Failed to read file'
    }
  };

  // --- Date Helpers (UTC epochDay exact parity with java.time.LocalDate.toEpochDay()) ---
  function dateToEpochDay(y, m, d) {
    return Math.floor(Date.UTC(y, m - 1, d) / DAY_MS);
  }
  function epochDayToDateObj(ep) {
    const dt = new Date(ep * DAY_MS);
    return { y: dt.getUTCFullYear(), m: dt.getUTCMonth() + 1, d: dt.getUTCDate(), dt };
  }
  function logicalTodayEpoch(cutoffHour) {
    const now = new Date();
    const d = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    if (now.getHours() < Math.max(0, Math.min(5, cutoffHour || 0))) {
      d.setDate(d.getDate() - 1);
    }
    return dateToEpochDay(d.getFullYear(), d.getMonth() + 1, d.getDate());
  }
  function isoDow(ep) {
    // Mon=1 .. Sun=7
    const js = new Date(ep * DAY_MS).getUTCDay();
    return js === 0 ? 7 : js;
  }
  function startOfIsoWeek(ep) {
    return ep - (isoDow(ep) - 1);
  }
  function fmtCisDate(ep) {
    const { y, m, d } = epochDayToDateObj(ep);
    return `${String(d).padStart(2, '0')}.${String(m).padStart(2, '0')}.${y}`;
  }
  function fmtHeroDate(ep, lang) {
    const { dt } = epochDayToDateObj(ep);
    const loc = lang === 'en' ? 'en-US' : 'ru-RU';
    const str = dt.toLocaleDateString(loc, { weekday: 'long', day: 'numeric', month: 'long', timeZone: 'UTC' });
    return str.charAt(0).toUpperCase() + str.slice(1);
  }
  function fmtWeekRange(monEp, lang) {
    const loc = lang === 'en' ? 'en-US' : 'ru-RU';
    const a = new Date(monEp * DAY_MS).toLocaleDateString(loc, { day: 'numeric', month: 'short', timeZone: 'UTC' });
    const b = new Date((monEp + 6) * DAY_MS).toLocaleDateString(loc, { day: 'numeric', month: 'short', timeZone: 'UTC' });
    return `${a} – ${b}`;
  }
  function fmtNum(v) {
    if (!Number.isFinite(v)) return '0';
    return v % 1 === 0 ? String(Math.round(v)) : v.toFixed(1);
  }

  // --- Color Utilities ---
  function hexToRgb(hex) {
    const c = hex.replace('#', '').trim();
    const n = parseInt(c.length === 6 ? c : '00BFA5', 16);
    return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
  }
  function argbLongToHex(argb) {
    const rgb = (Number(argb) >>> 0) & 0xFFFFFF;
    return '#' + rgb.toString(16).padStart(6, '0').toUpperCase();
  }
  function hexToArgbLong(hex) {
    const [r, g, b] = hexToRgb(hex);
    return (0xFF000000 + (r << 16) + (g << 8) + b);
  }
  function contrastText(hex) {
    const [r, g, b] = hexToRgb(hex);
    const lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255;
    return lum > 0.56 ? '#071215' : '#FFFFFF';
  }
  function rgbToHsv(r, g, b) {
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
  function hsvToHex(h, s, v) {
    const c = v * s;
    const x = c * (1 - Math.abs(((h / 60) % 2) - 1));
    const m = v - c;
    let r = 0, g = 0, b = 0;
    if (h < 60) [r, g, b] = [c, x, 0];
    else if (h < 120) [r, g, b] = [x, c, 0];
    else if (h < 180) [r, g, b] = [0, c, x];
    else if (h < 240) [r, g, b] = [0, x, c];
    else if (h < 300) [r, g, b] = [x, 0, c];
    else[r, g, b] = [c, 0, x];
    const to2 = (u) => Math.round((u + m) * 255).toString(16).padStart(2, '0').toUpperCase();
    return `#${to2(r)}${to2(g)}${to2(b)}`;
  }

  // --- Persistence ---
  function defaultState() {
    const navLang = (navigator.language || 'en').toLowerCase().slice(0, 2);
    const sysLang = ['ru', 'uk', 'be', 'kk'].includes(navLang) ? 'ru' : 'en';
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

  function loadState() {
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
        colorHex: safeColorHex(h.colorHex, '#00BFA5')
      })) : [];
      merged.entries = Array.isArray(merged.entries) ? merged.entries : [];
      merged.pauses = Array.isArray(merged.pauses) ? merged.pauses : [];
      return merged;
    } catch (_) {
      return defaultState();
    }
  }

  let state = loadState();
  let activeTab = 'TODAY';
  let weekOffset = 0;
  let selectedCategory = null;
  let detailHabitId = null;
  let detailMonthOffset = 0;
  let storageErrorShown = false;
  let lastRenderedTodayEp = logicalTodayEpoch(state.settings.dayCutoffHour);

  function saveState() {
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
        showToast(msg);
      }
      return false;
    }
  }

  function t() {
    return I18N[state.settings.language === 'en' ? 'en' : 'ru'];
  }

  function translateSkipReason(raw) {
    const isEn = state.settings.language === 'en';
    const clean = String(raw || '').trim();
    switch (clean) {
      case 'Устал':
      case 'Tired':
        return isEn ? 'Tired' : 'Устал';
      case 'Болел':
      case 'Sick':
        return isEn ? 'Sick' : 'Болел';
      case 'Забыл':
      case 'Forgot':
        return isEn ? 'Forgot' : 'Забыл';
      case 'Не было времени':
      case 'No time':
        return isEn ? 'No time' : 'Не было времени';
      default:
        return clean;
    }
  }

  // --- Domain Math (Exact parity with Kotlin domain/logic) ---
  function isScheduledOn(habit, ep) {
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

  function scheduledDaysPerWeek(habit) {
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

  function isCoveredByPause(habitId, ep) {
    return state.pauses.some((p) => (p.habitId == null || p.habitId === habitId) && ep >= p.startEpochDay && ep <= p.endEpochDay);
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

  function resolveDayStatus(habit, ep, entry) {
    if (entry) {
      if (entry.status === 'FROZEN' || entry.status === 'DONE' || entry.status === 'MIN_DONE' || entry.status === 'MISSED') {
        return entry.status;
      }
      if (habit.type === 'NUMERIC' && entry.value > 0) {
        return evalNumericStatus(habit.goalType, entry.value, entry.targetSnapshot ?? habit.targetValue, entry.minTargetSnapshot ?? habit.minTargetValue);
      }
    }
    if (isCoveredByPause(habit.id, ep)) return 'FROZEN';
    return 'NONE';
  }

  function computeHabitStats(habit, entries, todayEp) {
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
        // Symmetric weekly EMA (exact parity with HabitScoreCalculator.kt)
        const quota = Math.max(1, Math.min(7, habit.scheduleParam || 3));
        const weeklyMult = Math.pow(0.5, (7 * Math.sqrt(freq)) / 13);
        const firstWs = startOfIsoWeek(simStart);
        const curWs = startOfIsoWeek(todayEp);
        for (let ws = firstWs; ws <= curWs; ws += 7) {
          const we = ws + 6;
          let activeDays = 0, wk = 0;
          for (let d = ws; d <= we; d++) {
            if (d < simStart || d > todayEp) continue;
            const st = resolveDayStatus(habit, d, byDay.get(d));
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
          const st = resolveDayStatus(habit, d, byDay.get(d));
          if (st === 'DONE') score = score * m + (1 - m);
          else if (st === 'MIN_DONE') score = score * m + MIN_DONE_WEIGHT * (1 - m);
          else if (st === 'FROZEN') { }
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
            const st = resolveDayStatus(habit, d, byDay.get(d));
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
          const st = resolveDayStatus(habit, d, byDay.get(d));
          if (st === 'DONE' || st === 'MIN_DONE') { run++; if (run > best) best = run; }
          else if (st === 'FROZEN') { }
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
            const st = resolveDayStatus(habit, d, byDay.get(d));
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
        const st = resolveDayStatus(habit, d, byDay.get(d));
        if (st === 'FROZEN') continue;
        if (st === 'DONE') { cred += 1; den += 1; }
        else if (st === 'MIN_DONE') { cred += MIN_DONE_WEIGHT; den += 1; }
        else if (st === 'MISSED' || (isScheduledOn(habit, d) && d < todayEp)) den += 1;
      }
      return den === 0 ? 0 : Math.max(0, Math.min(100, Math.round((cred / den) * 100)));
    };

    // 4. Totals, weekdays, skip reasons
    let totalDone = 0, totalMin = 0;
    const frozenDays = new Set();
    const reasonMap = new Map();
    for (const e of entries) {
      if (e.status === 'DONE') totalDone++;
      else if (e.status === 'MIN_DONE') totalMin++;
      else if (e.status === 'FROZEN') frozenDays.add(e.epochDay);
      if (e.skipReason && e.skipReason.trim()) {
        const r = e.skipReason.trim();
        reasonMap.set(r, (reasonMap.get(r) || 0) + 1);
      }
    }
    for (const p of state.pauses) {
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
      const st = resolveDayStatus(habit, d, byDay.get(d));
      if (st === 'FROZEN') continue;
      const wd = isoDow(d) - 1;
      if (st === 'DONE' || st === 'MIN_DONE') { wdDone[wd]++; wdTot[wd]++; }
      else if (habit.scheduleType !== 'TIMES_PER_WEEK' && isScheduledOn(habit, d) && (d < todayEp || st === 'MISSED')) wdTot[wd]++;
      else if (habit.scheduleType === 'TIMES_PER_WEEK' && st === 'MISSED') wdTot[wd]++;
    }
    const weekdayRates = wdDone.map((v, i) => (wdTot[i] === 0 ? 0 : v / wdTot[i]));
    const skipReasons = [...reasonMap.entries()].sort((a, b) => b[1] - a[1]);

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
      totalDone, totalMin, totalFrozen, weekdayRates, skipReasons, progression, byDay
    };
  }

  // --- Data Mutations ---
  function quickTapDay(habitId, ep) {
    const todayEp = logicalTodayEpoch(state.settings.dayCutoffHour);
    if (ep > todayEp) return;
    const habit = state.habits.find((h) => h.id === habitId);
    if (!habit) return;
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
    render();
  }

  function upsertEntry(habit, ep, status, value, skipReason, note) {
    if (ep < habit.createdEpochDay && status !== 'NONE') {
      habit.createdEpochDay = ep;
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
  }

  function addStarterTemplate(idx) {
    const isEn = state.settings.language === 'en';
    const todayEp = logicalTodayEpoch(state.settings.dayCutoffHour);
    const templates = [
      { name: isEn ? 'Drink water' : 'Пить воду', type: 'NUMERIC', goalType: 'AT_LEAST', targetValue: 2000, minTargetValue: 1000, stepValue: 250, unit: isEn ? 'ml' : 'мл', timeOfDay: 'DAY', category: isEn ? 'Health' : 'Здоровье', colorHex: '#0EA5E9' },
      { name: isEn ? 'Read a book' : 'Чтение книги', type: 'NUMERIC', goalType: 'AT_LEAST', targetValue: 20, minTargetValue: 5, stepValue: 5, unit: isEn ? 'min' : 'мин', timeOfDay: 'EVENING', category: isEn ? 'Study' : 'Учёба', colorHex: '#A855F7', progressionEnabled: true, progressionStep: 5, progressionThreshold: 14 },
      { name: isEn ? 'Outdoor walk' : 'Прогулка на воздухе', type: 'NUMERIC', goalType: 'AT_LEAST', targetValue: 30, minTargetValue: 10, stepValue: 10, unit: isEn ? 'min' : 'мин', timeOfDay: 'ANYTIME', category: isEn ? 'Health' : 'Здоровье', colorHex: '#00BFA5' },
      { name: isEn ? 'No added sugar' : 'Без сладкого', type: 'BOOLEAN', goalType: 'AT_MOST', targetValue: 1, minTargetValue: null, minGoalLabel: isEn ? 'Max 1 small treat' : 'Максимум 1 долька', stepValue: 1, unit: '', timeOfDay: 'ANYTIME', category: isEn ? 'Quit' : 'Отказ', colorHex: '#EC4899' }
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
    render();
  }

  // --- Android-Compatible JSON Backup & Excel CSV ---
  function exportBackupJson() {
    const payload = {
      schemaVersion: 1,
      exportedAtEpochDay: logicalTodayEpoch(0),
      habits: state.habits.map((h) => ({
        id: h.id,
        name: h.name,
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
    state.settings.lastBackupEpochDay = logicalTodayEpoch(state.settings.dayCutoffHour);
    saveState();
    downloadText(`habittrack_backup_${new Date().toISOString().slice(0, 10)}.json`, JSON.stringify(payload, null, 2), 'application/json');
    showToast(t().backupSaved);
  }

  function importBackupJson(file) {
    if (!file || file.size > MAX_IMPORT_BYTES) {
      showToast(t().importErr);
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      try {
        const root = JSON.parse(String(reader.result || ''));
        if (!root || root.schemaVersion !== 1 || !Array.isArray(root.habits)) throw new Error('Invalid schema');
        const idMap = new Map();
        const newHabits = [];
        let nid = 100;
        const todayDef = logicalTodayEpoch(0);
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
          newHabits.push({
            id,
            name: String(h.name).trim().slice(0, 100),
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
            sortOrder: Math.trunc(finiteNumOr(h.sortOrder, newHabits.length)),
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
        const newEntries = (root.entries || []).map((e) => {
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
        const newPauses = (root.pauses || []).map((p) => {
          if (!p) return null;
          const mapped = p.habitId != null ? idMap.get(Number(p.habitId)) : null;
          if (p.habitId != null && !mapped) return null;
          const s = Math.trunc(Number(p.startEpochDay));
          const en = Math.trunc(Number(p.endEpochDay));
          if (!isValidEpochDay(s) || !isValidEpochDay(en) || s > en) return null;
          return { id: ++nid, habitId: mapped, startEpochDay: s, endEpochDay: en, reason: String(p.reason || '').slice(0, 80) };
        }).filter(Boolean);

        const isEn = state.settings.language === 'en';
        const title = isEn ? 'Restore backup?' : 'Восстановить из бэкапа?';
        const msg = newHabits.length === 0
          ? (isEn ? 'This file contains 0 habits. Restoring will erase all current data.' : 'В этом файле 0 привычек. Восстановление удалит все текущие данные.')
          : (isEn
            ? `Current data will be replaced with: ${newHabits.length} habits, ${newEntries.length} entries, ${newPauses.length} pauses.`
            : `Текущие данные будут заменены: привычек — ${newHabits.length}, записей — ${newEntries.length}, пауз — ${newPauses.length}.`);
        openConfirmModal(title, msg, isEn ? 'Replace' : 'Заменить', () => {
          state.nextId = nid + 10;
          state.habits = newHabits;
          state.entries = newEntries;
          state.pauses = newPauses;
          if (Array.isArray(root.skipReasons) && root.skipReasons.length) {
            state.skipReasons = root.skipReasons.map((r) => String(r || '').trim().slice(0, 60)).filter(Boolean);
          }
          saveState();
          render();
          showToast(`${t().importedPrefix}${newHabits.length}`);
        });
      } catch (_) {
        showToast(t().importErr);
      }
    };
    reader.readAsText(file);
  }

  function openConfirmModal(title, message, confirmLabel, onConfirm, isDanger = false) {
    const tr = t();
    openModal(`
      <div class="modal-head">
        <h3 class="modal-title">${escHtml(title)}</h3>
        <button type="button" class="icon-btn" id="cfClose">×</button>
      </div>
      <p style="margin:0 0 18px;font-size:13.5px;color:var(--muted);line-height:1.5;">${escHtml(message)}</p>
      <div style="display:flex;gap:8px;">
        <button type="button" class="btn-outline full-w" id="cfCancel">${tr.cancel}</button>
        <button type="button" class="${isDanger ? 'btn-danger' : 'btn-primary'} full-w" id="cfOk">${escHtml(confirmLabel)}</button>
      </div>
    `, (sheet) => {
      sheet.querySelector('#cfClose').onclick = closeModal;
      sheet.querySelector('#cfCancel').onclick = closeModal;
      sheet.querySelector('#cfOk').onclick = () => { closeModal(); onConfirm(); };
    });
  }

  function exportCsv() {
    const hMap = new Map(state.habits.map((h) => [h.id, h]));
    const esc = (raw) => {
      let s = String(raw ?? '').replace(/\r?\n|\r/g, ' ');
      if (s && /^[=+\-@\t\r]/.test(s)) s = "'" + s;
      return /[;",]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
    };
    const lines = ['Date;Habit;Category;Status;Value;Target;MinTarget;Unit;SkipReason;Note'];
    const sorted = [...state.entries].sort((a, b) => b.epochDay - a.epochDay || a.habitId - b.habitId);
    for (const e of sorted) {
      const h = hMap.get(e.habitId);
      if (!h) continue;
      const iso = new Date(e.epochDay * DAY_MS).toISOString().slice(0, 10);
      lines.push([iso, h.name, h.category, e.status, fmtNum(e.value), fmtNum(e.targetSnapshot ?? h.targetValue), e.minTargetSnapshot != null ? fmtNum(e.minTargetSnapshot) : '', h.unit || '', e.skipReason || '', e.note || ''].map(esc).join(';'));
    }
    downloadText(`habittrack_history_${new Date().toISOString().slice(0, 10)}.csv`, '\uFEFF' + lines.join('\r\n'), 'text/csv;charset=utf-8');
    showToast(t().csvSaved);
  }

  function downloadText(filename, content, mime) {
    const blob = new Blob([content], { type: mime });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url; a.download = filename;
    document.body.appendChild(a); a.click(); a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }

  // --- Theme & Liquid Glass Application ---
  function applyTheme() {
    const s = state.settings;
    const sysDark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
    const isDark = s.themeMode === 'DARK' || (s.themeMode === 'SYSTEM' && sysDark);
    const root = document.documentElement;
    root.setAttribute('data-theme', isDark ? 'dark' : 'light');
    root.setAttribute('data-amoled', s.amoledBlack ? 'true' : 'false');

    const [r, g, b] = hexToRgb(s.accentHex || '#00BFA5');
    root.style.setProperty('--accent', s.accentHex || '#00BFA5');
    root.style.setProperty('--accent-rgb', `${r}, ${g}, ${b}`);
    root.style.setProperty('--accent-on', contrastText(s.accentHex || '#00BFA5'));
    root.style.setProperty('--accent-soft', `rgba(${r}, ${g}, ${b}, ${isDark ? 0.22 : 0.16})`);
    root.style.setProperty('--glass', String(s.glassIntensity ?? 0.6));
    root.style.setProperty('--scale', String(s.uiScale || 1));
    root.style.setProperty('--radius', `${s.cornerRadius || 24}px`);
    root.style.setProperty('--bubble-radius', `${Math.max(8, Math.round((s.cornerRadius || 24) * 0.5))}px`);

    const meta = document.getElementById('metaThemeColor');
    if (meta) meta.setAttribute('content', isDark ? (s.amoledBlack ? '#000000' : '#0B1016') : '#EAF1F7');
  }

  let toastTimer = null;
  function showToast(msg) {
    const el = document.getElementById('toast');
    el.textContent = msg;
    el.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { el.hidden = true; }, 2600);
  }

  // --- Modal Helpers (with focus trap & focus restoration for a11y) ---
  let lastFocusedEl = null;
  function openModal(html, setupFn) {
    const bd = document.getElementById('modalBackdrop');
    const sheet = document.getElementById('modalSheet');
    if (bd.hidden) {
      lastFocusedEl = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    }
    sheet.innerHTML = html;
    sheet.setAttribute('tabindex', '-1');
    bd.hidden = false;
    if (setupFn) setupFn(sheet);
    const focusables = sheet.querySelectorAll('button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])');
    if (focusables.length) focusables[0].focus({ preventScroll: true });
    else sheet.focus({ preventScroll: true });
  }
  function closeModal() {
    const bd = document.getElementById('modalBackdrop');
    if (bd.hidden) return;
    bd.hidden = true;
    document.getElementById('modalSheet').innerHTML = '';
    if (lastFocusedEl && typeof lastFocusedEl.focus === 'function') {
      lastFocusedEl.focus({ preventScroll: true });
    }
    lastFocusedEl = null;
  }

  // --- Interactive 2D HSV + #HEX Color Picker Modal ---
  function openColorPickerModal(initialHex, onConfirm) {
    const tr = t();
    const [r, g, b] = hexToRgb(initialHex);
    let [hue, sat, val] = rgbToHsv(r, g, b);
    let currentHex = initialHex.toUpperCase();

    openModal(`
      <div class="modal-head">
        <h3 class="modal-title">${tr.pickColor}</h3>
        <button type="button" class="icon-btn" id="cpClose">×</button>
      </div>
      <canvas class="sv-canvas" id="svCanvas" width="320" height="165"></canvas>
      <canvas class="hue-canvas" id="hueCanvas" width="320" height="26"></canvas>
      <div style="display:flex;align-items:center;gap:12px;margin-bottom:12px;">
        <div id="cpPreview" style="width:48px;height:48px;border-radius:15px;border:1.5px solid var(--glass-rim);flex-shrink:0;background:${currentHex}"></div>
        <input type="text" class="input" id="cpHexInput" value="${currentHex}" maxlength="7" style="font-family:monospace;font-weight:700;text-transform:uppercase;" />
      </div>
      <div class="swatch-row" id="cpPresets"></div>
      <div style="display:flex;gap:8px;margin-top:14px;">
        <button type="button" class="btn-outline full-w" id="cpCancel">${tr.cancel}</button>
        <button type="button" class="btn-primary full-w" id="cpSave">${tr.save}</button>
      </div>
    `, (sheet) => {
      const svC = sheet.querySelector('#svCanvas');
      const hueC = sheet.querySelector('#hueCanvas');
      const prev = sheet.querySelector('#cpPreview');
      const hexInp = sheet.querySelector('#cpHexInput');
      const presetsEl = sheet.querySelector('#cpPresets');

      function drawHue() {
        const ctx = hueC.getContext('2d');
        const grad = ctx.createLinearGradient(0, 0, hueC.width, 0);
        ['#FF0000', '#FFFF00', '#00FF00', '#00FFFF', '#0000FF', '#FF00FF', '#FF0000'].forEach((c, i) => grad.addColorStop(i / 6, c));
        ctx.fillStyle = grad; ctx.fillRect(0, 0, hueC.width, hueC.height);
        const x = (hue / 360) * hueC.width;
        ctx.beginPath(); ctx.arc(x, hueC.height / 2, 10, 0, Math.PI * 2);
        ctx.fillStyle = '#FFFFFF'; ctx.fill();
        ctx.strokeStyle = 'rgba(0,0,0,0.4)'; ctx.lineWidth = 2; ctx.stroke();
      }

      function drawSV() {
        const ctx = svC.getContext('2d');
        const pure = hsvToHex(hue, 1, 1);
        const g1 = ctx.createLinearGradient(0, 0, svC.width, 0);
        g1.addColorStop(0, '#FFFFFF'); g1.addColorStop(1, pure);
        ctx.fillStyle = g1; ctx.fillRect(0, 0, svC.width, svC.height);
        const g2 = ctx.createLinearGradient(0, 0, 0, svC.height);
        g2.addColorStop(0, 'rgba(0,0,0,0)'); g2.addColorStop(1, '#000000');
        ctx.fillStyle = g2; ctx.fillRect(0, 0, svC.width, svC.height);
        const x = sat * svC.width, y = (1 - val) * svC.height;
        ctx.beginPath(); ctx.arc(x, y, 10, 0, Math.PI * 2);
        ctx.strokeStyle = 'rgba(0,0,0,0.5)'; ctx.lineWidth = 3; ctx.stroke();
        ctx.beginPath(); ctx.arc(x, y, 8, 0, Math.PI * 2);
        ctx.strokeStyle = '#FFFFFF'; ctx.lineWidth = 2.5; ctx.stroke();
      }

      function syncUI() {
        currentHex = hsvToHex(hue, sat, val);
        prev.style.background = currentHex;
        hexInp.value = currentHex;
        drawHue(); drawSV();
      }

      function bindDrag(canvas, onPoint) {
        let down = false;
        const handle = (ev) => {
          const rect = canvas.getBoundingClientRect();
          const pt = ev.touches ? ev.touches[0] : ev;
          const nx = Math.max(0, Math.min(1, (pt.clientX - rect.left) / rect.width));
          const ny = Math.max(0, Math.min(1, (pt.clientY - rect.top) / rect.height));
          onPoint(nx, ny);
        };
        canvas.addEventListener('pointerdown', (e) => { down = true; canvas.setPointerCapture(e.pointerId); handle(e); });
        canvas.addEventListener('pointermove', (e) => { if (down) handle(e); });
        canvas.addEventListener('pointerup', () => { down = false; });
      }

      bindDrag(svC, (nx, ny) => { sat = nx; val = 1 - ny; syncUI(); });
      bindDrag(hueC, (nx) => { hue = nx * 360; syncUI(); });

      hexInp.addEventListener('input', () => {
        const clean = hexInp.value.toUpperCase().replace(/[^0-9A-F#]/g, '');
        const hex6 = clean.replace('#', '');
        if (hex6.length === 6) {
          const [rr, gg, bb] = hexToRgb(hex6);
          [hue, sat, val] = rgbToHsv(rr, gg, bb);
          currentHex = '#' + hex6;
          prev.style.background = currentHex;
          drawHue(); drawSV();
        }
      });

      PRESET_COLORS.forEach((p) => {
        const btn = document.createElement('button');
        btn.type = 'button'; btn.className = 'swatch'; btn.style.background = p;
        btn.addEventListener('click', () => {
          const [rr, gg, bb] = hexToRgb(p);
          [hue, sat, val] = rgbToHsv(rr, gg, bb);
          syncUI();
        });
        presetsEl.appendChild(btn);
      });

      sheet.querySelector('#cpClose').onclick = closeModal;
      sheet.querySelector('#cpCancel').onclick = closeModal;
      sheet.querySelector('#cpSave').onclick = () => { closeModal(); onConfirm(currentHex); };
      syncUI();
    });
  }

  // --- Day Action Modal (Mini-Goal, Freeze, Skip Reasons, Note) ---
  function openDayActionModal(habit, ep) {
    const tr = t();
    const existing = state.entries.find((e) => e.habitId === habit.id && e.epochDay === ep);
    let selStatus = resolveDayStatus(habit, ep, existing);
    let selReason = existing?.skipReason || null;
    let valNum = existing?.value || 0;

    openModal(`
      <div class="modal-head">
        <div>
          <h3 class="modal-title">${escHtml(habit.name)}</h3>
          <div class="habit-sub">${fmtHeroDate(ep, state.settings.language)} · ${fmtCisDate(ep)}</div>
        </div>
        <button type="button" class="chip" id="daClear">${tr.clear}</button>
      </div>
      <div class="chip-row" id="daStatuses" style="margin-bottom:12px;"></div>
      ${habit.type === 'NUMERIC' ? `
        <div class="field">
          <label>${tr.value} ${habit.unit ? `(${escHtml(habit.unit)})` : ''}</label>
          <div style="display:flex;gap:8px;align-items:center;">
            <button type="button" class="btn-outline" id="daMinus">-${fmtNum(habit.stepValue)}</button>
            <input type="number" step="any" class="input" id="daVal" value="${valNum || ''}" style="text-align:center;" />
            <button type="button" class="btn-outline" id="daPlus">+${fmtNum(habit.stepValue)}</button>
          </div>
        </div>
      ` : ''}
      <div class="field">
        <label>${tr.skipReasons}</label>
        <div class="chip-row" id="daReasons" style="margin-bottom:8px;"></div>
        <div style="display:flex;gap:8px;">
          <input type="text" class="input" id="daNewReason" placeholder="${tr.customReason}" maxlength="50" />
          <button type="button" class="btn-tonal" id="daAddReason">+</button>
        </div>
      </div>
      <div class="field">
        <label>${tr.note}</label>
        <input type="text" class="input" id="daNote" value="${escHtml(existing?.note || '')}" maxlength="300" />
      </div>
      <div style="display:flex;gap:8px;margin-top:12px;">
        <button type="button" class="btn-outline full-w" id="daCancel">${tr.cancel}</button>
        <button type="button" class="btn-primary full-w" id="daSave">${tr.save}</button>
      </div>
    `, (sheet) => {
      const stWrap = sheet.querySelector('#daStatuses');
      const rsWrap = sheet.querySelector('#daReasons');
      const valInp = sheet.querySelector('#daVal');

      function renderChips() {
        stWrap.innerHTML = '';
        const effTarget = existing ? finiteNumOr(existing.targetSnapshot, habit.targetValue) : habit.targetValue;
        const effMin = existing && existing.minTargetSnapshot !== undefined ? existing.minTargetSnapshot : habit.minTargetValue;
        const minHint = habit.minGoalLabel || (effMin != null ? fmtNum(effMin) : '');
        [
          ['DONE', tr.done],
          ['MIN_DONE', minHint ? `${tr.minDone} (${minHint})` : tr.minDone],
          ['FROZEN', tr.frozen],
          ['MISSED', tr.missed]
        ].forEach(([code, lbl]) => {
          const b = document.createElement('button');
          b.type = 'button';
          b.className = 'chip' + (selStatus === code ? ' active' : '');
          b.textContent = lbl;
          b.onclick = () => {
            selStatus = code;
            if (code !== 'MISSED') selReason = null;
            if (valInp && code === 'DONE') valInp.value = String(effTarget);
            if (valInp && code === 'MIN_DONE' && effMin != null) valInp.value = String(effMin);
            renderChips();
          };
          stWrap.appendChild(b);
        });

        rsWrap.innerHTML = '';
        state.skipReasons.forEach((r) => {
          const b = document.createElement('button');
          b.type = 'button';
          b.className = 'chip' + (selReason === r ? ' active' : '');
          b.textContent = translateSkipReason(r);
          b.onclick = () => {
            if (selReason === r) selReason = null;
            else { selReason = r; if (selStatus !== 'FROZEN') selStatus = 'MISSED'; }
            renderChips();
          };
          rsWrap.appendChild(b);
        });
      }

      if (valInp) {
        sheet.querySelector('#daMinus').onclick = () => { valInp.value = fmtNum(Math.max(0, (parseFloat(valInp.value) || 0) - habit.stepValue)); };
        sheet.querySelector('#daPlus').onclick = () => { valInp.value = fmtNum((parseFloat(valInp.value) || 0) + habit.stepValue); };
      }

      sheet.querySelector('#daAddReason').onclick = () => {
        const v = sheet.querySelector('#daNewReason').value.trim();
        if (!v) return;
        if (!state.skipReasons.includes(v)) state.skipReasons.push(v);
        selReason = v;
        if (selStatus !== 'FROZEN') selStatus = 'MISSED';
        sheet.querySelector('#daNewReason').value = '';
        saveState();
        renderChips();
      };

      sheet.querySelector('#daClear').onclick = () => {
        upsertEntry(habit, ep, 'NONE', 0, null, '');
        closeModal(); render();
      };
      sheet.querySelector('#daCancel').onclick = closeModal;
      sheet.querySelector('#daSave').onclick = () => {
        let finalVal = 0;
        let finalStatus = selStatus;
        const effTarget = existing ? finiteNumOr(existing.targetSnapshot, habit.targetValue) : habit.targetValue;
        const effMin = existing && existing.minTargetSnapshot !== undefined ? existing.minTargetSnapshot : habit.minTargetValue;
        if (habit.type === 'NUMERIC' && valInp) {
          const rawStr = valInp.value.trim();
          const parsed = rawStr === '' ? NaN : parseFloat(rawStr);
          if (selStatus === 'NONE') {
            finalVal = 0;
          } else if (Number.isFinite(parsed)) {
            finalVal = Math.max(0, parsed);
            if (selStatus !== 'FROZEN' && selStatus !== 'MISSED') {
              finalStatus = evalNumericStatus(habit.goalType, finalVal, effTarget, effMin);
            }
          } else if (selStatus === 'DONE') {
            finalVal = effTarget;
          } else if (selStatus === 'MIN_DONE') {
            finalVal = effMin != null ? effMin : effTarget;
          }
        } else {
          finalVal = selStatus === 'DONE' ? habit.targetValue : (selStatus === 'MIN_DONE' ? 0.5 : 0);
        }
        upsertEntry(habit, ep, finalStatus, finalVal, selReason, sheet.querySelector('#daNote').value);
        closeModal(); render();
      };
      renderChips();
    });
  }

  // --- Habit Editor Modal ---
  function openHabitEditorModal(habit) {
    const tr = t();
    const isEdit = !!habit;
    const todayEp = logicalTodayEpoch(state.settings.dayCutoffHour);
    const form = {
      name: habit?.name || '',
      type: habit?.type || 'BOOLEAN',
      goalType: habit?.goalType || 'AT_LEAST',
      targetValue: habit?.targetValue ?? 10,
      minTargetValue: habit?.minTargetValue ?? '',
      minGoalLabel: habit?.minGoalLabel || '',
      stepValue: habit?.stepValue ?? 1,
      unit: habit?.unit || '',
      scheduleType: habit?.scheduleType || 'DAILY',
      weekdayMask: habit?.scheduleType === 'WEEKDAYS' ? habit.scheduleParam : 127,
      timesPerWeek: habit?.scheduleType === 'TIMES_PER_WEEK' ? habit.scheduleParam : 3,
      everyNDays: habit?.scheduleType === 'EVERY_N_DAYS' ? habit.scheduleParam : 2,
      timeOfDay: habit?.timeOfDay || 'ANYTIME',
      category: habit?.category || '',
      colorHex: habit?.colorHex || PRESET_COLORS[0],
      progressionEnabled: !!habit?.progressionEnabled,
      progressionStep: habit?.progressionStep ?? 2,
      progressionThreshold: habit?.progressionThreshold ?? 14
    };

    function renderForm() {
      const sheetEl = document.getElementById('modalSheet');
      const prevScroll = sheetEl ? sheetEl.scrollTop : 0;
      openModal(`
        <div class="modal-head">
          <h3 class="modal-title">${isEdit ? tr.editHabit : tr.addHabit}</h3>
          <button type="button" class="icon-btn" id="heClose">×</button>
        </div>
        <div class="field">
          <label>${tr.name}</label>
          <input class="input" id="heName" value="${escHtml(form.name)}" maxlength="100" />
        </div>
        <div class="field">
          <label>${tr.type}</label>
          <div class="chip-row" id="heTypeRow"></div>
        </div>
        <div class="field">
          <label>${tr.goalDir}</label>
          <div class="chip-row" id="heGoalRow"></div>
          ${form.goalType === 'AT_MOST' ? `<div class="habit-sub" style="margin-top:6px;text-align:center;">${state.settings.language === 'en' ? 'Quit / Limit habits require manual check-in each day so unmarked past days do not break your streak.' : 'Дни отказа или лимита отмечайте вручную, чтобы неотмеченные прошлые дни не обрывали серию.'}</div>` : ''}
        </div>
        ${form.type === 'NUMERIC' ? `
          <div class="row-2">
            <div class="field"><label>${tr.target}</label><input type="number" step="any" class="input" id="heTarget" value="${form.targetValue}" /></div>
            <div class="field"><label>${tr.minTarget}</label><input type="number" step="any" class="input" id="heMinTarget" value="${form.minTargetValue}" /></div>
          </div>
          <div class="row-2">
            <div class="field"><label>${tr.step}</label><input type="number" step="any" class="input" id="heStep" value="${form.stepValue}" /></div>
            <div class="field"><label>${tr.unit}</label><input class="input" id="heUnit" value="${escHtml(form.unit)}" maxlength="24" /></div>
          </div>
        ` : `
          <div class="field"><label>${tr.minLabel}</label><input class="input" id="heMinLbl" value="${escHtml(form.minGoalLabel)}" maxlength="100" /></div>
        `}
        <div class="field">
          <label>${tr.schedule}</label>
          <div class="chip-row" id="heSchedRow"></div>
          <div id="heSchedExtra" style="margin-top:8px;"></div>
        </div>
        <div class="field">
          <label>${tr.timeOfDay}</label>
          <div class="chip-row" id="heTodRow"></div>
        </div>
        <div class="field">
          <label>${tr.category}</label>
          <div class="chip-row" id="heCatChips" style="margin-bottom:6px;"></div>
          <input class="input" id="heCat" value="${escHtml(form.category)}" maxlength="32" />
        </div>
        <div class="field" style="text-align:center;">
          <label style="text-align:left;">${tr.color}</label>
          <div class="swatch-row" id="heSwatches"></div>
          <button type="button" class="btn-outline" id="heCustomColor" style="border-color:${form.colorHex};">
            <span style="width:14px;height:14px;border-radius:50%;background:${form.colorHex};display:inline-block;"></span>
            ${tr.customHex} · ${form.colorHex}
          </button>
        </div>
        ${form.type === 'NUMERIC' ? `
          <div class="field">
            <div class="switch-row">
              <span style="font-weight:700;font-size:13px;">${tr.progression}</span>
              <label class="switch"><input type="checkbox" id="heProgEn" ${form.progressionEnabled ? 'checked' : ''} /><span class="switch-slider"></span></label>
            </div>
            ${form.progressionEnabled ? `
              <div class="row-2" style="margin-top:8px;">
                <div><label>${tr.progStep}</label><input type="number" step="any" class="input" id="heProgStep" value="${form.progressionStep}" /></div>
                <div><label>${tr.progAfter}</label><input type="number" class="input" id="heProgThr" value="${form.progressionThreshold}" /></div>
              </div>
            ` : ''}
          </div>
        ` : ''}
        <div id="heErr" style="display:none;color:var(--missed);font-size:12.5px;font-weight:700;text-align:center;margin-top:8px;"></div>
        <div style="display:flex;gap:8px;margin-top:14px;">
          <button type="button" class="btn-outline full-w" id="heCancel">${tr.cancel}</button>
          <button type="button" class="btn-primary full-w" id="heSave">${tr.save}</button>
        </div>
      `, (sheet) => {
        const pullInputs = () => {
          form.name = sheet.querySelector('#heName').value;
          form.category = sheet.querySelector('#heCat').value;
          if (form.type === 'NUMERIC') {
            const rawT = sheet.querySelector('#heTarget')?.value;
            const parsedT = rawT !== '' && rawT != null ? parseFloat(rawT) : NaN;
            form.targetValue = Number.isFinite(parsedT) ? parsedT : 1;
            const mt = sheet.querySelector('#heMinTarget')?.value;
            const parsedMt = mt !== '' && mt != null ? parseFloat(mt) : NaN;
            form.minTargetValue = Number.isFinite(parsedMt) ? parsedMt : '';
            const rawStep = parseFloat(sheet.querySelector('#heStep')?.value);
            form.stepValue = Number.isFinite(rawStep) && rawStep > 0 ? rawStep : 1;
            form.unit = sheet.querySelector('#heUnit')?.value || '';
            if (form.progressionEnabled) {
              const pStep = parseFloat(sheet.querySelector('#heProgStep')?.value);
              form.progressionStep = Number.isFinite(pStep) && pStep > 0 ? pStep : 1;
              const pThr = parseInt(sheet.querySelector('#heProgThr')?.value, 10);
              form.progressionThreshold = Number.isFinite(pThr) && pThr >= 2 ? pThr : 14;
            }
          } else {
            form.minGoalLabel = sheet.querySelector('#heMinLbl')?.value || '';
          }
        };

        const addChips = (sel, opts, cur, onPick) => {
          const host = sheet.querySelector(sel);
          opts.forEach(([v, lbl]) => {
            const b = document.createElement('button');
            b.type = 'button'; b.className = 'chip' + (cur === v ? ' active' : '');
            b.textContent = lbl;
            b.onclick = () => { pullInputs(); onPick(v); renderForm(); };
            host.appendChild(b);
          });
        };

        addChips('#heTypeRow', [['BOOLEAN', tr.typeBool], ['NUMERIC', tr.typeNum]], form.type, (v) => { form.type = v; });
        addChips('#heGoalRow', [['AT_LEAST', tr.atLeast], ['AT_MOST', tr.atMost]], form.goalType, (v) => { form.goalType = v; });
        addChips('#heSchedRow', [['DAILY', tr.schedDaily], ['WEEKDAYS', tr.schedWeekdays], ['TIMES_PER_WEEK', tr.schedTimes], ['EVERY_N_DAYS', tr.schedEveryN]], form.scheduleType, (v) => { form.scheduleType = v; });
        addChips('#heTodRow', [['MORNING', tr.morning], ['DAY', tr.day], ['EVENING', tr.evening], ['ANYTIME', tr.anytime]], form.timeOfDay, (v) => { form.timeOfDay = v; });
        addChips('#heCatChips', tr.defaultCats.map((c) => [c, c]), form.category, (v) => { form.category = form.category === v ? '' : v; });

        const extra = sheet.querySelector('#heSchedExtra');
        if (form.scheduleType === 'WEEKDAYS') {
          extra.className = 'bubbles-row';
          tr.weekdays.forEach((lbl, idx) => {
            const bit = 1 << idx;
            const on = (form.weekdayMask & bit) !== 0;
            const b = document.createElement('button');
            b.type = 'button'; b.className = 'bubble';
            if (on) { b.style.background = 'var(--accent)'; b.style.color = 'var(--accent-on)'; }
            b.textContent = lbl;
            b.onclick = () => {
              pullInputs();
              const next = form.weekdayMask ^ bit;
              if (next !== 0) { form.weekdayMask = next; renderForm(); }
            };
            extra.appendChild(b);
          });
        } else if (form.scheduleType === 'TIMES_PER_WEEK') {
          extra.className = 'chip-row';
          [1, 2, 3, 4, 5, 6, 7].forEach((n) => {
            const b = document.createElement('button');
            b.type = 'button'; b.className = 'chip' + (form.timesPerWeek === n ? ' active' : '');
            b.textContent = `${n}×`;
            b.onclick = () => { pullInputs(); form.timesPerWeek = n; renderForm(); };
            extra.appendChild(b);
          });
        } else if (form.scheduleType === 'EVERY_N_DAYS') {
          extra.className = 'chip-row';
          [2, 3, 4, 5, 7].forEach((n) => {
            const b = document.createElement('button');
            b.type = 'button'; b.className = 'chip' + (form.everyNDays === n ? ' active' : '');
            b.textContent = `${n} ${tr.daysShort}`;
            b.onclick = () => { pullInputs(); form.everyNDays = n; renderForm(); };
            extra.appendChild(b);
          });
        }

        const swHost = sheet.querySelector('#heSwatches');
        PRESET_COLORS.forEach((c) => {
          const b = document.createElement('button');
          b.type = 'button'; b.className = 'swatch' + (form.colorHex.toUpperCase() === c ? ' active' : '');
          b.style.background = c; b.style.color = contrastText(c);
          if (form.colorHex.toUpperCase() === c) b.textContent = '✓';
          b.onclick = () => { pullInputs(); form.colorHex = c; renderForm(); };
          swHost.appendChild(b);
        });

        sheet.querySelector('#heCustomColor').onclick = () => {
          pullInputs();
          openColorPickerModal(form.colorHex, (chosen) => { form.colorHex = chosen; renderForm(); });
        };

        const progCb = sheet.querySelector('#heProgEn');
        if (progCb) progCb.onchange = () => { pullInputs(); form.progressionEnabled = progCb.checked; renderForm(); };

        sheet.querySelector('#heClose').onclick = closeModal;
        sheet.querySelector('#heCancel').onclick = closeModal;
        sheet.querySelector('#heSave').onclick = () => {
          pullInputs();
          const errEl = sheet.querySelector('#heErr');
          const showErr = (m) => { errEl.textContent = m; errEl.style.display = 'block'; };
          const isEn = state.settings.language === 'en';
          const cleanName = form.name.trim();
          if (!cleanName) return;
          if (form.type === 'NUMERIC') {
            if (!Number.isFinite(form.targetValue) || form.targetValue < 0) {
              showErr(isEn ? 'Target must be a valid number' : 'Введите корректную основную цель');
              return;
            }
            if (form.goalType === 'AT_LEAST' && form.targetValue <= 0) {
              showErr(isEn ? 'Target must be > 0 for Build habits' : 'Для цели «Выполнить» значение должно быть > 0');
              return;
            }
            if (form.minTargetValue !== '' && Number.isFinite(form.minTargetValue)) {
              if (form.minTargetValue < 0) {
                showErr(isEn ? 'Mini-goal must be >= 0' : 'Мини-цель не может быть отрицательной');
                return;
              }
              if (form.goalType === 'AT_LEAST' && form.minTargetValue >= form.targetValue) {
                showErr(isEn ? 'Mini-goal must be smaller than main target' : 'Мини-цель должна быть меньше основной цели');
                return;
              }
              if (form.goalType === 'AT_MOST' && form.minTargetValue <= form.targetValue) {
                showErr(isEn ? 'Soft limit must be larger than main limit' : 'Мягкий лимит должен быть больше основного');
                return;
              }
            }
          }
          const param = form.scheduleType === 'WEEKDAYS' ? form.weekdayMask
            : form.scheduleType === 'TIMES_PER_WEEK' ? form.timesPerWeek
              : form.scheduleType === 'EVERY_N_DAYS' ? form.everyNDays : 127;
          const obj = {
            id: isEdit ? habit.id : ++state.nextId,
            name: cleanName,
            type: form.type,
            goalType: form.goalType,
            targetValue: form.type === 'NUMERIC' ? Math.max(0, form.targetValue) : 1,
            minTargetValue: form.type === 'NUMERIC' && form.minTargetValue !== '' && Number.isFinite(form.minTargetValue) ? Math.max(0, form.minTargetValue) : null,
            minGoalLabel: form.type === 'BOOLEAN' ? form.minGoalLabel.trim() : '',
            stepValue: form.stepValue,
            unit: form.unit.trim(),
            scheduleType: form.scheduleType,
            scheduleParam: param,
            timeOfDay: form.timeOfDay,
            category: form.category.trim(),
            colorHex: safeColorHex(form.colorHex, '#00BFA5'),
            sortOrder: isEdit ? habit.sortOrder : state.habits.length,
            archived: isEdit ? habit.archived : false,
            createdEpochDay: isEdit ? habit.createdEpochDay : todayEp,
            ...(isEdit && habit.reminderHour != null ? { reminderHour: habit.reminderHour } : {}),
            ...(isEdit && habit.reminderMinute != null ? { reminderMinute: habit.reminderMinute } : {}),
            progressionEnabled: form.type === 'NUMERIC' && form.progressionEnabled,
            progressionStep: form.progressionStep,
            progressionThreshold: form.progressionThreshold,
            progressionBaselineEpochDay: isEdit && habit.targetValue !== form.targetValue ? todayEp : (habit?.progressionBaselineEpochDay || todayEp)
          };
          if (isEdit) {
            const idx = state.habits.findIndex((x) => x.id === habit.id);
            if (idx >= 0) state.habits[idx] = obj;
          } else {
            state.habits.push(obj);
          }
          saveState(); closeModal(); render();
        };
        if (prevScroll > 0) sheet.scrollTop = prevScroll;
      });
    }
    renderForm();
  }

  // --- Screens ---
  function renderToday(view, todayEp, activeItems) {
    const tr = t();
    const isIosSafari = /iphone|ipad|ipod/i.test(navigator.userAgent) && !window.navigator.standalone;

    if (isIosSafari && !state.settings.iosBannerDismissed) {
      const b = document.createElement('div');
      b.className = 'ios-banner';
      b.innerHTML = `<span>${tr.iosInstall}</span><button type="button" class="icon-btn" style="width:28px;height:28px;font-size:14px;">×</button>`;
      b.querySelector('button').onclick = () => { state.settings.iosBannerDismissed = true; saveState(); render(); };
      view.appendChild(b);
    }

    if (activeItems.length === 0) {
      const box = document.createElement('div');
      box.className = 'card glass-surface empty-box';
      box.innerHTML = `
        <img src="icon.png" alt="HabitTrack" style="width:72px;height:72px;margin-bottom:10px;" />
        <h2 style="margin:0 0 6px;font-size:21px;font-weight:800;">${tr.emptyTitle}</h2>
        <p style="margin:0 0 18px;font-size:13px;color:var(--muted);">${tr.emptySub}</p>
        <button type="button" class="btn-primary full-w" id="emptyAddBtn">+ ${tr.addHabit}</button>
      `;
      box.querySelector('#emptyAddBtn').onclick = () => openHabitEditorModal(null);
      view.appendChild(box);

      const lbl = document.createElement('div');
      lbl.className = 'section-label'; lbl.textContent = tr.templatesTitle;
      view.appendChild(lbl);

      const isEn = state.settings.language === 'en';
      const tpls = isEn
        ? ['Drink water (2000 ml / min 1000)', 'Read a book (20 min / min 5)', 'Outdoor walk (30 min / min 10)', 'No added sugar (Limit / Quit)']
        : ['Пить воду (2000 мл / мин. 1000)', 'Чтение книги (20 мин / мин. 5)', 'Прогулка на воздухе (30 мин / мин. 10)', 'Без сладкого (Лимит / Отказ)'];
      const stack = document.createElement('div'); stack.className = 'group-stack';
      tpls.forEach((txt, i) => {
        const c = document.createElement('div'); c.className = 'card glass-surface template-row';
        c.innerHTML = `<span style="font-weight:600;font-size:13.5px;">${txt}</span><button type="button" class="btn-tonal" style="padding:5px 12px;">+</button>`;
        c.onclick = () => addStarterTemplate(i);
        stack.appendChild(c);
      });
      view.appendChild(stack);
      return;
    }

    const scheduledToday = activeItems.filter((x) => isScheduledOn(x.habit, todayEp)).length;
    const doneToday = activeItems.filter((x) => isScheduledOn(x.habit, todayEp) && (x.todayStatus === 'DONE' || x.todayStatus === 'MIN_DONE')).length;
    const bonusToday = activeItems.filter((x) => !isScheduledOn(x.habit, todayEp) && (x.todayStatus === 'DONE' || x.todayStatus === 'MIN_DONE')).length;
    const pct = scheduledToday > 0 ? Math.min(100, Math.round((doneToday / scheduledToday) * 100)) : 0;

    // Hero Summary Card
    const hero = document.createElement('div');
    hero.className = 'card glass-surface hero-card';
    hero.innerHTML = `
      <h1 class="hero-title">${tr.appTitle}</h1>
      <div class="hero-date">${fmtHeroDate(todayEp, state.settings.language)} · ${fmtCisDate(todayEp)}</div>
      <div class="chip-row" style="margin-top:10px;">
        <button type="button" class="chip ${state.settings.viewMode === 'WEEK' ? 'active' : ''}" id="vmWeek">${tr.week}</button>
        <button type="button" class="chip ${state.settings.viewMode === 'YEAR' ? 'active' : ''}" id="vmYear">${tr.year}</button>
      </div>
      <div class="progress-row">
        <span>${tr.todayProgress}</span>
        <span class="pill-badge">${doneToday} / ${scheduledToday}${bonusToday > 0 ? ` (+${bonusToday})` : ''}</span>
      </div>
      <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
    `;
    hero.querySelector('#vmWeek').onclick = () => { state.settings.viewMode = 'WEEK'; saveState(); render(); };
    hero.querySelector('#vmYear').onclick = () => { state.settings.viewMode = 'YEAR'; saveState(); render(); };
    view.appendChild(hero);

    // Categories
    const cats = [...new Set(activeItems.map((x) => (x.habit.category || '').trim()).filter(Boolean))].sort();
    if (cats.length) {
      const cr = document.createElement('div');
      cr.className = 'chip-row scroll-x';
      cr.style.marginBottom = '10px';
      [[null, tr.all], ...cats.map((c) => [c, c])].forEach(([val, lbl]) => {
        const b = document.createElement('button');
        b.type = 'button'; b.className = 'chip' + (selectedCategory === val ? ' active' : '');
        b.textContent = lbl;
        b.onclick = () => { selectedCategory = selectedCategory === val ? null : val; render(); };
        cr.appendChild(b);
      });
      view.appendChild(cr);
    }

    // Smart Progression Banners
    activeItems.forEach((x) => {
      const p = x.stats.progression;
      if (!p) return;
      const card = document.createElement('div');
      card.className = 'card glass-surface';
      card.style.borderColor = 'var(--accent)';
      card.innerHTML = `
        <div style="font-size:12.5px;font-weight:800;color:var(--accent);">${tr.progBanner} · ${escHtml(p.habitName)}</div>
        <div style="font-size:14px;font-weight:700;margin:4px 0 10px;">${p.count}× → ${fmtNum(p.currentTarget)} → ${fmtNum(p.suggestedTarget)} ${escHtml(p.unit)}</div>
        <div style="display:flex;gap:8px;">
          <button type="button" class="btn-primary" style="padding:7px 14px;" id="pgOk">${tr.progAccept}</button>
          <button type="button" class="btn-outline" style="padding:7px 14px;" id="pgNo">${tr.progDismiss}</button>
        </div>
      `;
      card.querySelector('#pgOk').onclick = () => {
        x.habit.targetValue = p.suggestedTarget;
        x.habit.progressionBaselineEpochDay = todayEp + 1;
        saveState(); render();
      };
      card.querySelector('#pgNo').onclick = () => {
        x.habit.progressionBaselineEpochDay = todayEp + 1;
        saveState(); render();
      };
      view.appendChild(card);
    });

    const weekMonday = startOfIsoWeek(todayEp) + weekOffset * 7;
    if (state.settings.viewMode === 'WEEK') {
      const wn = document.createElement('div');
      wn.className = 'week-nav';
      wn.innerHTML = `
        <button type="button" class="icon-btn" id="wkPrev">‹</button>
        <div style="display:flex;align-items:center;gap:8px;">
          <strong style="font-size:13px;">${fmtWeekRange(weekMonday, state.settings.language)}</strong>
          ${weekOffset < 0 ? `<button type="button" class="pill-badge" style="border:0;cursor:pointer;" id="wkNow">${tr.returnToday}</button>` : ''}
        </div>
        <button type="button" class="icon-btn" id="wkNext" ${weekOffset >= 0 ? 'disabled' : ''}>›</button>
      `;
      wn.querySelector('#wkPrev').onclick = () => { weekOffset--; render(); };
      wn.querySelector('#wkNext').onclick = () => { if (weekOffset < 0) { weekOffset++; render(); } };
      if (wn.querySelector('#wkNow')) wn.querySelector('#wkNow').onclick = () => { weekOffset = 0; render(); };
      view.appendChild(wn);

      const hdr = document.createElement('div');
      hdr.className = 'week-hdr-row';
      for (let i = 0; i < 7; i++) {
        const ep = weekMonday + i;
        const { d } = epochDayToDateObj(ep);
        const c = document.createElement('div');
        c.className = 'week-hdr-cell' + (ep === todayEp ? ' today' : ep > todayEp ? ' future' : '');
        c.innerHTML = `<span>${tr.weekdays[i]}</span><span>${d}</span>`;
        hdr.appendChild(c);
      }
      view.appendChild(hdr);
    }

    if (doneToday === 0) {
      const h = document.createElement('div');
      h.className = 'hint-line'; h.textContent = tr.hint;
      view.appendChild(h);
    }

    const filtered = selectedCategory ? activeItems.filter((x) => x.habit.category === selectedCategory) : activeItems;
    const todNames = { MORNING: tr.morning, DAY: tr.day, EVENING: tr.evening, ANYTIME: tr.anytime };

    ['MORNING', 'DAY', 'EVENING', 'ANYTIME'].forEach((tod) => {
      const group = filtered.filter((x) => (x.habit.timeOfDay || 'ANYTIME') === tod);
      if (!group.length) return;
      const lbl = document.createElement('div');
      lbl.className = 'section-label'; lbl.textContent = todNames[tod];
      view.appendChild(lbl);

      group.forEach(({ habit, stats, todayValue }) => {
        const card = document.createElement('div');
        card.className = 'card glass-surface';
        const col = safeColorHex(habit.colorHex, '#00BFA5');
        const sUnit = stats.streak.inWeeks ? tr.weeksShort : tr.daysShort;
        const minLblShort = state.settings.language === 'en' ? 'min' : 'мин.';
        const sub = habit.type === 'NUMERIC'
          ? `${fmtNum(todayValue)} / ${habit.goalType === 'AT_MOST' ? '≤ ' : ''}${fmtNum(habit.targetValue)} ${habit.unit || ''}${habit.minTargetValue != null ? ` · ${minLblShort} ${fmtNum(habit.minTargetValue)}` : ''}`
          : `${tr.streakCur}: ${stats.streak.current} ${sUnit}`;

        card.innerHTML = `
          <div class="habit-head">
            <span class="habit-dot" style="background:${col}"></span>
            <div class="habit-info">
              <div class="habit-name">${escHtml(habit.name)}</div>
              <div class="habit-sub">${escHtml(sub)}</div>
            </div>
            <div class="habit-actions">
              ${habit.type === 'NUMERIC' ? `<button type="button" class="step-btn" style="background:${col}28;color:${col};">+${fmtNum(habit.stepValue)}</button>` : ''}
              <button type="button" class="score-pill" style="color:${col};">${stats.scorePct}%</button>
            </div>
          </div>
          <div class="habit-body"></div>
        `;
        card.querySelector('.habit-info').onclick = () => { detailHabitId = habit.id; detailMonthOffset = 0; render(); };
        card.querySelector('.score-pill').onclick = () => { detailHabitId = habit.id; detailMonthOffset = 0; render(); };
        if (card.querySelector('.step-btn')) {
          card.querySelector('.step-btn').onclick = () => quickTapDay(habit.id, todayEp);
        }

        const body = card.querySelector('.habit-body');
        if (state.settings.viewMode === 'WEEK') {
          const row = document.createElement('div');
          row.className = 'bubbles-row';
          for (let i = 0; i < 7; i++) {
            const ep = weekMonday + i;
            const entry = stats.byDay.get(ep);
            const st = resolveDayStatus(habit, ep, entry);
            const future = ep > todayEp;
            const btn = document.createElement('button');
            btn.type = 'button';
            btn.disabled = future;
            btn.setAttribute('aria-label', `${habit.name}, ${fmtCisDate(ep)}, ${st}`);
            btn.className = 'bubble' + (future ? ' future' : '') + (ep === todayEp && st === 'NONE' ? ' today-ring' : '');
            if (ep === todayEp && st === 'NONE') btn.style.borderColor = col;

            if (!future) {
              const numText = habit.type === 'NUMERIC' && entry && entry.value > 0 ? fmtNum(entry.value) : null;
              if (st === 'DONE') {
                btn.style.background = col;
                btn.style.borderColor = col;
                btn.style.color = contrastText(col);
                btn.textContent = numText || '✓';
              } else if (st === 'MIN_DONE') {
                btn.classList.add('min');
                btn.textContent = numText || '½';
              } else if (st === 'FROZEN') {
                btn.classList.add('frozen');
                btn.textContent = '‖';
              } else if (st === 'MISSED') {
                btn.classList.add('missed');
                btn.textContent = '×';
              } else if (numText) {
                btn.textContent = numText;
              } else if (!isScheduledOn(habit, ep)) {
                btn.textContent = '·';
                btn.style.opacity = '0.45';
              }

              // Short tap = quick toggle, Long-press (cancelled on scroll move > 8px) or Right-click = Day Action Sheet
              let pressTimer = null, longFired = false, startX = 0, startY = 0;
              btn.addEventListener('pointerdown', (ev) => {
                if (ev.button === 2) return;
                longFired = false;
                startX = ev.clientX;
                startY = ev.clientY;
                pressTimer = setTimeout(() => { longFired = true; openDayActionModal(habit, ep); }, 420);
              });
              btn.addEventListener('pointermove', (ev) => {
                if (pressTimer && (Math.abs(ev.clientX - startX) > 8 || Math.abs(ev.clientY - startY) > 8)) {
                  clearTimeout(pressTimer);
                  pressTimer = null;
                }
              });
              btn.addEventListener('pointerup', () => { clearTimeout(pressTimer); pressTimer = null; });
              btn.addEventListener('pointercancel', () => { clearTimeout(pressTimer); pressTimer = null; });
              btn.addEventListener('click', () => { if (!longFired) quickTapDay(habit.id, ep); });
              btn.addEventListener('contextmenu', (ev) => { ev.preventDefault(); clearTimeout(pressTimer); pressTimer = null; openDayActionModal(habit, ep); });
            }
            row.appendChild(btn);
          }
          body.appendChild(row);
        } else {
          body.appendChild(buildHeatmap(habit, stats.byDay, todayEp, 32));
        }
        view.appendChild(card);
      });
    });
  }

  function buildHeatmap(habit, byDay, todayEp, weeks) {
    const wrap = document.createElement('div');
    wrap.className = 'heatmap-wrap';
    const grid = document.createElement('div');
    grid.className = 'heatmap-grid';
    const firstMon = startOfIsoWeek(todayEp) - (weeks - 1) * 7;
    const col = safeColorHex(habit.colorHex, '#00BFA5');
    for (let w = 0; w < weeks; w++) {
      for (let d = 0; d < 7; d++) {
        const ep = firstMon + w * 7 + d;
        const cell = document.createElement('div');
        cell.className = 'hm-cell';
        if (ep > todayEp) {
          cell.style.opacity = '0';
        } else {
          const st = resolveDayStatus(habit, ep, byDay.get(ep));
          if (st === 'DONE') cell.style.background = col;
          else if (st === 'MIN_DONE') cell.style.background = 'var(--min)';
          else if (st === 'FROZEN') cell.style.background = 'var(--frozen)';
          else if (st === 'MISSED') cell.style.background = 'rgba(251,113,133,0.5)';
        }
        grid.appendChild(cell);
      }
    }
    wrap.appendChild(grid);
    requestAnimationFrame(() => { wrap.scrollLeft = wrap.scrollWidth; });
    return wrap;
  }

  function renderHabitDetail(view, item, todayEp) {
    const tr = t();
    const { habit, stats } = item;
    const col = safeColorHex(habit.colorHex, '#00BFA5');
    const unit = stats.streak.inWeeks ? tr.weeksShort : tr.daysShort;

    const top = document.createElement('div');
    top.style.cssText = 'display:flex;align-items:center;gap:8px;margin-bottom:14px;';
    top.innerHTML = `
      <button type="button" class="icon-btn" id="dtBack">←</button>
      <h2 style="margin:0;flex:1;font-size:19px;font-weight:800;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${escHtml(habit.name)}</h2>
      <button type="button" class="btn-tonal" style="padding:7px 14px;" id="dtEdit">${tr.editHabit}</button>
      <button type="button" class="btn-danger" style="padding:7px 12px;" id="dtDel">×</button>
    `;
    top.querySelector('#dtBack').onclick = () => { detailHabitId = null; render(); };
    top.querySelector('#dtEdit').onclick = () => openHabitEditorModal(habit);
    top.querySelector('#dtDel').onclick = () => {
      const isEn = state.settings.language === 'en';
      openConfirmModal(
        isEn ? 'Delete habit?' : 'Удалить привычку?',
        isEn ? 'All history and pauses for this habit will be permanently deleted.' : 'Вся история и паузы этой привычки будут удалены безвозвратно.',
        tr.delete,
        () => {
          state.habits = state.habits.filter((h) => h.id !== habit.id);
          state.entries = state.entries.filter((e) => e.habitId !== habit.id);
          state.pauses = state.pauses.filter((p) => p.habitId !== habit.id);
          detailHabitId = null; saveState(); render();
        },
        true
      );
    };
    view.appendChild(top);

    const kpi1 = document.createElement('div'); kpi1.className = 'kpi-grid';
    kpi1.innerHTML = `
      <div class="kpi-pill glass-surface"><div class="kpi-val" style="color:${col};">${stats.scorePct}%</div><div class="kpi-lbl">${tr.strength}</div></div>
      <div class="kpi-pill glass-surface"><div class="kpi-val">${stats.streak.current} ${unit}</div><div class="kpi-lbl">${tr.streakCur}</div></div>
      <div class="kpi-pill glass-surface"><div class="kpi-val">${stats.streak.best} ${unit}</div><div class="kpi-lbl">${tr.streakBest}</div></div>
    `;
    view.appendChild(kpi1);

    const kpi2 = document.createElement('div'); kpi2.className = 'kpi-grid';
    kpi2.innerHTML = `
      <div class="kpi-pill glass-surface"><div class="kpi-val">${stats.rate7}%</div><div class="kpi-lbl">${tr.r7}</div></div>
      <div class="kpi-pill glass-surface"><div class="kpi-val">${stats.rate30}%</div><div class="kpi-lbl">${tr.r30}</div></div>
      <div class="kpi-pill glass-surface"><div class="kpi-val">${stats.rate90}%</div><div class="kpi-lbl">${tr.r90}</div></div>
    `;
    view.appendChild(kpi2);

    const kpi3 = document.createElement('div'); kpi3.className = 'kpi-grid';
    kpi3.innerHTML = `
      <div class="kpi-pill glass-surface"><div class="kpi-val" style="color:var(--done);">${stats.totalDone}</div><div class="kpi-lbl">${tr.done}</div></div>
      <div class="kpi-pill glass-surface"><div class="kpi-val" style="color:var(--min);">${stats.totalMin}</div><div class="kpi-lbl">${tr.minDone}</div></div>
      <div class="kpi-pill glass-surface"><div class="kpi-val" style="color:var(--frozen);">${stats.totalFrozen}</div><div class="kpi-lbl">${tr.frozen}</div></div>
    `;
    view.appendChild(kpi3);

    // Interactive Monthly Calendar (Mon..Sun)
    const todayObj = epochDayToDateObj(todayEp);
    const viewDate = new Date(Date.UTC(todayObj.y, todayObj.m - 1 + detailMonthOffset, 1));
    const vy = viewDate.getUTCFullYear(), vm = viewDate.getUTCMonth() + 1;
    const firstEp = dateToEpochDay(vy, vm, 1);
    const daysInMonth = new Date(Date.UTC(vy, vm, 0)).getUTCDate();
    const blanks = isoDow(firstEp) - 1;

    const calCard = document.createElement('div');
    calCard.className = 'card glass-surface';
    calCard.innerHTML = `
      <div class="week-nav" style="margin-top:0;">
        <button type="button" class="icon-btn" id="cmPrev">‹</button>
        <strong>${tr.months[vm - 1]} ${vy}</strong>
        <button type="button" class="icon-btn" id="cmNext">›</button>
      </div>
      <div class="cal-grid" style="margin-bottom:4px;">${tr.weekdays.map((w) => `<div style="text-align:center;font-size:11px;font-weight:700;color:var(--muted);">${w}</div>`).join('')}</div>
      <div class="cal-grid" id="calDays"></div>
    `;
    calCard.querySelector('#cmPrev').onclick = () => { detailMonthOffset--; render(); };
    calCard.querySelector('#cmNext').onclick = () => { detailMonthOffset++; render(); };
    const calDays = calCard.querySelector('#calDays');
    for (let i = 0; i < blanks; i++) calDays.appendChild(document.createElement('div'));
    for (let d = 1; d <= daysInMonth; d++) {
      const ep = firstEp + (d - 1);
      const st = resolveDayStatus(habit, ep, stats.byDay.get(ep));
      const b = document.createElement('button');
      b.type = 'button'; b.className = 'cal-cell' + (ep > todayEp ? ' future' : '');
      b.disabled = ep > todayEp;
      b.setAttribute('aria-label', `${fmtCisDate(ep)}, ${st}`);
      b.textContent = String(d);
      if (st === 'DONE') { b.style.background = col; b.style.color = contrastText(col); }
      else if (st === 'MIN_DONE') { b.style.background = 'rgba(245,158,11,0.28)'; b.style.color = 'var(--min)'; }
      else if (st === 'FROZEN') { b.style.background = 'rgba(56,189,248,0.28)'; b.style.color = 'var(--frozen)'; }
      else if (st === 'MISSED') { b.style.background = 'rgba(251,113,133,0.25)'; b.style.color = 'var(--missed)'; }
      if (ep === todayEp) b.style.outline = `2px solid ${col}`;
      b.onclick = () => openDayActionModal(habit, ep);
      calDays.appendChild(b);
    }
    view.appendChild(calCard);

    // 52-week Heatmap
    const hmCard = document.createElement('div');
    hmCard.className = 'card glass-surface';
    hmCard.innerHTML = `<div style="font-weight:700;margin-bottom:10px;">${tr.year} (52 ${tr.weeksShort})</div>`;
    hmCard.appendChild(buildHeatmap(habit, stats.byDay, todayEp, 52));
    view.appendChild(hmCard);

    // Weekday Bar Chart
    view.appendChild(buildBarChartCard(tr.weekdayChart, stats.weekdayRates, col));

    // Skip reasons breakdown (parity with Android HabitDetailScreen)
    const srCard = document.createElement('div');
    srCard.className = 'card glass-surface';
    srCard.innerHTML = `<div style="font-weight:700;margin-bottom:8px;">${tr.skipChart}</div>` +
      (stats.skipReasons.length
        ? stats.skipReasons.map(([r, c]) => `<div style="display:flex;justify-content:space-between;padding:4px 0;"><span>${escHtml(translateSkipReason(r))}</span><strong style="color:var(--missed);">${c}×</strong></div>`).join('')
        : `<div class="habit-sub">${tr.noSkip}</div>`);
    view.appendChild(srCard);

    // Archive button
    const arch = document.createElement('button');
    arch.type = 'button'; arch.className = 'btn-outline full-w'; arch.textContent = tr.archive;
    arch.onclick = () => { habit.archived = true; detailHabitId = null; saveState(); render(); };
    view.appendChild(arch);
  }

  function buildBarChartCard(title, rates, color) {
    const tr = t();
    const card = document.createElement('div');
    card.className = 'card glass-surface';
    card.innerHTML = `<div style="font-weight:700;">${title}</div><div class="bar-chart">${rates.map((r, i) => `
      <div class="bar-col">
        <span class="bar-pct">${Math.round(r * 100)}%</span>
        <div class="bar-track"><div class="bar-fill" style="height:${Math.max(r > 0 ? 6 : 0, Math.round(r * 100))}%;background:${color};"></div></div>
        <span class="bar-lbl">${tr.weekdays[i]}</span>
      </div>`).join('')}</div>`;
    return card;
  }

  function renderStats(view, todayEp, activeItems) {
    const tr = t();
    view.innerHTML = `<h1 class="page-title">${tr.tabStats}</h1>`;
    const avg = (arr) => arr.length ? Math.round(arr.reduce((a, b) => a + b, 0) / arr.length) : 0;
    const avgScore = avg(activeItems.map((x) => x.stats.scorePct));
    const schedToday = activeItems.filter((x) => isScheduledOn(x.habit, todayEp)).length;
    const doneToday = activeItems.filter((x) => isScheduledOn(x.habit, todayEp) && (x.todayStatus === 'DONE' || x.todayStatus === 'MIN_DONE')).length;

    const k1 = document.createElement('div'); k1.className = 'kpi-grid';
    k1.innerHTML = `
      <div class="kpi-pill glass-surface"><div class="kpi-val" style="color:var(--accent);">${avgScore}%</div><div class="kpi-lbl">${tr.avgStrength}</div></div>
      <div class="kpi-pill glass-surface"><div class="kpi-val">${doneToday}/${schedToday}</div><div class="kpi-lbl">${tr.returnToday}</div></div>
      <div class="kpi-pill glass-surface"><div class="kpi-val">${activeItems.length}</div><div class="kpi-lbl">${tr.activeCount}</div></div>
    `;
    view.appendChild(k1);

    const wdAvg = [0, 1, 2, 3, 4, 5, 6].map((i) => activeItems.length ? activeItems.reduce((s, x) => s + x.stats.weekdayRates[i], 0) / activeItems.length : 0);
    view.appendChild(buildBarChartCard(tr.weekdayChart, wdAvg, 'var(--accent)'));

    // Skip reasons
    const rMap = new Map();
    activeItems.forEach((x) => x.stats.skipReasons.forEach(([r, c]) => rMap.set(r, (rMap.get(r) || 0) + c)));
    const topReasons = [...rMap.entries()].sort((a, b) => b[1] - a[1]);
    const rc = document.createElement('div'); rc.className = 'card glass-surface';
    rc.innerHTML = `<div style="font-weight:700;margin-bottom:8px;">${tr.skipChart}</div>` +
      (topReasons.length ? topReasons.slice(0, 6).map(([r, c]) => `<div style="display:flex;justify-content:space-between;padding:4px 0;"><span>${escHtml(translateSkipReason(r))}</span><strong style="color:var(--missed);">${c}×</strong></div>`).join('') : `<div class="habit-sub">${tr.noSkip}</div>`);
    view.appendChild(rc);

    // Ranked habits
    [...activeItems].sort((a, b) => b.stats.scorePct - a.stats.scorePct).forEach(({ habit, stats }) => {
      const col = safeColorHex(habit.colorHex, '#00BFA5');
      const u = stats.streak.inWeeks ? tr.weeksShort : tr.daysShort;
      const c = document.createElement('div'); c.className = 'card glass-surface'; c.style.cursor = 'pointer';
      c.innerHTML = `
        <div style="display:flex;align-items:center;gap:10px;margin-bottom:8px;">
          <span class="habit-dot" style="background:${col}"></span>
          <strong style="flex:1;">${escHtml(habit.name)}</strong>
          <strong style="color:${col};font-size:13px;">${stats.scorePct}% · ${stats.streak.current} ${u}</strong>
        </div>
        <div class="progress-track"><div class="progress-fill" style="width:${stats.scorePct}%;background:${col};"></div></div>
      `;
      c.onclick = () => { detailHabitId = habit.id; detailMonthOffset = 0; render(); };
      view.appendChild(c);
    });
  }

  let pauseScope = null, pauseOffset = 0, pauseDur = 7;
  function renderVacation(view, todayEp, activeItems) {
    const tr = t();
    view.innerHTML = `<h1 class="page-title">${tr.vacationTitle}</h1><p class="hint-line" style="margin-bottom:14px;">${tr.vacationSub}</p>`;
    const startEp = todayEp + pauseOffset;
    const endEp = startEp + Math.max(0, pauseDur - 1);

    const card = document.createElement('div');
    card.className = 'card glass-surface';
    card.innerHTML = `
      <div class="chip-row" id="vpScope" style="margin-bottom:12px;"></div>
      <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;margin-bottom:10px;">
        <span style="font-size:13px;font-weight:600;">${tr.pauseStart}: ${fmtCisDate(startEp)}</span>
        <div style="display:flex;gap:6px;">
          <button type="button" class="chip" id="vpM">-1</button>
          <button type="button" class="chip" id="vp0">0</button>
          <button type="button" class="chip" id="vpP">+1</button>
        </div>
      </div>
      <div style="font-size:12px;color:var(--frozen);font-weight:700;margin-bottom:8px;text-align:center;">
        ${tr.pauseDays}: ${pauseDur} ${tr.daysShort} (${fmtCisDate(startEp)} – ${fmtCisDate(endEp)})
      </div>
      <div class="chip-row" id="vpDurs" style="margin-bottom:12px;"></div>
      <input class="input" id="vpReason" placeholder="${tr.pauseReason}" maxlength="60" style="margin-bottom:12px;" />
      <button type="button" class="btn-primary full-w" id="vpAdd">${tr.addPause}</button>
    `;
    const sc = card.querySelector('#vpScope');
    [[null, tr.allHabits], ...activeItems.map((x) => [x.habit.id, x.habit.name])].forEach(([id, lbl]) => {
      const b = document.createElement('button'); b.type = 'button';
      b.className = 'chip' + (pauseScope === id ? ' active' : ''); b.textContent = lbl;
      b.onclick = () => { pauseScope = id; render(); };
      sc.appendChild(b);
    });
    const durs = card.querySelector('#vpDurs');
    [1, 3, 5, 7, 14, 21].forEach((d) => {
      const b = document.createElement('button'); b.type = 'button';
      b.className = 'chip' + (pauseDur === d ? ' active' : ''); b.textContent = `${d} ${tr.daysShort}`;
      b.onclick = () => { pauseDur = d; render(); };
      durs.appendChild(b);
    });
    card.querySelector('#vpM').onclick = () => { pauseOffset--; render(); };
    card.querySelector('#vp0').onclick = () => { pauseOffset = 0; render(); };
    card.querySelector('#vpP').onclick = () => { pauseOffset++; render(); };
    card.querySelector('#vpAdd').onclick = () => {
      state.pauses.unshift({ id: ++state.nextId, habitId: pauseScope, startEpochDay: startEp, endEpochDay: endEp, reason: card.querySelector('#vpReason').value.trim() || tr.frozen });
      saveState(); render();
    };
    view.appendChild(card);

    const hMap = new Map(state.habits.map((h) => [h.id, h.name]));
    if (!state.pauses.length) {
      const p = document.createElement('div'); p.className = 'hint-line'; p.textContent = tr.noPauses; view.appendChild(p);
    } else {
      state.pauses.forEach((p) => {
        const row = document.createElement('div'); row.className = 'card glass-surface';
        row.innerHTML = `
          <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;">
            <div>
              <div style="font-weight:700;color:var(--frozen);">${escHtml(p.habitId ? (hMap.get(p.habitId) || '#') : tr.allHabits)} · ${escHtml(p.reason)}</div>
              <div class="habit-sub">${fmtCisDate(p.startEpochDay)} – ${fmtCisDate(p.endEpochDay)}</div>
            </div>
            <button type="button" class="btn-danger" style="padding:6px 12px;">×</button>
          </div>
        `;
        row.querySelector('button').onclick = () => {
          const isEn = state.settings.language === 'en';
          openConfirmModal(
            isEn ? 'Delete pause?' : 'Удалить паузу?',
            isEn ? 'Days in this period will no longer be frozen.' : 'Дни этого периода перестанут быть замороженными.',
            tr.delete,
            () => { state.pauses = state.pauses.filter((x) => x.id !== p.id); saveState(); render(); },
            true
          );
        };
        view.appendChild(row);
      });
    }
  }

  function renderSettings(view) {
    const tr = t();
    const s = state.settings;
    view.innerHTML = `<h1 class="page-title">${tr.settingsTitle}</h1>`;

    // 1. Appearance & Liquid Glass
    view.appendChild(elDiv('section-label', tr.appearance));
    const g1 = elDiv('group-stack');

    const cTheme = elDiv('card glass-surface');
    cTheme.innerHTML = `<div style="font-weight:700;margin-bottom:10px;">${tr.theme}</div><div class="chip-row" id="stTheme"></div>`;
    [['SYSTEM', tr.themeSys], ['LIGHT', tr.themeLight], ['DARK', tr.themeDark]].forEach(([v, lbl]) => {
      const b = document.createElement('button'); b.type = 'button'; b.className = 'chip' + (s.themeMode === v ? ' active' : '');
      b.textContent = lbl; b.onclick = () => { s.themeMode = v; saveState(); render(); };
      cTheme.querySelector('#stTheme').appendChild(b);
    });
    g1.appendChild(cTheme);

    // Liquid Glass Transparency Slider
    const cGlass = elDiv('card glass-surface');
    cGlass.innerHTML = `
      <div style="display:flex;justify-content:space-between;align-items:center;">
        <span style="font-weight:700;">${tr.glass}</span>
        <span class="pill-badge" id="glassPctLbl">${Math.round((s.glassIntensity ?? 0.6) * 100)}%</span>
      </div>
      <input type="range" min="0" max="100" value="${Math.round((s.glassIntensity ?? 0.6) * 100)}" class="range-slider" id="glassRange" />
      <div class="chip-row" id="glassPresets"></div>
    `;
    const range = cGlass.querySelector('#glassRange');
    range.oninput = () => {
      s.glassIntensity = parseInt(range.value, 10) / 100;
      cGlass.querySelector('#glassPctLbl').textContent = `${range.value}%`;
      applyTheme(); saveState();
    };
    [[0, tr.glassOff], [0.3, tr.glassLight], [0.6, tr.glassMed], [1.0, tr.glassMax]].forEach(([val, lbl]) => {
      const b = document.createElement('button'); b.type = 'button';
      b.className = 'chip' + (Math.abs((s.glassIntensity ?? 0.6) - val) < 0.08 ? ' active' : '');
      b.textContent = lbl;
      b.onclick = () => { s.glassIntensity = val; saveState(); render(); };
      cGlass.querySelector('#glassPresets').appendChild(b);
    });
    g1.appendChild(cGlass);

    // AMOLED Switch
    const cAmoled = elDiv('card glass-surface');
    cAmoled.innerHTML = `<div class="switch-row"><span style="font-weight:700;">${tr.amoled}</span><label class="switch"><input type="checkbox" id="stAmoled" ${s.amoledBlack ? 'checked' : ''} /><span class="switch-slider"></span></label></div>`;
    cAmoled.querySelector('#stAmoled').onchange = (e) => { s.amoledBlack = e.target.checked; saveState(); render(); };
    g1.appendChild(cAmoled);

    // Palette + Custom HSV/HEX
    const cPal = elDiv('card glass-surface');
    cPal.style.textAlign = 'center';
    cPal.innerHTML = `<div style="font-weight:700;text-align:left;">${tr.palette}</div><div class="swatch-row" id="stSwatches"></div><button type="button" class="btn-outline" id="stCustomHex" style="border-color:${s.accentHex};"><span style="width:14px;height:14px;border-radius:50%;background:${s.accentHex};display:inline-block;"></span>${tr.customHex} · ${s.accentHex}</button>`;
    PRESET_COLORS.forEach((c) => {
      const b = document.createElement('button'); b.type = 'button';
      b.className = 'swatch' + (s.accentHex.toUpperCase() === c ? ' active' : '');
      b.style.background = c; b.style.color = contrastText(c);
      if (s.accentHex.toUpperCase() === c) b.textContent = '✓';
      b.onclick = () => { s.accentHex = c; saveState(); render(); };
      cPal.querySelector('#stSwatches').appendChild(b);
    });
    cPal.querySelector('#stCustomHex').onclick = () => openColorPickerModal(s.accentHex, (hex) => { s.accentHex = hex; saveState(); render(); });
    g1.appendChild(cPal);

    // UI Scale & Corner Radius
    const cSize = elDiv('card glass-surface');
    cSize.innerHTML = `<div style="font-weight:700;margin-bottom:8px;">${tr.uiScale}</div><div class="chip-row" id="stScale" style="margin-bottom:12px;"></div><div style="font-weight:700;margin-bottom:8px;">${tr.corners}</div><div class="chip-row" id="stCorners"></div>`;
    [[0.9, tr.scaleSm], [1.0, tr.scaleMd], [1.12, tr.scaleLg]].forEach(([v, l]) => {
      const b = document.createElement('button'); b.type = 'button'; b.className = 'chip' + (Math.abs((s.uiScale || 1) - v) < 0.03 ? ' active' : '');
      b.textContent = l; b.onclick = () => { s.uiScale = v; saveState(); render(); };
      cSize.querySelector('#stScale').appendChild(b);
    });
    [[14, tr.cornerSharp], [24, tr.cornerRound], [30, tr.cornerSoft]].forEach(([v, l]) => {
      const b = document.createElement('button'); b.type = 'button'; b.className = 'chip' + ((s.cornerRadius || 24) === v ? ' active' : '');
      b.textContent = l; b.onclick = () => { s.cornerRadius = v; saveState(); render(); };
      cSize.querySelector('#stCorners').appendChild(b);
    });
    g1.appendChild(cSize);
    view.appendChild(g1);

    // 2. Language & Calendar
    view.appendChild(elDiv('section-label', tr.langAndCal));
    const g2 = elDiv('group-stack');
    const cLang = elDiv('card glass-surface');
    cLang.innerHTML = `<div style="font-weight:700;margin-bottom:8px;">${tr.language}</div><div class="chip-row" id="stLang"></div>`;
    [['ru', 'Русский'], ['en', 'English']].forEach(([v, l]) => {
      const b = document.createElement('button'); b.type = 'button'; b.className = 'chip' + (s.language === v ? ' active' : '');
      b.textContent = l; b.onclick = () => { s.language = v; saveState(); render(); };
      cLang.querySelector('#stLang').appendChild(b);
    });
    g2.appendChild(cLang);

    const cCut = elDiv('card glass-surface');
    cCut.innerHTML = `<div style="font-weight:700;">${tr.cutoff}</div><div class="habit-sub" style="margin:3px 0 8px;">${tr.cutoffDesc}</div><div class="chip-row" id="stCut"></div>`;
    [0, 1, 2, 3, 4, 5].forEach((h) => {
      const b = document.createElement('button'); b.type = 'button'; b.className = 'chip' + (s.dayCutoffHour === h ? ' active' : '');
      b.textContent = `${String(h).padStart(2, '0')}:00`; b.onclick = () => { s.dayCutoffHour = h; saveState(); render(); };
      cCut.querySelector('#stCut').appendChild(b);
    });
    g2.appendChild(cCut);
    view.appendChild(g2);

    // 3. Backup & Archive
    view.appendChild(elDiv('section-label', tr.backupTitle));
    const g3 = elDiv('group-stack');
    const cBk = elDiv('card glass-surface');
    cBk.style.cssText = 'display:flex;flex-direction:column;gap:8px;';
    const lastBk = state.settings.lastBackupEpochDay;
    const isEn = state.settings.language === 'en';
    const bkHint = lastBk
      ? `${isEn ? 'Last backup' : 'Последний бэкап'}: ${fmtCisDate(lastBk)}`
      : (isEn ? 'No backup created yet' : 'Резервная копия ещё не создавалась');
    cBk.innerHTML = `
      <div class="habit-sub" style="text-align:center;margin-bottom:4px;">${bkHint}</div>
      <button type="button" class="btn-tonal full-w" id="bkExpJ">${tr.exportJson}</button>
      <button type="button" class="btn-outline full-w" id="bkImpJ">${tr.importJson}</button>
      <button type="button" class="btn-outline full-w" id="bkExpC">${tr.exportCsv}</button>
    `;
    cBk.querySelector('#bkExpJ').onclick = exportBackupJson;
    cBk.querySelector('#bkImpJ').onclick = () => document.getElementById('jsonImportInput').click();
    cBk.querySelector('#bkExpC').onclick = exportCsv;
    g3.appendChild(cBk);

    const archived = state.habits.filter((h) => h.archived);
    const cArch = elDiv('card glass-surface');
    cArch.innerHTML = `<div style="font-weight:700;margin-bottom:8px;">${tr.archived}</div>`;
    if (!archived.length) {
      cArch.appendChild(elDiv('habit-sub', tr.noArchived));
    } else {
      archived.forEach((h) => {
        const r = document.createElement('div');
        r.style.cssText = 'display:flex;align-items:center;gap:8px;padding:4px 0;';
        r.innerHTML = `<span style="flex:1;font-weight:600;">${escHtml(h.name)}</span><button type="button" class="chip" id="arR">${tr.restore}</button><button type="button" class="chip" style="color:var(--missed);" id="arD">${tr.delete}</button>`;
        r.querySelector('#arR').onclick = () => { h.archived = false; saveState(); render(); };
        r.querySelector('#arD').onclick = () => {
          const isEn = state.settings.language === 'en';
          openConfirmModal(
            isEn ? 'Delete habit?' : 'Удалить привычку?',
            isEn ? 'All history and pauses for this habit will be permanently deleted.' : 'Вся история и паузы этой привычки будут удалены безвозвратно.',
            tr.delete,
            () => {
              state.habits = state.habits.filter((x) => x.id !== h.id);
              state.entries = state.entries.filter((e) => e.habitId !== h.id);
              state.pauses = state.pauses.filter((p) => p.habitId !== h.id);
              saveState(); render();
            },
            true
          );
        };
        cArch.appendChild(r);
      });
    }
    g3.appendChild(cArch);
    view.appendChild(g3);
  }

  function elDiv(cls, txt) {
    const d = document.createElement('div');
    d.className = cls;
    if (txt != null) d.textContent = txt;
    return d;
  }

  function escHtml(s) {
    return String(s || '').replace(/[&<>"']/g, (m) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[m]));
  }

  // --- Root Render ---
  function render() {
    applyTheme();
    const tr = t();
    document.documentElement.lang = state.settings.language === 'en' ? 'en' : 'ru';
    document.title = `${tr.appTitle} · HabitTrack`;

    const todayEp = logicalTodayEpoch(state.settings.dayCutoffHour);
    const entriesByHabit = new Map();
    for (const e of state.entries) {
      if (!entriesByHabit.has(e.habitId)) entriesByHabit.set(e.habitId, []);
      entriesByHabit.get(e.habitId).push(e);
    }

    const activeItems = state.habits
      .filter((h) => !h.archived)
      .sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0))
      .map((habit) => {
        const hEntries = entriesByHabit.get(habit.id) || [];
        const stats = computeHabitStats(habit, hEntries, todayEp);
        const todayEntry = stats.byDay.get(todayEp);
        return {
          habit,
          stats,
          todayStatus: resolveDayStatus(habit, todayEp, todayEntry),
          todayValue: todayEntry?.value || 0
        };
      });

    // Sidebar + Bottom Nav
    document.getElementById('sidebarTitle').textContent = tr.appTitle;
    document.getElementById('sidebarDate').textContent = `${fmtCisDate(todayEp)}`;
    document.querySelector('[data-i18n="addHabit"]').textContent = tr.addHabit;

    const tabs = [
      ['TODAY', '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9.5"/><path d="M8.5 12.2l2.4 2.5 4.8-5.1"/></svg>', tr.tabToday],
      ['STATS', '<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor"><rect x="3.5" y="12.5" width="4.5" height="8" rx="2.25"/><rect x="9.75" y="4.5" width="4.5" height="16" rx="2.25"/><rect x="16" y="8.5" width="4.5" height="12" rx="2.25"/></svg>', tr.tabStats],
      ['VACATION', '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><line x1="12" y1="3" x2="12" y2="21"/><line x1="4.2" y1="7.5" x2="19.8" y2="16.5"/><line x1="19.8" y1="7.5" x2="4.2" y2="16.5"/><circle cx="12" cy="12" r="2" fill="currentColor" stroke="none"/></svg>', tr.tabVacation],
      ['SETTINGS', '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="3.2"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9c.26.6.85 1 1.51 1H21a2 2 0 1 1 0 4h-.09c-.66 0-1.25.4-1.51 1z"/></svg>', tr.tabSettings]
    ];

    const sNav = document.getElementById('sidebarNav');
    const bNav = document.getElementById('mobileBottomNav');
    sNav.innerHTML = ''; bNav.innerHTML = '';
    tabs.forEach(([id, ico, lbl]) => {
      const sb = document.createElement('button');
      sb.type = 'button'; sb.className = 'nav-item' + (activeTab === id && !detailHabitId ? ' active' : '');
      sb.innerHTML = `<span style="display:inline-flex;align-items:center;">${ico}</span><span>${lbl}</span>`;
      sb.onclick = () => { activeTab = id; detailHabitId = null; render(); };
      sNav.appendChild(sb);

      const bb = document.createElement('button');
      bb.type = 'button'; bb.className = 'bnav-btn' + (activeTab === id && !detailHabitId ? ' active' : '');
      bb.setAttribute('aria-label', lbl);
      bb.title = lbl;
      bb.innerHTML = ico;
      bb.onclick = () => { activeTab = id; detailHabitId = null; render(); };
      bNav.appendChild(bb);
    });

    // Sidebar progress widget
    const schedT = activeItems.filter((x) => isScheduledOn(x.habit, todayEp)).length;
    const doneT = activeItems.filter((x) => isScheduledOn(x.habit, todayEp) && (x.todayStatus === 'DONE' || x.todayStatus === 'MIN_DONE')).length;
    const pctT = schedT > 0 ? Math.min(100, Math.round((doneT / schedT) * 100)) : 0;
    lastRenderedTodayEp = todayEp;
    document.getElementById('sidebarProgress').innerHTML = `
      <div style="display:flex;justify-content:space-between;font-size:12px;font-weight:700;margin-bottom:6px;">
        <span>${tr.todayProgress}</span><span style="color:var(--accent);">${doneT}/${schedT}</span>
      </div>
      <div class="progress-track"><div class="progress-fill" style="width:${pctT}%"></div></div>
    `;

    // Show/hide mobile FAB
    document.getElementById('mobileFab').hidden = !(activeTab === 'TODAY' && !detailHabitId);

    // Render Main View
    const view = document.getElementById('mainView');
    view.innerHTML = '';
    if (detailHabitId != null) {
      const found = activeItems.find((x) => x.habit.id === detailHabitId);
      if (found) renderHabitDetail(view, found, todayEp);
      else { detailHabitId = null; renderToday(view, todayEp, activeItems); }
    } else if (activeTab === 'TODAY') {
      renderToday(view, todayEp, activeItems);
    } else if (activeTab === 'STATS') {
      renderStats(view, todayEp, activeItems);
    } else if (activeTab === 'VACATION') {
      renderVacation(view, todayEp, activeItems);
    } else {
      renderSettings(view);
    }
  }

  // --- Wire Static Controls ---
  document.getElementById('sidebarAddBtn').onclick = () => openHabitEditorModal(null);
  document.getElementById('mobileFab').onclick = () => openHabitEditorModal(null);
  document.getElementById('modalBackdrop').onclick = (e) => { if (e.target.id === 'modalBackdrop') closeModal(); };
  document.addEventListener('keydown', (e) => {
    const bd = document.getElementById('modalBackdrop');
    if (bd.hidden) return;
    if (e.key === 'Escape') { closeModal(); return; }
    if (e.key === 'Tab') {
      const sheet = document.getElementById('modalSheet');
      const focusables = [...sheet.querySelectorAll('button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])')];
      if (!focusables.length) return;
      const first = focusables[0], last = focusables[focusables.length - 1];
      if (e.shiftKey && (document.activeElement === first || document.activeElement === sheet)) {
        e.preventDefault(); last.focus();
      } else if (!e.shiftKey && document.activeElement === last) {
        e.preventDefault(); first.focus();
      }
    }
  });
  document.getElementById('jsonImportInput').onchange = (e) => {
    if (e.target.files && e.target.files[0]) importBackupJson(e.target.files[0]);
    e.target.value = '';
  };

  if (window.matchMedia) {
    window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', applyTheme);
  }
  document.addEventListener('visibilitychange', () => {
    if (!document.hidden && logicalTodayEpoch(state.settings.dayCutoffHour) !== lastRenderedTodayEp) {
      render();
    }
  });
  if (navigator.storage && navigator.storage.persist) {
    navigator.storage.persist().catch(() => { });
  }
  if ('serviceWorker' in navigator) {
    window.addEventListener('load', () => navigator.serviceWorker.register('./sw.js').catch(() => { }));
  }

  render();
})();

