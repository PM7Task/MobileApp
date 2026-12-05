# Интеграция с API

[Локальный OpenAPI v1](openapi.json) побайтово совпадает со [снимком TaskServer d6331bc](https://github.com/PM7Task/TaskServer/blob/d6331bca3b0830d769f21152b88753c21cd43867/docs/openapi.json). [Общий контракт](SHARED_CONTRACT.md) описывает семантику. Клиентские операции сверяются со снимком и проверяются транспортными тестами.

| Операция | Запрос | Результат |
| --- | --- | --- |
| GET `/health/live` | Без авторизации | 200, `text/plain` и тело `Healthy` |
| POST `/api/v1/auth/register` | `email`, `password`, `displayName` | 201 с `AuthResponse`. Роль присваивает сервер |
| POST `/api/v1/auth/login` | `email`, `password`, опциональный `membershipId` | 200 с `AuthResponse` |
| POST `/api/v1/auth/refresh` | `refreshToken` | 200 с новой парой токенов, пользователем и контекстом |
| POST `/api/v1/auth/switch-context` | Bearer и `membershipId` UUID либо явный `null` | 200 и новая пара токенов |
| POST `/api/v1/auth/logout`, `/api/v1/auth/logout-all` | Bearer, пустое тело | 204 |
| GET `/api/v1/auth/sessions` | Bearer, `page`, серверный default `pageSize=20` | 200, страница сессий |
| DELETE `/api/v1/auth/sessions/{id}` | Bearer, UUID сессии | 204 или 404 |
| POST `/api/v1/auth/accept-invitation` | `token`, `password`, `displayName` | 200 с `AuthResponse` |
| POST `/api/v1/auth/forgot-password` | `email` | 204. Ответ одинаков для существующего и неизвестного адреса |
| POST `/api/v1/auth/reset-password` | `token`, `newPassword` | 204. Новый вход выполняется вручную |

Подключённые операции профиля и организации:

| Операция | Запрос | Результат |
| --- | --- | --- |
| GET `/api/v1/me`, `/api/v1/me/memberships` | Bearer. Список принимает `page` | 200 с профилем, `allowedActions` или страницей членств |
| PATCH `/api/v1/me` | Bearer, `displayName` либо `candidateProfile` с `phone` и `resumeTitle`. Явный `null` очищает поле кандидата | 200 с обновлённым профилем |
| GET, PATCH `/api/v1/me/preferences` | Bearer. PATCH отправляет только изменённые `locale`, `timeZone`, `pushEnabled`, `emailEnabled` | 200 с серверными настройками |
| GET `/api/v1/me/consents` | Bearer и `page` | 200 с историей и версиями политик |
| POST `/api/v1/me/consents/{id}/revoke` | Bearer и ID согласия, пустое тело | 204 или 404 |
| GET `/api/v1/organizations/{id}` и дочерние `/departments`, `/memberships` | Bearer, ID активной организации. Списки принимают `page` | 200 с организацией или страницей данных |
| POST `/api/v1/organizations/{id}/departments` | Bearer, `name`, nullable `parentId` | 201 с подразделением |
| PATCH `/api/v1/organizations/{id}/departments/{departmentId}` | Bearer, `name`, nullable `parentId`, `version` | 200 с подразделением или отказ при конфликте, чужом родителе и цикле |
| PATCH `/api/v1/organizations/{id}` | Bearer, `name` и прочитанная `version` | 200 с новой версией или 409 при конфликте |
| POST `/api/v1/organizations/{id}/invitations` | Bearer, `email` и служебная роль | 201 с подтверждением сервера |

Опциональный departmentId из AuthContext участвует в проверке текущего контекста и пересоздании защищённого графа. Администратор управляет членствами через POST /api/v1/organizations/{id}/memberships и PATCH/DELETE /api/v1/organizations/{id}/memberships/{membershipId}. PATCH передаёт версию строки, роль и nullable departmentId. Назначаются роли HR, руководителя и интервьюера. Публичная часть вакансий доступна без Bearer через `GET /api/v1/public/vacancies` и `GET /api/v1/public/vacancies/{id}`. Каталог передаёт `page`, `search`, `location`, `employmentType` и `sort`; карточка запрашивается отдельно. Список отображает только `published`. При сетевой ошибке или 5xx базовый запрос первой страницы может показать помеченный кэш до 15 минут. Карточки загружаются с сервера.

Внутренние вакансии работают через GET и POST `/api/v1/vacancies`, а также GET и PATCH `/api/v1/vacancies/{id}`. Список принимает `page`, `search`, `status` и `sort`. Сервер ограничивает выборку активным членством, назначением и подразделением. При создании HR передаёт UUID членства руководителя и при необходимости UUID подразделения. PATCH сохраняет полное редактируемое содержимое, условия оплаты в минимальных единицах валюты и прочитанную `version`.

Действия POST на `/api/v1/vacancies/{id}/{action}` передают `version`. У HR это `submit`, `publish`, `pause`, `reopen`, `close` и `archive`. У назначенного руководителя это `approve` и `reject-approval`, где требуется `reason`. При конфликте версии интерфейс предлагает загрузить актуальную карточку или форму. Защищённые запросы проверяют роль и активное членство перед отправкой и после обновления токена.

GET и POST `/api/v1/vacancies/{id}/publications` возвращают страницу размещений и регистрируют новое размещение соответственно. Чтение доступно назначенным HR и руководителю, создание — HR для опубликованной вакансии. POST принимает `source`, `url` и необязательный `cost`. Ссылка описывает уже существующее размещение на внешней площадке.

PATCH `/api/v1/vacancies/{id}/publications/{publicationId}` передаёт версию размещения и изменённые `url`, `cost` или `end: true`. Чтобы убрать стоимость, клиент передаёт `"cost":{"amountMinor":null,"currency":null}`. Завершённые размещения остаются в истории. Архивная вакансия доступна для просмотра. Ошибка `publication_exists` означает, что у источника уже есть активное размещение.

Для смены ответственного HR клиент отправляет на PATCH `/api/v1/vacancies/{id}` отдельное тело с `version` и `recruiterMembershipId`. Успех возвращает 204, обычное редактирование продолжает возвращать 200. Сервер разрешает передачу текущему HR и администратору активной организации. Новый HR должен иметь активное членство с доступом к подразделению вакансии. Архивные вакансии нельзя передать. Администратор выбирает HR в каталоге сотрудников и указывает ID и текущую версию вакансии из внутренней карточки, которую по этому контракту видят только назначенные сотрудники.

HR и администратор читают `GET /api/v1/templates/vacancy` с параметрами `page`, `search` и `sort`. GET на `/api/v1/templates/vacancy/{id}` возвращает текущую редакцию либо конкретную по `version`. Администратор создаёт шаблон POST с полным телом шаблона, сохраняет новую редакцию PATCH с `version` и `draft`, архивирует DELETE с `version` в query.

HR создаёт вакансию из выбранной редакции через POST `/api/v1/vacancies` с `template: {id, version}`, `hiringManagerMembershipId` и `departmentId`. Сервер копирует поля шаблона. Клиент показывает ссылку на исходную редакцию во внутренней карточке. Если шаблон архивирован после открытия формы, создание возвращает 404. Изменять созданную вакансию можно обычным PATCH.

Кандидатский POST `/api/v1/applications` передаёт Bearer, UUID в заголовке `Idempotency-Key` и `vacancyId` в теле. Успех возвращает 201. При неопределённом результате Android повторяет тот же запрос с прежним ключом в пределах 24 часов. Ключ сохраняется в состоянии экрана приложения с привязкой к пользователю и вакансии. При успехе или однозначном отказе ключ освобождается. Подача из публичного каталога использует ID вакансии. Источник внешней ссылки требует отдельного маршрута для проверенных App Links.

GET `/api/v1/me/applications` принимает `page`, `search`, `stage` и `sort`. Карточка и история доступны через GET `/api/v1/applications/{id}` и `/api/v1/applications/{id}/timeline`. Действие отзыва показывается по `allowedActions`. POST `/api/v1/applications/{id}/withdraw` передаёт текущую `version`. При 409 карточку нужно прочитать заново. Подача, чтение и отзыв проверяют кандидатский контекст до запроса и после обновления токена.

Назначенные HR и руководитель читают GET `/api/v1/applications` с `page`, `stage`, `search`, `sort` и опциональным `vacancyId`. Поиск выполняется по названию вакансии или имени кандидата. При входе из карточки вакансии клиент передаёт её UUID и проверяет тот же ID в ответе. Доступ ограничен действующим членством, назначением и подразделением.

Для GET `/api/v1/applications/{id}` в OpenAPI ответ 200 объявлен как `CandidateApplicationDetail`. Опубликованный контроллер выбирает схему по роли и передаёт HR и руководителю `StaffApplicationDetail` с `candidateId`, `candidateDisplayName` и nullable `publicationId`. Клиент использует отдельную служебную модель и показывает имя, вакансию, этап, дату, историю и ID размещения при его наличии. GET `/api/v1/applications/{id}/timeline` использует общую схему событий. Запись переходов ждёт BE-011.

Из опубликованной вакансии назначенный HR отправляет POST `/api/v1/candidates` с `vacancyId`, `displayName` и `email`. Ответ 201 возвращает ID кандидата. Повтор с тем же именем и email возвращает прежний ID, а конфликт имени для того же email даёт 409 `candidate_exists`. Сервер сохраняет контакт в кандидатской карточке. Регистрация аккаунта входа в эту операцию не входит.

Ручной отклик использует POST `/api/v1/applications` с `vacancyId`, `candidateId`, опциональным `publicationId` и UUID в `Idempotency-Key`. Клиент принимает 201 со служебной карточкой и проверяет ID вакансии, кандидата и размещения. Повтор при неопределённом результате использует тот же ключ для тех же данных. Интерфейс предлагает действующие размещения через опубликованный список вакансии.

Пакетный импорт использует POST `/api/v1/candidates/import` с `vacancyId` и массивом `rows` от 1 до 100 записей. Каждая запись передаёт `displayName`, `email`, собственный `idempotencyKey` и опциональный `publicationId`. Ответ 200 содержит `succeeded`, `failed` и результаты по номерам отправленных строк. Android сверяет счётчики и номера и сопоставляет результат с исходным CSV. Локально ошибочные строки в пакет не входят. Неизменённый пакет при повторе в пределах 24 часов использует прежние ключи, пока сохранено состояние попытки. Сервер ограничивает операции назначенным HR и активной вакансией.

Коды из приглашения и восстановления вводятся вручную. Локальная доставка требует серверной настройки `AuthDelivery__Directory`. Содержимое кодов и пароли хранятся в памяти формы. `ProblemDetails` обрабатывается по статусу, коду и ключам полей.

Debug по умолчанию использует `http://10.0.2.2:5085`. Для альтернативного сервера задаётся `smartHireDebugApiUrl`. Для release `smartHireReleaseApiUrl` задаётся как HTTPS origin. OkHttp отключает HTTP-перенаправления и автоматические повторы. Клиент повторяет защищённый запрос один раз после 401 и успешного refresh.
