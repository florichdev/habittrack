# Независимый технический и продуктовый аудит HabitTrack

Дата аудита: 2026-12-23
Версия в репозитории: Android `1.3.2` (`versionCode = 7`, `app/build.gradle.kts`), PWA `sw.js` кэш `habittrack-pwa-v1.3.1`
Режим аудита: только исследование, проверки без модификации исходников и рекомендации.

---

## 1. Executive Summary

**Суть продукта.** HabitTrack - локальный, бесплатный, open-source трекер привычек с единым визуальным стилем Liquid Glass для Android (Kotlin + Jetpack Compose) и iOS/ПК (чистый Vanilla JS PWA в `docs/`). Модель ориентирована на устойчивость без наказания: вместо жесткого обнуления серии поддерживаются мини-цели («режим без сил» с весом `0.65` в силе привычки), заморозка на отпуск/болезнь, умная прогрессия цели со снапшотами истории и 1-тап причины пропусков.

**Уровень зрелости.** Крепкий личный MVP / бета-продукт уровня **v1.x**, которым уже можно пользоваться каждый день на Android и в браузере. Код чистый, компактный (37 Kotlin-файлов / 9 947 строк + 4 файла PWA / 3 279 строк) и лишен лишних фреймворков. Однако до статуса «безупречного публичного релиза, который уверенно рекомендуешь другим» проект отделяют конкретные дефекты в безопасности PWA, сохранности данных при импорте/удалении, математике расписания `N раз в неделю`, виджетах и отсутствии CI/автотестов для UI и PWA.

**Главные сильные стороны:**
- **Честная архитектура без оверинжиниринга.** Ноль рекламы, трекеров и тяжелых SDK; минимальный список зависимостей Gradle; отдельная 100% офлайн-сборка (`-PofflineOnly=true`) без разрешения `INTERNET`; чистая PWA без сборщиков и npm-зависимостей.
- **Продуманная предметная модель.** Мини-цели, заморозка, сдвиг конца дня (`00:00-05:00`), снапшоты целей в `HabitEntry`, 4 типа расписаний, общие JSON-бэкапы Android <-> PWA и защита CSV от формульных инъекций.
- **Сильная визуальная идентичность.** Живой слайдер Liquid Glass (`0%-100%`), AMOLED-режим, 2D HSV-палитра с HEX, 8 сменных иконок Android, адаптивная боковая панель на десктопе в PWA.

**Главные недостатки и приоритетные риски (P0):**
1. **Stored XSS в PWA (`HT-01`):** импорт JSON с вредоносным `colorHex` вставляет строку напрямую в `innerHTML` без экранирования и валидации HEX.
2. **Уязвимость экспортируемого ресивера виджета Android (`HT-02`):** `HabitWidgetReceiver` имеет `android:exported="true"` и принимает `ACTION_WIDGET_TOGGLE` без проверки источника, что позволяет сторонним приложениям менять базу привычек.
3. **Риски потери данных (`HT-06`, `HT-07`, `HT-08`, `HT-09`):** импорт JSON без подтверждения и без защиты от пустого файла стирает текущую базу; перенос Android -> PWA -> Android безвозвратно удаляет все напоминания (`reminderHour`/`reminderMinute`); в PWA кнопка удаления привычки сносит всю историю в один клик без диалога; `saveState()` в PWA молча глотает ошибки `localStorage`.
4. **Математические ошибки аналитики для `TIMES_PER_WEEK` (`HT-13`, `HT-14`):** при идеальном выполнении 3 раза в неделю в Пт-Сб-Вс сила привычки падает до `43%` (против `72%` и выше в Пн-Вт-Ср), а процент выполнения за 7/30/90 дней показывает `43%` вместо `100%`.
5. **Невозможность задать цель `0` в PWA (`HT-15`):** в редакторе PWA `parseFloat("0") || 1` превращает цель `0` (например, «0 сигарет») в `1`; аналогичная ошибка при импорте `targetSnapshot = 0`.
6. **DoS/ANR через некорректный `epochDay` (`HT-10`):** экстремальное отрицательное значение даты в JSON вешает расчет серий на миллионы итераций на обеих платформах.

---

## 2. Карта архитектуры и структура проекта

### Проверка утверждений README против фактического кода

| Утверждение в README | Факт по коду | Статус |
| :--- | :--- | :--- |
| Android: Kotlin, Jetpack Compose, Material 3, Room, DataStore, AlarmManager, AppWidgetProvider | Подтверждено (`app/build.gradle.kts`, `HabitsDatabase.kt`, `SettingsStore.kt`, `ReminderScheduler.kt`, `HabitWidgetReceiver.kt`). AGP 9.0.1, Kotlin 2.2.10, KSP, Room 2.7.2, Compose BOM 2025.06.01, `minSdk=26`, `targetSdk=36`. | Подтверждено |
| Веб-версия в `docs/`: чистые HTML/CSS/JS + Service Worker | Подтверждено (`docs/index.html`, `styles.css`, `app.js`, `sw.js`, `manifest.json`). Суммарный вес папки `docs/` 416.9 КБ. | Подтверждено |
| Встроенный шрифт Montserrat работает полностью офлайн | **Частично ложно.** В Android шрифты `montserrat_*.ttf` (861.7 КБ) вшиты в `app/src/main/res/font/`. В PWA (`docs/index.html:19-21`) шрифт тянется с `fonts.googleapis.com` и `fonts.gstatic.com`, причем без `crossorigin` на `<link rel="stylesheet">`, из-за чего `sw.js:41` (`resp.status === 200`) не кэширует opaque-ответ таблицы стилей. | Расхождение |
| Интернет используется только для GitHub Releases, без телеметрии | **В Android подтверждено** (единственный сетевой вызов `GitHubUpdateChecker.kt:43`, полностью вырезаемый при `-PofflineOnly=true`), но автопроверка включена по умолчанию (`autoCheckUpdates = true`). **В PWA** идут запросы к Google Fonts. | Частичное расхождение |
| Годовая карта на 52 недели | На экране деталей 52 недели (`HabitDetailScreen.kt:296`, `docs/app.js:1692`), на главном экране 32 недели (`HomeScreen.kt:649`, `docs/app.js:1573`). | Частичное расхождение |
| Формат дат `дд.мм.гггг` | В PWA принудительно `dd.MM.yyyy` (`fmtCisDate`). В Android на главном экране и в паузах используется системный формат телефона (`DateFormatting.formatSystemShortDate`), а `dd.MM.yyyy` только в дате релиза GitHub. | Частичное расхождение |
| Размер APK ~2.3 МБ | **Не проверено** (нет JDK в окружении для `assembleRelease`). Только шрифты `res/font` весят 861.7 КБ + `mipmap-xxhdpi` 174.4 КБ. | Не проверено |

### Структура репозитория и роли компонентов

```text
habittrack-main/
├── app/
│   ├── build.gradle.kts                 # Сборка, -PofflineOnly=true, R8 (-dontobfuscate), signing
│   ├── proguard-rules.pro               # Правила сохранения Room, виджетов и ресиверов
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml      # INTERNET, POST_NOTIFICATIONS, RECEIVE_BOOT_COMPLETED, 8 alias-иконок, 6 ресиверов
│       │   ├── res/                     # Шрифты Montserrat (5 TTF), 8 иконок, 4 layout виджетов, цвета day/night/v31, strings ru/en
│       │   └── java/ru/florichdev/habits/
│       │       ├── HabitsApp.kt         # Application: создание AppContainer и NotificationChannel
│       │       ├── MainActivity.kt      # Единая Activity, ручная навигация (tabs + overlay), SAF export/import, модалки
│       │       ├── di/AppContainer.kt   # Простой ручной DI (HabitsDatabase, SettingsStore, HabitRepository)
│       │       ├── domain/
│       │       │   ├── model/HabitModels.kt       # Иммутабельные доменные модели и UserSettings
│       │       │   └── logic/
│       │       │       ├── LogicalClock.kt        # Сдвиг конца дня (0..5ч) и начало ISO-недели (Пн)
│       │       │       ├── ScheduleEvaluator.kt   # Расписания, паузы, оценка числового статуса и resolveDayStatus
│       │       │       ├── HabitScoreCalculator.kt# EMA-сила привычки (вес MIN_DONE = 0.65)
│       │       │       ├── StreakCalculator.kt    # Дневные и недельные серии
│       │       │       ├── StatsAggregator.kt     # Сводная статистика, 7/30/90д, дни недели, прогрессия
│       │       │       ├── BackupSerializer.kt    # JSON v1 (лимит 5 МБ) и CSV (UTF-8 BOM, ';', защита от формул)
│       │       │       └── VersionComparator.kt   # SemVer-сравнение тегов GitHub Releases
│       │       ├── data/
│       │       │   ├── db/Entities.kt, HabitDaos.kt, HabitsDatabase.kt # Room v1 (4 таблицы, FK CASCADE)
│       │       │   ├── prefs/SettingsStore.kt     # DataStore Preferences
│       │       │   ├── repository/HabitRepository.kt # CRUD, quickTapDay, setDayStatus, импорт/экспорт
│       │       │   └── update/GitHubUpdateChecker.kt # HttpURLConnection GET releases/latest
│       │       ├── notifications/       # ReminderScheduler, ReminderReceiver, NotificationActionReceiver, BootReceiver
│       │       ├── widget/HabitWidgetReceiver.kt  # 3 провайдера AppWidgetProvider (2x2, 4x2, 4x4)
│       │       └── ui/
│       │           ├── viewmodel/HabitsViewModel.kt # Единый combine() -> StateFlow<HabitsUiState>
│       │           ├── theme/Theme.kt             # Material 3, AMOLED, Dynamic Color, HSV-акценты, LiquidGlassBackdrop
│       │           ├── i18n/AppStrings.kt         # Словари RU/EN
│       │           ├── util/AppIconManager.kt, DateFormatting.kt
│       │           ├── components/                # HabitComponents, DayActionSheet, ColorPickerDialog, ReleaseNotesFormatter
│       │           └── screens/                   # Home, HabitDetail, HabitEditor, StatsOverview, Vacation, Settings
│       ├── offline/AndroidManifest.xml  # Манифест без INTERNET для -PofflineOnly=true
│       └── test/java/.../DomainMathTest.kt # 17 JUnit-тестов доменной логики
└── docs/                                # PWA для GitHub Pages (iOS + Desktop)
    ├── index.html                       # Shell (sidebar >=900px, bottom-nav <900px, modal, toast)
    ├── styles.css                       # 1047 строк: CSS-переменные, Liquid Glass, AMOLED, адаптивность
    ├── app.js                           # 2093 строки: IIFE-монолит (i18n, математика, localStorage, рендер, модалки)
    ├── sw.js                            # Service Worker (precache + stale-while-revalidate)
    ├── manifest.json                    # Web App Manifest (standalone, 180px + 512px иконки)
    └── icon.png, apple-touch-icon.png   # PNG 512x512 и 180x180
```

