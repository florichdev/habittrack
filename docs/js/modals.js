import {
  PRESET_COLORS,
  safeColorHex,
  finiteNumOr,
  escHtml,
  fmtCisDate,
  fmtHeroDate,
  fmtNum,
  hexToRgb,
  contrastText,
  rgbToHsv,
  hsvToHex,
  logicalTodayEpoch,
  evalNumericStatus,
  resolveDayStatus
} from './domain.js';
import { I18N, translateSkipReason } from './i18n.js';
import { state, saveState, upsertEntry } from './storage.js';

let onRender = () => {};
let onToast = () => {};

export function initModals(callbacks = {}) {
  if (callbacks.onRender) onRender = callbacks.onRender;
  if (callbacks.onToast) onToast = callbacks.onToast;
}

function t() {
  return I18N[state.settings.language === 'en' ? 'en' : 'ru'];
}

let lastFocusedEl = null;

export function openModal(html, setupFn) {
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

export function closeModal() {
  const bd = document.getElementById('modalBackdrop');
  if (bd.hidden) return;
  bd.hidden = true;
  document.getElementById('modalSheet').innerHTML = '';
  if (lastFocusedEl && typeof lastFocusedEl.focus === 'function') {
    lastFocusedEl.focus({ preventScroll: true });
  }
  lastFocusedEl = null;
}

export function openConfirmModal(title, message, confirmLabel, onConfirm, isDanger = false) {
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

export function openImportModeModal(parsed, { onMerge, onReplace }) {
  const tr = t();
  const isEn = state.settings.language === 'en';
  const empty = parsed.habits.length === 0;
  const title = isEn ? 'Restore backup?' : 'Восстановить из бэкапа?';
  const msg = empty
    ? (isEn ? 'This file contains 0 habits. Replacing will erase all current data.' : 'В этом файле 0 привычек. Замена удалит все текущие данные.')
    : (isEn
      ? `Found ${parsed.habits.length} habits, ${parsed.entries.length} entries, ${parsed.pauses.length} pauses. Merge keeps your existing data and adds missing items.`
      : `Найдено: привычек — ${parsed.habits.length}, записей — ${parsed.entries.length}, пауз — ${parsed.pauses.length}. Слияние сохранит текущие данные и добавит недостающие.`);

  openModal(`
    <div class="modal-head">
      <h3 class="modal-title">${escHtml(title)}</h3>
      <button type="button" class="icon-btn" id="imClose">×</button>
    </div>
    <p style="margin:0 0 16px;font-size:13.5px;color:var(--muted);line-height:1.5;">${escHtml(msg)}</p>
    <div style="display:flex;flex-direction:column;gap:8px;">
      ${!empty ? `<button type="button" class="btn-primary full-w" id="imMerge">${tr.merge}</button>` : ''}
      <button type="button" class="${empty ? 'btn-danger' : 'btn-outline'} full-w" id="imReplace">${tr.replaceAll}</button>
      <button type="button" class="btn-outline full-w" id="imCancel">${tr.cancel}</button>
    </div>
  `, (sheet) => {
    sheet.querySelector('#imClose').onclick = closeModal;
    sheet.querySelector('#imCancel').onclick = closeModal;
    sheet.querySelector('#imReplace').onclick = () => { closeModal(); onReplace(); };
    const mergeBtn = sheet.querySelector('#imMerge');
    if (mergeBtn) mergeBtn.onclick = () => { closeModal(); onMerge(); };
  });
}

export function openColorPickerModal(initialHex, onConfirm) {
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

export function openDayActionModal(habit, ep) {
  const tr = t();
  const existing = state.entries.find((e) => e.habitId === habit.id && e.epochDay === ep);
  let selStatus = resolveDayStatus(habit, ep, existing, state.pauses);
  let selReason = existing?.skipReason || null;
  const valNum = existing?.value || 0;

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
        b.textContent = translateSkipReason(r, state.settings.language);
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
      closeModal(); onRender();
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
      closeModal(); onRender();
    };
    renderChips();
  });
}

export function openHabitEditorModal(habit) {
  const tr = t();
  const isEdit = !!habit;
  const todayEp = logicalTodayEpoch(state.settings.dayCutoffHour);
  const form = {
    name: habit?.name || '',
    description: habit?.description || '',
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
        <label>${tr.description}</label>
        <input class="input" id="heDesc" value="${escHtml(form.description)}" placeholder="${tr.descriptionPh}" maxlength="200" />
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
        form.description = sheet.querySelector('#heDesc').value;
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
          description: form.description.trim().slice(0, 200),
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
        saveState(); closeModal(); onRender();
      };
      if (prevScroll > 0) sheet.scrollTop = prevScroll;
    });
  }
  renderForm();
}
