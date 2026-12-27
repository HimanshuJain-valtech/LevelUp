# Level Up 2027

Personal Android app (Kotlin, Compose, Material 3). One `app` module, package `com.levelup2027`, minSdk 34.

## Never on this machine
- No compiling, running or testing: no gradle, no emulator, no SDK or tool installs, no binary downloads.
- GitHub Actions (`.github/workflows/build-apk.yml`) builds and tests; the user tests on a phone.
- Never create keystores or secrets. No personal or employer names in files.

## Layout
- `gradle/libs.versions.toml`: all versions. No Gradle wrapper; CI pins the Gradle version.
- AGP 9 built-in Kotlin: do not add `org.jetbrains.kotlin.android`. KSP for Room.
- `app/src/main/java/com/levelup2027/`
  - `domain/`: plain Kotlin, no Android imports, unit tested
  - `data/`: Room entities and DAOs, repositories, DataStore settings, backup, `AppContainer` (manual DI); Health Connect later
  - `assets/seed/plan.json`: starting plan; used on first launch and for reset
  - `ai/` (planned): coach providers, key storage
  - `ui/`: Compose; `today/`, `more/`, shared `Components.kt`. Train, Progress, Quests are placeholders
- Room schemas are exported to `app/schemas` (commit them).

## Conventions
- User edits win. Plans = template + dated overrides.
- Automatic changes are suggestions; never overwrite hand edits or past logs.
- UI text goes in `strings.xml`. Small files, reuse shared components.
- Release signing comes only from environment variables; no debug-key fallback.
- Android backup stays off.
- Milestone 2 (daily core) is written. Entity classes in `data/Entities.kt` double as domain models.
- Every plan edit goes through `PlanRepository` (transaction + undo snapshot). Template edits are versioned (`VersionedEdit`); logs keep XP and cap snapshots.
- Room is at version 1: any schema change needs a version bump and a migration, never a destructive fallback.
