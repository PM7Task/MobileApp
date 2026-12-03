# SmartHire Android — техническое задание и план для Codex
Версия 1.0 | 03.12.2026 | Репозиторий `SmartHire.Android` | Статус: план реализации

## 0. Инструкция агенту
Ты — senior Kotlin/Android developer, UI/UX engineer и QA. Создай нативное Android-приложение SmartHire с Jetpack Compose, которое реально работает с ASP.NET Core Web API. Обязательно прочитай `docs/SHARED_CONTRACT.md` (03_SHARED_CONTRACT.md из комплекта), включая FR01–16, роли, REST, состояния и E2E01–06. Сверяй конкретные DTO и routes с экспортированным серверным `docs/openapi.json`, не изобретай другие маршруты. Не используй React Native, Flutter, Xamarin/.NET MAUI или WebView для основных экранов. Не подключайся напрямую к PostgreSQL и не реализуй бизнес-правила сервера на Android.

Сначала проверь git status, текущие файлы, Gradle wrapper, JDK/Android SDK, доступность эмулятора/API. Не стирай существующий код, не сбрасывай чужие правки, не меняй package/applicationId без ADR. Если проект пуст, создай структуру ниже. Если OpenAPI отсутствует, выполняй дизайн, foundation, unit tests с contract fixtures; интеграцию пометь BLOCKED до получения настоящего API. Моки только test/debug/demo с очевидной маркировкой, не в release. Firebase исключительно для FCM; никакого Firebase Auth/Firestore вместо сервера. Только синтетические данные, никаких секретов/PII в исходниках или логах. Версии библиотек закрепи и проверь совместимость Kotlin/AGP/Gradle/JDK/Compose BOM по официальным docs; не бери preview без основания.

Создай AGENTS.md, `docs/backlog.md`, `docs/requirements-traceability.md`, `docs/android-matrix.md`, `docs/progress.md`. Каждый срез: schema → repository → ViewModel → Compose → tests → build → evidence. Реализуй по S0–S5, проверяй на каждом этапе. Не выдумывай результаты тестов и эмулятора. Блокер отмечай с фактической ошибкой; продолжай независимые задачи. Приложение должно быть функциональным, не набором красивых нерабочих экранов. Release только после общих критериев. Не заявляй iOS поддержку: Android-only.

## 1. Технологии и архитектура
- Kotlin, Android Studio, Gradle Kotlin DSL + version catalog, Jetpack Compose + Material 3 + Compose BOM, single Activity, Navigation Compose (выбор стабильной линии и ADR), ViewModel + SavedStateHandle + UDF/MVVM, Kotlin Coroutines/StateFlow, collectAsStateWithLifecycle. Clean Architecture: UI, domain/use cases, data; Hilt DI; Retrofit/OkHttp + Kotlin serialization (совместимый converter), Room для ограниченного read-only cache, DataStore для несекретных настроек, Android Keystore-backed encrypted storage для refresh token (не plaintext DataStore), WorkManager для безопасной фоновой синхронизации/регистрации device token, FCM, SignalR client при включённой функции. Coil для разрешённых изображений; system file picker (SAF); JUnit, coroutine tests, MockWebServer, Compose UI test, AndroidX Test, lint, CI.
- Proposed `minSdk 26` (Android 8), `compileSdk/targetSdk` выбрать стабильные совместимые с требованиями колледжа/распространения на дату сборки; запиши конкретные значения/версии в README/ADR. Не использовать динамические `+` версии. Поддержка телефонов portrait/landscape и больших экранов adaptive layouts без отдельного tablet app.
- Package по умолчанию `com.smarthire.app`, если repo не задаёт другой. Build types debug/release; baseUrl через Gradle local config/CI, debug emulator `10.0.2.2:<documentedPort>` при локальном сервере, физическое устройство через доступный HTTPS endpoint или dev LAN с явной настройкой. Cleartext только narrowly scoped debug, release HTTPS; не отключать certificate validation. Не добавлять секретные server keys в APK. Release signing через user/CI secrets, не коммитить keystore.

