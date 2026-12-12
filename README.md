# AgriFlow

An offline-first farm management app for small and mid-size farmers. It tracks fields and crop seasons, labour and wages, expenses and income, weather and mandi prices, and it turns that data into plain-language daily advice (when to irrigate or spray, whether to sell a crop now or hold it). It also produces a loan-ready PDF report.

The client is a Kotlin Multiplatform / Compose Multiplatform app that keeps working without a network and syncs when the connection returns. The backend is a Spring Boot REST API on PostgreSQL, secured with Supabase Auth tokens.

> Personal project. Built to practise offline-first architecture, a shared Kotlin codebase across client and backend, and rule-based decision support that can explain itself.

## Features

| Area | What it does |
|---|---|
| Auth | Phone number + password sign-in through Supabase Auth. The backend validates the Supabase-issued JWT (issuer, audience and signing keys via JWKS). Accounts are created in Supabase; the app has sign-in only |
| Today's Farm Plan | Cross-checks the forecast, your own reminders, the spray log and the crops you grow, and returns a short prioritised list of decisions, each with the reason behind it (see "Decision support") |
| Sell or hold | Compares selling a crop today against holding it for 1 to 8 weeks, after storage cost, weight loss and interest, and shows the break-even price |
| Spray log | Records pesticide applications with re-entry and pre-harvest intervals, and flags a harvest planned before the safe date |
| Farms and fields | Multiple fields per farm, crop seasons with sowing dates, soil type and planting method |
| Crop calendar | Builds a season timeline from a crop profile and earlier seasons on the same farm, and can create reminders from it |
| Weather | Current conditions, a forecast and alerts from the free Open-Meteo API, cached locally |
| Mandi prices | Prices for crops relevant to the farm's state and district (see "Data sources and limits") |
| Disease detection | Photo-based diagnosis with treatment suggestions and a diagnosis history |
| Finance | Expenses, income, profit and loss per season, analytics, and a shareable PDF loan report |
| Attendance and wages | Employees, daily attendance, bulk marking, attendance summary and salary calculation |
| Alarms | Field reminders with local notifications on Android |
| Calculators | Fertilizer, pesticide dose and seed spacing calculators that run fully offline |

## Decision support

The advisor code lives in `shared/src/commonMain/kotlin/com/vivek/agriflow/advisor/`. It is deliberately **rule-based, with no model behind it**, so every piece of advice can state its own reason. All of it is pure Kotlin that runs offline from the local cache.

- **Heat stress:** NOAA heat-index regression turned into a risk level, safe working windows and break intervals for workers.
- **Irrigation and spraying:** irrigation is skipped when rain is forecast; a spray is moved to the next dry day. Reminders can carry their own rain threshold, which overrides the default.
- **Harvest safety:** a harvest reminder that falls inside a pesticide's pre-harvest interval is marked critical.
- **Sell or hold:** the latest weekly mandi change is assumed to fade by half each week and is capped at plus or minus 25 percent. Holding must beat selling today by at least 2 percent after costs, otherwise the advice is to sell. Crops have storage profiles (perishable, semi-perishable, stores well) that cap how long holding makes sense.

These are agronomic rules of thumb, not professional advice, and the thresholds are plain constants you can change.

## Architecture

```
composeApp/   Compose Multiplatform UI: screens, ViewModels, navigation (Koin for DI)
shared/       Domain models, SQLDelight database, Ktor client, repositories, sync, calculators, advisor
backend/      Spring Boot + Kotlin REST API, JPA, Flyway migrations, Supabase JWT resource server
iosApp/       iOS entry point
server/       Template Ktor module from the project generator (not used by the app)
```

**Offline-first sync.** Reads and writes go to a local SQLDelight database first. Changes to attendance, expenses, income, alarms and employees are queued in a `SyncQueue` table and `SyncManager` replays them against the API when the device is online. Weather is cached locally.

**Backend.** Controllers, services and repositories per feature. Flyway owns the schema (`ddl-auto: validate`), so the database never drifts from the migrations. Spring profiles (`local`, `uat`, `prod`) control where the database comes from and what is exposed: Swagger and the full actuator are on in `local`, Swagger only in `uat`, and neither in `prod`.

**Runtime configuration.** One `AppRuntimeConfig` (environment name, API URL, Supabase URL and key, display name, network logging) with a platform implementation each for Android, iOS, desktop and web.

**Client stack:** Kotlin 2.3, Compose Multiplatform 1.10, Ktor client 3.3, SQLDelight 2.0, Koin 4, kotlinx.serialization, kotlinx.datetime, multiplatform-settings.

**Backend stack:** Spring Boot, Spring Security (OAuth2 resource server), Spring Data JPA, PostgreSQL, Flyway, Apache PDFBox for reports, springdoc-openapi.

## Data sources and limits

Be aware of what is real and what is a fallback:

