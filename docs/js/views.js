import {
  PRESET_COLORS,
  safeColorHex,
  escHtml,
  epochDayToDateObj,
  epochDayToIsoDate,
  isoDateToEpochDay,
  logicalTodayEpoch,
  isoDow,
  startOfIsoWeek,
  fmtCisDate,
  fmtHeroDate,
  fmtWeekRange,
  fmtNum,
  hexToRgb,
  contrastText,
  isScheduledOn,
  resolveDayStatus,
  computeHabitStats,
  computeGlobalStats,
  buildBackupPayload,
  parseBackupPayload,
  mergeBackupData,
  reorderHabitInGroup,
  buildCsvContent
} from './domain.js';
import { I18N, translateSkipReason } from './i18n.js';
import {
  state,
  replaceState,
  saveState,
  quickTapDayMutation,
  addStarterTemplateMutation
} from './storage.js';
import {
  openConfirmModal,
  openImportModeModal,
  openColorPickerModal,
  openDayActionModal,
  openHabitEditorModal
} from './modals.js';

let activeTab = 'TODAY';
let weekOffset = 0;
let selectedCategory = null;
let detailHabitId = null;
let detailMonthOffset = 0;
let reorderMode = false;
let showAdvancedSettings = false;
let backupBannerDismissed = false;
let pauseScope = null;
let pauseStartEp = null;
let pauseEndEp = null;
let lastRenderedTodayEp = logicalTodayEpoch(state.settings.dayCutoffHour);
let toastTimer = null;

export function t() {
  return I18N[state.settings.language === 'en' ? 'en' : 'ru'];
}

export function getNavState() {
  return { activeTab, weekOffset, detailHabitId, lastRenderedTodayEp };
}

export function setActiveTab(tab) {
  activeTab = tab;
  detailHabitId = null;
  reorderMode = false;
  render();
}

export function shiftWeekOffset(delta) {
  const next = Math.min(0, weekOffset + delta);
  if (next === weekOffset) return;
  weekOffset = next;
  render();
}

export function closeDetailIfOpen() {
  if (detailHabitId != null) {
    detailHabitId = null;
    render();
    return true;
  }
  return false;
}

export function showToast(msg) {
  const el = document.getElementById('toast');
  el.textContent = msg;
  el.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { el.hidden = true; }, 2600);
}

export function applyTheme() {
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

function downloadText(filename, content, mime) {
  const blob = new Blob([content], { type: mime });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url; a.download = filename;
  document.body.appendChild(a); a.click(); a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export function exportBackupJson() {
  const payload = buildBackupPayload(state, logicalTodayEpoch(0));
  state.settings.lastBackupEpochDay = logicalTodayEpoch(state.settings.dayCutoffHour);
  saveState();
  downloadText(`habittrack_backup_${new Date().toISOString().slice(0, 10)}.json`, JSON.stringify(payload, null, 2), 'application/json');
  showToast(t().backupSaved);
  render();
}

export function exportCsv() {
  const content = buildCsvContent(state.habits, state.entries);
  downloadText(`habittrack_history_${new Date().toISOString().slice(0, 10)}.csv`, content, 'text/csv;charset=utf-8');
  showToast(t().csvSaved);
}

export function handleJsonImportFile(file, maxBytes) {
  if (!file || file.size > maxBytes) {
    showToast(t().importErr);
    return;
  }
  const reader = new FileReader();
  reader.onload = () => {
    try {
      const parsed = parseBackupPayload(String(reader.result || ''), logicalTodayEpoch(0));
      openImportModeModal(parsed, {
        onMerge: () => {
          const { nextState, importedCount } = mergeBackupData(state, parsed);
          replaceState(nextState);
          saveState();
          render();
          showToast(`${t().mergedPrefix}${importedCount}`);
        },
        onReplace: () => {
          const next = {
            ...state,
            nextId: parsed.maxId + 10,
            habits: parsed.habits,
            entries: parsed.entries,
            pauses: parsed.pauses
          };
          if (parsed.skipReasons.length) next.skipReasons = parsed.skipReasons;
          replaceState(next);
          saveState();
          render();
          showToast(`${t().importedPrefix}${parsed.habits.length}`);
        }
      });
    } catch (_) {
      showToast(t().importErr);
    }
  };
  reader.readAsText(file);
}

function elDiv(cls, txt) {
  const d = document.createElement('div');
  d.className = cls;
  if (txt != null) d.textContent = txt;
  return d;
}

function computeActiveItems(todayEp) {
  const entriesByHabit = new Map();
  for (const e of state.entries) {
    if (!entriesByHabit.has(e.habitId)) entriesByHabit.set(e.habitId, []);
    entriesByHabit.get(e.habitId).push(e);
  }
  return state.habits
    .filter((h) => !h.archived)
    .sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0))
    .map((habit) => {
      const hEntries = entriesByHabit.get(habit.id) || [];
      const stats = computeHabitStats(habit, hEntries, state.pauses, todayEp);
      const todayEntry = stats.byDay.get(todayEp);
      return {
        habit,
        stats,
        todayStatus: resolveDayStatus(habit, todayEp, todayEntry, state.pauses),
        todayValue: todayEntry?.value || 0
      };
    });
}