```text
SmartHire.Android/
  app/                        # Activity, navigation host, composition root
  core/model/                 # domain models, enums, value types
  core/network/               # API DTO, Retrofit, errors, auth refresh
  core/database/              # Room, migrations, cache
  core/security/              # token storage and session
  core/designsystem/          # theme, components, typography
  core/common/                # Result, clock, dispatchers
  data/                       # repositories + DTO mappers (may split by feature)
  domain/                     # use cases, interfaces (where meaningful)
  feature/auth/ feature/home/ feature/profile/ feature/vacancies/
  feature/candidates/ feature/applications/ feature/interviews/
  feature/assessments/ feature/offers/ feature/documents/
  feature/communication/ feature/onboarding/ feature/analytics/
  feature/notifications/ feature/admin/
  gradle/libs.versions.toml / gradle/wrapper/
  docs/SHARED_CONTRACT.md / docs/openapi.json / docs/adr/
  .github/workflows/ README.md AGENTS.md
```
For small team, keep feature packages inside app instead of 20 Gradle modules if agreed in ADR; boundaries/testability remain. UI composables receive state/events, no Retrofit/Room calls directly. Repository maps DTO ↔ domain, owns cache and error translation; ViewModel uses use cases and immutable UiState, screen actions are explicit. No global mutable singleton except controlled session manager. Do not store sensitive data in SavedStateHandle/bundle. Compose previews synthetic only.

## 2. UI/UX system
Style: calm B2B premium, cream `#F5F1E7`, dark green `#254B39`, gold `#BCA26D`, text `#252B28`, light surfaces; implement Material 3 semantic color roles including dark theme and contrast-safe error/success colors. Gold decoration not low-contrast small text. Typography hierarchy, 4/8dp spacing grid, ≥48dp touch targets, font scaling, TalkBack labels/semantics, contrast, focus, accessibility tests. Avoid status communicated by color alone. Localized string resources RU default, KZ (kk) and EN dictionaries, dates/currency locale, no hardcoded user-visible strings; mark translation gaps in QA rather than pretend translated. Support large font, keyboard IME, edge-to-edge/window insets, orientation and process death. System back and deep link preserve authorization. Reusable AppScaffold, top bar, buttons, VacancyCard, CandidateCard, StatusChip, FilterSheet, EmptyState, ErrorState, Skeleton/Loading, ConfirmationDialog, Timeline, FileRow, AnalyticsChart, NotificationRow.

Each screen: loading, success, empty, error, offline/stale where relevant, retry, validation and disabled submit during mutation; no blank screens. Scroll lists LazyColumn with stable keys, pagination and pull-to-refresh. Filter/search debounce and cancellation; use server search; retain filters across navigation. Forms show field errors from `ProblemDetails.errors`, preserve draft safely on rotation, block invalid input but server decides. Critical destructive actions confirmation and clear reason, no duplicate taps. Charts have accessible table/text fallback. Use actual backend data, no fixed numbers in production dashboard.

## 3. Navigation and screen inventory
Single app, role-based navigation chosen by `/me` context and permissions. Bottom bar 3–5 primary destinations per role, secondary screens nested. Authentication graph separated; after logout remove prior back stack; app link checks active user, context and object access, no unauthorized screen via deep link. Employees cannot self-select role at registration. Context switch invalidates cache and graph. Candidate can access public jobs without login but apply requires auth. All five roles with real functionality.

| Role / graph | Main tabs | Required screens and actions |
|---|---|---|
| Common | Home / Notifications / Profile (adapt per role) | Splash/session restore, login, candidate signup, invitation accept, password reset, context picker, settings/language/theme, privacy/consents, sessions, device logout, notifications inbox/details, error/offline |
| Candidate | Jobs, Applications, Interviews, Profile | Public job list/filter/detail; profile/resume/documents; apply/withdraw + status timeline; own interview list/detail/slot picker/confirm/cancel where allowed; assessment list/detail/answers/submit; message thread/reply; offer detail/accept/decline reason; onboarding checklist/docs/date/contacts; privacy settings |
| HR | Dashboard, Vacancies, Candidates, Tasks, Profile | Priority dashboard; vacancy create/edit/templates/criteria/team/approval/publication lifecycle; candidate list/search/tags/reserve/segments/duplicate hints/merge/transfer; applicant detail & pipeline; bulk transition; interviews scheduler/participant questions; round close; assessments assign/review/compare; messages/templates/internal comments/mentions/follow-up; offers draft/revision/submit/send; onboarding/checklist; analytics, alerts |
| Hiring manager | Dashboard, Approvals, Candidates, Interviews, Profile | Vacancy approval/rejection reason; shortlist/candidate comparison; interview context; independent evaluation where assigned; final decision; offer approval/reject; onboarding date/readiness and scoped analytics |
| Interviewer | Schedule, Tasks, Profile | Assigned interview list/detail, limited candidate context, questions/criteria, confirm participation, draft evaluation/edit/submit, feedback status and deadline; own assessment view where assigned; notifications |
| Admin | Dashboard, Organization, Users, Settings, Profile | Departments/legal entities/brands/regions; membership/invitations/roles/permissions; templates and pipeline settings; notifications/retention policies/privacy requests; audit/security events; integration configuration/status (no secret echo); scoped aggregate analytics if permitted |

