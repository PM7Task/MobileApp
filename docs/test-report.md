# Отчёт о тестировании

Матрица проверок охватывает имеющийся экран доступности. Тесты MockWebServer выполняются в JVM. Проверка реального API проводится отдельно на эмуляторе.

| Проверка | Результат |
| --- | --- |
| Встроенные тесты сервера | 9 прошли |
| Android JVM | 7 прошли: 4 MockWebServer, 2 ViewModel, 1 исходный unit test |
| Lint debug | 0 ошибок, 27 предупреждений |
| Android instrumentation | 6 прошли на Medium Phone API 37: 4 Compose-теста, 1 тест Android Keystore, 1 исходный smoke test |
| Реальный API | APK установлен и запущен на Android 17. Приложение получило 200 и Healthy из SmartHire.Api 1.0.0 |
| Локаль и тема | На установленном APK проверены смена языка через настройки, обе темы и возврат на экран доступности. Сняты [скриншоты](screen-map.md) |
| Debug APK | `app/build/outputs/apk/debug/app-debug.apk` · 0.1.0 (1) · SHA-256 `38148113088CBB6D37895B0E5777E8B00ECB4CE150767649469FDC296943A61A` |
| Release APK/AAB | Собраны `app/build/outputs/apk/release/app-release-unsigned.apk` и `app/build/outputs/bundle/release/app-release.aab` без ключа выпуска |
| Сценарии E2E01–E2E06 | BLOCKED · в работающем API отсутствуют маршруты сценариев из общего контракта |

Первый прогон Compose на Android 17 завершился ошибкой Espresso при обращении к InputManager. После обновления Espresso и AndroidX JUnit тесты прошли. На эмуляторе с targetSdk 37 доступ к 10.0.2.2 потребовал отдельного системного разрешения, после добавления запроса приложение показало статус доступности. Состав разрешений release APK проверен через aapt; разрешение локальной сети отсутствует.
