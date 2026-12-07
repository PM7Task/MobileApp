# Отчёт о тестировании

## Профиль и организация · 2026-12-03

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest` прошла. 26 JVM-тестов и 13 тестов на эмуляторе Android 17. Lint завершился с 0 ошибок и 33 предупреждениями.
- MockWebServer проверил тела запроса и приёма приглашения, смену пароля, профили, пагинацию членств, версию организации и ограничение запросов текущим tenant. Compose проверил смену контекста и доступ к организации сотрудника без прав администратора.
- На отдельном локальном HTTP-хосте с PostgreSQL проверены регистрация, `/me`, `/me/memberships`, доставка кода в локальную папку, сброс пароля, отзыв прежней сессии, вход с новым паролем и выход.
- `dotnet test tests/SmartHire.IntegrationTests --filter "FullyQualifiedName~AccountWorkflowTests"` на снимке backend `f5486eb` и локальном PostgreSQL. 4 теста прошли, включая приглашение и изоляцию организации.
- Снимок Android и backend совпадает по Git blob `9f7f1eb63899622002e26892723cc96eb0483aeb`. Сквозная проверка новой сборки на физическом телефоне остаётся отдельным шагом.

## Авторизация и сессии · исходный срез 2026-12-03

| Проверка | Результат |
| --- | --- |
| `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` | Успешно. 20 JVM-тестов, 0 ошибок lint, 33 предупреждения |
| `ANDROID_SERIAL=emulator-5554` и `gradlew.bat :app:connectedDebugAndroidTest` | Успешно. 12 тестов на Android 17, 0 ошибок. Проверены Compose, Keystore и Room |
| `gradlew.bat :app:assembleRelease :app:bundleRelease` | Успешно. Неподписанные APK и AAB. Выпуск требует ключа и HTTPS-адреса |
| Debug APK | `app/build/outputs/apk/debug/app-debug.apk` · SHA-256 `7F2F2B23604464EB6A7CF27E7837AD429730128AD8A6B0C8D8A7C8C79964B88D` |
| Реальный Auth API | BLOCKED. На порту 5085 `/health/live` дал 200, а `/health/ready` и `POST /api/v1/auth/login` дали 404 |
| Физический Android 15 | Прогон не завершился. Устройство отключилось во время выполнения |
| Источник OpenAPI | Git blob клиентской копии и снимка TaskServer `1c6d925` совпал, `802db063db5195f67e377fb40ce75782400fd058` |

JVM покрывает формат восьми операций авторизации, обновление при истечении срока и 401, общий refresh для параллельных запросов, отзыв, восстановление, ошибки API и ошибки хранилища. Compose покрывает валидацию регистрации, выход, смену роли и контекста, отказ восстановления и вход в информационные экраны. Тесты Room и Keystore проверяют разделение серверов, срок жизни записей, шифрование и удаление refresh token. В итоговом прогоне на эмуляторе разрешены неоднозначность выбора кнопки подтверждения выхода и сбой распознавания жизненного цикла Activity при очистке входящего intent.

## Базовые проверки до реализации авторизации

Матрица проверок охватывает имеющийся экран доступности. Тесты MockWebServer выполняются в JVM. Проверка реального API проводится отдельно на эмуляторе.

| Проверка | Результат |
| --- | --- |
| Встроенные тесты сервера | 9 прошли |
| Android JVM | 7 прошли: 4 MockWebServer, 2 ViewModel, 1 исходный unit test |
| Lint debug | 0 ошибок, 27 предупреждений |
| Android instrumentation | 6 прошли на Medium Phone API 37: 4 Compose-теста, 1 тест Android Keystore, 1 исходный smoke test |
| Реальный API | APK установлен и запущен на Android 17. Приложение получило 200 и Healthy из SmartHire.Api 1.0.0 |
| Локаль и тема | На установленном APK проверены смена языка через настройки, обе темы и возврат на экран доступности. Сняты [скриншоты](screen-map.md) |
| Сеть | В авиарежиме показано состояние «Нет подключения к сети». После отключения авиарежима повторная проверка показала «Сервер доступен» |
| Размер шрифта | При 180% на API 37 доступны проверка связи, вход в настройки, пункты темы и языка и системный Back |
| GitHub Actions | Сборка debug, JVM-тесты, lint и публикация APK прошли в [прогоне для 7073ced](https://github.com/PM7Task/MobileApp/actions/runs/47093933651) |
| Debug APK | `app/build/outputs/apk/debug/app-debug.apk` · 0.1.0 (1) · SHA-256 `38148113088CBB6D37895B0E5777E8B00ECB4CE150767649469FDC296943A61A` |
| Release APK/AAB | Собраны `app/build/outputs/apk/release/app-release-unsigned.apk` и `app/build/outputs/bundle/release/app-release.aab` без ключа выпуска |
| Сценарии E2E01–E2E06 | BLOCKED · в работающем API отсутствуют маршруты сценариев из общего контракта |

Первый прогон Compose на Android 17 завершился ошибкой Espresso при обращении к InputManager. После обновления Espresso и AndroidX JUnit тесты прошли. На эмуляторе с targetSdk 37 доступ к 10.0.2.2 потребовал отдельного системного разрешения, после добавления запроса приложение показало статус доступности. Состав разрешений release APK проверен через aapt; разрешение локальной сети отсутствует.

## Обновление области подразделения · 2026-12-03

- Пройдены 27 JVM-тестов, 13 тестов Android 17, сборка debug и lint с 0 ошибок и 33 предупреждениями. Добавлена проверка отказа при расхождении departmentId в /me.
- Git blob обновлённого OpenAPI `cb7d45bf92d39d93baaab4cf49573988069b97d2` совпадает со снимком `e4cb5a2`. Проверка PostgreSQL и сценарий по реальному HTTP выше относятся к ранее запущенной версии `f5486eb`.

## Членства и личные настройки · 2026-12-04

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest` прошла. 30 JVM-тестов и 15 Android-тестов на API 37. Lint завершился с 0 ошибок и 33 предупреждениями.
- Проверены контракт мутаций членств, подтверждение отзыва, сохранение имени, одиночное PATCH-изменение предпочтений и ожидание записи темы DataStore.
- Семь тестов AccountWorkflowTests на снимке backend b98e402 прошли на PostgreSQL во временных базах. Проверены межорганизационная изоляция, отзыв затронутых сессий и изменение собственного профиля и настроек.