Candidate-visible thread and staff comments must be separate screens/components or obvious tabs with distinct permission and API; never leak private content by rendering raw DTO. Admin UI is not global access. Manager decision allowed only on assigned scope; backend `allowedActions` determines available operations. Show nonpermitted actions omitted/disabled as appropriate; still handle 403/404 after server check. Extended staff/admin actions included to cover complete educational scope, even if original mobile section emphasizes quick actions. No web frontend in this repo.

## 4. Network, security, local data and integration
- Use `/api/v1` from shared contract, schema version pinned by file/commit; create DTOs or generate clients with compatible tool, then contract tests verify names, enum, nullable, money integer minor units, UTC. Map unknown enum to explicit unknown read-only fallback; never treat unknown status as approval. OpenAPI breaking changes require coordination. Auth interceptor adds bearer; Authenticator single-flight refresh (mutex/shared result, separate no-auth client), retry original request at most once, no recursive refresh. If refresh invalid/reused/revoked, clear credentials and route login. Network failure during refresh should not discard valid session arbitrarily; show retry state. Separate active context, do not trust client role claims for security.
- Access token in memory when feasible, refresh encrypted with Android Keystore-backed AES/GCM, key nonexportable and unique IV, exclude token/cache files from backup, handle key invalidation by re-login. Use DataStore only settings. No raw credentials in URL, analytics, logcat, crash reports, Compose preview, screenshots of sensitive screens; consider FLAG_SECURE for document/offer/admin screens as approved. Clear token, account cache, pending WorkManager jobs and FCM association on logout/context switch, even if network revoke fails (surface inability; server session remains until expiry/revoke). Do not disable TLS checks; release no cleartext or debug logging. Use minimal permissions, POST_NOTIFICATIONS at appropriate time, SAF no broad storage permission.
- Repository cache: only public listings and explicitly safe account-specific summaries (no resumes, scores, salary/offers, internal messages, admin data, tokens in Room); partition by account+tenant and wipe on logout/switch; TTL, stale badge, refresh on reconnect. Server remains source of truth. Sensitive reads/writes online only. Offline UI clearly says no connection; never pretend application/offer sent. Do not queue hires/booking/offer mutation offline. Cache policy documented per DTO. Room migrations tested. Network state monitored but request outcome authoritative.
- HTTP errors: field errors, 401 refresh, 403 no rights, 404 removed/not available, 409 refresh/reconcile (slot taken, duplicate, version conflict), 413/415 file feedback, 429 honor Retry-After, timeout/5xx retry affordance. GET retry bounded exponential; critical POST uses Idempotency-Key stable for same user intent and version where applicable, no blind retries. Double tap guard plus server constraints. UTC parsed to Instant, display local time, show timezone in interviews. Money format with currency, avoid float. Avoid swallowing CancellationException; jobs lifecycle-aware, UI side effects controlled.
- Documents via SAF URI/content resolver, validate type/size hint, stream multipart, show scan pending/clean/rejected, secure download after permission check, use FileProvider scoped URI with temporary file deletion; no public link or permanent private file in external storage. Server is authoritative scanner.
- FCM registration after auth, token refresh/update backend, unregister on logout, notification runtime permission, channel categories, event-only payload, deep link route validates role/ownership via API, handle cold/warm start. If Firebase credentials missing use real backend inbox and mark device push BLOCKED, not fake received. SignalR invalidation events via `/hubs/events`, authenticate, reconnect/backoff on resume, dedup eventId, refresh REST, fallback pull-refresh if unavailable. Never use socket as source of authoritative state.

