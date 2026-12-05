# Changelog

## Audit pass (this delivery) - all changes UNCOMPILED, see TEST_REPORT.md

### Fixed
- **Build:** `debug` build type pointed to a missing, git-ignored `debug.keystore`, which fails a fresh checkout. It now falls back to the standard Android debug keystore. (`app/build.gradle.kts`)
- **Build:** removed unused `secrets` and `google-services` plugins (offline app, no Firebase). (`build.gradle.kts`, `app/build.gradle.kts`, `gradle.properties`)
- **Countdown restore after reboot:** a running timer saved before a reboot could resume with a huge bogus remaining time. Now reset to READY when `remaining > target`. (`TimingCoordinator.restore`)
- **Countdown finished while process was gone:** was silently reset to READY; now shown as COMPLETED.
- **Persistence race:** every change launched its own write coroutine on a multi-threaded dispatcher, so an older snapshot could overwrite a newer one. Now a single conflated consumer writes newest-wins.
- **Widget cold-start race:** widget Start/Pause/Lap/Reset taps could run before saved state loaded, then be overwritten by the restore. Receiver now uses `goAsync()` and waits for `restoreComplete`.
- **Widget stale after process death:** widget is refreshed once state is restored.
- **Backup:** auto-backup copied the DataStore file containing `elapsedRealtime` anchors, which are invalid on another device. Backup now includes only the Room database.

### Added
- `.github/workflows/android-apk.yml` (runs unit tests, builds debug APK, uploads artifacts; installs Gradle 9.3.1 directly because no wrapper is present).
- 4 unit tests in `TimingCoordinatorTest` (reboot guard, completed-on-restore, resume-with-remaining, persistence ordering).
- README build instructions updated.

### Not changed (needs your decision) - see KNOWN_LIMITATIONS.md
