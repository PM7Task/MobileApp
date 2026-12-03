# Установка и запуск

Нужны JDK 25, SDK Platform 37.0, Build Tools 36.0.0 и Android 8.0 или новее. Откройте проект в Android Studio или используйте Gradle Wrapper.

Для авторизации используйте сборку SmartHire.Api с маршрутами из [зафиксированного OpenAPI](api-integration.md), применёнными миграциями PostgreSQL и настроенным ключом подписи JWT. Затем в каталоге .NET-решения запустите:

```powershell
dotnet run --project src/SmartHire.Api --no-launch-profile -- --urls http://127.0.0.1:5085
```

Перейдите в MobileApp и соберите и установите debug:

```powershell
.\gradlew.bat :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

На стандартном Android Emulator адрес 10.0.2.2 указывает на хост. На Android 17 нажмите «Разрешить доступ» на экране подключения или после подсказки на экране входа и подтвердите системный запрос. На физическом устройстве укажите доступный HTTPS-сервер через `-PsmartHireDebugApiUrl=https://…`. Для локальной отладки по USB выполните `adb reverse tcp:5085 tcp:5085` и соберите с `-PsmartHireDebugApiUrl=http://127.0.0.1:5085`.

Команды проверки — `assembleDebug`, `testDebugUnitTest`, `lintDebug` и `connectedDebugAndroidTest` для подключённого устройства. Для release используйте `assembleRelease`, `bundleRelease` и настройку `smartHireReleaseApiUrl` с HTTPS-адресом.

Для подписанного релиза задайте четыре переменные окружения в защищённой среде сборки: `SMARTHIRE_KEYSTORE_PATH`, `SMARTHIRE_KEYSTORE_PASSWORD`, `SMARTHIRE_KEY_ALIAS`, `SMARTHIRE_KEY_PASSWORD`. Храните файл ключа вне репозитория. Выполняйте сборку с `--no-configuration-cache` в среде подписи, чтобы Gradle не записывал параметры подписи в локальный кэш конфигурации. Сборка без этих переменных создаёт неподписанные артефакты.