### Поток данных и дублирование логики

- **Android** использует однонаправленный поток (UDF): `Room Flow + DataStore Flow -> HabitsViewModel.uiState (StateFlow) -> Compose Screens -> ViewModel intents -> HabitRepository -> Room + Widget + AlarmManager`.
- **PWA** хранит весь снимок в объекте `state` внутри `localStorage` (`habittrack_pwa_state_v1`). Любое изменение вызывает `saveState()` и полную перерисовку `render()`.
- **Дублирование Kotlin <-> JS:** вся математика (`LogicalClock`, `ScheduleEvaluator`, `HabitScoreCalculator`, `StreakCalculator`, `StatsAggregator`, `BackupSerializer`) вручную переписана в `docs/app.js:265-806`. Сейчас логика совпадает на ~90%, но уже проявились расхождения: потеря `reminderHour/Minute` в PWA, разное поведение при `targetValue = 0`, разные поля на экране деталей и разные fallback-правила при импорте.

### Что сделано хорошо и стоит сохранить

1. **Простой ручной DI (`AppContainer`) и отсутствие лишних библиотек.** Не нужен ни Hilt, ни Koin, ни Retrofit, ни Navigation Compose с тяжелыми графами.
2. **Чистый `domain/logic` в Android.** Расчеты отделены от Android Framework (`LocalDate`, чистые функции), их легко тестировать на JVM.
3. **Снапшоты целей (`targetSnapshot`, `minTargetSnapshot`) в `HabitEntry`.** Архитектурно правильный способ менять цели без переписывания истории (нужно только исправить их использование при редактировании прошлых дней).
4. **Поддержка `-PofflineOnly=true`.** Редкое и ценное решение для privacy-first приложения.
5. **Отказ от фреймворков в PWA.** Чистый HTML/CSS/JS гарантирует мгновенный старт, простоту хостинга на GitHub Pages и долговечность без поломок от npm-обновлений (но `app.js` стоит разбить на ES-модули без сборщика).

---

## 3. Матрица реализованных возможностей Android / PWA

Обозначения: **Работает** (подтверждено кодом), **Частично** (есть баг или урезано), **Отсутствует**, **Не проверено в рантайме** (подтверждено статически, не запущено на устройстве/браузере).

| Возможность | Android | PWA (`docs/`) | Комментарий и паритет |
| :--- | :--- | :--- | :--- |
| Булевы (`Да/Нет`) и числовые привычки (`+шаг`) | Работает* | Частично | В PWA нельзя задать числовую цель `0` (`HT-15`). |
| Режимы `AT_LEAST` (≥) и `AT_MOST` (≤ / отказ) | Частично | Частично | Прошлые неотмеченные дни для `AT_MOST` рвут серию (`HT-19`). |
| Мини-цель («без сил», вес `0.65`) | Работает* | Работает* | В редакторах нет проверки `minTarget < target` / `> target`. |
| Расписания: Ежедневно / Дни недели / Каждые N дней | Работает* | Работает* | Общий баг с бэкфиллом до `createdEpochDay` (`HT-18`). |
| Расписание `N раз в неделю` (`TIMES_PER_WEEK`) | Частично | Частично | Серии работают, но EMA-сила и `rate7/30/90` считают неверно (`HT-13`, `HT-14`). |
| Отпуск и заморозка (глобальные и точечные паузы) | Работает* | Частично | В PWA при удалении привычки паузы не удаляются (`HT-08`); `totalFrozen` не считает дни из `PausePeriod` (`HT-18`). |
| Умная прогрессия цели со снапшотами | Частично | Частично | При редактировании прошлого дня статус оценивается по новой цели (`HT-16`). |
| Причины пропусков (1 тап) и заметки за день | Работает* | Работает* | В Android дефолтные причины в БД всегда на русском (`HT-25`). |
| Сортировка порядка привычек (Reorder) | Частично | Отсутствует | В Android только внутри одной группы `TimeOfDay`; в PWA нет совсем. |
| Категории и группировка по времени суток | Работает* | Работает* | Полный паритет. |
| Архив привычек (скрыть / вернуть) | Работает* | Работает* | Нет Undo при архивации и нет подтверждения удаления из архива (`HT-08`). |
| Календарь месяца (Пн-Вс) и годовая карта (52/32 нед.) | Работает* | Работает* | На главной 32 недели, в деталях 52 недели. |
| Общая статистика и детальный экран привычки | Работает* | Частично | В PWA на деталях нет счетчиков `totalDone/Min/Frozen` и причин пропусков. |
| Сдвиг конца дня (`00:00-05:00`) | Работает* | Частично | В PWA дата не обновляется при возврате на вкладку на следующий день (`HT-27`). |
| Liquid Glass (`0-100%`), Light/Dark/AMOLED, 2D HSV + HEX | Работает* | Работает* | В Android тормозит слайдер на больших базах (`HT-22`). |
| Dynamic Color (Android 12+) и 8 сменных иконок | Работает* | Отсутствует | Платформенное ограничение PWA (ожидаемо). |
| Локальные напоминания + кнопки в шторке | Частично | Отсутствует | В Android нет `MY_PACKAGE_REPLACED` и проверки недельной квоты (`HT-23`); в PWA нет уведомлений (ограничение iOS/веба без push-сервера). |
| Виджеты рабочего стола (`2×2`, `4×2`, `4×4`) | Частично | Отсутствует | Баг черного текста в AMOLED, устаревший `todayEpoch`, открытый broadcast (`HT-02`, `HT-21`). |
| Бэкап JSON (двусторонняя совместимость) | Частично | Частично | PWA теряет `reminderHour/Minute`, портит `targetSnapshot = 0`, XSS через `colorHex`, нет подтверждения перезаписи (`HT-01`, `HT-06`, `HT-07`). |
| Экспорт CSV (UTF-8 BOM, `;`, защита от формул) | Работает* | Работает* | Хороший паритет; стоит очищать внутренние `\r`. |
| Офлайн-работа | Работает* | Частично | В PWA шрифт Montserrat грузится из сети и не кэшируется из-за opaque response (`HT-03`). |
| Обновление из GitHub Releases | Частично | Не применимо | Нет проверки URL-схемы/домена и SHA-256 (`HT-05`). |

*\*Помечено звездочкой: проверено по исходному коду, без запуска на физическом Android-устройстве или в живом браузере.*

---

## 4. Оценка проекта по 10-балльной шкале

| Направление | Балл | Обоснование |
| :--- | :---: | :--- |
| **Архитектура** | **7.5 / 10** | Чистое разделение слоев в Android (`domain`/`data`/`ui`), легкий DI, ноль лишних зависимостей. Минусы: монолит `app.js` на 2093 строки, дублирование всей математики между Kotlin и JS, общий тяжелый `combine()` в `HabitsViewModel`. |
| **Качество кода** | **7.0 / 10** | Читаемый, аккуратный Kotlin и понятный JS. Минусы: ~230 строк мертвого UI-кода в `HabitComponents.kt`, мутация state в композиции (`MainActivity.kt:374`), полная пересборка DOM через `innerHTML` в PWA. |
| **Бизнес-логика** | **6.5 / 10** | Отличная концепция (мини-цели, заморозка, снапшоты, 4 расписания), но серьезные баги в `TIMES_PER_WEEK` (EMA и проценты), `targetValue = 0` в PWA, редактировании прошлых дней со снапшотами и `totalFrozen`. |
| **Надежность данных** | **5.5 / 10** | Хорошая реляционная схема Room с FK CASCADE и транзакцией импорта, но критичны: перезапись всей БД без подтверждения, потеря напоминаний при обмене с PWA, удаление привычек без подтверждения в PWA, проглатывание ошибок `localStorage`, отсутствие экспорта схем Room и защиты от экстремальных `epochDay`. |
| **Безопасность** | **5.0 / 10** | Подтвержденный Stored XSS в PWA через `colorHex`, открытый `ACTION_WIDGET_TOGGLE` в экспортируемом ресивере Android, отсутствие валидации URL и SHA-256 в апдейтере, внешние запросы к Google Fonts в PWA и opt-out автопроверка GitHub при старте. |
| **Производительность** | **6.5 / 10** | Легкий стек и быстрый старт в теории, но пересчет всей аналитики на Main thread при движении слайдера Liquid Glass, аллокации `LocalDate` внутри `Canvas` `YearHeatmapView`, полный `innerHTML = ''` на каждый тап в PWA и неограниченный цикл `StreakCalculator`. |
| **UX / UI** | **8.0 / 10** | Цельный, свежий Liquid Glass, удачная иерархия, 1-тап ежедневные отметки, мягкая мотивация без давления. Минусы: прыгающий скролл модалки редактора в PWA, нет Undo/подтверждений опасных действий, бедный выбор дат пауз (`-1/0/+1`), баг виджета в AMOLED. |
| **Доступность (a11y)** | **4.5 / 10** | В Android элементы меньше `48 dp` (`34-40 dp`) и много иконок без `contentDescription`. В PWA стоит `user-scalable=no`, нет `aria-label` на клетках дней и нет управления фокусом в модалках. |
| **Тестирование** | **4.0 / 10** | Есть 17 качественных юнит-тестов доменной логики на Android, но 0 тестов репозитория/Room/миграций/UI/виджетов/напоминаний и 0 тестов для PWA (`docs/app.js`). Нет CI. |
| **Кроссплатформенность** | **7.0 / 10** | Впечатляющий охват Android + iOS PWA + Desktop PWA с единым JSON. Снижено из-за потери напоминаний в round-trip, отсутствия reorder и части статистики в PWA, отставания версии `sw.js` (`1.3.1` vs `1.3.2`) и рисков `localStorage` на iOS Safari. |
| **Документация** | **7.0 / 10** | Хороший двуязычный README и MIT LICENSE. Минусы: нет скриншотов/GIF, нет таблицы различий Android/PWA, нет инструкции сборки `-PofflineOnly=true`, есть фактические расхождения по шрифту в PWA и 52 неделям. |
| **Готовность к публичному релизу** | **5.5 / 10** | Для личного использования уже годно, но для публичной рекомендации критичны `HT-01` (XSS), `HT-02` (виджет), `HT-06..HT-09` (потери данных), `HT-13..HT-15` (ошибки математики/нуля), CI и SHA-256 релизов. |