## 5. Backlog and stages
All tasks P0 for stated gate except P2 realtime enhancement. S4 features required to full release. Tasks use shared FR IDs and relevant backend IDs/gates.

### S0 — project foundation, design, contract
- [ ] MOB-001 P0: audit repo/SDK/JDK/Gradle, create project/build flavors or adapt existing, version catalog, CI lint/build/test, AGENTS.md; docs of versions. FR13/14.
- [ ] MOB-002 P0: Compose theme light/dark, typography, reusable components, localization RU/KK/EN, accessibility baseline, responsive wireframes for 5 roles. FR01/14/15.
- [ ] MOB-003 P0: API base config, Retrofit/OkHttp, DTO serialization, common Result/errors, DI, coroutine dispatchers, repository interfaces; contract fixture tests; fetch BE OpenAPI when available. FR13.
- [ ] MOB-004 P0: session manager, secure token storage, Room cache structure, navigation skeleton with role guards, test fixtures, design preview only. FR12/14.
- Gate: `assembleDebug`, unit tests, lint run; 5 role navigation previews; contract fixtures, no claim of server integration without real API.

### S1 — authentication, profile, vacancies
- [ ] MOB-005 P0: login/signup (candidate only), invite, reset, validation/loading/errors, refresh single flight, logout/revoke/session management, context switch and restoration, deep link guard. BE005/006; FR01/12.
- [ ] MOB-006 P0: role Home graph for each, profile edit and preferences, consent settings, admin org/membership basic setup; no self assignment of employee role. BE006/007; FR01/12/15.
- [ ] MOB-007 P0: public vacancy listing/detail, paginated search/filter, stale read cache, job CTA; HR vacancy CRUD/templates/criteria/team and submit; manager approval/reject; HR publish/pause/reopen/close/archive/publication sources. BE007/008; FR02/14.
- Gate: login all roles with real server, roles see correct graph, candidate sees published vacancies only, HR+manager process works; logout and expired token tests.

### S2 — candidates and applications (MVP)
- [ ] MOB-008 P0: candidate apply/withdraw, list/status/detail/timeline, duplicate error, idempotency, update on resume. BE009; FR03/04.
- [ ] MOB-009 P0: HR candidate search/filter/profile, tags, segments, reserve, duplicate suggestions, merge confirmation and transfer history; safe field display. BE010; FR03/16.
- [ ] MOB-010 P0: HR pipeline grouped list/kanban for adaptive screens, configurable stages, allowed transition/reject reason, SLA indicators, assignee, manager shortlist/decision, bulk per-item outcome. BE011; FR04/15.
- [ ] MOB-011 P0: role task feeds, basic notification inbox with unread count and deep links, refresh after mutation, pagination/loading/empty/error. BE012; FR11/14.
- Gate: real E2E from published vacancy to interview stage, no access to another candidate/tenant via altered ID, UI 409 reconciliation; MVP is partial release.

### S3 — interviews, assessments, offers and files (Alpha)
- [ ] MOB-012 P0: calendar/list, interview create/participants/schedule, slot picker, confirm/cancel/reschedule per API, time zones, conflict refresh; interviewer assigned schedule and limited profile. BE013; FR05.
- [ ] MOB-013 P0: interviewer question plan, independent evaluation drafts, score validation/comment, submit/locked state, HR close round, manager final decision; no others' scores before round closure. BE014; FR05/06.
- [ ] MOB-014 P0: assessment template/assignment (staff), candidate answers/test/case/practical submission, due dates, review/score, comparison chart/table; missing scores explicit, no auto decision. BE015; FR06.
- [ ] MOB-015 P0: offer draft/terms/revisions/submit/approve/send, candidate view/accept/decline, dates and money, idempotent answer, stale revision handling, history by permission. BE016; FR08.
- [ ] MOB-016 P0: resume and onboarding documents upload/download via SAF, progress and scan status, errors/limits, secure viewer, cancellation. BE017; FR03/09/12.
- Gate: five-role real flow through offer response; concurrent booking 409, independent score isolation, file scan UX and negative access, actual server data.

