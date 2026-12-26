# HabitTrack

An offline habit tracker for Android and the web. Create habits, track daily progress and build streaks. Your data stays on your device.

[Open web app](https://florichdev.github.io/habittrack/) · [Android releases](https://github.com/florichdev/habittrack/releases) · [Русский](#русский)

## Android and web previews

![Desktop web app with sample habits](docs/demo/web.png)

<details>
<summary>Android emulator and mobile browser</summary>

<img src="docs/demo/android.png" width="320" alt="Native Android app with a starter habit">

<img src="docs/demo/mobile.png" width="320" alt="HabitTrack mobile web view with sample habits">

</details>

## Get started

- **Android** - download the APK from Releases and install it on your device.
- **Web and iOS** - open the web app in your browser. On iOS, use Share > Add to Home Screen for quick access.

Try creating a habit, marking a day complete and reopening the app offline. Export a JSON backup before clearing browser data, uninstalling or changing devices. Use CSV for analysis and JSON to restore or merge data.

## Platform comparison

| Feature | Android | Web / iOS |
|---|---|---|
| Offline tracking and local storage | Yes | After the first load |
| Mini goals, pauses and day boundaries | Yes | Yes |
| JSON backups and CSV export | Yes, including automatic backups via SAF | Manual export |
| Local reminders and snooze | Yes | No |
| Home screen widgets | Yes | No |
| Adaptive colors and alternate icons | Yes | No |
| Keyboard shortcuts and sidebar | No | Wide screens |

## Development

Android uses Kotlin, Jetpack Compose and Room. The web app uses JavaScript modules and a service worker.

```bash
# Android unit tests
./gradlew testDebugUnitTest --no-daemon
# Android release build
./gradlew assembleRelease --no-daemon
# Offline Android build without internet permission
./gradlew assembleRelease -PofflineOnly=true --no-daemon
# Web checks in a POSIX shell
node --check docs/sw.js && for f in docs/js/*.js; do node --check "$f"; done && node --test tests/domain-parity.test.mjs
```

## Русский

[Открыть веб-версию](https://florichdev.github.io/habittrack/) · [Скачать APK](https://github.com/florichdev/habittrack/releases)

Данные хранятся на устройстве. Перед очисткой браузера, удалением приложения или сменой телефона сохраните резервную копию в JSON.

Создавайте привычки, отмечайте прогресс и отслеживайте серии по дням.

### 📱 Версия для iPhone (iOS) и ПК (браузер)

Полноценное офлайн веб-приложение доступно прямо в браузере без установки из магазина:

- **Установка на iPhone:** откройте ссылку в **Safari** → нажмите **"Поделиться" (↑)** → **"На экран "Домой""**. Приложение откроется на весь экран как нативное и продолжит работать полностью без интернета.
- **Использование на ПК:** на широких экранах автоматически включается удобная боковая панель с быстрым переключением разделов и статистикой.
- **Совместимость с Android:** резервные копии в формате **JSON** полностью совместимы между Android-приложением и веб-версией.

### ✨ Главные возможности

- **Эффект жидкого стекла (Liquid Glass)** - полупрозрачные карточки со световыми бликами и мягким градиентным фоном. В настройках есть ползунок прозрачности от **0%** (классический непрозрачный вид) до **100%** (максимальный эффект стекла).
- **Современная типографика** - встроенный шрифт **Montserrat** работает полностью офлайн (TTF в Android, self-hosted WOFF в PWA - без запросов к Google).
- **Мини-цель ("Режим без сил")** - у каждой привычки можно задать основную цель *(например, 20 минут чтения)* и минимальную *(5 минут)*. В трудный день отметьте "Минимум": серия не обнулится, а в **Силе привычки** честно засчитается частичный вклад (`65%`).
- **Отпуск и паузы (заморозка)** - ставьте на паузу все или выбранные привычки на время болезни или поездки: серии и статистика не пострадают.
- **Умная прогрессия цели без искажения истории** - приложение само предложит повысить цель после `N` полных выполнений, при этом прошлые дни сохраняют ту цель, которая действовала тогда.
- **Полезные и вредные привычки** - режимы "Выполнить (не меньше цели)" и "Ограничить / Отказ (не больше лимита)", форматы "Да / Нет" или числовой счётчик с быстрой кнопкой `+шаг`.
- **Быстрые причины пропуска в одно касание** - отмечайте причину срыва (`Устал`, `Болел`, `Забыл`, `Не было времени` или свою) и заметку за день, чтобы видеть статистику пропусков.
- **Гибкая настройка внешнего вида:**
  - Светлая, тёмная и чисто чёрная **AMOLED (`#000000`)** темы, адаптивные цвета под обои Android 12+, а также **интерактивная 2D-палитра и ввод любого `#HEX`-цвета** для темы и каждой привычки.
  - Настройка **размера интерфейса и шрифта**, **скругления карточек** и **плотности списка**.
  - **8 сменных иконок приложения** прямо в настройках (включая стили Стекло, Матовый металл, Неон, Бархатное золото, Закат и т. д.) с поддержкой монохромных иконок Android 13+.
- **Удобный календарь и навигация:** неделя строго **с понедельника по воскресенье (Пн - Вс)**, карта активности на **32 недели** на главном экране и **52 недели** в карточке привычки, лента последних заметок и причин пропусков с привязкой к дням недели, календарный выбор дат для пауз, сдвиг конца дня (`00:00-05:00`), переключение языка (`Русский / English / Системный`), сортировка привычек и горячие клавиши в PWA (`N`, `1-4`, `←/→`, `Esc`).
- **Виджеты Liquid Glass и уведомления (Android):** 3 размера виджетов на рабочий стол (`2×2`, `4×2`, `4×4`) с отметкой привычек в одно нажатие, адаптацией под тему устройства и локальные напоминания с кнопками **"Выполнено"**, **"Минимум"** и **"+30 мин" (Snooze)** прямо в шторке.
- **Резервные копии и выгрузка данных:** сохранение и восстановление базы в **JSON** (режимы **"Объединить"** и **"Заменить всё"**), еженедельный локальный автобэкап в выбранную папку на Android (SAF с ротацией последних 5 файлов), напоминание о бэкапе и выгрузка истории в **CSV** для Excel (UTF-8 BOM, разделитель `;`, защита от подстановки формул).
- **Проверка обновлений прямо в приложении (opt-in):** автопроверка выключена по умолчанию и ограничена троттлингом (не чаще 1 раза в 24 часа); при включении или ручной проверке доступ к интернету используется исключительно для запроса новых выпусков в [GitHub Releases](https://github.com/florichdev/habittrack/releases/latest) - без рекламы, трекеров и облачных серверов. Также доступна 100% офлайн-сборка без разрешения `INTERNET` (`-PofflineOnly=true`). Для релизов в GitHub Actions автоматически публикуется файл `SHA256SUMS.txt`.

### 📊 Возможности платформ (Android vs PWA)

| Возможность | Android | iOS / ПК (PWA) |
| :--- | :---: | :---: |
| Офлайн-работа и хранение только на устройстве | Да | Да (Service Worker + self-hosted шрифты) |
| Мини-цели (`0.65`), паузы (календарь), прогрессия, сдвиг дня | Да | Да |
| Общие бэкапы JSON (слияние и замена) и экспорт CSV (UTF-8 BOM) | Да (+ автобэкап SAF) | Да (напоминания сохраняются при переносе) |
| Локальные напоминания, Snooze и кнопки в шторке | Да | Нет (ограничение браузера / iOS) |
| Виджеты рабочего стола (`2×2`, `4×2`, `4×4`) | Да | Нет |
| 8 сменных иконок и Dynamic Color (Android 12+) | Да | Нет |
| Боковая панель и горячие клавиши (`N`, `1-4`, `←/→`) | Нет | Да (ПК / широкий экран) |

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