**Итоговый взвешенный балл: 6.2 / 10** (приоритетный вес у надежности данных, безопасности и бизнес-логики). После закрытия задач P0 и P1 проект без переписывания архитектуры легко выйдет на **8.5+ / 10**.

---

## 5. Реестр проблем

Обозначения типа: **[Дефект]** (подтверждено кодом/расчетом), **[Риск]** (подтвержденный вектор отказа/уязвимости), **[Долг]** (архитектурный/кодовый долг).

### Безопасность и приватность

| ID | Тип | Критичность / Вероятность | Файл и строки | Причина, последствия и воспроизведение | Рекомендация и сложность |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **HT-01** | Дефект | **Critical** / Средняя | `docs/app.js:745, 1174-1176, 1501, 1507-1508, 1634, 1753-1757` | При импорте JSON, если нет `colorArgb`, поле `colorHex` принимается без валидации и напрямую вставляется в HTML-атрибуты `style="..."` через `innerHTML`. **Последствия:** Stored XSS в PWA (кража/подмена `localStorage`). **Воспроизведение:** импортировать JSON с `"colorHex": "\"><img src=x onerror=alert(1)>"`. | Валидировать `colorHex` строгим regex `/^#[0-9A-Fa-f]{6}$/` с fallback `#00BFA5` и экранировать все значения при рендере. **S** |
| **HT-02** | Дефект | **High** / Низкая-средняя | `app/src/main/AndroidManifest.xml:157-159`, `HabitWidgetReceiver.kt:79-93` | `HabitWidgetReceiver` экспортирован (`exported="true"` для `APPWIDGET_UPDATE`), но внутри `onReceive` обрабатывает кастомный `ACTION_WIDGET_TOGGLE` и вызывает `quickTapDay()`. **Последствия:** любое стороннее приложение на Android может послать broadcast и испортить историю привычек. | Вынести обработку `ACTION_WIDGET_TOGGLE` в отдельный `WidgetActionReceiver` с `android:exported="false"` (по аналогии с `NotificationActionReceiver`). **S** |
| **HT-03** | Дефект | **Medium** / Высокая | `docs/index.html:19-21`, `docs/sw.js:34, 39-48` | PWA подключает Google Fonts с внешних серверов, а `sw.js` использует Stale-While-Revalidate (делает запросы к Google при каждом визите онлайн). Кроме того, `<link rel="stylesheet">` без `crossorigin` дает opaque response (`status === 0`), который не проходит `resp.status === 200` в `sw.js:41` и не кэшируется офлайн. | Положить self-hosted `woff2` шрифта Montserrat прямо в `docs/fonts/` и добавить в `CORE_ASSETS` в `sw.js`. Удалить обращения к `fonts.googleapis.com` и `fonts.gstatic.com`. **S** |
| **HT-04** | Риск | **Medium** / Высокая | `HabitModels.kt:149`, `SettingsStore.kt:71`, `HabitsViewModel.kt:111-120` | `autoCheckUpdates = true` по умолчанию: на каждом холодном старте обычной сборки отправляется GET на `api.github.com`, раскрывая IP и время запусков без согласия пользователя. | По умолчанию сделать `autoCheckUpdates = false` (или спрашивать 1 раз при первом запуске) и добавить троттлинг (не чаще 1 раза в 24 часа). **S** |
| **HT-05** | Риск | **Medium** / Низкая | `GitHubUpdateChecker.kt:78-97`, `MainActivity.kt:194-198, 522-548` | `openUrl` открывает `apkDownloadUrl`/`releasePageUrl` из JSON через `ACTION_VIEW` без проверки схемы `https://` и домена `github.com`. Нет публикации и проверки SHA-256 контрольной суммы APK. | Проверять `Uri.parse(url)` на `scheme == "https"` и доверенный хост (`github.com` / `objects.githubusercontent.com`). Публиковать `SHA256SUMS.txt` в релизах и показывать хеш/инструкцию. **S** |

### Надежность данных и импорт/экспорт

| ID | Тип | Критичность / Вероятность | Файл и строки | Причина, последствия и воспроизведение | Рекомендация и сложность |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **HT-06** | Дефект | **Critical** / Высокая | `HabitRepository.kt:264-301`, `MainActivity.kt:259-266`, `docs/app.js:714-787` | Импорт JSON немедленно стирает всю текущую БД без диалога подтверждения и без проверки на пустой массив `habits: []`. В Android напоминания отменяются (`HabitRepository.kt:268`) до старта транзакции Room: при ошибке отката алармы останутся отмененными. | 1) Добавить предпросмотр бэкапа (сколько привычек/записей) и явное подтверждение перезаписи. 2) Отменять старые напоминания только после успешного `withTransaction`. 3) Отклонять пустой бэкап без отдельного подтверждения. **M** |
| **HT-07** | Дефект | **High** / Высокая | `docs/app.js:683-705, 727-768`, `HabitRepository.kt:279` | 1) PWA не хранит и не экспортирует `reminderHour`/`reminderMinute`, поэтому перенос Android -> PWA -> Android удаляет все напоминания. 2) В `docs/app.js:763` `Number(e.targetSnapshot) || 1` превращает `0` в `1`. 3) `if (h.id)` (`docs/app.js:730`) и `if (h.id != 0L)` (`HabitRepository.kt:279`) теряют записи привычек с `id === 0`. 4) В `docs/app.js:736` `Number(null)` дает `0 >= 0`, подменяя отсутствующий `targetValue` на `0`. | Сохранять `reminderHour`/`reminderMinute` в PWA как passthrough-поля; заменить `|| 1` на явную проверку `Number.isFinite`; маппить ID при `h.id != null`. **S** |
| **HT-08** | Дефект | **High** / Высокая | `docs/app.js:1625-1629, 1962, 1822`, `SettingsScreen.kt:681`, `HabitDetailScreen.kt:348`, `VacationScreen.kt:240` | В PWA нажатие `×` на экране привычки и `Удалить` в архиве мгновенно удаляют привычку и всю историю без подтверждения и Undo. Кроме того, в PWA не удаляются паузы (`state.pauses`) этой привычки, оставляя сиротские карточки `#`. В Android удаление из архива и удаление пауз также без подтверждения. | Добавить диалог подтверждения перед любым безвозвратным удалением (и Undo-снекбар/тост для архивации и удаления пауз). В PWA каскадно фильтровать `state.pauses` при удалении привычки. **S** |
| **HT-09** | Дефект | **High** / Средняя | `docs/app.js:404-408` | `saveState()` глотает любые исключения `localStorage.setItem` (`catch (_) {}`). При переполнении квоты или в приватном режиме Safari пользователь продолжает отмечать привычки, но теряет все изменения после перезагрузки. Не вызывается `navigator.storage.persist()`. | Показывать явное предупреждение при ошибке записи, вызывать `navigator.storage.persist?.()`, добавить индикатор заполнения и периодическое напоминание о локальном JSON-бэкапе. В перспективе (P2) добавить слой IndexedDB с миграцией из `localStorage`. **M** |
| **HT-10** | Дефект | **High** / Средняя | `BackupSerializer.kt:123, 145`, `StreakCalculator.kt:50`, `docs/app.js:539, 748, 760` | Отсутствует проверка диапазона `epochDay` и `createdEpochDay` при импорте JSON. Значение вроде `-10000000` или `NaN` (в JS) проходит импорт, после чего цикл `for (day in startEpoch..todayEpoch)` в `StreakCalculator` (в отличие от `HabitScoreCalculator`, где есть лимит 365 дней) крутит миллионы итераций, вызывая ANR / зависание вкладки. | Валидировать `epochDay` в разумном диапазоне (например, `2000-01-01` .. `today + 3650`), отбрасывать `NaN`/неконечные числа в JS и ограничить глубину перебора в `StreakCalculator` (например, итерировать от `max(startEpoch, todayEpoch - 36500)` или по отсортированным записям). **S** |
| **HT-11** | Дефект | **Medium** / Низкая | `MainActivity.kt:220-225, 258-266, 278-283` | 1) Если `openOutputStream(uri)` вернет `null`, экспорт JSON/CSV ничего не запишет, но покажет сообщение об успехе. 2) `viewModel.importJson(raw)` парсит до 5 МБ JSON на Main thread (`BackupSerializer.fromJson` не обернут в `Dispatchers.IO`/`Default`). | Заменить `?.use` на `?: error("Cannot open output stream")` и выполнять `importJson` в `withContext(Dispatchers.IO)`. **S** |
| **HT-12** | Долг | **Medium** / Средняя | `HabitsDatabase.kt:16-18`, `app/build.gradle.kts:97-99` | Room настроен с `exportSchema = false`, `room.schemaLocation` не указан. Любое добавление поля в `HabitEntity` потребует ручной миграции без JSON-эталонов и `MigrationTestHelper`. | Включить `exportSchema = true`, задать `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` и закоммитить `1.json`. **S** |

### Бизнес-логика и аналитика привычек