## История согласий · 2026-12-04

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest` прошла. 31 JVM-тест, 16 Android-тестов на API 37, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил GET и POST отзыва с Bearer. Compose подтвердил показ версии и обязательное подтверждение перед отзывом.
- На TaskServer ddde18e прошёл PostgreSQL-тест `CandidateMetadataAndConsentHistoryArePrivateAndRevocationIsIdempotent`.

## Данные кандидата · 2026-12-04

- Gradle assembleDebug, testDebugUnitTest, lintDebug и connectedDebugAndroidTest прошли. 32 JVM-теста и 17 тестов на Android 17. Проверены защита служебного контекста и PATCH с очисткой телефона.

## Подразделения · 2026-12-04

- Сборка, JVM-тесты и lint прошли. Транспортный тест проверил создание, версию PATCH и цикл. Повторный целевой прогон Compose подтвердил создание подразделения после исправления селектора кнопки в диалоге.

## Публичные вакансии · 2026-12-04

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest` прошла. 36 JVM-тестов, 19 тестов Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил анонимные запросы, фильтры, карточку, запрет неопубликованной записи, TTL и отсутствие fallback для фильтрованных запросов. Compose проверил список и открытие карточки до входа. Room-тест проверил изоляцию и атомарную замену снимка.
- Девять тестов `PublicVacancyTests` и `AccountWorkflowTests` прошли с реальным PostgreSQL в отдельном серверном прогоне снимка 12cbd7e. Первый запуск остановился на недоступном порту 54782. После восстановления PostgreSQL повторный запуск прошёл полностью.

