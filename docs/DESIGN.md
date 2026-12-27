# Design: milestones 3-8

Read CLAUDE.md first. This file fixes the data model and rules. Everything is hand-editable; automatic plan changes are suggestions; past logs never change.

## Database version 2 (one upgrade for all milestones)

- `version = 2` with `@AutoMigration(from = 1, to = 2)`. Never hand-write the SQL, never destructive. Only add tables and nullable or defaulted columns (`@ColumnInfo(defaultValue)`); rename or drop nothing.
- The build needs `app/schemas/com.levelup2027.data.LevelUpDatabase/1.json`. CI fails early with a clear message if it is missing.
- Entities live in `data/Entities.kt` (existing), `TrainEntities.kt`, `LifeEntities.kt`; one DAO per area. Ids are uuid Strings unless noted; dates epochDay Long; enums stored by name.

**Plan tables** (in `PlanData` with default empty lists; covered by undo, reset and backup)

| Entity | Fields |
|---|---|
| Event | id, name, type RACE_10K/OBSTACLE/OTHER, date?, goal, result, sort |
| RunSession | id, eventId?, date, type EASY/LONG/RECOVERY/RACE/OTHER, distanceM, note, userEdited |
| TrainingBlock | id, eventId, name, focus, startWeeksBefore, endWeeksBefore, sort |
| Exercise | id, name, unit REPS/SECONDS/METERS, equipment, ladder?, ladderStep, archived, builtIn |
| Routine | id, name, note, source SEED/USER/AI, archived, builtIn, sort |
| RoutineItem | id, routineId, exerciseId, sort, sets, minTarget, maxTarget, restSec, loadText |
| RoutineDay | weekday + validFrom PK, routineId? (null = none) |
| RoadmapItem | id, month (yyyymm Int), area FITNESS/CAREER/PERSONAL/SOCIAL/CHALLENGE/REWARD, text, done, sort |
| Challenge | id, title, period WEEK/MONTH, start, metric, target, archived |
| Reward | id, title, rule STREAK_WEEKS/LEVEL/MANUAL, threshold, cost?, claimedOn?, sort |
| VisionItem | id, area, emoji, text, sort |
| Chore | id, title, area HOME/GROOMING, daysMask (bit 0 = Mon), active, note, sort, builtIn |
| Meal | id, name, slot BREAKFAST/LUNCH/SNACK/DINNER/PRE/POST, proteinG, kcal, ingredients, archived, builtIn, sort |
| MealPlan | weekday + slot PK, mealId |
| Project | id, title, stage LEARN/EXPERIMENT/BUILD/PUBLISH/IMPROVE, note, month?, done, sort |
| Reminder | id, kind HABIT/BACKUP/REVIEW/CUSTOM, title, timeMin, daysMask, habitId?, enabled |

**Log tables** (backup yes; undo and reset never touch them)

| Entity | Fields |
|---|---|
| RunLog | id, date, distanceM, durationSec?, effort 1-5?, pain Boolean, note, sessionId?, source MANUAL/HEALTH, externalId? (unique index), userEdited, hidden |
| StrengthSet | id, date, routineId?, exerciseId, exerciseName, unit, setIndex, value, loadKg? |
| BodyMetric | id, date, type WEIGHT_KG/WAIST_CM, value Double, source, externalId? (unique index), userEdited, hidden |
| ChoreLog | date + choreId PK, title |
| Book | id, title, author, technical, status WANT/READING/DONE, finishedOn?, note |
| Trip | id, title, date?, status IDEA/PLANNED/DONE, cost?, note |
| CareerLog | id, date, minutes, projectId?, note |
| Review | period WEEK/MONTH + start PK, wentWell, change, note |
| BadgeEarned | badgeId PK, date |

DayRecord gains `sleepSource` (nullable), `sleepExternalId` (nullable).

**Backup:** codec schemaVersion 2. Version 1 files still restore (missing lists become empty, then new seed content is added). Validate every new table: keys, ranges, dangling references.
**Seeding v2 content:** new file `assets/seed/plan2.json`. On start, if settings flag `seededV2` is false, insert it in one transaction without touching existing rows, then set the flag. Also runs after restoring a v1 file.

## Milestone 3: Train tab

- 10K: event Sun 2027-02-07. Sessions from the week of 2026-12-28 (Tue/Thu/Sat km): 3/3/5, 3/4/6, 4/4/7, 3/3/5 (recovery), 4/4/8, then Tue 3, Thu 2, Sun race 10. Easy pace. Seed includes these dated rows.
- Changing the event date offers "Move the plan" (Apply / Leave): sessions not `userEdited` and not logged shift by whole weeks plus the race row to the exact date; past sessions stay. If fewer than 4 weeks remain, warn; never compress mileage. `RunPlanShifter` is pure and tested.
- Missed runs are shown as skipped, never stacked. Pain on a run shows a rest suggestion and, if two runs in a row have pain, suggests seeing a professional.
- `LoadCheck` (pure) gives soft warnings: weekly distance more than about 10% above the highest of the last 4 weeks once that is over 10 km; a long run next to a strength day; no rest day in 7; more than 2 strength days in the 14 days before a race.
- Strength ladders: push-up (wall, incline, knee, full, diamond), pull-up (dead hang, scapular pull, band-assisted, negative, full), dip (bench, bent-knee parallel, band, full), squat (chair, bodyweight, split, goblet), hinge (glute bridge, dumbbell RDL), core (dead bug, plank, hollow hold, hanging knee raise), grip (dead hang, farmer carry), obstacle (bear crawl, carry, step-up, burpee).
- Seed routines: Office gym A and B (pull-up bar, dumbbells; about 35 min), Home floor (10-20 min), Obstacle prep. Mon = A, Wed = B until 2027-02-21; the app then suggests adding Friday (suggestion card).
- Progression (pure): top of range in every set in the last 2 sessions of that exercise suggests the next ladder step or +load; Apply / Ignore. Every 4th week suggests one set fewer.
- Logging: a session screen prefilled from the routine with last values; big plus/minus; rest timer; save partial. Personal bests per exercise.
- Saving a run or strength session logs Move at NORMAL for that date if Move has no log. Deleting it does not remove Move.
- Obstacle event has no date; `TrainingBlock` rows count back from it (Base 16-9, Specific 8-3, Taper 2-0 weeks). No date: show how to set one.