| ID | Тип | Критичность / Вероятность | Файл и строки | Причина, последствия и воспроизведение | Рекомендация и сложность |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **HT-13** | Дефект | **High** / Высокая | `HabitScoreCalculator.kt:45-78`, `docs/app.js:489-500` | В EMA для `TIMES_PER_WEEK` каждый прошедший пустой день штрафуется (`score *= multiplier`), если `weekCompleted < weeklyQuota`. **Воспроизведение (подтверждено в Node):** привычка «3 раза в неделю», 12 недель идеального соблюдения: Пн-Вт-Ср дает **72%**, Пн-Ср-Пт **53%**, Пт-Сб-Вс **43%**. Плюс `MIN_DONE` дает `0.65` квоты в EMA, но `1.0` в `StreakCalculator`. | Считать EMA для `TIMES_PER_WEEK` понедельно (как в Loop Habit Tracker: по итогам завершенной ISO-недели с учетом `effectiveQuota` замороженных дней, а для текущей недели добавлять только положительный вклад без досрочного штрафа). **M** |
| **HT-14** | Дефект | **High** / Высокая | `ScheduleEvaluator.kt:28`, `StatsAggregator.kt:57, 108-115`, `docs/app.js:423, 550-585` | `isScheduledOn` для `TIMES_PER_WEEK` всегда возвращает `true`. В `completionRate(7/30/90)` и `weekdayRates` каждый день отдыха попадает в знаменатель как пропуск. **Воспроизведение:** 100% соблюдение привычки «3 раза в неделю» за 28 дней показывает `43%` вместо `100%`. | В `completionRate` для `TIMES_PER_WEEK` считать `credited / expectedQuotaInWindow` (по полным и текущим неделям с поправкой на `FROZEN`), а в `weekdayRates` показывать долю активности по дням недели отдельно от знаменателя пропусков. **M** |
| **HT-15** | Дефект | **High** / Высокая | `docs/app.js:1202`, `HabitEditorScreen.kt:157-162`, `ScheduleEvaluator.kt:62-80` | 1) В PWA `parseFloat(value) || 1` не дает сохранить цель `0` (критично для «0 сигарет / ≤ 0»). 2) В Android для `AT_LEAST` можно сохранить `targetValue = 0.0`, из-за чего `0.0 >= 0.0` сразу дает `DONE`. 3) Ни в Android, ни в PWA не проверяется корректность пары `target` / `minTarget` (`minTarget < target` для `AT_LEAST`, `minTarget > target` для `AT_MOST`). | В PWA проверять `Number.isFinite(parsed)` вместо `|| 1`. Запретить `target <= 0` для `AT_LEAST` (разрешить `0` только для `AT_MOST`) и добавить явную валидацию `minTarget` в редакторах обеих платформ. **S** |
| **HT-16** | Дефект | **High** / Средняя | `HabitRepository.kt:121-126, 165-170`, `DayActionSheet.kt:131, 145`, `docs/app.js:620, 1037-1038, 1088` | При редактировании числовой записи за прошлый день статус пересчитывается по текущей `habit.targetValue`, но в запись сохраняется старый `existing.targetSnapshot`. **Последствия:** в истории возникает противоречие (цель была 10, ввели 12, но при новой цели 20 день помечается `MISSED`). | Использовать `val effTarget = existing?.targetSnapshot ?: habit.targetValue` и `effMinTarget` при пересчете статуса и предзаполнении `DayActionSheet` для существующих записей. **S** |
| **HT-17** | Дефект | **Medium** / Средняя | `HabitRepository.kt:155`, `DayActionSheet.kt:280-283`, `docs/app.js:1080-1096` | 1) В Android `setDayStatus(..., DayStatus.NONE, customValue = null)` оставляет `existing.value > 0`, после чего `resolveDayStatus` снова считает день выполненным. 2) В PWA сохранение пустого поля числа при выбранном `DONE` записывает `status = 'DONE', value = 0`. | При `status == DayStatus.NONE` всегда обнулять `value = 0.0`. В PWA при `DONE` и пустом инпуте подставлять `effTarget`. **S** |
| **HT-18** | Дефект | **Medium** / Средняя | `ScheduleEvaluator.kt:21`, `StreakCalculator.kt:44`, `StatsAggregator.kt:35-46, 52, 99`, `docs/app.js:565-575` | 1) Если отметить день раньше `createdEpochDay`, `isScheduledOn` возвращает `false` для всех дней до `createdEpochDay` - пропуски между ранней отметкой и датой создания не рвут серию, а `rate7/30/90` вообще не видят эти дни. 2) `totalFrozen` считает только ручные записи `HabitEntry(FROZEN)`, игнорируя все дни из `PausePeriod`. | При бэкфилле раньше `createdEpochDay` сдвигать `createdEpochDay` назад (или проверять расписание без отсечки по `createdEpochDay` внутри `startEpoch..todayEpoch`). Для `totalFrozen` объединять ручные записи `FROZEN` и уникальные дни `PausePeriod` в рамках `startEpoch..todayEpoch`. **S** |
| **HT-19** | Риск | **Medium** / Средняя | `ScheduleEvaluator.kt:87-115`, `HabitsViewModel.kt:195-198`, `docs/app.js:1377-1378, 2044` | 1) Для `AT_MOST` («Не курить / ≤ 2 кофе») любой неотмеченный прошлый день (`NONE`) считается провалом и обнуляет серию, без подсказки в UI. 2) Счетчик «Выполнено сегодня» считает все выполненные привычки (включая выполненные в день отдыха), поэтому может показывать `4 / 3`, а в сайдбаре PWA (`docs/app.js:2044`) ширина полосы не ограничена `100%`. | Явно документировать в редакторе `AT_MOST`, что день нужно подтверждать (или добавить опцию автоподтверждения на уровне привычки в P2). Ограничить `pctT` через `Math.min(100, ...)` и либо считать `doneToday` среди запланированных, либо показывать `+1 бонус`. **S** |
| **HT-20** | Риск | **Medium** / Низкая | `HabitRepository.kt:103-136, 185-211` | `quickTapDay` читает `existing`, вычисляет `nextVal`, затем `upsertEntry` снова читает `existing` вне транзакции Room. При быстрых двойных тапах или одновременном клике из виджета и приложения возможна потеря инкремента `+шаг`. | Обернуть read-modify-write в `quickTapDay` и `setDayStatus` в `db.withTransaction { ... }`. **S** |

### Android: виджеты, производительность, напоминания, жизненный цикл

| ID | Тип | Критичность / Вероятность | Файл и строки | Причина, последствия и воспроизведение | Рекомендация и сложность |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **HT-21** | Дефект | **High** / Высокая | `HabitWidgetReceiver.kt:87-88, 164-200, 266`, `SettingsStore.kt:131`, `xml-v31/habit_widget_info.xml:9` | 1) **Нечитаемый виджет в AMOLED:** при светлой теме ОС и темной/AMOLED теме приложения `rootBgRes = widget_bg_amoled` (черный), а цвета текста берутся из `values/colors.xml` (`#0F172A` - черный текст на черном фоне). 2) В `PendingIntent` запечен `todayEpoch`: утром до срабатывания `APPWIDGET_UPDATE` (раз в 30+ мин, задерживается Doze) тап отметит **вчерашний день**. 3) `setDayCutoffHour` не обновляет виджеты. 4) Двойной рендер виджета на каждый тап. 5) На Android 12+ средний виджет `4×2` имеет `targetCellHeight="3"` (`4×3`). | 1) Задавать цвета текста виджета явно по вычисленному `isDark`, а не только через `values-night`. 2) Вычислять `LogicalClock.logicalToday(settings.dayCutoffHour)` внутри ресивера при получении клика (а не брать из Intent). 3) Обновлять виджеты при смене `dayCutoffHour` и убрать дублирующий вызов в `HabitWidgetReceiver`. 4) Исправить `targetCellHeight="2"` в `xml-v31`. **M** |
| **HT-22** | Дефект | **High** / Средняя | `HabitsViewModel.kt:101-241`, `HabitComponents.kt:703-731` | 1) `liveGlassOverrideFlow` входит в общий `combine` без `.flowOn(Dispatchers.Default)`: при движении слайдера Liquid Glass на каждый кадр на Main thread пересчитывается вся аналитика всех привычек. 2) `YearHeatmapView` внутри `Canvas` вызывает `firstMonday.plusDays` и `resolveDayStatus` (224-364 раза на карточку) на каждый draw-проход. | 1) Вынести `liveGlassOverrideFlow` и чисто визуальные настройки из `combine` расчета статистики; перенести `combine` на `Dispatchers.Default`. 2) Предвычислять массив статусов heatmap в `remember(habit, entriesByDay, pauses, today, weeksCount)`. **M** |
| **HT-23** | Дефект | **Medium** / Средняя | `AndroidManifest.xml:146-154`, `BootReceiver.kt:15-18`, `ReminderReceiver.kt:40-44, 62`, `ReminderScheduler.kt:40` | 1) `BootReceiver` не слушает `ACTION_MY_PACKAGE_REPLACED` (риск потери напоминаний после обновления APK) и `ACTION_DATE_CHANGED` (виджет не обновляется в полночь). 2) При задержке Doze напоминания с `23:50` до `00:10` `forceNextDay = true` планирует следующий аларм на послезавтра, пропуская целый день. 3) Для `TIMES_PER_WEEK` уведомление приходит даже после закрытия недельной квоты. 4) `setAndAllowWhileIdle` неточен в Doze (осознанный компромисс без `SCHEDULE_EXACT_ALARM`). | Добавить `MY_PACKAGE_REPLACED` в `BootReceiver`; планировать следующий будильник через расчет ближайшего будущего времени по часам/минутам с буфером (без слепого `forceNextDay`, если время уже впереди сегодня); проверять выполненную недельную квоту для `TIMES_PER_WEEK` перед показом уведомления. **M** |
| **HT-24** | Дефект | **Medium** / Средняя | `MainActivity.kt:146-150, 374-375` | `currentTab`, `overlay` и диалоги используют `remember` вместо `rememberSaveable` (теряются при process death, когда ОС выгружает приложение в фоне). В строке 374 мутация `overlay = OverlayRoute.None` происходит прямо во время композиции. | Перевести `currentTab` и идентификатор открытого экрана на `rememberSaveable`, а закрытие несуществующей детали вынести в `LaunchedEffect(item)`. **S** |

### Локализация, доступность, PWA и качество кода

