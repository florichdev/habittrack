<div align="center">

<img src="docs/icon.png" alt="HabitTrack Icon" width="128" height="128" />

# Трекер привычек · HabitTrack

**Бесплатный офлайн-трекер привычек для Android, iOS и ПК с открытым исходным кодом**  
*Free, privacy-first, open-source habit tracker for Android, iOS (PWA) & Desktop*

[![Release](https://img.shields.io/github/v/release/florichdev/habittrack?style=for-the-badge&logo=github&label=Release&color=00BFA5)](https://github.com/florichdev/habittrack/releases/latest)
[![Download APK](https://img.shields.io/badge/Android-Download%20APK-0EA5E9?style=for-the-badge&logo=android&logoColor=white)](https://github.com/florichdev/habittrack/releases/latest)
[![Web & iOS PWA](https://img.shields.io/badge/iOS%20%26%20PC-Open%20Web%20App-6366F1?style=for-the-badge&logo=safari&logoColor=white)](https://florichdev.github.io/habittrack/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License: MIT](https://img.shields.io/badge/License-MIT-F59E0B?style=for-the-badge)](LICENSE)

[**Русский**](#-о-проекте) · [**English**](#-overview) · [**Android APK**](https://github.com/florichdev/habittrack/releases/latest) · [**Версия для iOS и ПК**](https://florichdev.github.io/habittrack/) · [**Поддержать / Donate**](#-поддержать-разработку--support--donate)

</div>

---

## 🇷🇺 О проекте

**Трекер привычек (HabitTrack)** — лёгкое (~2,5 МБ), быстрое и приватное приложение без рекламы, скрытой аналитики, регистрации и подписок. Все данные хранятся только на вашем устройстве.

### 📱 Версия для iPhone (iOS) и ПК (браузер)

Полноценное офлайн веб-приложение доступно прямо в браузере без установки из магазина:  
👉 **[Открыть Трекер привычек (iOS / ПК)](https://florichdev.github.io/habittrack/)**

- **Установка на iPhone:** откройте ссылку в **Safari** → нажмите **«Поделиться» (↑)** → **«На экран «Домой»»**. Приложение откроется на весь экран как нативное и продолжит работать полностью без интернета.
- **Использование на ПК:** на широких экранах автоматически включается удобная боковая панель с быстрым переключением разделов и статистикой.
- **Совместимость с Android:** резервные копии в формате **JSON** полностью совместимы между Android-приложением и веб-версией.

### ✨ Главные возможности

- **Эффект жидкого стекла (Liquid Glass)** — полупрозрачные карточки со световыми бликами и мягким градиентным фоном. В настройках есть ползунок прозрачности от **0%** (классический непрозрачный вид) до **100%** (максимальный эффект стекла).
- **Современная типографика** — встроенный шрифт **Montserrat** работает полностью офлайн (TTF в Android, self-hosted WOFF в PWA — без запросов к Google).
- **Мини-цель («Режим без сил»)** — у каждой привычки можно задать основную цель *(например, 20 минут чтения)* и минимальную *(5 минут)*. В трудный день отметьте «Минимум»: серия не обнулится, а в **Силе привычки** честно засчитается частичный вклад (`65%`).
- **Отпуск и паузы (заморозка)** — ставьте на паузу все или выбранные привычки на время болезни или поездки: серии и статистика не пострадают.
- **Умная прогрессия цели без искажения истории** — приложение само предложит повысить цель после `N` полных выполнений, при этом прошлые дни сохраняют ту цель, которая действовала тогда.
- **Полезные и вредные привычки** — режимы «Выполнить (не меньше цели)» и «Ограничить / Отказ (не больше лимита)», форматы «Да / Нет» или числовой счётчик с быстрой кнопкой `+шаг`.
- **Быстрые причины пропуска в одно касание** — отмечайте причину срыва (`Устал`, `Болел`, `Забыл`, `Не было времени` или свою) и заметку за день, чтобы видеть статистику пропусков.
- **Гибкая настройка внешнего вида:**
  - Светлая, тёмная и чисто чёрная **AMOLED (`#000000`)** темы, адаптивные цвета под обои Android 12+, а также **интерактивная 2D-палитра и ввод любого `#HEX`-цвета** для темы и каждой привычки.
  - Настройка **размера интерфейса и шрифта**, **скругления карточек** и **плотности списка**.
  - **8 сменных иконок приложения** прямо в настройках (включая стили Стекло, Матовый металл, Неон, Бархатное золото, Закат и т. д.) с поддержкой монохромных иконок Android 13+.
- **Удобный календарь и навигация:** неделя строго **с понедельника по воскресенье (Пн – Вс)**, карта активности на **32 недели** на главном экране и **52 недели** в карточке привычки, лента последних заметок и причин пропусков с привязкой к дням недели, календарный выбор дат для пауз, сдвиг конца дня (`00:00–05:00`), переключение языка (`Русский / English / Системный`), сортировка привычек и горячие клавиши в PWA (`N`, `1–4`, `←/→`, `Esc`).
- **Виджеты Liquid Glass и уведомления (Android):** 3 размера виджетов на рабочий стол (`2×2`, `4×2`, `4×4`) с отметкой привычек в одно нажатие, адаптацией под тему устройства и локальные напоминания с кнопками **«Выполнено»**, **«Минимум»** и **«+30 мин» (Snooze)** прямо в шторке.
- **Резервные копии и выгрузка данных:** сохранение и восстановление базы в **JSON** (режимы **«Объединить»** и **«Заменить всё»**), еженедельный локальный автобэкап в выбранную папку на Android (SAF с ротацией последних 5 файлов), напоминание о бэкапе и выгрузка истории в **CSV** для Excel (UTF-8 BOM, разделитель `;`, защита от подстановки формул).
- **Проверка обновлений прямо в приложении (opt-in):** автопроверка выключена по умолчанию и ограничена троттлингом (не чаще 1 раза в 24 часа); при включении или ручной проверке доступ к интернету используется исключительно для запроса новых выпусков в [GitHub Releases](https://github.com/florichdev/habittrack/releases/latest) — без рекламы, трекеров и облачных серверов. Также доступна 100% офлайн-сборка без разрешения `INTERNET` (`-PofflineOnly=true`). Для релизов в GitHub Actions автоматически публикуется файл `SHA256SUMS.txt`.

### 📊 Возможности платформ (Android vs PWA)

| Возможность | Android | iOS / ПК (PWA) |
| :--- | :---: | :---: |
| Офлайн-работа и хранение только на устройстве | Да | Да (Service Worker + self-hosted шрифты) |
| Мини-цели (`0.65`), паузы (календарь), прогрессия, сдвиг дня | Да | Да |
| Общие бэкапы JSON (слияние и замена) и экспорт CSV (UTF-8 BOM) | Да (+ автобэкап SAF) | Да (напоминания сохраняются при переносе) |
| Локальные напоминания, Snooze и кнопки в шторке | Да | Нет (ограничение браузера / iOS) |
| Виджеты рабочего стола (`2×2`, `4×2`, `4×4`) | Да | Нет |
| 8 сменных иконок и Dynamic Color (Android 12+) | Да | Нет |
| Боковая панель и горячие клавиши (`N`, `1–4`, `←/→`) | Нет | Да (ПК / широкий экран) |

### 🛠 Технологии и сборка

- **Android:** Kotlin, Jetpack Compose, Material 3, Room (`v2`, явные миграции + экспорт схем), DataStore Preferences, нативный виджет (`AppWidgetProvider`), локальные напоминания (`AlarmManager` + `Snooze`).
- **Веб-версия (iOS и ПК):** чистые HTML5 / CSS3 / нативные ES-модули (`docs/js/i18n.js`, `domain.js`, `storage.js`, `modals.js`, `views.js`, `main.js`) без сторонних библиотек и сборщиков, Service Worker (`docs/sw.js`) для 100% автономной работы.
- **Требования для сборки Android:** JDK 17+, Android SDK (`minSdk = 26`, `targetSdk = 36`).

```bash
# Запуск модульных тестов расчёта серий, силы привычки, дат и выгрузки JSON/CSV
./gradlew testDebugUnitTest --no-daemon

# Сборка релизного APK (поддерживаются переменные KEYSTORE_PATH / KEYSTORE_PASSWORD / KEY_ALIAS / KEY_PASSWORD)
./gradlew assembleRelease --no-daemon

# 100% офлайн-сборка без разрешения INTERNET
./gradlew assembleRelease -PofflineOnly=true --no-daemon

# Проверка PWA (синтаксис ES-модулей, Service Worker и паритетные тесты логики)
node --check docs/sw.js && for f in docs/js/*.js; do node --check "$f"; done && node --test tests/domain-parity.test.mjs
```

---

## 🇬🇧 Overview

**HabitTrack** is a lightweight (~2.5 MB), open-source, privacy-first habit tracker for **Android**, **iOS (PWA)**, and **Desktop**. Zero ads, zero telemetry, zero cloud lock-in, and zero subscriptions.

### 🌐 Web App for iOS & Desktop (PWA)

Launch directly in your browser — works 100% offline with full Android JSON backup parity:  
👉 **[Open HabitTrack Web App](https://florichdev.github.io/habittrack/)**

- **iPhone / iPad:** open in **Safari** → tap **Share (↑)** → **Add to Home Screen** for a full-screen offline experience.
- **Desktop PC / Mac:** automatically adapts into a wide dashboard with a sleek Liquid Glass sidebar.

### ✨ Key Features

- **Liquid Glass UI with Adjustable Transparency** — translucent glass surfaces, specular highlights, and aurora glow with a live transparency slider (`0%` solid → `100%` full glass).
- **Montserrat Typography** — bundled font works 100% offline (TTF on Android, self-hosted WOFF in PWA, zero requests to Google).
- **Mini-Goal ("Low-Energy Mode")** — set both a main target *(e.g., 20 min reading)* and a mini target *(5 min)*. On tough days, mark Minimum to preserve your streak while contributing a fair `0.65` weight to **Habit Strength**.
- **Vacation & Sick Pauses (Freeze)** — freeze all or selected habits for any date range (with calendar date pickers) without decaying streaks or Habit Strength.
- **Smart Target Progression** — suggests raising your target only after `N` full completions (`DONE`), keeping past history intact via per-entry target snapshots.
- **Build & Quit Habits** — supports `Boolean (Yes/No)` and `Numeric` counters across `At Least (≥)` and `At Most / Quit (≤)` goals.
- **1-Tap Skip Reasons & Daily Notes** — log why a habit was skipped in one tap, browse the recent notes feed, and see weekday skip patterns in Statistics.
- **Deep UI Customization:**
  - Light, Dark, and pure `#000000` **AMOLED** modes, dynamic wallpaper colors (Android 12+), plus a full **2D HSV Color Picker & `#HEX` input** for both the app theme and individual habits.
  - Adjustable **UI & text scale**, **card corner roundness**, **list density**, and **8 switchable launcher icons** (including Liquid Glass, Brushed Metal, Neon, Velvet Gold, Sunset, AMOLED).
- **Calendar, Widgets & Notifications:** ISO **Monday – Sunday** week view + 52-week heatmap, **Day Cutoff (`00:00–05:00`)** for night owls, instant `RU / EN` language switch, desktop PWA shortcuts (`N`, `1–4`, `←/→`, `Esc`), **3 Liquid Glass Home Screen Widgets (`2×2`, `4×2`, `4×4`)** with Light/Dark/AMOLED adaptation, and actionable notification shade buttons (`Done`, `Minimum`, `+30m` Snooze).
- **Data Portability:** local **JSON** backup/restore (**Merge** and **Replace all** modes, fully compatible between Android & iOS/PC Web App), weekly local SAF auto-backup on Android (5-file rotation), backup reminders, and Excel-ready **CSV** export (UTF-8 BOM, `;`, formula injection protection).
- **Opt-In GitHub Releases Updater:** auto-check is off by default and throttled (at most once every 24h); internet access is used strictly to check [GitHub Releases](https://github.com/florichdev/habittrack/releases/latest) with `SHA256SUMS.txt` published alongside APKs. A 100% offline build without the `INTERNET` permission is available via `-PofflineOnly=true`.

---

## 💎 Поддержать разработку / Support & Donate

Проект полностью бесплатный, с открытым исходным кодом и без рекламы. Если приложение оказалось полезным и вы хотите поддержать автора:

*HabitTrack is 100% free, open-source, and ad-free. If you find it useful and want to support development:*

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