## Milestone 4: Health Connect and reminders

- Read-only: exercise sessions (running), distance, sleep, weight. Never write. Permission rationale activity and `<queries>`/intent filters as the official docs require. Manual entry always works.
- Import on opening the app and by a "Sync now" button; last 14 days; no background permission.
- Match by externalId. `userEdited` or `hidden` rows are never changed. A run overlapping a manual run on the same date within 10% distance is not added. Sleep fills bed/wake only when both are empty or `sleepSource` is HEALTH; sleep belongs to the wake date; the longest session wins. Merge logic is pure and tested.
- Reminders: WorkManager one-shot, rescheduled after firing, on boot/update and on edits; inexact by design. Off until the user enables them; POST_NOTIFICATIONS asked then. No reminder if the habit is already logged. Quiet between 22:30 and 06:30. Lock-screen text is generic (VISIBILITY_PRIVATE).

## Milestone 5: AI coach

- `ai/CoachProvider` with `ClaudeProvider` (official Java SDK, default model `claude-opus-5-6`) and `OpenAiProvider` (official Java SDK, Responses API, model chosen from the account's list, none hard-coded). Model id is editable.
- `KeyVault`: AES-GCM key in Android Keystore, ciphertext in a private file; one key per provider; show only the last 4 characters; delete button. Never in logs, backups, exceptions shown to the user, saved state or screenshots (FLAG_SECURE on the key screen, no autofill or keyboard learning). A lost Keystore key asks for the key again.
- Sent: goal, equipment, recent training summary, current routine, the user's message; weight only if ticked. Show exactly what will be sent before the first request. Never sleep, notes, names, reviews.
- Reply schema: routineName, summary, items [exerciseName, unit, sets, minTarget, maxTarget, restSec, loadText, note], weekdays, cautions. Structured output, then strict local validation. Text from the model is shown as plain text, never as instructions or links.
- `RoutineValidator` (pure, tested): hard rejects malformed or absurd values (sets 1-8, reps 1-50, seconds 5-300, rest 0-300, 1-12 items); warns on volume, no rest days, race within 14 days.
- Flow: request, before/after view, edit by hand, Apply. Apply creates a new AI routine and assigns days; the old routine is archived and can be restored. Undoable.
- Handle: no key, bad key, rate limit, no network, timeout, refusal, truncated reply, schema failure. One request at a time, cancellable, no automatic retries beyond the SDK's. "Test connection" button. Show token use and say that the provider bills the user.
- Requests go only to the chosen provider's official host.

## Milestone 6: Quests and Progress

- Progress: week and month views with Compose Canvas charts: XP by category, kept days, run distance planned vs done, strength sessions, weight (weekly average) and waist, sleep average, career hours. Text alternative for every chart. Few, large charts.
- Weight trend suggestion only after two weeks of averages: below +0.1 kg/week suggests about 150 kcal more; above +0.5 suggests a little less. Never a deficit. Only from 2027-02-08.
- Quests: level, badges, challenges, rewards, roadmap, vision board; all editable except earned badges.
- `BadgeRules` (pure): first log, streaks 2/4/8/12/26, levels 5/10/20/30, first 5 km and 10 km, 10K finished, first full push-up set of 10, first full pull-up, 60 s hang, 10/50/100 Kriya, 5 books, 6 trips, obstacle race. Badges give no XP and are never removed. None reward streaks without rest or short sleep.
- Challenge metrics: KEPT_DAYS, RUN_KM, STRENGTH_SESSIONS, HABIT_COUNT (Kriya), CAREER_MIN, BOOKS, TRIPS, MANUAL. No penalty for missing one.
- Reward costs blank until a monthly reward budget is set in Rules; warn softly when over it.
- Roadmap seed: the 12-month table in the approved plan. No half marathon anywhere.

## Milestone 7: Life

- More tab groups: Plan (Timetable, Habits, Rules), Life (Home and grooming, Meals, Career, Books, Trips, Reviews), App (Reminders, Health Connect, AI key, Backup, Undo, version).
- Chores seed: Mon kitchen, nails and beard; Tue basic cleaning; Wed none; Thu laundry, bathroom; Fri fold, wardrobe; Sat groceries, meal planning; Sun meal prep. Due chores appear as one compact card on Today; ticking them is optional and gives no XP of its own.
- Meals seed: about 15 Indian vegetarian meals. NO eggs, NO soya (also no tofu, soya chunks, soy sauce). Approximate protein and kcal, labelled approximate. Targets editable: protein 90-110 g, surplus 250-350 kcal after the race. No deficit wording. Grocery list built from the week's meals.
- Weekly review (Sunday card) and monthly review: facts filled in automatically, then two short questions; under 5 minutes; can pause a habit from there.

## Milestone 8: Finish

- Consistent dark theme, TalkBack labels, font scale 200%, empty states, no dead buttons. README.md with install, update, backup and key steps. Final string and accessibility pass.