| ID | Тип | Критичность / Вероятность | Файл и строки | Причина, последствия и воспроизведение | Рекомендация и сложность |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **HT-25** | Дефект | **Medium** / Высокая | `AppStrings.kt:560`, `ReminderReceiver.kt:68`, `HabitWidgetReceiver.kt:162`, `HabitsDatabase.kt:36`, `HabitRepository.kt:292`, `values-en/strings.xml`, `MainActivity.kt:497`, `docs/app.js:357, 1496` | 1) При системном языке, отличном от `en` (например, `de`, `es`, `fr`), и Android, и PWA выбирают русский вместо английского. 2) Дефолтные причины пропуска в Room всегда пишутся по-русски. 3) В `values-en/strings.xml` нет строк `widget_compact_*` и `widget_large_*`. 4) Захардкожены `"МБ"` (`MainActivity.kt:497`) и `"мин."` (`docs/app.js:1496`). | Включать русский при `lang in setOf("ru", "uk", "be", "kk")` (или строго `"ru"`), а для всех остальных языков - английский. Добавить недостающие строки в `values-en/strings.xml`, локализовать `"MB"`/`"min"` и переводить стандартные причины пропуска при отображении. **S** |
| **HT-26** | Дефект | **Medium** / Высокая | `docs/index.html:5`, `docs/app.js:1528-1570`, `HabitComponents.kt:562-584`, `HomeScreen.kt:327, 366, 578`, `HabitDetailScreen.kt:100, 107`, `HabitEditorScreen.kt:134, 141` | 1) В PWA `maximum-scale=1.0, user-scalable=no` нарушает WCAG 1.4.4 (блокирует зум). Нет `aria-label` на пузырьках дней и кнопках календаря, нет focus-trap в модалках. 2) В Android `HabitDayBubble` (`34.2-38 dp`), кнопки стрелок (`38 dp`) и свотчи (`28-38 dp`) меньше `48 dp`, у многих кнопок `contentDescription = null`. | Убрать `user-scalable=no` и `maximum-scale=1.0` из `index.html`; добавить `aria-label` и возврат фокуса в PWA; в Android дотянуть интерактивные зоны до `48.dp` (через `minimumInteractiveComponentSize` или расширение hitbox) и проставить `contentDescription` для TalkBack. **M** |
| **HT-27** | Дефект | **Medium** / Высокая | `docs/app.js:2083-2090`, `docs/sw.js:1, 37-50` | 1) PWA не подписывается на `visibilitychange`/`focus`, поэтому оставленная на ночь вкладка/иконка iOS утром продолжает показывать вчерашний день до перезагрузки. 2) `sw.js` имеет `v1.3.1` при версии Android `1.3.2`, а стратегия Stale-While-Revalidate без reload при `controllerchange` может смешивать старый и новый код при деплое. | Добавить `document.addEventListener('visibilitychange', ...)` с перерисовкой при смене `logicalTodayEpoch`. Для HTML/JS/CSS перейти на Network-First с fallback на кэш (или Cache-First по версионированному кэшу с тостом «Доступна новая версия - Обновить»). **S** |
| **HT-28** | Дефект | **Medium** / Высокая | `docs/app.js:1127-1329, 1559-1565, 2057`, `docs/app.js:1609-1703` | 1) В PWA любой клик по чипу в редакторе привычки пересобирает всю модалку (`renderForm()`), сбрасывая скролл наверх. 2) `pointerdown` long-press (`420ms`) не отменяется на `pointermove` - при прокрутке пальцем случайно открывается `DayActionModal`. 3) `render()` полностью сносит `mainView.innerHTML` на каждый тап. 4) Нет сортировки привычек и части метрик на экране деталей. | Сохранять `sheet.scrollTop` (или обновлять точечно DOM) в редакторе; отменять `pressTimer` при сдвиге > `8px` в `pointermove`; добавить reorder-кнопки и блок `totalDone/Min/Frozen + skipReasons` в PWA. **M** |
| **HT-29** | Долг | **Low** / Низкая | `HabitComponents.kt:272-501`, `AppStrings.kt:602-622`, `HabitsViewModel.kt:303`, `MainActivity.kt:296`, `Theme.kt:285, 339` | ~230 строк неиспользуемого кода (`GlassPillChip`, `GlassCircleIconButton`, `LiquidGlassBottomBar`, `NavTabGlyph`, `iconLabel`, `accentLabel`, `dismissUpdateBanner`), дублирующийся `SideEffect` системных баров и мертвый `if (tokens.isDark)` с одинаковыми цветами. | Удалить неиспользуемые компоненты и дубли. **S** |
| **HT-30** | Долг | **Medium** / Высокая | `app/src/test/.../DomainMathTest.kt`, `app/build.gradle.kts:38`, отсутствие `.github/workflows/` | Только 17 тестов в одном файле (0 тестов БД, репозитория, UI, PWA); нет GitHub Actions для прогона тестов и сборки APK/Pages; жесткий путь `../../_keys/keystore.properties`; нет защиты `\r` внутри полей CSV (`BackupSerializer.kt:224`). | Добавить GitHub Actions (unit-тесты Kotlin + Node-тесты логики PWA + сборка debug/offline APK), параметризовать signing через env/gradle properties, заменить `\r` на пробел в CSV. **M** |

---

## 6. UX / UI и продуктовый аудит

### Проход основных маршрутов (глазами владельца и нового пользователя)

| Сценарий | Число действий сейчас | Проблемы для нового пользователя | Проблемы для владельца (ежедневно) |
| :--- | :---: | :--- | :--- |
| **1. Первый запуск -> первая привычка** | 1 тап (шаблон) или 4-6 тапов (своя) | Пустой экран отличный (4 готовых шаблона). Но для `AT_MOST` не объяснено, нужно ли отмечать «0» каждый день. | Нет быстрого создания привычки из шаблона, если уже есть хотя бы 1 привычка (шаблоны исчезают). |
| **2. Ежедневная отметка (Да/Нет)** | 1 тап (приложение или виджет) | Понятно, но на главном экране в режиме «Неделя» при первом взгляде не всегда очевидно, что удержание открывает «Минимум / Пропуск» (подсказка пропадает после первой отметки). | Отличная скорость (1 тап). В PWA неудобен срыв скролла из-за `pointerdown` без порога `pointermove`. |
| **3. Числовая привычка (`+шаг`)** | 1 тап по кнопке `+шаг` | Кнопка `+250` есть только для «Сегодня». Для вчерашнего дня приходится тапать по кружку (инкремент без подсказки) или держать палец. | В виджете тап по числовой `AT_MOST` («не больше 2 кофе») добавляет `+1` в сторону провала - интуитивно правильно для счетчика, но стоит подписывать `+1` в строке виджета. |
| **4. Пропуск или Минимум** | Долгий тап (или ПКМ) -> 1 тап статуса -> `Сохранить` (3 действия) | Долгий тап менее очевиден на iOS/ПК (на ПК правый клик неочевиден без привычки). | 3 действия для частой операции «Минимум». Было бы удобно иметь 1-тап применение статуса или компактную кнопку `···` рядом со строкой. |
| **5. Просмотр прогресса** | 1 тап по названию привычки или `%` | Хорошая визуальная иерархия. Но для `TIMES_PER_WEEK` текущие баги (`43%` вместо `100%`) подрывают доверие к статистике. | На экране деталей нет списка заметок за последние дни (заметку можно увидеть только кликнув конкретную дату в календаре). |
| **6. Пауза / отпуск** | 4-6 тапов | Кнопки `-1 / 0 / +1` для даты начала неудобны, если планируешь отпуск через 2 недели (14 кликов по `+1`). Длительность ограничена пресетами `1,3,5,7,14,21`. | Нет календаря выбора диапазона дат и редактирования существующей паузы. |
| **7. Настройки и бэкап** | 2-3 тапа | Настройки визуально сгруппированы хорошо, но на экране настроек Android 10+ карточек кастомизации сверху - до «Бэкапа» и «Архива» приходится долго скроллить. | Отсутствует дата последнего бэкапа и подтверждение перед импортом JSON. |

### Оценка дизайна, Liquid Glass и кроссплатформенной согласованности

- **Визуальная система:** дизайн выглядит цельно и современно на обеих платформах. Единая цветовая семантика (акцент = выполнено, янтарный = минимум, голубой = пауза, коралловый = пропуск), общие скругления и шрифт Montserrat создают ощущение одного продукта.
- **Liquid Glass и читаемость:** в Android при `glassIntensity = 1.0` и светлой теме (`fillAlpha = 0.70`, `topSheenAlpha = 0.58`) контраст мелкого вторичного текста `onSurfaceVariant` поверх цветных орбов падает, но остается читаемым; в AMOLED (`orbScale = 0.42`) подсветка корректно приглушена. Главный визуальный сбой - виджет Android в AMOLED при светлой теме ОС (`HT-21`).
- **Баланс кастомизации:** настройки Android (8 иконок, 2D-палитра, масштаб, скругления, плотность, прозрачность) радуют владельца, но новому пользователю длинная простыня «Внешний вид» мешает быстро найти «Бэкап» и «Сдвиг конца дня». Решение: свернуть тонкие параметры внешнего вида (масштаб, скругление, плотность, иконки) под раскрывающийся блок «Дополнительно» или сгруппировать настройки компактнее.
- **Мотивация без давления:** один из лучших аспектов проекта. Нет агрессивных штрафов, бейджей ради бейджей и «сгоревших жизней». Мини-цель и заморозка действительно поддерживают ежедневную привычку.

### Конкретные улучшения UX и экранов

1. **Просмотр журнала заметок на экране деталей привычки** (компактная лента последних 10 дней с заметками/причинами пропуска) - сейчас заметки «похоронены» внутри отдельных ячеек календаря.
2. **Человеческий выбор дат на экране «Паузы»** (системный `DatePickerDialog` в Android и `<input type="date">` в PWA вместо 14 нажатий `+1`, плюс произвольная длительность).
3. **Undo-снекбар (3-5 сек)** при архивации привычки, удалении паузы и сбросе дня, плюс диалог подтверждения при удалении привычки и импорте JSON.
4. **Индикатор последнего бэкапа** в Настройках («Последний бэкап: 12 дней назад») - простая, ненавязчивая страховка для offline-first приложения.
5. **Кнопка быстрого открытия `DayActionSheet` на карточке в PWA** (например, маленькая иконка меню или двойной/правый клик + подсказка), чтобы пользователи iOS и ПК не гадали о долгом нажатии.