## Внутренние вакансии · 2026-12-04

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest` прошла. 39 JVM-тестов, 20 тестов на Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил Bearer, блокировку устаревшего членства и запрещённого действия, создание вакансии, версию записи, отправку на согласование и причину отказа. JVM проверяет валидацию формы. Compose проверяет путь назначенного руководителя до подтверждения согласования и скрытие публикации.
- Проверка Android с реальным сервером BLOCKED. Запрос к 127.0.0.1:5000 не установил соединение, PostgreSQL на 54782 не ответил, Tailscale-имя стенда не разрешилось. Серверный сценарий HR, руководителя и анонимного каталога отдельно проверен командой backend. [Compose в GitHub Actions](https://github.com/PM7Task/TaskServer/actions/runs/47277078330).

## Внешние размещения · 2026-12-04

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest` прошла. 42 JVM-теста, 20 тестов на Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил GET с Bearer и номером страницы, регистрацию, PATCH с версией размещения, явную очистку стоимости, завершение, конфликт версии, дублирование источника, запрет записи руководителем и несовпадение вакансии в ответе. JVM проверил валидацию ссылки, источника и стоимости. Compose подтвердил переход руководителя из карточки к просмотру размещений без действий записи.
- Прогон Android с живым API BLOCKED. Серверный smoke-тест реальных HTTP-запросов прошёл в [GitHub Actions TaskServer](https://github.com/PM7Task/TaskServer/actions/runs/47321008454).

## Передача ответственного HR · 2026-12-04

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest` прошла. 44 JVM-теста, 21 тест Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил PATCH с двумя полями и ответ 204, права HR и администратора, запрет руководителю и устаревшему контексту, неверного получателя и конфликт версии. Compose подтвердил ввод реквизитов и подтверждение операции для администратора.
- Локальный API недоступен, имя Tailscale не разрешилось. Прогон Android на живом API BLOCKED. [Проверка живых HTTP-запросов TaskServer в Compose](https://github.com/PM7Task/TaskServer/actions/runs/47326912220) прошла.

## Шаблоны вакансий · 2026-12-05

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest` прошла. 46 JVM-тестов, 22 теста на Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил список с поиском и сортировкой, выбор редакции, POST, PATCH и DELETE, конфликт версии и ограничения роли и организации. При создании черновика запрос содержит выбранную редакцию, руководителя и подразделение. Compose проверил доступ HR к предыдущей редакции и к действию создания черновика, а также отсутствие действий администратора.
- Мобильная проверка на живой связке BLOCKED. [Серверная CI-проверка e6b01d0](https://github.com/PM7Task/TaskServer/actions/runs/47335686154) завершилась успешно.

## Кандидатские отклики · 2026-12-05

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest` прошла. 48 JVM-тестов, 23 теста Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил пять маршрутов, Bearer, Idempotency-Key, фильтры и страницы, версию при отзыве, дублирование и запрет после смены контекста. Compose проверил вход с возвратом к вакансии, повтор подачи с тем же ключом после сетевого сбоя, подтверждение отзыва и показ истории.
- Android-проверка живого сервера BLOCKED. Локальный API не установил соединение, Tailscale-имя не разрешилось с рабочей машины. [Серверные тесты и Compose для f907fad](https://github.com/PM7Task/TaskServer/actions/runs/47432370321) прошли.

## Служебный просмотр откликов · 2026-12-05

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest` прошла. 50 JVM-тестов, 23 теста на Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил Bearer, фильтры, отдельный служебный DTO, 404, отклонение строки другой вакансии, запрет роли администратора и блокировку повтора после смены членства при refresh. Compose проверил рабочее пространство руководителя, список из карточки вакансии, служебную карточку и историю.
- Проверка Android с живым API BLOCKED. Локальный API не отвечает, имя Tailscale не разрешилось. [Серверная CI-проверка ecde886](https://github.com/PM7Task/TaskServer/actions/runs/47433974218) завершилась успешно.

## Ручное добавление кандидата · 2026-12-05

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest` прошла. 52 JVM-теста, 24 теста Android 17, 0 ошибок lint, 33 предупреждения.
- MockWebServer проверил POST регистрации и отклика, Bearer HR, Idempotency-Key, ID размещения, конфликт email, недоступный источник, отсечку устаревшего членства и запрет руководителю. Compose проверил две отдельные операции, валидацию и повтор подачи с тем же ключом после сбоя.
- Прогон на телефоне и живом API BLOCKED. Локальный API недоступен, имя Tailscale не разрешилось. [Серверная CI-проверка 0c081e5](https://github.com/PM7Task/TaskServer/actions/runs/47436654526) завершилась успешно.

## Пакетный импорт кандидатов · 2026-12-05

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest` прошла. 56 JVM-тестов, 25 тестов Android 17, 0 ошибок lint, 33 предупреждения. Отдельный целевой прогон `csvPreviewSendsOnlyValidRowsAndShowsThePartialResult` тоже прошёл.
- JVM-тесты проверили разбор CSV с BOM, кавычками и разделителями, локальные ошибки с номерами строк и предел 100 строк. MockWebServer проверил Bearer, JSON, раздельные ключи строк, частичный успех, декодирование и отклонение некорректного отчёта. На эмуляторе проверено повторное использование разных ключей строк для того же пакета через сохранённое состояние. Отдельный Compose-сценарий проверил выбор тестового файла, исключение неверной строки и показ частичного результата.
- Проверка Android на живом API BLOCKED. Локальный API не отвечает, имя Tailscale с рабочей машины не разрешилось. [Серверные проверки d6331bc](https://github.com/PM7Task/TaskServer/actions/runs/47475618040) завершились успешно.

## Каталог кандидатов HR · 2026-12-05

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest` прошла. 58 JVM-тестов, 27 тестов Android 17, 0 ошибок lint, 33 предупреждения.
- MockWebServer проверил фильтры, Bearer, пагинацию, карточку, привязку события к отклику, 404, запрет руководителю и прекращение запроса при смене членства после refresh. Compose проверил поиск, карточку, историю и выбор связанного отклика.
- Проверка на живом API с телефона BLOCKED. Локальный API не отвечает, имя Tailscale не разрешилось. [Серверная проверка b225081](https://github.com/PM7Task/TaskServer/actions/runs/47477535915) завершилась успешно.

## Метки и кадровый резерв · 2026-12-05

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest` прошла. 59 JVM-тестов, 28 тестов Android 17, 0 ошибок lint, 33 предупреждения.
- MockWebServer проверил `tag` и `inReserve=false`, метки и статус в ответе, POST и DELETE, ответы 204 без тела и запрет записи с другой ролью или членством. Compose проверил добавление и подтверждение снятия метки, подтверждение входа в резерв и отображение результата после повторного чтения карточки.
- Android-проверка на живом API BLOCKED. Локальный API недоступен, имя Tailscale не разрешилось. [Серверные проверки 6e3cfb9](https://github.com/PM7Task/TaskServer/actions/runs/47478763394) завершились успешно.

## Личные подборки кандидатов · 2026-12-05

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest` прошла. 60 JVM-тестов, 29 тестов Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил пять операций, название и все фильтры, явное `inReserve=false`, сброс полного набора фильтров, 409, 204 и ограничение активным членством. Compose проверил открытие результатов, очистку вакансии в редакторе и подтверждение удаления с новой версией.
- Проверка с телефона и живым API BLOCKED из-за недоступности локального API и имени Tailscale с рабочей машины. [Серверная проверка cc808bc](https://github.com/PM7Task/TaskServer/actions/runs/47501973985) завершилась успешно.

## Подсказки о дубликатах · 2026-12-05

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest` прошла. 61 JVM-тест, 29 тестов Android 17, 0 ошибок lint, 33 предупреждения.
- MockWebServer проверил Bearer, кандидата, страницу, порядок результатов, три причины совпадения, отклонение ссылки на исходную запись, 404 и запрет для устаревшего членства. Compose проверил причины совпадения, переход к найденному кандидату и возврат к исходной карточке.
- Проверка с живым API BLOCKED. Локальный API недоступен, имя Tailscale не разрешилось. [Серверная проверка e4e31aa](https://github.com/PM7Task/TaskServer/actions/runs/47503318444) прошла.

## Объединение карточек кандидатов · 2026-12-05

- Прошла команда `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest`. 62 JVM-теста, 30 тестов Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил опубликованный POST, UUID и версии карточек, причину, корректность ответа, запрет для другого членства и конфликты объединения. Compose проверил обязательную причину, подтверждение, загрузку новых версий после конфликта и переход к оставшейся карточке.
- Проверка на живом API BLOCKED. Локальный API не ответил, DNS-имя Tailscale не разрешилось. [Серверная проверка c66dd74](https://github.com/PM7Task/TaskServer/actions/runs/47504482534) прошла.

## Перенос отклика между вакансиями · 2026-12-05

- Прошла команда `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest`. 63 JVM-теста, 31 тест Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил роль HR, URL, Bearer, версию, причину, ответ и четыре кода конфликтов. Compose проверил недоступность действия для руководителя, выбор опубликованной вакансии, обязательную причину, подтверждение, перечитывание исходного отклика после потери ответа и открытие нового отклика.
- Проверка на живом API BLOCKED. Локальный API не ответил, DNS-имя Tailscale не разрешилось. [Серверная проверка f83706b](https://github.com/PM7Task/TaskServer/actions/runs/47528192831) прошла.

## Шаблоны воронки · 2026-12-05

- Прошла команда `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest`. 64 JVM-теста, 32 теста Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил пагинацию, Bearer, запрошенную редакцию, роли, схему этапов, обработку некорректного времени и перехода, DELETE с версией, 409 и 204. Compose проверил показ SLA и направлений перехода, просмотр старой редакции без архивирования, подтверждение и повтор с новой версией после конфликта.
- Проверка на живом API BLOCKED. Локальный API не ответил, DNS-имя Tailscale не разрешилось. [Серверная проверка 9df7f2b](https://github.com/PM7Task/TaskServer/actions/runs/47529375160) прошла.

## Редактор шаблонов воронки · 2026-12-06

- Прошла команда `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest`. 65 JVM-тестов, 33 теста Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил запрет записи для HR, локальный отказ для недостижимых этапов, POST с первой редакцией, PATCH с текущей версией, 400 и 409. Compose проверил блокировку сохранения при добавлении этапа без перехода и после конфликта, а также переход к загрузке последней редакции.
- Проверка на живом API BLOCKED. На локальных портах 5000 и 5085 нет ответа, DNS-имя Tailscale не разрешилось.

## Привязка воронки к вакансии · 2026-12-06

- Прошла команда `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest`. 66 JVM-тестов, 34 теста Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил GET при отсутствии привязки, запрет PATCH для руководителя, независимые версии привязки и редакции, конфликт 409 и отклонение ответа с другой редакцией. Compose проверил просмотр из карточки вакансии руководителем, выбор предыдущей редакции HR, подтверждение и повтор после загрузки новой версии привязки.
- Проверка с живым API BLOCKED. На локальных портах 5000 и 5085 нет ответа, DNS-имя Tailscale не разрешилось.

## Смена этапа отклика · 2026-12-06

- Прошла команда `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest`. 67 JVM-тестов, 35 тестов Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил загрузку допустимых целей, срок и роль, POST с UUID этапа и версией, обязательную причину отказа, отказ для руководителя и обработку конфликтов. Compose проверил обязательную причину, повтор после обновления версии и отображение причины в служебной карточке.
- Проверка с живым API BLOCKED. На локальных портах 5000 и 5085 нет ответа, DNS-имя Tailscale не разрешилось.

## Решения руководителя и шорт-лист · 2026-12-06

- Прошла команда `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest`. 68 JVM-тестов, 36 тестов Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил серверные действия, роль, цель отказа, версии, оба тела запроса, 409 и фильтр `shortlisted=true`. Compose проверил включение фильтра из карточки вакансии, обязательную причину в обоих сценариях, выбор этапа отказа и использование новой версии после включения в шорт-лист.
- Проверка с живым API BLOCKED. На локальных портах 5000 и 5085 нет ответа, DNS-имя Tailscale не разрешилось.

## Ответственный за этап отклика · 2026-12-06

- Прошла команда `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest`. 69 JVM-тестов, 37 тестов Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил назначение и явный null при снятии, неизменную версию при повторе того же назначения, запрет PATCH для руководителя, 400, 409 и страницу истории. Compose проверил доступ руководителя к истории, обязательную причину, подтверждение и новую версию после конфликта.
- Проверка с живым API BLOCKED. На локальных портах 5000 и 5085 нет ответа, DNS-имя Tailscale не разрешилось.

## Массовая смена этапов · 2026-12-06

- Прошла команда `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest`. Прошли 70 JVM-тестов и 38 тестов Android 17. Финальный lint после исправления текста подтверждения выдал 0 ошибок и 33 предупреждения.
- MockWebServer проверил запрет для руководителя, запрет дубликатов, формат и порядок пакета, сохранение ключа после 503, смешанный ответ и отклонение переставленных результатов. Compose проверил выбор откликов и целей, подтверждение, повтор после сетевой ошибки и показ результата каждой строки. После добавления обработки 413 все JVM-тесты и целевой Compose-сценарий прошли на сборке с адресом Tailscale.
- Проверка с живым API BLOCKED. На локальных портах 5000 и 5085 нет ответа, DNS-имя Tailscale не разрешилось.

## Адаптивная доска воронки · 2026-12-06

- Прошла команда `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest`. 70 JVM-тестов, 40 тестов Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил фильтр этапа и отказ клиентского парсера при ответе с другим этапом. Compose проверил загрузку одной раскрытой группы на узкой ширине, отдельные запросы для колонок на широкой, пагинацию, поиск и открытие карточки.
- Проверка с живым API BLOCKED. На локальных портах 5000 и 5085 нет ответа, DNS-имя Tailscale не разрешилось.

## Лента задач · 2026-12-06

- Прошла команда `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest`. 71 JVM-тест, 42 теста Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил виды задач для пяти ролевых контекстов, страницу, параметр просрочки, Bearer, отклонение несовпадающей роли и запрет повтора после смены членства при refresh. Compose проверил переход из задачи кандидата в профиль и обновление после возврата, а также задачу интервьюера без ссылки и фильтр просроченных.
- Проверка с живым API BLOCKED. На локальных портах 5000 и 5085 нет ответа, DNS-имя Tailscale не разрешилось.

## Календарь и карточка интервью · 2026-12-07

- Прошла команда `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest`. 72 JVM-теста, 43 теста Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил маршруты кандидата и сотрудника, начало периода включительно, конец исключительно, часовой пояс Asia/Qyzylorda, служебные членства и 404. Compose проверил переход интервьюера в карточку, ограничение ссылки на отклик и смену недели.
- Проверка с живым API BLOCKED. На локальных портах 5000 и 5085 нет ответа, DNS-имя Tailscale не разрешилось.

## Назначение интервью с фиксированным временем · 2026-12-07

- Прошла команда `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest`. 73 JVM-теста, 44 теста Android 17, 0 ошибок lint и 33 предупреждения.
- MockWebServer проверил ограничения формата и участников, тело POST, конфликт расписания, ответ 201 и чтение интервью без времени. Compose проверил условия отправки, сохранение черновика после конфликта и открытие созданного интервью. JVM также проверил отсутствующее и неоднозначное время при переводе часов.
- Проверка с живым API BLOCKED. На локальных портах 5000 и 5085 нет ответа, DNS-имя Tailscale не разрешилось.

## Просмотр и бронирование слотов · 2026-12-07

- Прошли Gradle-сборка, 74 JVM-теста, 45 тестов на Android 17 и lint с 0 ошибок и 33 предупреждениями. Команда `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest` завершилась успешно.
- MockWebServer проверил страницы слотов, JSON тела бронирования, повтор с тем же ключом после 503 и обработку 409 `slot_taken`. Compose проверил, что запрос выполняется после подтверждения и занятый слот исчезает из доступных действий после обновления.
- В первом запуске эмулятора тест бронирования прошёл, а существующий тест переноса отклика не нашёл кнопку подтверждения. В повторном полном прогоне этот тест прошёл.
- Проверка с живым API BLOCKED. На локальных портах 5000 и 5085 нет ответа, DNS-имя Tailscale не разрешилось.
