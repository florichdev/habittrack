<div align="center">

<img src="docs/icon.png" alt="HabitTrack Icon" width="128" height="128" />

# Трекер привычек · HabitTrack

**Бесплатный офлайн-трекер привычек для Android с открытым исходным кодом**  
*Free, privacy-first, open-source Android habit tracker built with Jetpack Compose & Material 3*

[![Release](https://img.shields.io/github/v/release/florichdev/habittrack?style=for-the-badge&logo=github&label=Release&color=00BFA5)](https://github.com/florichdev/habittrack/releases/latest)
[![Download APK](https://img.shields.io/badge/Download-APK-0EA5E9?style=for-the-badge&logo=android&logoColor=white)](https://github.com/florichdev/habittrack/releases/latest)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/florichdev/habittrack)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License: MIT](https://img.shields.io/badge/License-MIT-F59E0B?style=for-the-badge)](LICENSE)

[**Русский**](#-о-проекте) · [**English**](#-overview) · [**Скачать / Download**](https://github.com/florichdev/habittrack/releases/latest) · [**Поддержать / Donate**](#-поддержать-разработку--support--donate)

</div>

---

## 🇷🇺 О проекте

**Трекер привычек (HabitTrack)** — лёгкое (~1,8 МБ), быстрое и приватное приложение для Android без рекламы, скрытой аналитики, регистрации и подписок. Все данные хранятся только на вашем устройстве.

### ✨ Главные возможности

- **Мини-цель («Режим без сил»)** — у каждой привычки можно задать основную цель *(например, 20 минут чтения)* и минимальную *(5 минут)*. В трудный день отметьте «Минимум»: серия не обнулится, а в **Силе привычки** честно засчитается частичный вклад (`65%`).
- **Отпуск и паузы (заморозка)** — ставьте на паузу все или выбранные привычки на время болезни или поездки: серии и статистика не пострадают.
- **Умная прогрессия цели без искажения истории** — приложение само предложит повысить цель после `N` полных выполнений, при этом прошлые дни сохраняют ту цель, которая действовала тогда.
- **Полезные и вредные привычки** — режимы «Выполнить (не меньше цели)» и «Ограничить / Отказ (не больше лимита)», форматы «Да / Нет» или числовой счётчик с быстрой кнопкой `+шаг`.
- **Быстрые причины пропуска в одно касание** — отмечайте причину срыва (`Устал`, `Болел`, `Забыл`, `Не было времени` или свою) и заметку за день, чтобы видеть статистику пропусков.
- **Гибкая настройка внешнего вида:**
  - Светлая, тёмная и чисто чёрная **AMOLED (`#000000`)** темы, динамические цвета под обои Android 12+, а также **интерактивная 2D-палитра и ввод любого `#HEX`-цвета** для темы и каждой привычки.
  - Настройка **размера интерфейса и шрифта**, **скругления карточек** и **плотности списка**.
  - **4 сменные иконки приложения** прямо в настройках и поддержка монохромных иконок Android 13+.
- **Удобный календарь и навигация:** неделя строго **с понедельника по воскресенье (Пн – Вс)**, годовая карта активности на 52 недели, формат дат из системных настроек телефона, сдвиг конца дня для «сов» (`00:00–05:00`), переключение языка (`Русский / English / Системный`) и корректный возврат жестом «Назад».
- **Виджет рабочего стола и уведомления:** нативный виджет с отметкой привычек в одно нажатие и локальные напоминания с кнопками **«Выполнено»** и **«Минимум»** прямо в шторке.
- **Резервные копии и выгрузка данных:** сохранение и восстановление полной базы в **JSON** и экспорт истории в **CSV** для таблиц Excel (UTF-8 BOM, разделитель `;`, защита от подстановки формул).
- **Проверка обновлений прямо в приложении:** доступ к интернету используется исключительно для проверки новых выпусков в [GitHub Releases](https://github.com/florichdev/habittrack/releases/latest) — без рекламы, трекеров и облачных серверов.

### 🛠 Технологии и сборка

- **Стек:** Kotlin, Jetpack Compose, Material 3, Room (SQLite + KSP), DataStore Preferences, нативный виджет (`AppWidgetProvider`), локальные напоминания (`AlarmManager`).
- **Требования:** JDK 17+, Android SDK (`minSdk = 26`, `targetSdk = 36`).

```bash
# Запуск модульных тестов расчёта серий, силы привычки, сдвига дня и выгрузки JSON/CSV
./gradlew testDebugUnitTest --no-daemon

# Сборка релизного APK
./gradlew assembleRelease --no-daemon
```

---

## 🇬🇧 Overview

**HabitTrack** is a lightweight (~1.8 MB), open-source, privacy-first Android habit tracker built with **Jetpack Compose** and **Material 3**. Zero ads, zero telemetry, zero cloud lock-in, and zero subscriptions.

### ✨ Key Features

- **Mini-Goal ("Low-Energy Mode")** — set both a main target *(e.g., 20 min reading)* and a mini target *(5 min)*. On tough days, mark Minimum to preserve your streak while contributing a fair `0.65` weight to **Habit Strength (EMA)**.
- **Vacation & Sick Pauses (Freeze)** — freeze all or selected habits for any date range without decaying streaks or Habit Strength.
- **Smart Target Progression** — suggests raising your target only after `N` full completions (`DONE`), keeping past history intact via per-entry target snapshots.
- **Build & Quit Habits** — supports `Boolean (Yes/No)` and `Numeric` counters across `At Least (≥)` and `At Most / Quit (≤)` goals.
- **1-Tap Skip Reasons & Daily Notes** — log why a habit was skipped in one tap and track top skip reasons in Statistics.
- **Deep UI Customization:**
  - Light, Dark, and pure `#000000` **AMOLED** modes, dynamic wallpaper colors (Android 12+), plus a full **2D HSV Color Picker & `#HEX` input** for both the app theme and individual habits.
  - Adjustable **UI & text scale**, **card corner roundness**, **list density**, and **4 switchable launcher icons** inside Settings.
- **Calendar, Widget & Notifications:** ISO **Monday – Sunday** week view + 52-week heatmap, system-aware date formatting, **Day Cutoff (`00:00–05:00`)** for night owls, instant `RU / EN` language switch, **1-tap Home Screen Widget**, and actionable notification shade buttons (`Done` / `Minimum`).
- **Data Portability:** local SAF **JSON** backup/restore and Excel-ready **CSV** export.
- **In-App GitHub Releases Updater:** internet access is used strictly to check [GitHub Releases](https://github.com/florichdev/habittrack/releases/latest) for new versions — zero ads or telemetry.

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
