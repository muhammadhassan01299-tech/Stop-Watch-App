# Known Limitations & Decisions Needed

## Needs your approval before I change it
1. **Package / identity.** Brief says `com.wali.stopwatch`; project uses namespace `com.example` and applicationId `com.aistudio.walistopwatch.kxwmzn` (AI Studio placeholder). Changing applicationId makes Android treat it as a different app (no upgrade over existing installs). Not changed.
2. **Exact alarms.** A countdown is only guaranteed to alert while the app process is alive (the foreground service keeps it alive when timer notifications are enabled). If notifications are disabled/denied and Android kills the app, no alarm fires. A robust fix is `AlarmManager` (`SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` permission). Not added.
3. **Quick Settings Tile** only shows state and opens the app; it does not start/pause. Status: partially implemented.

## Missing / not implemented (found in the source I read)
- Deleting an individual lap from the active stopwatch (only whole saved sessions can be deleted).
- Lap comparison graph, onboarding, backup/restore export, explicit empty-state review.
- Room: `exportSchema=false`, version 1, no migrations. Fine for v1; add schema export before the first schema change (never use destructive fallback).

## Not verified
- Anything requiring compilation, emulator or device (see TEST_REPORT.md).
- UI screens (Stopwatch/Timer/History/Settings): I confirmed they exist and wire to the ViewModel, but did not audit layout, overflow, contrast or animations line by line.
- Gradle/AGP/Kotlin versions (AGP 9.1.1, Kotlin 2.4.21, KSP 2.3.14, Gradle 9.3.1, Compose BOM 2024.09.00) were left as exported; I could not resolve them offline.
- Search uses SQL `LIKE` without escaping `%`/`_` (minor).
