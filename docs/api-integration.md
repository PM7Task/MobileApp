# Интеграция с API

[Локальный OpenAPI v1](openapi.json) получен из [TaskServer, коммит 1c6d925](https://github.com/PM7Task/TaskServer/blob/1c6d925c7cb30b6862bf25254c527a9db00b17e/docs/openapi.json). [Общий контракт](SHARED_CONTRACT.md) задаёт семантику, опубликованная схема задаёт фактические операции и DTO. Версия OpenAPI 3.1.1, версия API 1.0.0.

| Операция | Запрос | Результат |
| --- | --- | --- |
| GET `/health/live` | Без авторизации | 200, `text/plain` и тело `Healthy` |
| POST `/api/v1/auth/register` | `email`, `password`, `displayName` | 201 с `AuthResponse`. Роль присваивает сервер |
| POST `/api/v1/auth/login` | `email`, `password`, опциональный `membershipId` | 200 с `AuthResponse`. Для нескольких членств сервер может потребовать ID |
| POST `/api/v1/auth/refresh` | `refreshToken` | 200 с новой парой токенов, пользователем и контекстом |
| POST `/api/v1/auth/switch-context` | Bearer и `membershipId` UUID либо явный `null` | 200 и новая пара. Доступность выбранного контекста проверяет сервер |
| POST `/api/v1/auth/logout`, `/api/v1/auth/logout-all` | Bearer, пустое тело | 204 |
| GET `/api/v1/auth/sessions` | Bearer, `page`, серверный default `pageSize=20` | 200, страница сессий |
| DELETE `/api/v1/auth/sessions/{id}` | Bearer, UUID сессии | 204 или 404 |

В этой схеме отсутствуют `/me`, `/me/memberships` и операции приглашения/восстановления пароля. Профиль и текущий контекст получаем из `AuthResponse`. Для смены контекста с известным членством используем UUID, полученный от администратора. Доступные членства нельзя вывести из списка сессий. `ProblemDetails` описывает `code` и `traceId`. Клиент также распознаёт ключи `errors` из общего контракта и стандартного ответа валидации ASP.NET Core, если они присутствуют. Текст ошибки и логика интерфейса определяются локально по HTTP-статусу, известному коду и ключам полей.

Debug по умолчанию использует `http://10.0.2.2:5085`. Локальная проверка этого сервера вернула 200 на `/health/live` и 404 на `/health/ready` и `/api/v1/auth/login`. Интеграция авторизации с реальным API — **BLOCKED**. Контрактные тесты выполняются через MockWebServer. Для release значение `smartHireReleaseApiUrl` задаётся как HTTPS origin. Общий транспорт отключает HTTP-перенаправления и автоматические повторы OkHttp. Клиент повторяет защищённый запрос один раз после 401 и успешного refresh.
