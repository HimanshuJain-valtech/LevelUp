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
  - `data/`: entities (`Entities`, `TrainEntities`, `LifeEntities`), DAOs, `PlanTables` (read/replace all of `PlanData`), repositories, settings, backup (`BackupCodec`, `BackupChecks`), `AppContainer` (manual DI); `data/health/` Health Connect (read only)
  - `reminders/`: WorkManager scheduler, worker, boot receiver
  - `ai/`: `KeyVault`, `CoachService`, one file per SDK (`ClaudeProvider`, `OpenAiProvider`); pure coach logic is in `domain/Coach*` and `RoutineValidator`
  - `ui/`: Compose; `today/`, `train/`, `progress/`, `quests/`, `life/`, `more/`, `coach/`; shared `Components.kt`, `GameComponents.kt`, `Inputs.kt`, `Charts.kt`, `Metrics.kt`, `Theme.kt`, `CategoryColors.kt`, `Confetti.kt`, `Celebrations.kt`
- `assets/seed/plan.json` (version 1) and `plan2.json` (training, life, reminders). Seeding only inserts missing rows.
- Room schemas are exported to `app/schemas` (commit them). CI needs `1.json`.

## Conventions
- User edits win. Plans = template + dated overrides.
- Automatic changes are suggestions; never overwrite hand edits or past logs.
- UI text goes in `strings.xml`. Small files, reuse shared components.
- Release signing comes only from environment variables; no debug-key fallback.
- Android backup stays off.
- Milestones 1-8 are written. Entity classes double as domain models.
- Progress, Quests, Life pages and the Today cards share `LifeViewModel` over `LifeRepository.snapshot` (`domain/Snapshot`).
- Plan-table edits are undoable; log-table deletes (books, trips, career logs, metrics) ask for confirmation first.
- Missing data is "no data", never zero. No guilt wording, no deficit advice, badges are never removed.
- Buttons side by side use `ButtonRow` (wraps at large font).
- Every plan edit goes through `PlanRepository.edit` (transaction + undo snapshot). Template edits are versioned (`VersionedEdit`); logs keep XP and cap snapshots.
- A new plan table must be added to `PlanData`, `PlanTables`, the DAO, `BackupCodec` keys and `BackupChecks`; a log table also to `BackupData` and `BackupManager`.
- `BackupChecks` must accept everything the app can write; UI inputs clamp to those ranges.
- Room is at version 3: any schema change needs a version bump and a migration, never a destructive fallback. 1 -> 3 is an `AutoMigration` (built from `1.json`); 2 -> 3 is `MIGRATION_2_3` by hand, as no `2.json` was committed.
- Progress "Synced activity" (`ui/progress/SyncedActivity*`, `domain/ActivityStats`, rows in `ui/ActivityRows.kt`) reads Health Connect live for the period.
- Plan ticks (`BlockTick`, rules in `domain/BlockProgress`) give no XP. Steps and the Activity card workout list are read live, never stored.
- API keys exist only in `KeyVault`: never in settings, state, logs, backups or exception text. SDK exceptions become `CoachError` inside the provider file.
- Lint ignores for library jars go in `app/lint.xml`, scoped to the jar.
- Look: "Bright adventure". Use `GameButton`/`GameOutlinedButton`, `SectionCard`, `ChunkyCard`, `MenuTile`, `PageTitle`, `XpBar`; category colours only via `CategoryColors` (no coloured text on cards).
- Icons are our own 24dp stroke vectors, tinted by `Icon`. No emoji, fonts or icon libraries.
- Colour is never the only signal; targets 48dp+; no movement or confetti when `motionEnabled()` is false.
- `themeMode` is applied by `MainActivity` through `UiModeManager`; the theme follows the system configuration.
- Highlighted week/month goals are settings (`domain/FocusGoal`), not a table.
- Reset (`data/ResetManager`): under `HealthImporter.whileIdle`, settings first, then `clearAllTables`, files, seed.
- Widget (`widget/`, data in `domain/WidgetSummary`): RemoteViews only allows basic layouts, TextView, ImageView and ProgressBar (no View or Space); keep `values-night/colors.xml` in step.
- Celebrations: rules in `domain/CelebrationRules`, one app-level host. Marks are saved before the dialog and only move forward.
