import { MAX_IMPORT_BYTES, logicalTodayEpoch } from './domain.js';
import { state, setStorageToastHandler } from './storage.js';
import { initModals, closeModal, openHabitEditorModal } from './modals.js';
import {
  render,
  applyTheme,
  showToast,
  handleJsonImportFile,
  getNavState,
  setActiveTab,
  shiftWeekOffset,
  closeDetailIfOpen
} from './views.js';

setStorageToastHandler(showToast);
initModals({ onRender: render, onToast: showToast });

document.getElementById('sidebarAddBtn').onclick = () => openHabitEditorModal(null);
document.getElementById('mobileFab').onclick = () => openHabitEditorModal(null);
document.getElementById('modalBackdrop').onclick = (e) => {
  if (e.target.id === 'modalBackdrop') closeModal();
};

document.addEventListener('keydown', (e) => {
  const bd = document.getElementById('modalBackdrop');
  const modalOpen = !bd.hidden;

  if (modalOpen) {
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
    return;
  }

  // Desktop keyboard shortcuts (ignored when typing or holding modifiers)
  if (e.metaKey || e.ctrlKey || e.altKey) return;
  const tag = document.activeElement ? document.activeElement.tagName : '';
  if (['INPUT', 'TEXTAREA', 'SELECT'].includes(tag) || document.activeElement?.isContentEditable) return;

  if (e.key === 'Escape') {
    closeDetailIfOpen();
    return;
  }
  const key = e.key.toLowerCase();
  if (key === 'n' || key === 'т') {
    e.preventDefault();
    openHabitEditorModal(null);
  } else if (key === '1') {
    setActiveTab('TODAY');
  } else if (key === '2') {
    setActiveTab('STATS');
  } else if (key === '3') {
    setActiveTab('VACATION');
  } else if (key === '4') {
    setActiveTab('SETTINGS');
  } else if (e.key === 'ArrowLeft') {
    const nav = getNavState();
    if (nav.activeTab === 'TODAY' && nav.detailHabitId == null && state.settings.viewMode === 'WEEK') {
      shiftWeekOffset(-1);
    }
  } else if (e.key === 'ArrowRight') {
    const nav = getNavState();
    if (nav.activeTab === 'TODAY' && nav.detailHabitId == null && state.settings.viewMode === 'WEEK') {
      shiftWeekOffset(1);
    }
  }
});

document.getElementById('jsonImportInput').onchange = (e) => {
  if (e.target.files && e.target.files[0]) {
    handleJsonImportFile(e.target.files[0], MAX_IMPORT_BYTES);
  }
  e.target.value = '';
};

if (window.matchMedia) {
  window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', applyTheme);
}

document.addEventListener('visibilitychange', () => {
  const nav = getNavState();
  if (!document.hidden && logicalTodayEpoch(state.settings.dayCutoffHour) !== nav.lastRenderedTodayEp) {
    render();
  }
});

if (navigator.storage && navigator.storage.persist) {
  navigator.storage.persist().catch(() => {});
}

if ('serviceWorker' in navigator) {
  window.addEventListener('load', () => navigator.serviceWorker.register('./sw.js').catch(() => {}));
}

render();
