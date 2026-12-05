# Final Audit Report - Wali Stopwatch

**Scope:** source-level audit and repair. **No build, test or device run was possible** (no Android SDK, no network). Treat every change as unverified until CI/Android Studio passes.

## Errors found -> root cause -> fix
| # | Problem | Root cause | Fix |
|---|---|---|---|
| 1 | Fresh checkout fails to build | `debugConfig` signing needs git-ignored `debug.keystore` | Fallback to default debug keystore |
| 2 | No `gradlew` / wrapper jar | Missing from export | CI installs Gradle 9.3.1; README explains `gradle wrapper` |
| 3 | Timer resumes with bogus time after reboot | Anchor from previous boot not validated | `remaining > target` -> READY |
| 4 | Finished-while-dead timer reset silently | Restore mapped it to READY | Restore as COMPLETED |
| 5 | Old state could overwrite new state | Unordered per-change write coroutines | Single conflated writer |
| 6 | Widget tap lost on cold start | Restore async vs. broadcast | `goAsync()` + `restoreComplete` |
| 7 | Backup restores invalid clock anchors | DataStore included in auto-backup | Backup Room DB only |
| 8 | Unused Firebase/secrets plugins | AI Studio template | Removed |

## Verified correct by review
Elapsed time derives from `SystemClock.elapsedRealtime()` anchors (not counters or animation); one ticker job; lap split/delta math; Room cascade delete; zero INTERNET permission; no secrets in repo (`.env.example` is only comments).

## Not done / decisions
Package rename, exact alarms, tile toggle, lap deletion, new features: see KNOWN_LIMITATIONS.md. UI screens were not audited in depth.