---

## 7. Оценка ранее предложенных функций и новых идей

### Оценка 14 ранее предложенных пунктов

| Предложенная функция | Текущий статус | Польза (лично / аудитория) | Сложность | Ограничения платформ и риски | Вердикт |
| :--- | :--- | :---: | :---: | :--- | :--- |
| **1. Гибкое расписание (дни недели, N раз/нед, каждые N дней)** | **Уже реализовано** (Android + PWA), но с багами в `TIMES_PER_WEEK` | Высокая / Высокая | S (исправить баги) | Нужно починить `HT-13` и `HT-14` без изменения формата JSON. | **Исправить баги (`HT-13`, `HT-14`), новую схему не плодить** |
| **2. Чеклисты, описание, инструкции и ротация А/Б внутри привычки** | **Отсутствует** | Средняя / Низкая-средняя | L | Усложняет `HabitEntity`, миграции Room, JSON-схему и редактор; превращает трекер привычек в менеджер задач/программ тренировок. | **Отказаться от чеклистов и А/Б ротации.** Добавить только 1 простое опциональное поле `description` (краткая заметка/правило привычки до 200 симв.) в P2/P3. |
| **3. Таймер и секундомер с учетом минимума и основной цели** | **Отсутствует** | Средняя / Средняя | L | На Android нужен Foreground Service (иначе Doze/система убьет таймер), в iOS PWA таймер в фоне засыпает через ~30 сек. Растет сложность и расход батареи. | **Отложить / отказаться.** Для большинства привычек достаточно кнопки `+5 мин`. Если лично очень нужен таймер, делать минимальный таймер по timestamp (`endTime - Date.now()`), не требующий фонового сервиса в PWA, и только в P3. |
| **4. Архив привычек с сохранением истории и Undo** | **Частично** (архив есть на обеих платформах, Undo отсутствует) | Высокая / Высокая | S | Нулевые риски для схемы БД. | **Доделать Undo-снекбар (P1)** |
| **5. Интервальные напоминания в окне и отложенные (Snooze)** | **Отсутствует** | Средняя / Высокая (Snooze) | M | На Android `Snooze (+30 мин)` в уведомлении прост и надежен; интервальные окна требуют сложной логики перепланирования в Doze. В PWA невозможно без push-сервера. | **Добавить только Snooze (отложить на 30-60 мин) в шторку Android (P2).** От интервальных окон отказаться (лишняя сложность и спам). |
| **6. Уведомления PWA, таймер в заголовке, горячие клавиши, сброс таймера** | **Отсутствует** (только `Esc` для модалки) | Низкая (уведомления PWA) / Средняя (хоткеи ПК) | S (хоткеи) / L (уведомления) | В браузере и особенно на iOS Safari локальные фоновые уведомления без Web Push сервера **не работают** при закрытой вкладке. Таймер в заголовке не нужен без таймера. | **Взять только горячие клавиши на ПК (`N`, `1-4`, `←/→`) (P2).** От локальных уведомлений PWA отказаться - не давать ложных обещаний. |
| **7. Группы привычек и фильтрация виджетов** | **Частично** (категории и время суток есть; фильтрации виджетов нет) | Средняя / Средняя | M | Конфигурация виджета (`android:configure` Activity) увеличивает объем Android-кода, но не ломает схему БД (хранится в DataStore по `appWidgetId`). | **Опционально в P2** - выбор фильтра виджета (Все / Категория / Время суток) при добавлении виджета, если привычек > 8. |
| **8. Автоматические локальные бэкапы через SAF** | **Отсутствует** | Высокая / Высокая | M | На Android работает через `ACTION_OPEN_DOCUMENT_TREE` + `takePersistableUriPermission` + легкий периодический триггер при открытии/раз в неделю. В iOS/PWA SAF недоступен (File System Access API нет в Safari). | **Реализовать для Android (P2):** ротация последних 5 локальных JSON в выбранной папке. Для PWA - напоминание раз в 14 дней о ручном экспорте. |
| **9. Обмен данными Android <-> ПК/iOS (файлы, Syncthing, QR, WebDAV)** | **Частично** (локальный JSON-файл уже работает) | Высокая / Средняя | S (файлы/Syncthing) / L (QR/WebDAV) | **QR** не вмещает историю привычек (потолок ~2.5 КБ, хватит на 10 записей). **WebDAV** требует хранения паролей, разрешения `INTERNET`, обработки конфликтов слияния (CRDT/merge) и ломает принцип «без сети и усложнений». **SAF-папка + Syncthing / iCloud Drive** решает обмен файлами без единой строчки сетевого кода! | **Отказаться от QR и WebDAV.** Сделать ставку на совместимый JSON + автобэкап в SAF-папку (совместимо с Syncthing) + режим «Импорт со слиянием (Merge)» вместо слепой перезаписи (P2). |
| **10. Напоминания о резервном копировании** | **Отсутствует** | Высокая / Высокая | S | Хранить `lastBackupEpochDay` в настройках; показывать ненавязчивый бейдж в Настройках раз в 14-30 дней. Работает одинаково на Android и PWA. | **Обязательно добавить (P1/P2)** |
| **11. Аналитика причин пропусков по дням недели и факторам** | **Частично** (топ причин есть, разбивки по дням недели нет) | Средняя / Средняя | S | Все данные уже есть в `entries`, менять БД не нужно. | **Добавить в P2** (простая связка: «Чаще всего пропуски по Пт - Устал»). |
| **12. Готовые наборы привычек** | **Частично** (4 шаблона на пустом экране) | Низкая / Высокая | S | Нулевой риск, только статика в коде. | **Расширить до 2-3 компактных наборов** (Базовый, Здоровье, Фокус) в диалоге создания привычки (P3). |
| **13. Экспорт карты прогресса в PNG** | **Отсутствует** | Низкая / Средняя | M | Отдельный рендер Canvas -> Bitmap/PNG на Android и HTML Canvas -> PNG в PWA. | **Низкий приоритет (P3).** Не влияет на ежедневную пользу. |
| **14. Скриншоты, GIF-демка в README, таблица платформ, SHA-256 релизов** | **Отсутствует** | Средняя / Очень высокая | S | Нулевой риск для кода; критично для доверия к open-source APK вне Google Play. | **Обязательно перед публичным релизом (P1/P3)** |

### Собственные новые рекомендации (не из исходного списка)

1. **Автоматический прогон паритетных тестов Kotlin <-> JS по единым JSON-фикстурам (`test-vectors.json`).** Главный архитектурный риск HabitTrack - расхождение математики Android и PWA. Общий набор из 25-30 тест-кейсов (расписания, заморозки, EMA, серии, сдвиг дня, бэкапы), прогоняемый и JUnit, и `node --test` в GitHub Actions, навсегда закроет этот класс ошибок.
2. **Self-hosted шрифт Montserrat (`woff2`) в `docs/fonts/`.** Делает PWA действительно 100% офлайн и приватной (0 запросов к серверам Google).
3. **Разбиение `docs/app.js` на 5-6 чистых ES-модулей (`domain.js`, `storage.js`, `i18n.js`, `modals.js`, `views.js`, `main.js`) без сборщика.** Поддерживается всеми современными браузерами и iOS Safari 15+, резко упрощает чтение, тестирование домена в Node и поддержку без добавления npm/Webpack/Vite.
4. **Режим «Слияние при импорте» (Merge) в дополнение к «Заменить всё».** Позволяет безопасно переносить отметки между телефоном и ПК без риска случайно затереть свежие записи.

---

## 8. Результаты тестов и проверок

### Что реально запускалось в текущем окружении

| Проверка | Команда / инструмент | Результат | Подробности |
| :--- | :--- | :--- | :--- |
| Синтаксическая проверка JS (`docs/app.js`, `docs/sw.js`) | `node --check docs/app.js && node --check docs/sw.js` | **Пройдено (exit 0)** | Синтаксических ошибок нет. |
| Валидация `docs/manifest.json` и размеров PNG-иконок | `node -e JSON.parse(...)` + Python PNG header | **Пройдено** | Валидный JSON, `icon.png` `512x512`, `apple-touch-icon.png` `180x180`. |
| Проверка сетевых обращений по всему репозиторию | PowerShell `Select-String` по `.kt/.xml/.js/.html/.css` | **Пройдено** | Подтверждено: в Android только `api.github.com` (выключаемый `-PofflineOnly=true`), в PWA только `fonts.googleapis.com`/`fonts.gstatic.com`. |
| Проверка неиспользуемых символов Kotlin | PowerShell `Select-String` по `app/src/main/java` | **Пройдено** | Подтверждены мертвые символы (`GlassPillChip`, `GlassCircleIconButton`, `LiquidGlassBottomBar`, `NavTabGlyph`, `iconLabel`, `accentLabel`, `dismissUpdateBanner`). |
| Математическая проверка `TIMES_PER_WEEK` и дат | `node -e` с точной формулой из `HabitScoreCalculator.kt` / `app.js` | **Не прошло (подтвержден баг)** | 3x/нед 100% соблюдение: Пн-Вт-Ср `72%`, Пн-Ср-Пт `53%`, Пт-Сб-Вс `43%`; 28-дневный `completionRate` = `43%` вместо `100%`. Високосный `2024-02-29` и `epochDay` (`2026-06-15 = 20619`) совпадают. |
| Юнит-тесты Android (`./gradlew testDebugUnitTest`) | Проверка наличия JDK (`java`, `JAVA_HOME`, стандартные пути) | **Не проверено (требует окружения)** | В окружении отсутствует установленный JDK 17+. `DomainMathTest.kt` (17 `@Test`) проверен чтением кода. |
| Сборка APK (`assembleDebug` / `assembleRelease`) и замер размера | Проверка JDK + Android SDK | **Не проверено (требует окружения)** | Android SDK `adb.exe` найден, но JDK отсутствует; размер APK (~2.3 МБ из README) не подтвержден. |
| Проверка Android на устройстве / эмуляторе | `adb devices` | **Не проверено (требует устройства)** | Подключенных устройств и запущенных эмуляторов нет. |
| Живой прогон PWA в браузере через Chrome DevTools MCP | `chrome-devtools:new_page` на локальном `http://127.0.0.1:18429/` | **Не проверено (требует окружения)** | Chrome без активного remote debugging (`DevToolsActivePort` не найден). Локальный HTTP-сервер остановлен чисто. |

