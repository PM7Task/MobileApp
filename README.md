# Smart Hire для Android

Нативный клиент на Kotlin и Jetpack Compose. Сборка 0.1.0 поддерживает вход, регистрацию кандидата, восстановление и управление сессиями, смену контекста и рабочие пространства пяти ролей по опубликованной схеме SmartHire.API. В настройках доступны русский, казахский и английский языки и выбор темы.

## Запуск

1. Откройте этот каталог в Android Studio. Используйте JDK 25 для Gradle и установите SDK Platform 37.0.
2. Запустите SmartHire.Api с Auth API из [зафиксированной схемы](docs/api-integration.md). Debug по умолчанию обращается к порту 5085. Другой локальный порт можно указать через Gradle property `smartHireDebugApiUrl`, например `http://10.0.2.2:5080`.
3. Выполните на Windows `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`.
4. Выберите Android Emulator и запустите конфигурацию `app`. Для командной строки и физического устройства см. [инструкцию установки](docs/install-guide.md).

Для регистрации укажите почту, имя и пароль кандидата. Для входа сотрудника с несколькими членствами укажите UUID членства, выданный администратором. Проверьте текущее состояние реальной интеграции в [журнале разработки](docs/progress.md).

[Android-ТЗ](02_ANDROID_CODEX.md) · [Общий контракт](docs/SHARED_CONTRACT.md) · [Текущий статус](docs/progress.md) · [API](docs/api-integration.md) · [Матрица компетенций](docs/android-matrix.md) · [Сценарий демонстрации](docs/demo-script.md)
