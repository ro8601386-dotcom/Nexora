# NEXORA INVENTORY PRO — Phase 1 Foundation

Native Android foundation (Kotlin + Jetpack Compose) and a separate Node.js API backed by Supabase PostgreSQL. This is a phased engineering starter, not a claim that every ERP module in the original scope is already complete or production-certified.

## Included in this phase

- Android app: Compose Material 3 dark UI, local Room product catalog, live local dashboard aggregates, offline product creation and stock adjustment, durable sync queue records.
- Backend: Express REST API, Supabase Auth token verification, organization membership/permission checks, request validation, rate limiting, security headers, organization-scoped product access, atomic stock movement endpoint.
- Database: initial multi-tenant schema, RLS policies, audit-ready stock movement ledger, idempotent stock RPC, and core entities to extend in later phases.
- Tests: stock calculation unit test and backend health/validation test scaffold.
- CI: GitHub Actions Android debug build workflow.
- Hindi installation guide: `docs/INSTALLATION_HI.md`.

## Not implemented yet (do not treat as production-ready)

This foundation does not yet include complete Supabase sign-in screens/token lifecycle, remote-to-local conflict resolution, CameraX/ML Kit scanning, printer integration, PDF/XLSX export, full POS/purchase/sales/customer/report screens, push notifications, backup/restore, or a signed APK/AAB. These should be completed and tested in subsequent phases. No demo metrics are shown as live business data; dashboard totals are calculated from the local Room database and are empty until the user adds records.

## Architecture

- `android/`: Kotlin, Compose, MVVM-oriented screen state, Room local storage, repository boundary, WorkManager-ready `sync_queue` table.
- `backend/`: Express API; the Android client must call this API, not use database secrets.
- `supabase/migrations/`: PostgreSQL schema and RLS policies.
- API data operations rely on the caller's Supabase access token. The server uses the public anon key plus the caller JWT for database requests; the service-role key is intentionally not required by this starter.

## Setup summary

1. Create a Supabase project and run `supabase/migrations/001_core.sql` in the SQL editor.
2. Configure backend values from `backend/.env.example`; install dependencies with `npm install`, then run `npm run dev`.
3. Open `android/` in Android Studio (recent stable version with Android SDK 35), allow Gradle sync, set `API_BASE_URL` in `android/local.properties` or Gradle property as explained below, and run the `app` configuration on an emulator/device.
4. For the Android app to use the remote API, finish the Auth UI/token provider integration and set the API URL. Local Room catalog functions work independently while offline.

## Android API URL

The app Gradle file reads `NEXORA_API_BASE_URL` Gradle property; default is `http://10.0.2.2:3000/` for Android Emulator. For a physical device use your development machine's LAN IP and ensure both devices share a network. Use HTTPS for deployed environments.

## Build APK / AAB

See `docs/INSTALLATION_HI.md`. A local debug build is `./gradlew assembleDebug`; a signed release requires a private keystore that must never be committed. The included workflow builds a debug APK on GitHub Actions. This deliverable is source code; an APK was not compiled here because this environment does not have Java, Gradle, Android SDK, or network access to fetch dependencies.

## Security checklist before real business use

- Add Supabase Auth flows and secure token persistence (Android Keystore-backed storage), refresh/logout handling, and session expiry tests.
- Review and run the SQL migration in a staging project; test every RLS policy with separate organizations and roles.
- Add server-side role/permission assignment management and audit logging for privileged operations.
- Configure production HTTPS, CORS allowlist, monitoring, backups, retention, secrets manager, rate limits, and incident recovery.
- Perform threat modeling, dependency review, penetration testing, concurrency testing, and accountant review of tax/accounting logic.
- Do not upload real customer or financial data until those steps are complete.