### Матрица сценариев тестирования перед стабильным релизом

| Категория | Сценарий | Статус | Недостающие автотесты |
| :--- | :--- | :--- | :--- |
| Логика: даты | Сдвиг конца дня `00:00-05:00`, переход месяца/года, `29.02` високосного года, переход на летнее время (DST) | Частично проверено (Node + код) | Тесты `LogicalClock` и `dateToEpochDay` через DST-переход (23ч и 25ч сутки) и `2024-02-29` / `2026-12-31 -> 2027-01-01`. |
| Логика: `TIMES_PER_WEEK` | 3x/нед в Пн-Вт-Ср vs Пт-Сб-Вс, `rate7/30/90`, заморозка половины недели, `MIN_DONE` 3x/нед | **Не прошло (`HT-13`, `HT-14`)** | Паритетные тесты EMA, серий и `completionRate` для обоих порядков дней в неделе. |
| Логика: цели и снапшоты | `AT_MOST` с целью `0`, редактирование прошлого дня после прогрессии цели, очистка числовой записи (`NONE`) | **Не прошло (`HT-15`, `HT-16`, `HT-17`)** | Тесты `HabitRepository.quickTapDay` / `setDayStatus` и JS `upsertEntry` со сменой цели. |
| Бэкап JSON / CSV | Android -> PWA -> Android round-trip, пустой файл, битый JSON, `>5 МБ`, `epochDay = -10^7`, XSS в `colorHex`, формулы `=+-@\t\r` в CSV | **Не прошло (`HT-01`, `HT-06`, `HT-07`, `HT-10`)** | Интеграционные тесты `importJson` / `exportJson` в Kotlin и Node, включая негативные и fuzz-кейсы. |
| Android: Room и БД | CRUD, каскадное удаление `entries` и `pauses`, конкурентные вызовы `quickTapDay`, миграции схемы | Не проверено (требует JDK/Robolectric) | Instrumented/Robolectric тесты `HabitRepository` + `MigrationTestHelper`. |
| Android: виджеты и алармы | Виджеты `2×2`, `4×2`, `4×4` в Light/Dark/AMOLED; клик после полуночи; перезагрузка; обновление APK; отметка из шторки | **Не прошло по коду (`HT-02`, `HT-21`, `HT-23`)** / требует устройства | Ручной чеклист на Android 8, 12, 14/15 + проверка Doze (`adb shell dumpsys deviceidle force-idle`). |
| Android: UI и a11y | Поворот экрана, process death (`Don't keep activities`), шрифт 200%, TalkBack, жест «Назад» | Не проверено (требует устройства) | Compose UI tests + ручной прогон TalkBack и Accessibility Scanner. |
| PWA: браузеры и офлайн | Cold load -> офлайн-перезагрузка (авиарежим), iOS Safari Add to Home Screen, Chrome/Edge/Firefox, `360px` / `390px` / `1440px`, переполнение `localStorage` | **Не прошло по коду (`HT-03`, `HT-09`, `HT-27`)** / требует браузера | Playwright E2E-тесты (офлайн, CRUD, экспорт/импорт, mobile/desktop) + ручной тест на iPhone Safari. |

---

## 9. Приоритизированная дорожная карта

### P0 - Безопасность, потеря данных и критические ошибки (делать первым делом)
- **P0.1 (`HT-01`):** Закрыть Stored XSS в PWA (строгая валидация `colorHex` и отказ от сырой подстановки в `style="..."`).
- **P0.2 (`HT-02`):** Изолировать `ACTION_WIDGET_TOGGLE` в неэкспортируемом ресивере Android.
- **P0.3 (`HT-06`, `HT-08`):** Добавить подтверждение перезаписи при импорте JSON (с предпросмотром количества данных), защиту от пустого импорта, перенос отмены напоминаний после успешной транзакции Room, подтверждение удаления привычек в PWA и архиве Android, каскадное удаление пауз в PWA.
- **P0.4 (`HT-07`, `HT-15`):** Сохранить `reminderHour/Minute` при обмене Android <-> PWA; исправить `targetValue = 0` и `targetSnapshot = 0` в PWA; запретить `target = 0` для `AT_LEAST` и добавить валидацию `minTarget`.
- **P0.5 (`HT-09`, `HT-10`):** Обработать ошибки записи `localStorage` в PWA с явным предупреждением и `navigator.storage.persist()`; валидировать диапазон `epochDay` и ограничить цикл `StreakCalculator`.

### P1 - Исправления ядра, надежности и повседневного использования
- **P1.1 (`HT-13`, `HT-14`, `HT-16`, `HT-17`, `HT-18`):** Починить математику `TIMES_PER_WEEK` (EMA и `rate7/30/90`), сохранение исторических снапшотов при редактировании прошлых дней, очистку числового статуса, `totalFrozen` с учетом `PausePeriod` и консистентность бэкфилла. Синхронизировать в Kotlin и JS.
- **P1.2 (`HT-21`):** Починить виджет Android (цвета в AMOLED при светлой ОС, динамический `todayEpoch` при клике, обновление при смене `dayCutoffHour`, `4×2` в `xml-v31`, убрать двойной апдейт).
- **P1.3 (`HT-22`, `HT-20`, `HT-24`):** Вынести визуальные настройки/слайдер Liquid Glass из тяжелого `combine` в `HabitsViewModel` + `.flowOn(Dispatchers.Default)`, кешировать массив `YearHeatmapView`, обернуть `quickTapDay`/`setDayStatus` в `withTransaction`, перевести навигацию в `MainActivity` на `rememberSaveable`.
- **P1.4 (`HT-23`):** Добавить `MY_PACKAGE_REPLACED` в `BootReceiver`, исправить пропуск дня при задержке Doze через полночь и не слать напоминание для `TIMES_PER_WEEK` после выполнения недельной квоты.
- **P1.5 (`HT-03`, `HT-04`, `HT-05`, `HT-27`):** Перевести шрифт Montserrat в PWA на локальный `docs/fonts/*.woff2`; выключить `autoCheckUpdates` по умолчанию (или opt-in) и валидировать URL в `openUrl`; добавить обновление даты по `visibilitychange` и синхронизировать версию `sw.js`.
- **P1.6 (`HT-25`, `HT-11`, `HT-12`, `HT-30`):** Исправить fallback системного языка на `en`, доперевести `values-en/strings.xml`, включить `exportSchema = true` в Room, добавить Undo при архивации и поднять GitHub Actions CI + общие паритетные тесты Kotlin/JS.

### P2 - Наиболее полезные функции и улучшения UX
- **P2.1 (`HT-26`, `HT-28`):** Исправить a11y (убрать `user-scalable=no`, `48 dp` зоны касания и `contentDescription`/`aria-label`), починить скролл модалки и `pointermove` long-press в PWA, добавить reorder и недостающие блоки на экране деталей PWA.
- **P2.2:** Календарный выбор дат в «Паузах» (`DatePickerDialog` / `<input type="date">`), лента заметок на экране деталей привычки, Snooze (+30 мин) в уведомлении Android.
- **P2.3:** Локальные автобэкапы через SAF на Android + режим «Слияние (Merge)» при импорте JSON + индикатор/напоминание «Давно не было бэкапа» на обеих платформах.
- **P2.4:** Разбиение `docs/app.js` на ES-модули (без сборщика) и аналитика причин пропусков по дням недели.

### P3 - Визуальная полировка, документация и необязательные функции
- **P3.1 (`HT-29`):** Чистка мертвого кода в `HabitComponents.kt` и `AppStrings.kt`, упрощение настроек внешнего вида (сворачиваемый блок «Дополнительно»).
- **P3.2:** Скриншоты/GIF, таблица возможностей Android vs PWA, инструкция `-PofflineOnly=true` и публикация `SHA256SUMS.txt` в GitHub Releases.
- **P3.3 (по желанию):** Опциональное поле `description` (правило привычки), фильтрация виджетов по категории/времени суток, горячие клавиши PWA на ПК, экспорт карты в PNG.

---

## 10. Детализация этапов дорожной карты

| Этап | Зависимости | Объем | Затрагиваемые компоненты | Критерии приемки | Риски регрессий |
| :--- | :--- | :---: | :--- | :--- | :--- |
| **P0 (Безопасность и данные)** | Нет | **M** | `docs/app.js`, `AndroidManifest.xml`, `HabitWidgetReceiver.kt`, `HabitRepository.kt`, `MainActivity.kt`, `BackupSerializer.kt`, `HabitEditorScreen.kt` | XSS-пейлоад в `colorHex` обезврежен; сторонний broadcast не меняет БД; импорт просит подтверждение; Android -> PWA -> Android сохраняет напоминания и цель `0`; экстремальный `epochDay` не вешает приложение. | Низкий. Проверить совместимость со старыми JSON v1-бэкапами. |
| **P1.1-P1.3 (Ядро, виджеты, перфоманс)** | P0 | **M-L** | `HabitScoreCalculator.kt`, `StatsAggregator.kt`, `ScheduleEvaluator.kt`, `docs/app.js`, `HabitsViewModel.kt`, `HabitComponents.kt`, `HabitWidgetReceiver.kt` | Пт-Сб-Вс и Пн-Вт-Ср для `3x/нед` дают равную силу привычки и `100%` rate; виджет читаем в AMOLED при светлой ОС; слайдер Liquid Glass не вызывает пересчет статистики. | Средний: изменится числовой `%` силы привычки для существующих `TIMES_PER_WEEK` привычек (в правильную сторону). |
| **P1.4-P1.6 (Напоминания, офлайн, CI)** | P1.1 | **M** | `BootReceiver.kt`, `ReminderReceiver.kt`, `docs/index.html`, `docs/sw.js`, `AppStrings.kt`, `HabitsDatabase.kt`, `.github/workflows/` | PWA открывается и рендерит Montserrat в авиарежиме без единого запроса к Google; CI прогоняет Kotlin + JS паритетные тесты; Room экспортирует `schemas/1.json`. | Низкий. Внимательно проверить кэш-инвалидацию `sw.js` при смене `CACHE_NAME`. |
| **P2 (UX, a11y, SAF-бэкапы, модули PWA)** | P1 | **L** | Экраны Android, `docs/` (ES-модули), `SettingsScreen.kt`, `VacationScreen.kt`, `HabitDetailScreen.kt` | Нет элементов `<48 dp`, TalkBack озвучивает все действия; выбор дат пауз через календарь; SAF-автобэкап сохраняет валидный JSON; `app.js` разбит на модули без поломки офлайна. | Средний: при переходе на ES-модули нужно добавить все новые `.js` файлы в `CORE_ASSETS` в `sw.js`, иначе сломается офлайн. |
| **P3 (Полировка и релиз-кит)** | P1 (P2 опционально) | **S-M** | `README.md`, `HabitComponents.kt`, релизный скрипт/workflow | Актуальные скриншоты, честная таблица платформ, `SHA256SUMS.txt` на релизах, удален мертвый код. | Минимальный. |