### S4 — complete product (Beta)
- [ ] MOB-017 P0: communication threads/reply, staff message template/personalization/send/delivery/follow-up, separate internal comments and mentions, candidate history. BE018; FR07.
- [ ] MOB-018 P0: candidate and staff onboarding checklist/readiness/docs/date/contacts, owners, confirm start/noShow and reason, probation feedback (authorized). BE019; FR09/10.
- [ ] MOB-019 P0: scoped analytics dashboards, period/org/department/vacancy/source filters, metric definitions/denominator, funnel/time/cost/recruiter/offer/quality/reserve, missing vs zero, export through protected API. BE020; FR10/15/16.
- [ ] MOB-020 P0: in-app notifications all types, preferences, unread/read-all, FCM registration and channels/runtime permissions/deep links, deadline/overdue summaries from server, device token cleanup. BE021; FR11.
- [ ] MOB-021 P0: admin organization structure, member roles/invitations, workflow/templates/status settings, retention/privacy handling, audit/security events/session controls, integrations configuration/delivery status; no secret values visible; admin scope enforcement. BE022/023; FR12/15.
- [ ] MOB-022 P0: cache invalidation/stale UX, locale switch including text/resources, adaptive screens, tenant/local settings, bulk and cross-organization authorized reporting context. BE024; FR13/15.
- [ ] MOB-023 P2: SignalR client event invalidation/reconnect/backoff, dedup, no PII, REST fallback. BE025; FR11/13.
- Gate: all FR rows mapped; screens with real data and errors; if external push/email not configured mark BLOCKED, show functional inbox separately.

### S5 — testing, integration, release
- [ ] MOB-024 P0: unit tests for mappers, validators, ViewModel state, flows, token refresh, error mapping, navigation permissions, cache invalidation. Integration with MockWebServer, Room migration and real API contract checks. FR12/13/14.
- [ ] MOB-025 P0: Compose UI tests for every role primary flow, forms, error/offline, rotation/process restore, back stack and deep link; accessibility (TalkBack, 48dp, contrast, large font), locale, dark mode. FR14/15.
- [ ] MOB-026 P0: security audit on release (no cleartext, secrets/PII/backup, token logs, exported components), tests unauthorized deep links/cached data, file access, session revoke. FR12.
- [ ] MOB-027 P0: performance: LazyColumn stable keys, recomposition review, StrictMode debug, network pagination, startup/profile using benchmark/profiler when available; proposed goal cold start ≤3s and no blocking main thread on agreed reference device, report actual conditions and results. FR13/14.
- [ ] MOB-028 P0: physical Android + emulator smoke tests on minSdk and recent SDK where available; real network, push (if configured), rotation, permissions, cancellation. Run E2E01–06 against deployed/dev server with synthetic data. FR01–16.
- [ ] MOB-029 P0: release signing configuration (user/CI secrets), build APK/AAB, versionCode/versionName, shrinker if configured, install and smoke test release APK, CI unit/lint/build + emulator tests when supported. FR14.
- [ ] MOB-030 P0: final README, screen map, APK path and checksum, demo guide 5 roles, matrix evidence, test reports, contract commit/version and unresolved issues. FR01–16.

## 6. Android skills matrix (30 новых компетенций)
Это предложенная учебная матрица по аналогии со скриншотом, не официальная программа колледжа. 29 обязательных для плана, №24 рекомендуемый. Начальные статусы TODO. По каждому навыку приложить файл/commit, тест или демонстрацию, результат первичной и повторной проверки.

