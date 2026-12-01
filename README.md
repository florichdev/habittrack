<div align="center">

<img src="docs/icon.png" alt="HabitTrack Icon" width="128" height="128" />

# Трекер привычек · HabitTrack

**Open-source офлайн-трекер привычек для Android в стиле Material 3 Expressive (Material You)**  
*Modern, privacy-first, burnout-friendly Android habit tracker — inspired by Loop Habit Tracker*

[![Release](https://img.shields.io/github/v/release/florichdev/habittrack?style=for-the-badge&logo=github&label=Release&color=00BFA5)](https://github.com/florichdev/habittrack/releases/latest)
[![Download APK](https://img.shields.io/badge/Download-APK-0EA5E9?style=for-the-badge&logo=android&logoColor=white)](https://github.com/florichdev/habittrack/releases/latest)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/florichdev/habittrack)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License: MIT](https://img.shields.io/badge/License-MIT-F59E0B?style=for-the-badge)](LICENSE)

[**Русский**](#-о-проекте-ru) · [**English**](#-overview-en) · [**Скачать / Download**](https://github.com/florichdev/habittrack/releases/latest) · [**Поддержать / Donate**](#-поддержать-разработку--support--donate)

</div>

---

## 🇷🇺 О проекте (RU)

**Трекер привычек (HabitTrack)** — лёгкий (~1.8 МБ), быстрый и полностью приватный трекер привычек без рекламы, аналитики, регистрации и подписок. Разработан как современное развитие идей *Loop Habit Tracker* с защитой от выгорания и гибкой кастомизацией интерфейса.

### ✨ Главные фичи (чем лучше классических трекеров)

- **Мини-цель («Режим без сил»)** — у каждой привычки есть основная цель *(например, 20 мин чтения)* и минимальная *(5 мин)*. Если нет сил — отмечаете «Минимум»: серия не сгорает, нет чувства вины, а в **Силе привычки (EMA)** честно засчитывается вклад `0.65`.
- **Отпуск и паузы (Заморозка)** — заморозка всех или выбранных привычек на время болезни/поездки без обнуления серий и падения графиков.
- **Умная прогрессия цели без поломки истории** — предлагает повысить цель строго после `N` фактических полных выполнений (`DONE`), сохраняя прошлые результаты через `targetSnapshot`.
- **Полезные и вредные привычки** — режимы `Выполнить (≥ цели)` и `Ограничить / Отказ (≤ лимита)`, учёт `Да / Нет` или числового счётчика с быстрой кнопкой `+шаг`.
- **Быстрые причины пропуска (1 тап)** — теги причин срывов (`Устал`, `Болел`, `Забыл`, `Не было времени` или свои) и дневные заметки с аналитикой в статистике.
- **Кастомизация Material 3 Expressive:**
  - Динамические цвета **Material You** (Android 12+), чисто чёрный режим **AMOLED `#000000`**, интерактивная **2D-палитра + ввод любого `#HEX`-цвета**.
  - Настройка **размера интерфейса и шрифта**, **скругления карточек** и **плотности списка**.
  - **4 сменные иконки приложения** прямо в настройках + поддержка системных монохромных иконок Android 13+.
- **Удобство для СНГ и всего мира:** неделя строго **Пн – Вс**, формат дат берётся из системных настроек телефона, сдвиг конца дня для «сов» (`00:00`–`05:00`), мгновенное переключение языка (`RU / EN / Системный`), корректная навигация жестом «Назад» (Predictive Back / One UI).
- **Виджет рабочего стола и уведомления:** нативный Material You виджет с отметкой в 1 нажатие и локальные напоминания с кнопками **«Выполнено»** и **«Минимум»** прямо в шторке.
- **Бэкапы и открытые форматы:** экспорт/импорт полного бэкапа в **JSON** и выгрузка истории в **CSV (Excel)** с UTF-8 BOM и защитой от Formula Injection.
- **Встроенное обновление с GitHub Releases** *(в сборке `github`)* — проверка новых версий и просмотр списка изменений прямо из настроек приложения.

### 📦 Две сборки (Product Flavors)

| Сборка | Сетевые разрешения | Автопроверка обновлений | Назначение |
| :--- | :--- | :--- | :--- |
| **`github`** | Только `INTERNET` (исключительно для API GitHub Releases) | Да (из GitHub Releases) | Установка из [GitHub Releases](https://github.com/florichdev/habittrack/releases/latest) |
| **`rustore`** | **0 сетевых разрешений** (100% офлайн) | Через RuStore | Публикация в RuStore |

### 🛠 Стек и сборка

- **Стек:** Kotlin, Jetpack Compose, Material 3, Room (SQLite + KSP), DataStore Preferences, нативный `AppWidgetProvider` (`RemoteViews`), `AlarmManager` (`setAndAllowWhileIdle`).
- **Требования:** JDK 17+, Android SDK (`minSdk = 26`, `targetSdk = 36`).

```bash
# Запуск юнит-тестов доменной математики (EMA, серии, сдвиг дня, SemVer, JSON/CSV)
./gradlew testRustoreDebugUnitTest --no-daemon

# Сборка релизных APK обеих версий (RuStore + GitHub)
./gradlew assembleRustoreRelease assembleGithubRelease --no-daemon
```

---

## 🇬🇧 Overview (EN)

**HabitTrack** is a lightweight (~1.8 MB), open-source, privacy-first Android habit tracker built with **Jetpack Compose** and **Material 3 Expressive**. Zero ads, zero telemetry, zero cloud lock-in, and zero subscriptions.

### ✨ Key Features

- **Mini-Goal ("Low-Energy Mode")** — set both a main target *(e.g. 20 min reading)* and a mini target *(5 min)*. On tough days, log Minimum to keep your streak alive while contributing a fair `0.65` weight to **Habit Strength (EMA)**.
- **Vacation & Sick Pauses (Freeze)** — pause all or specific habits for any date range without decaying streaks or Habit Strength.
- **Smart Target Progression** — suggests leveling up your target only after `N` real full completions (`DONE`), preserving historical accuracy via per-entry target snapshots.
- **Build & Quit Habits** — supports both `Boolean (Yes/No)` and `Numeric` counters across `At Least (≥)` and `At Most / Quit (≤)` goals.
- **1-Tap Skip Reasons & Notes** — log why a habit was missed in one tap and view breakdown charts in Statistics.
- **Deep UI Customization:**
  - **Material You Dynamic Colors** (Android 12+), true **AMOLED `#000000`** dark mode, full **2D HSV Color Picker + custom `#HEX` input**.
  - Adjustable **UI & text scale**, **card corner roundness**, **list density**, and **4 switchable launcher icons** inside Settings.
- **Calendar & Widget:** ISO **Monday – Sunday** week view + 52-week GitHub-style heatmap, system-aware date formatting, **Day Cutoff (`00:00`–`05:00`)** for night owls, instant `RU / EN` language switch, **1-tap Home Screen Widget**, and actionable notification shade buttons (`Done` / `Minimum`).
- **Data Portability:** local SAF **JSON** backup/restore and Excel-ready **CSV** export.
- **In-App GitHub Releases Updater** *(in the `github` flavor)* — check for new versions and read release notes right inside Settings.

---

## 💎 Поддержать разработку / Support & Donate

Проект полностью бесплатный, с открытым исходным кодом и без рекламы. Если приложение оказалось для вас полезным и вы хотите поддержать автора и дальнейшее развитие проекта:

*HabitTrack is 100% free, open-source, and ad-free. If you find it useful and would like to support development, crypto donations are warmly appreciated:*

| Сеть / Network | Кошелёк / Wallet Address |
| :--- | :--- |
| **USDT (TON)** | `UQDpgPWBsoRrKDh8IYR0Y3G1KkPkhQ6aXCGeJMO9wjojchkB` |
| **USDT (SPL / Solana)** | `BS1ujv8wraFnYEeuP9Th22d2o91pP9DLjbgFkMRoq85g` |
| **USDT (TRC20 / TRON)** | `TULPxAHKiPVCijoh2KvbAgj5HToX3z7Z6M` |
| **USDT (ERC20 / Ethereum)** | `0x8e284E114f200C04Fdab8183f191278B26492836` |
| **USDT (BEP20 / BSC)** | `0x8e284E114f200C04Fdab8183f191278B26492836` |

---

## 📄 Лицензия / License

Распространяется под лицензией [MIT License](LICENSE).  
Released under the [MIT License](LICENSE).