---

## 11. Два отдельных плана: для себя и для публичного релиза

### План А: Доведение до идеала для личного ежедневного использования
Фокус: надежность своей истории, 1-тап удобство, отсутствие раздражающих багов.
1. Закрыть потерю данных и баги обмена (`HT-06`, `HT-07`, `HT-08`, `HT-09`, `HT-15`): подтверждение импорта/удаления, сохранение напоминаний в JSON PWA, поддержка цели `0`.
2. Починить аналитику и виджеты (`HT-13`, `HT-14`, `HT-16`, `HT-21`, `HT-22`): честная математика `N раз в неделю`, корректные снапшоты прошлых дней, читаемый AMOLED-виджет без сдвига на вчерашний день, плавный слайдер Liquid Glass.
3. Починить напоминания и смену дня (`HT-23`, `HT-27`): `MY_PACKAGE_REPLACED`, тихие напоминания после закрытия недельной квоты, обновление даты в PWA при возврате на вкладку.
4. Ускорить ежедневный UX: календарь в «Паузах», лента заметок на деталях привычки, Snooze в шторке Android, Undo при архивации, SAF-автобэкап на Android + Merge-импорт для комфортной связки телефон + ПК.

### План Б: Обязательный минимум для стабильного публичного релиза
Фокус: безопасность, доверие, предсказуемость на чужих устройствах, репутация open-source проекта.
1. **Безопасность и честная приватность:** закрыть XSS в PWA (`HT-01`), закрыть `ACTION_WIDGET_TOGGLE` (`HT-02`), убрать внешние запросы Google Fonts в PWA (`HT-03`), перевести `autoCheckUpdates` в opt-in (`HT-04`), валидировать URL обновлений и публиковать `SHA256SUMS.txt` (`HT-05`).
2. **Защита от битых данных и крашей:** диапазоны `epochDay` (`HT-10`), `exportSchema = true` в Room (`HT-12`), обработка `openOutputStream == null` (`HT-11`), `rememberSaveable` (`HT-24`).
3. **Международная аудитория и доступность:** fallback системного языка на английский (`HT-25`), полные переводы `values-en/strings.xml`, убрать `user-scalable=no`, базовые `contentDescription`/`aria-label` и `48 dp` зоны касания (`HT-26`).
4. **Воспроизводимость и прозрачность:** GitHub Actions CI (тесты Kotlin + паритетные тесты PWA + сборка APK), убрать жесткий путь `../../_keys` (поддержать env-переменные), честная таблица Android vs PWA, скриншоты и актуализация README под факты кода.

---

## 12. Топ-10 действий с наибольшим эффектом (ROI)

1. **Закрыть Stored XSS через валидацию `colorHex` в PWA (`HT-01`)** - 10 строк кода, закрывает критическую уязвимость.
2. **Изолировать `ACTION_WIDGET_TOGGLE` в `exported="false"` ресивере (`HT-02`)** - 20 строк кода, закрывает дыру в Android Manifest.
3. **Исправить `parseFloat || 1`, `targetSnapshot || 1` и сохранение `reminderHour/Minute` в PWA (`HT-07`, `HT-15`)** - чинит цель `0` и убирает потерю напоминаний при обмене между устройствами.
4. **Добавить диалоги подтверждения при импорте JSON и удалении привычек (`HT-06`, `HT-08`)** - страхует от случайной потери многомесячной истории в один мисклик.
5. **Починить математику `TIMES_PER_WEEK` в EMA и `completionRate` (`HT-13`, `HT-14`)** - возвращает доверие к ключевым метрикам трекера.
6. **Починить виджет Android (AMOLED цвета + динамический `todayEpoch`) (`HT-21`)** - делает главный ежедневный инструмент надежным на любом телефоне.
7. **Вынести `liveGlassOverrideFlow` из общего `combine` и перенести его на `Dispatchers.Default` (`HT-22`)** - мгновенно убирает лаги на больших базах.
8. **Вшить `woff2` шрифта Montserrat в `docs/fonts/` и убрать Google Fonts (`HT-03`)** - делает PWA на 100% офлайн и честной по приватности.
9. **Поставить лимит диапазона `epochDay` и обработку ошибок `localStorage` (`HT-09`, `HT-10`)** - закрывает зависания на битых файлах и тихую потерю данных в Safari.
10. **Настроить GitHub Actions с общими паритетными тестами Kotlin + Node (`HT-30`)** - фиксирует достигнутое качество и не дает Android и PWA снова разойтись.

---

## 13. Что не стоит менять, что не стоит добавлять и почему

### Что не стоит менять
- **Стек Android (Kotlin + Compose + Room + DataStore + AppWidgetProvider)** и **ручной DI (`AppContainer`)**. Переход на Hilt, Glance (который тяжелее и капризнее нативного `RemoteViews` для Liquid Glass), KMP или Flutter резко увеличит размер APK и стоимость поддержки без пользы для пользователя.
- **Чистый HTML/CSS/JS в `docs/` без React/Vue/Vite.** Отсутствие бандлера и npm-зависимостей - огромное преимущество для личного open-source проекта: через 5 лет его можно будет открыть и поправить за минуту. Достаточно разбить `app.js` на нативные ES-модули.
- **Ядро концепции (мини-цели `0.65`, заморозка, сдвиг конца дня, снапшоты целей, отсутствие аккаунтов и рекламы).** Это главная ценность и отличие HabitTrack от перегруженных коммерческих трекеров.

### Что не стоит добавлять
- **Собственный облачный бэкенд, аккаунты, синхронизацию через WebDAV с разрешением конфликтов.** Противоречит принципу privacy-first, ломает офлайн-простоту и создает бесконечный хвост багов с авторизацией и сетью. Локальный JSON + SAF-папка (совместимая с Syncthing / облачным диском по выбору самого пользователя) дает тот же результат без сетевого кода.
- **Синхронизацию через QR-код.** Вместимость QR-кода (~2.5 КБ) не подходит для истории привычек за месяцы и годы.
- **Чеклисты, подзадачи и А/Б-ротацию тренировок внутри привычки.** Превращает легкий трекер привычек в сложный таск-менеджер/дневник тренировок и раздувает интерфейс создания привычки.
- **Локальные «псевдо-уведомления» в PWA.** Без серверного Web Push они не работают при закрытом браузере и на iOS - лучше честно указать в таблице платформ, что системные напоминания и виджеты доступны на Android.
- **Геймификацию (XP, уровни, ачивки, социальные рейтинги).** Противоречит философии спокойного ежедневного инструмента и усиливает выгорание при пропусках.

---

## 14. Статус выполнения аудита (P0–P3 финализированы)

После первичного аудита все подтверждённые проблемы и запланированные этапы P0, P1, P2 и P3 были реализованы в ветке `feat/audit-p0-p3`:

- **P0 (`HT-01`, `HT-02`, `HT-06`–`HT-10`, `HT-15`):** закрыты Stored XSS в PWA, уязвимость `ACTION_WIDGET_TOGGLE`, подтверждения опасных операций, каскадное удаление пауз, потеря `reminderHour/Minute`, цель `0`, квота `localStorage`, лимит `epochDay` и `MAX_LOOKBACK_DAYS`.
- **P1 (`HT-03`–`HT-05`, `HT-11`–`HT-14`, `HT-16`–`HT-25`, `HT-27`, `HT-29`, `HT-30`):** self-hosted шрифты WOFF, 24h троттлинг обновлений + валидация URL, `SHA256SUMS.txt` в `.github/workflows/release.yml`, Undo при архивации, Room `exportSchema = true` (`1.json`, `2.json` с `MIGRATION_1_2`), симметричная математика `TIMES_PER_WEEK`, исторические снапшоты целей, бэкфилл `createdEpochDay`, исправление виджетов Android, `flowOn(Dispatchers.Default)` + кеш тепловой карты, `BootReceiver`, `rememberSaveable` для overlay, перевод стандартных причин пропуска и EN-строк, чистка мёртвого кода, CI (`pwa-checks` + `android-checks`).
- **P2 и P3 (`HT-26`, `HT-28` и продуктовые улучшения):**
  - a11y (`48 dp` интерактивные зоны, `contentDescription`, снятие `user-scalable=no`, focus-trap и возврат фокуса в модалках PWA);
  - паритет и UX PWA: сортировка порядка (`Order`), кнопка `···` на карточке, точечное обновление карточки без мигания скролла, разбивка на нативные ES-модули (`docs/js/*.js`) + обновление `docs/sw.js` (`v1.4.0`), горячие клавиши ПК (`N`, `1-4`, `←/→`, `Esc`);
  - календарный выбор дат в «Паузах» (`DatePickerDialog` / `<input type="date">`), лента 10 последних заметок и пропусков, аналитика причин пропусков по дням недели (`skipReasonTopDays`), Snooze (+30 мин) в уведомлении Android, 14-дневный индикатор бэкапа, SAF автобэкап с ротацией 5 файлов, режим импорта «Слияние (Merge)», сворачиваемый блок «Дополнительно» в настройках Android и PWA, опциональное поле `description` (до 200 символов) с полной совместимостью JSON v1.
- **Требует ручной проверки на физическом устройстве:** виджеты `2×2`/`4×2`/`4×4` на лаунчере Android, Snooze/AlarmManager под реальным Doze, SAF `OpenDocumentTree` на реальном хранилище и iOS Safari «На экран Домой».