| № | Навык | Доказательство |
|---:|---|---|
| 1 | Android Studio/SDK/Gradle | reproducible build, wrapper, emulator setup |
| 2 | Git/quality | CI, lint, PR, convention |
| 3 | Kotlin types/null safety | data classes, nullability, sealed classes, tests |
| 4 | Kotlin functions/generics/collections | typed Result, mapper, extension functions |
| 5 | OOP/domain modeling | domain entities/use cases, invariants/read-only models |
| 6 | Coroutines | suspend, structured concurrency, cancellation, test dispatchers |
| 7 | Flow/StateFlow and errors | reactive immutable UiState, lifecycle collection, failure cases |
| 8 | Compose basics | composables, modifiers, layouts, state hoisting, previews |
| 9 | Material 3/design | semantic theme, dark mode, reusable components |
| 10 | State/recomposition | remember/derived state where needed, UDF, stable list keys |
| 11 | Navigation/deep links | graphs, context switch, back stack, auth guards |
| 12 | Forms/runtime validation | field errors, IME, saved draft, disabled double submit |
| 13 | MVVM/Clean Architecture/DI | ViewModel/repository/use cases/Hilt, test boundaries |
| 14 | REST/HTTP | Retrofit, pagination, headers, request/response |
| 15 | JSON/contracts | serialization, DTO mapping, schema fixtures, enum fallback |
| 16 | HTTP resilience | timeout, retry, cancellation, 429/409/offline UI |
| 17 | Authentication | JWT refresh single-flight, session expiry/logout |
| 18 | Authorization | role graphs, action permissions, denied deep links |
| 19 | Mobile security | Keystore, HTTPS, no secrets, data clearing, permissions |
| 20 | Room/local persistence | schema, migration, scoped TTL cache, DAO tests |
| 21 | DataStore/background tasks | settings, WorkManager lifecycle and unique jobs |
| 22 | File/document handling | SAF, multipart streaming, scan and protected download |
| 23 | Notifications | inbox, FCM permission/channels, registration, secure deep link |
| 24 | Realtime (рекомендуется) | SignalR event refresh, reconnect, fallback |
| 25 | Unit tests | use cases, ViewModels, coroutines, error tests |
| 26 | Integration/UI tests | MockWebServer, Room tests, Compose UI, real API E2E |
| 27 | Lifecycle/accessibility/i18n | rotation, state restore, TalkBack, locales, font scale |
| 28 | Performance | profiler/benchmark, list efficiency, startup measurements |
| 29 | Packaging/CI/release | APK/AAB, signing, CI, versioning, installation |
| 30 | Итоговое приложение | real full-cycle 5-role demo, APK + report |

## 7. Testing and Definition of Done
Unit tests: typed JSON, date/money, role routing, validation, no duplicate intent, ViewModel idle/loading/success/error, coroutine cancellation, unknown enum, stale data, refresh single flight incl revoked. MockWebServer: request body matches schema, bearer, 401→one refresh→retry, 403/404/409/413/415/429/500, timeouts, malformed JSON, pagination, multipart and status. Room: migration and scope deletion. UI tests: 5 primary journeys, offline/retry, no data/loading, forms and errors, back/rotate/deep link, font size and semantics. Real E2E: shared E2E01–06 (backend security/backup/load supported by backend evidence; Android checks observable behavior). No real candidate PII. Proposed coverage ≥80% domain/viewmodel critical code; not a substitute for UI/device tests. Record actual device model/API level, build variant, server version and screenshots for evidence only synthetic. Test FCM with actual configured project; if unavailable mark blocked.

Commands (use actual module path/variants; Windows `gradlew.bat`):
```sh
./gradlew --version
./gradlew assembleDebug
./gradlew testDebugUnitTest lintDebug
./gradlew connectedDebugAndroidTest  # requires emulator/device
./gradlew assembleRelease            # signing as configured
./gradlew bundleRelease              # optional AAB
```
CI installs pinned JDK/SDK, validates dependency versions, runs lint and tests, creates artifacts; emulator tests need supported runner. Verify installed APK on device against real API. Do not claim emulator or device run when none exists. Do not weaken security to make emulator work. Release APK signing may be blocked until owner provides key; debug APK is not production release.

## 8. Deliverables and final report
Source, Gradle wrapper/version catalog, README (Windows, Android Studio, emulator and phone, base URL, backend instructions), docs/architecture and navigation diagrams, permissions/screen map, localization list, APK/AAB (if built), screenshots with synthetic data, requirements traceability FR IDs, 30-row Android matrix with first/retest evidence, test reports and known issues, release notes, demo script. Every endpoint used is linked to OpenAPI version; server changes require coordinated update. `docs/progress.md` contains actual commands/results and next task. Final report must state exact build paths, tests and failures, integration status, missing credentials/device limitations, and any deviations. Only claim all mandatory requirements if evidence and shared release gate pass.

## 9. First execution prompt
«Прочитай этот файл, docs/SHARED_CONTRACT.md и доступный docs/openapi.json. Проанализируй текущий Android-репозиторий, создай AGENTS.md, backlog, матрицу и traceability. Начни S0 (MOB-001–004), затем S1 по мере готовности API. Не реализуй фиктивные данные в release и не изменяй контракт самостоятельно. Прогони реальные доступные сборки/тесты. Далее реализуй S2–S5 вертикальными срезами; если сессия ограничена, зафиксируй следующий ID и реальные блокеры. Покажи, как запустить приложение и какие функции проверены.»