function updateSummaryCounters(activeItems, todayEp) {
  const tr = t();
  const scheduledToday = activeItems.filter((x) => isScheduledOn(x.habit, todayEp)).length;
  const doneToday = activeItems.filter((x) => isScheduledOn(x.habit, todayEp) && (x.todayStatus === 'DONE' || x.todayStatus === 'MIN_DONE')).length;
  const bonusToday = activeItems.filter((x) => !isScheduledOn(x.habit, todayEp) && (x.todayStatus === 'DONE' || x.todayStatus === 'MIN_DONE')).length;
  const pct = scheduledToday > 0 ? Math.min(100, Math.round((doneToday / scheduledToday) * 100)) : 0;

  const sidebarProg = document.getElementById('sidebarProgress');
  if (sidebarProg) {
    sidebarProg.innerHTML = `
      <div style="display:flex;justify-content:space-between;font-size:12px;font-weight:700;margin-bottom:6px;">
        <span>${tr.todayProgress}</span><span style="color:var(--accent);">${doneToday}/${scheduledToday}${bonusToday > 0 ? ` (+${bonusToday})` : ''}</span>
      </div>
      <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
    `;
  }
  const heroBadge = document.getElementById('heroProgressBadge');
  const heroFill = document.getElementById('heroProgressFill');
  if (heroBadge) heroBadge.textContent = `${doneToday} / ${scheduledToday}${bonusToday > 0 ? ` (+${bonusToday})` : ''}`;
  if (heroFill) heroFill.style.width = `${pct}%`;
}

function populateHabitCard(card, item, groupList, idxInGroup, weekMonday, todayEp) {
  const tr = t();
  const { habit, stats, todayValue } = item;
  const col = safeColorHex(habit.colorHex, '#00BFA5');
  const sUnit = stats.streak.inWeeks ? tr.weeksShort : tr.daysShort;
  const minLblShort = state.settings.language === 'en' ? 'min' : 'мин.';
  const sub = habit.type === 'NUMERIC'
    ? `${fmtNum(todayValue)} / ${habit.goalType === 'AT_MOST' ? '≤ ' : ''}${fmtNum(habit.targetValue)} ${habit.unit || ''}${habit.minTargetValue != null ? ` · ${minLblShort} ${fmtNum(habit.minTargetValue)}` : ''}`
    : `${tr.streakCur}: ${stats.streak.current} ${sUnit}`;

  card.dataset.habitId = String(habit.id);
  card.innerHTML = `
    <div class="habit-head">
      <span class="habit-dot" style="background:${col}"></span>
      <div class="habit-info">
        <div class="habit-name">${escHtml(habit.name)}</div>
        <div class="habit-sub">${escHtml(sub)}</div>
      </div>
      <div class="habit-actions">
        ${reorderMode ? `
          <button type="button" class="chip reorder-btn" data-dir="-1" ${idxInGroup === 0 ? 'disabled' : ''} aria-label="Up">↑</button>
          <button type="button" class="chip reorder-btn" data-dir="1" ${idxInGroup === groupList.length - 1 ? 'disabled' : ''} aria-label="Down">↓</button>
        ` : `
          ${habit.type === 'NUMERIC' ? `<button type="button" class="step-btn" style="background:${col}28;color:${col};">+${fmtNum(habit.stepValue)}</button>` : ''}
          <button type="button" class="more-btn" aria-label="${tr.moreActions}" title="${tr.moreActions}">···</button>
          <button type="button" class="score-pill" style="color:${col};">${stats.scorePct}%</button>
        `}
      </div>
    </div>
    <div class="habit-body"></div>
  `;

  card.querySelector('.habit-info').onclick = () => { detailHabitId = habit.id; detailMonthOffset = 0; render(); };
  const scorePill = card.querySelector('.score-pill');
  if (scorePill) scorePill.onclick = () => { detailHabitId = habit.id; detailMonthOffset = 0; render(); };
  const moreBtn = card.querySelector('.more-btn');
  if (moreBtn) moreBtn.onclick = () => openDayActionModal(habit, todayEp);

  if (reorderMode) {
    card.querySelectorAll('.reorder-btn').forEach((btn) => {
      btn.onclick = () => {
        const dir = Number(btn.dataset.dir);
        if (reorderHabitInGroup(state.habits, habit.id, dir)) {
          saveState();
          render();
        }
      };
    });
  } else {
    const stepBtn = card.querySelector('.step-btn');
    if (stepBtn) stepBtn.onclick = () => handleQuickTapInPlace(habit.id, todayEp, weekMonday);
  }

  const body = card.querySelector('.habit-body');
  if (state.settings.viewMode === 'WEEK') {
    const row = document.createElement('div');
    row.className = 'bubbles-row';
    for (let i = 0; i < 7; i++) {
      const ep = weekMonday + i;
      const entry = stats.byDay.get(ep);
      const st = resolveDayStatus(habit, ep, entry, state.pauses);
      const future = ep > todayEp;
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.disabled = future;
      btn.dataset.ep = String(ep);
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
        btn.addEventListener('click', () => { if (!longFired) handleQuickTapInPlace(habit.id, ep, weekMonday); });
        btn.addEventListener('contextmenu', (ev) => { ev.preventDefault(); clearTimeout(pressTimer); pressTimer = null; openDayActionModal(habit, ep); });
      }
      row.appendChild(btn);
    }
    body.appendChild(row);
  } else {
    body.appendChild(buildHeatmap(habit, stats.byDay, todayEp, 32));
  }
}