- **Weather** comes live from Open-Meteo. No key needed.
- **Mandi prices** come from the data.gov.in (Agmarknet) API when `agriflow.mandi.data-gov-api-key` and the resource id are set. Without them the backend generates a fallback price snapshot so the screens still work. Treat those numbers as placeholders, not market data, and note that Sell or hold uses these prices.
- **Disease detection** calls the [Plant.id](https://plant.id) health-assessment API when `agriflow.plantid.api-key` is set. Without a key it falls back to a built-in knowledge base of common diseases per crop, so results are rule-based and not image analysis.
- **Sign-up** is not in the app. Create users in your own Supabase project.

## Tests

```bash
./gradlew :shared:allTests          # advisor rules, calculators
./gradlew :composeApp:jvmTest       # Koin graph check and Compose UI tests on desktop
./gradlew :backend:test             # Spring context load
```

- `FarmAdvisorTest` covers the heat index against a NOAA reference value, rain-threshold parsing, skipped irrigation, moving a spray to a dry day, and critical harvest-interval warnings.
- `ScreensUiTest` renders the dashboard with fake repositories in light, dark and desktop layouts, and checks that it survives a mandi-price failure, a missing farm and sign-out.
- `KoinGraphTest` fails if the dependency graph cannot resolve.
- The sync manager and the backend services still have no tests of their own.

## Running locally

### 1. Database

```bash
docker run -d --name agriflow-db -p 5431:5432 \
  -e POSTGRES_DB=agriflow -e POSTGRES_USER=agriflow -e POSTGRES_PASSWORD=agriflow \
  postgres:16
```

Optional demo data for a test user (gives the farm a location so weather and prices load, plus two fields with current crops):

```bash
psql -h localhost -p 5431 -U agriflow -d agriflow \
     -v phone="'+919999900000'" -f backend/scripts/seed-local-demo.sql
```

### 2. Supabase

Create a Supabase project, enable phone sign-in with a password, and add a test user. You need the project URL and the publishable (anon) key.

### 3. Backend

```bash
AGRIFLOW_SUPABASE_URL=https://<your-project>.supabase.co \
./gradlew :backend:bootRun
```

The `local` profile is the default. The API starts on `http://localhost:8080` and Swagger UI is at `/swagger-ui.html`. Flyway creates the schema and seeds the pesticide data on first start.

| Variable | Purpose |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `local` (default), `uat` or `prod` |
| `SPRING_DATASOURCE_URL`, `_USERNAME`, `_PASSWORD` | Database connection. Required for `uat` and `prod`; `local` defaults to the Docker database above |
| `AGRIFLOW_SUPABASE_URL` | Supabase project URL. Tokens are checked against its issuer and JWKS |
| `AGRIFLOW_SUPABASE_REQUIRED_AUDIENCE` | Expected token audience, default `authenticated` |
| `agriflow.plantid.api-key` | Enables live Plant.id diagnosis |
| `agriflow.mandi.data-gov-api-key`, `data-gov-resource-id` | Enables live mandi prices |

UAT example (use `SPRING_PROFILES_ACTIVE=prod` and your production values for production):

```bash
SPRING_PROFILES_ACTIVE=uat \
SPRING_DATASOURCE_URL=jdbc:postgresql://<host>:5432/agriflow_uat \
SPRING_DATASOURCE_USERNAME=<user> \
SPRING_DATASOURCE_PASSWORD=<password> \
AGRIFLOW_SUPABASE_URL=https://<uat-project>.supabase.co \
./gradlew :backend:bootRun
```

### 4. Android app

The Android build has three environment flavors: `local`, `uat` and `prod`. Point them at your API and Supabase project with Gradle properties (for example in `~/.gradle/gradle.properties`, not in the repo):

```properties
AGRIFLOW_LOCAL_API_BASE_URL=http://10.0.2.2:8080
AGRIFLOW_LOCAL_SUPABASE_URL=https://<your-project>.supabase.co
AGRIFLOW_LOCAL_SUPABASE_API_KEY=<publishable key>
```

`10.0.2.2` is the host machine as seen from the Android emulator. The UAT and PROD variants use the same names with those prefixes. Without these properties the build uses placeholder values.

```bash
./gradlew :composeApp:assembleLocalDebug
./gradlew :composeApp:assembleUatRelease
./gradlew :composeApp:assembleProdRelease
```

### 5. Other targets

Android is the main target. Desktop, web and iOS build from the same shared code.

- **Desktop (JVM):** `./gradlew :composeApp:run`. Runtime config comes from system properties: `-Dagriflow.env=uat`, `-Dagriflow.apiBaseUrl=...`, `-Dagriflow.appDisplayName="AgriFlow UAT"`, `-Dagriflow.networkLoggingEnabled=true`.
- **Web (JS):** `./gradlew :composeApp:jsBrowserDevelopmentRun`. Config is read from `globalThis.__AGRIFLOW_CONFIG__` in `composeApp/src/webMain/resources/index.html`.
- **iOS:** open `iosApp/iosApp.xcodeproj` in Xcode. Set `AGRIFLOW_ENV_NAME`, `AGRIFLOW_API_BASE_URL`, `AGRIFLOW_SUPABASE_URL` and `AGRIFLOW_SUPABASE_API_KEY` in [Config.xcconfig](./iosApp/Configuration/Config.xcconfig).

## API overview

All endpoints expect `Authorization: Bearer <Supabase access token>`.

| Path | Methods |
|---|---|
| `/api/auth` | `me`, `profile` |
| `/api/farms` | fields and crop seasons |
| `/api/calendar/fields/{id}` | get and generate a crop calendar |
| `/api/weather` | `current`, `alerts`, `alert-config` |
| `/api/mandi/prices` | prices for a farm |
| `/api/disease` | `detect`, `history` |
| `/api/finance` | expenses, income, `summary`, `loan-report` (PDF), `analytics` |
| `/api/attendance`, `/api/salary`, `/api/farms/{id}/employees` | attendance and workforce |
| `/api/alarms` | field reminders and suggestions |

## Roadmap

- Sign-up and password reset inside the app
- Tests for `SyncManager` and the backend services
- Conflict resolution for edits made on two devices
- iOS parity for alarms and PDF sharing
- CI that builds the backend and the Android app, and runs the tests, on every push