function handleQuickTapInPlace(habitId, ep, weekMonday) {
  const prevScroll = window.scrollY;
  const activeTag = document.activeElement?.dataset?.ep || null;
  if (!quickTapDayMutation(habitId, ep)) return;

  const todayEp = logicalTodayEpoch(state.settings.dayCutoffHour);
  const activeItems = computeActiveItems(todayEp);
  const targetItem = activeItems.find((x) => x.habit.id === habitId);
  const card = document.querySelector(`[data-habit-id="${habitId}"]`);
  if (!targetItem || !card || targetItem.stats.progression || state.settings.viewMode !== 'WEEK') {
    render();
    window.scrollTo(0, prevScroll);
    return;
  }

  updateSummaryCounters(activeItems, todayEp);
  const tod = targetItem.habit.timeOfDay || 'ANYTIME';
  const filtered = selectedCategory ? activeItems.filter((x) => x.habit.category === selectedCategory) : activeItems;
  const groupList = filtered.filter((x) => (x.habit.timeOfDay || 'ANYTIME') === tod);
  const idx = groupList.findIndex((x) => x.habit.id === habitId);
  populateHabitCard(card, targetItem, groupList, idx, weekMonday, todayEp);

  if (activeTag) {
    const refocus = card.querySelector(`.bubble[data-ep="${activeTag}"]`);
    if (refocus) refocus.focus({ preventScroll: true });
  }
}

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
      c.onclick = () => { addStarterTemplateMutation(i); render(); };
      stack.appendChild(c);
    });
    view.appendChild(stack);
    return;
  }

  const lastBk = state.settings.lastBackupEpochDay;
  if (!backupBannerDismissed && (lastBk == null || todayEp - lastBk >= 14)) {
    const rb = document.createElement('div');
    rb.className = 'ios-banner';
    rb.style.marginBottom = '10px';
    rb.innerHTML = `
      <span>${tr.backupReminder}</span>
      <div style="display:flex;gap:6px;align-items:center;flex-shrink:0;">
        <button type="button" class="btn-tonal" id="bkQuick" style="padding:5px 10px;font-size:12px;">JSON</button>
        <button type="button" class="icon-btn" id="bkDismiss" style="width:28px;height:28px;font-size:14px;">×</button>
      </div>
    `;
    rb.querySelector('#bkQuick').onclick = exportBackupJson;
    rb.querySelector('#bkDismiss').onclick = () => { backupBannerDismissed = true; render(); };
    view.appendChild(rb);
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
      <button type="button" class="chip ${state.settings.viewMode === 'WEEK' && !reorderMode ? 'active' : ''}" id="vmWeek">${tr.week}</button>
      <button type="button" class="chip ${state.settings.viewMode === 'YEAR' && !reorderMode ? 'active' : ''}" id="vmYear">${tr.year}</button>
      ${activeItems.length > 1 ? `<button type="button" class="chip ${reorderMode ? 'active' : ''}" id="vmOrder">${reorderMode ? tr.reorderDone : tr.reorderMode}</button>` : ''}
    </div>
    <div class="progress-row">
      <span>${tr.todayProgress}</span>
      <span class="pill-badge" id="heroProgressBadge">${doneToday} / ${scheduledToday}${bonusToday > 0 ? ` (+${bonusToday})` : ''}</span>
    </div>
    <div class="progress-track"><div class="progress-fill" id="heroProgressFill" style="width:${pct}%"></div></div>
  `;
  hero.querySelector('#vmWeek').onclick = () => { reorderMode = false; state.settings.viewMode = 'WEEK'; saveState(); render(); };
  hero.querySelector('#vmYear').onclick = () => { reorderMode = false; state.settings.viewMode = 'YEAR'; saveState(); render(); };
  const orderBtn = hero.querySelector('#vmOrder');
  if (orderBtn) orderBtn.onclick = () => { reorderMode = !reorderMode; render(); };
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
      <button type="button" class="icon-btn" id="wkPrev" aria-label="Previous week">‹</button>
      <div style="display:flex;align-items:center;gap:8px;">
        <strong style="font-size:13px;">${fmtWeekRange(weekMonday, state.settings.language)}</strong>
        ${weekOffset < 0 ? `<button type="button" class="pill-badge" style="border:0;cursor:pointer;" id="wkNow">${tr.returnToday}</button>` : ''}
      </div>
      <button type="button" class="icon-btn" id="wkNext" aria-label="Next week" ${weekOffset >= 0 ? 'disabled' : ''}>›</button>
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

    const groupHabits = group.map((g) => g.habit);
    group.forEach((item, idx) => {
      const card = document.createElement('div');
      card.className = 'card glass-surface';
      populateHabitCard(card, item, groupHabits, idx, weekMonday, todayEp);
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
        const st = resolveDayStatus(habit, ep, byDay.get(ep), state.pauses);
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

function renderHabitDetail(view, item, todayEp) {
  const tr = t();
  const { habit, stats } = item;
  const col = safeColorHex(habit.colorHex, '#00BFA5');
  const unit = stats.streak.inWeeks ? tr.weeksShort : tr.daysShort;

  const top = document.createElement('div');
  top.style.cssText = 'display:flex;align-items:center;gap:8px;margin-bottom:10px;';
  top.innerHTML = `
    <button type="button" class="icon-btn" id="dtBack" aria-label="Back">←</button>
    <div style="flex:1;min-width:0;">
      <h2 style="margin:0;font-size:19px;font-weight:800;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${escHtml(habit.name)}</h2>
      ${habit.description ? `<div class="habit-sub" style="margin-top:2px;">${escHtml(habit.description)}</div>` : ''}
    </div>
    <button type="button" class="btn-tonal" style="padding:7px 14px;" id="dtEdit">${tr.editHabit}</button>
    <button type="button" class="btn-danger" style="padding:7px 12px;" id="dtDel" aria-label="${tr.delete}">×</button>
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
    const st = resolveDayStatus(habit, ep, stats.byDay.get(ep), state.pauses);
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

  // Skip reasons breakdown with dominant weekday
  const srCard = document.createElement('div');
  srCard.className = 'card glass-surface';
  srCard.innerHTML = `<div style="font-weight:700;margin-bottom:8px;">${tr.skipChart}</div>` +
    (stats.skipReasons.length
      ? stats.skipReasons.map(([r, c]) => {
        const wd = stats.skipReasonTopDays.get(r);
        const wdTag = wd != null ? ` <span class="habit-sub">(${tr.mostlyOn} ${tr.weekdays[wd]})</span>` : '';
        return `<div style="display:flex;justify-content:space-between;align-items:center;padding:4px 0;"><span>${escHtml(translateSkipReason(r, state.settings.language))}${wdTag}</span><strong style="color:var(--missed);">${c}×</strong></div>`;
      }).join('')
      : `<div class="habit-sub">${tr.noSkip}</div>`);
  view.appendChild(srCard);

  // Recent notes & skip log feed (last 10 entries)
  const notesCard = document.createElement('div');
  notesCard.className = 'card glass-surface';
  notesCard.innerHTML = `<div style="font-weight:700;margin-bottom:8px;">${tr.notesFeed}</div>`;
  if (!stats.recentNotes.length) {
    notesCard.appendChild(elDiv('habit-sub', tr.noNotes));
  } else {
    stats.recentNotes.forEach((e) => {
      const row = document.createElement('button');
      row.type = 'button';
      row.className = 'note-feed-row';
      const stLbl = tr[e.status === 'DONE' ? 'done' : e.status === 'MIN_DONE' ? 'minDone' : e.status === 'FROZEN' ? 'frozen' : 'missed'] || e.status;
      const reasonTxt = e.skipReason ? translateSkipReason(e.skipReason, state.settings.language) : '';
      row.innerHTML = `
        <div style="display:flex;justify-content:space-between;align-items:center;font-size:12px;margin-bottom:3px;">
          <strong>${fmtCisDate(e.epochDay)}</strong>
          <span style="color:${e.status === 'MISSED' ? 'var(--missed)' : e.status === 'FROZEN' ? 'var(--frozen)' : e.status === 'MIN_DONE' ? 'var(--min)' : 'var(--done)'};font-weight:700;">${escHtml(stLbl)}${reasonTxt ? ` · ${escHtml(reasonTxt)}` : ''}</span>
        </div>
        ${e.note ? `<div style="font-size:13px;color:var(--text);text-align:left;line-height:1.4;">${escHtml(e.note)}</div>` : ''}
      `;
      row.onclick = () => openDayActionModal(habit, e.epochDay);
      notesCard.appendChild(row);
    });
  }
  view.appendChild(notesCard);

  // Archive button
  const arch = document.createElement('button');
  arch.type = 'button'; arch.className = 'btn-outline full-w'; arch.textContent = tr.archive;
  arch.onclick = () => { habit.archived = true; detailHabitId = null; saveState(); render(); };
  view.appendChild(arch);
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

  const gStats = computeGlobalStats(activeItems);
  const rc = document.createElement('div'); rc.className = 'card glass-surface';
  rc.innerHTML = `<div style="font-weight:700;margin-bottom:8px;">${tr.skipChart}</div>` +
    (gStats.topReasons.length
      ? gStats.topReasons.slice(0, 6).map(([r, c]) => {
        const wd = gStats.skipReasonTopDays.get(r);
        const wdTag = wd != null ? ` <span class="habit-sub">(${tr.mostlyOn} ${tr.weekdays[wd]})</span>` : '';
        return `<div style="display:flex;justify-content:space-between;align-items:center;padding:4px 0;"><span>${escHtml(translateSkipReason(r, state.settings.language))}${wdTag}</span><strong style="color:var(--missed);">${c}×</strong></div>`;
      }).join('')
      : `<div class="habit-sub">${tr.noSkip}</div>`);
  view.appendChild(rc);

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

function renderVacation(view, todayEp, activeItems) {
  const tr = t();
  view.innerHTML = `<h1 class="page-title">${tr.vacationTitle}</h1><p class="hint-line" style="margin-bottom:14px;">${tr.vacationSub}</p>`;
  if (pauseStartEp == null) pauseStartEp = todayEp;
  if (pauseEndEp == null || pauseEndEp < pauseStartEp) pauseEndEp = pauseStartEp + 6;
  const dur = Math.max(1, pauseEndEp - pauseStartEp + 1);

  const card = document.createElement('div');
  card.className = 'card glass-surface';
  card.innerHTML = `
    <div class="chip-row" id="vpScope" style="margin-bottom:12px;"></div>
    <div class="row-2" style="margin-bottom:10px;">
      <div class="field" style="margin:0;">
        <label>${tr.pauseStart}</label>
        <input type="date" class="input" id="vpStartDate" value="${epochDayToIsoDate(pauseStartEp)}" />
      </div>
      <div class="field" style="margin:0;">
        <label>${tr.pauseEnd}</label>
        <input type="date" class="input" id="vpEndDate" value="${epochDayToIsoDate(pauseEndEp)}" />
      </div>
    </div>
    <div style="font-size:12px;color:var(--frozen);font-weight:700;margin-bottom:8px;text-align:center;">
      ${tr.pauseDays}: ${dur} ${tr.daysShort} (${fmtCisDate(pauseStartEp)} – ${fmtCisDate(pauseEndEp)})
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
    b.className = 'chip' + (dur === d ? ' active' : ''); b.textContent = `${d} ${tr.daysShort}`;
    b.onclick = () => { pauseEndEp = pauseStartEp + d - 1; render(); };
    durs.appendChild(b);
  });
  card.querySelector('#vpStartDate').onchange = (e) => {
    const picked = isoDateToEpochDay(e.target.value, pauseStartEp);
    pauseStartEp = picked;
    if (pauseEndEp < pauseStartEp) pauseEndEp = pauseStartEp;
    render();
  };
  card.querySelector('#vpEndDate').onchange = (e) => {
    const picked = isoDateToEpochDay(e.target.value, pauseEndEp);
    pauseEndEp = Math.max(pauseStartEp, picked);
    render();
  };
  card.querySelector('#vpAdd').onclick = () => {
    state.pauses.unshift({
      id: ++state.nextId,
      habitId: pauseScope,
      startEpochDay: pauseStartEp,
      endEpochDay: pauseEndEp,
      reason: card.querySelector('#vpReason').value.trim() || tr.frozen
    });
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

function renderSettings(view, todayEp, activeCount) {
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

  const cAmoled = elDiv('card glass-surface');
  cAmoled.innerHTML = `<div class="switch-row"><span style="font-weight:700;">${tr.amoled}</span><label class="switch"><input type="checkbox" id="stAmoled" ${s.amoledBlack ? 'checked' : ''} /><span class="switch-slider"></span></label></div>`;
  cAmoled.querySelector('#stAmoled').onchange = (e) => { s.amoledBlack = e.target.checked; saveState(); render(); };
  g1.appendChild(cAmoled);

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

  // Collapsible Advanced Appearance (UI Scale & Corner Radius)
  const cAdvToggle = elDiv('card glass-surface');
  cAdvToggle.style.cursor = 'pointer';
  cAdvToggle.innerHTML = `
    <div style="display:flex;justify-content:space-between;align-items:center;">
      <div>
        <div style="font-weight:700;">${tr.advancedAppearance}</div>
        <div class="habit-sub">${tr.advancedAppearanceDesc}</div>
      </div>
      <span style="font-weight:800;font-size:16px;">${showAdvancedSettings ? '▴' : '▾'}</span>
    </div>
  `;
  cAdvToggle.onclick = () => { showAdvancedSettings = !showAdvancedSettings; render(); };
  g1.appendChild(cAdvToggle);

  if (showAdvancedSettings) {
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
  }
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
  const needsReminder = activeCount > 0 && (lastBk == null || todayEp - lastBk >= 14);
  cBk.innerHTML = `
    <div class="habit-sub" style="text-align:center;margin-bottom:2px;">${bkHint}</div>
    ${needsReminder ? `<div style="padding:7px 10px;border-radius:12px;background:rgba(56,189,248,0.14);color:var(--frozen);font-size:12px;font-weight:600;text-align:center;">${tr.backupReminder}</div>` : ''}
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

  const scHint = elDiv('hint-line', tr.shortcutHint);
  scHint.style.marginTop = '12px';
  view.appendChild(scHint);
}

export function render() {
  const prevScroll = window.scrollY;
  applyTheme();
  const tr = t();
  document.documentElement.lang = state.settings.language === 'en' ? 'en' : 'ru';
  document.title = `${tr.appTitle} · HabitTrack`;

  const todayEp = logicalTodayEpoch(state.settings.dayCutoffHour);
  lastRenderedTodayEp = todayEp;
  const activeItems = computeActiveItems(todayEp);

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
    sb.onclick = () => { activeTab = id; detailHabitId = null; reorderMode = false; render(); };
    sNav.appendChild(sb);

    const bb = document.createElement('button');
    bb.type = 'button'; bb.className = 'bnav-btn' + (activeTab === id && !detailHabitId ? ' active' : '');
    bb.setAttribute('aria-label', lbl);
    bb.title = lbl;
    bb.innerHTML = ico;
    bb.onclick = () => { activeTab = id; detailHabitId = null; reorderMode = false; render(); };
    bNav.appendChild(bb);
  });

  updateSummaryCounters(activeItems, todayEp);

  document.getElementById('mobileFab').hidden = !(activeTab === 'TODAY' && !detailHabitId);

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
    renderSettings(view, todayEp, activeItems.length);
  }

  window.scrollTo(0, prevScroll);
}
