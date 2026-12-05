# Project Status

Native Android, Kotlin + Compose + MVVM, Room, DataStore. Offline-first, no INTERNET permission.

Architecture: `TimingCoordinator` (domain, monotonic `elapsedRealtime` anchors, StateFlow) -> `WaliViewModel` -> Compose screens; `AppContainer` wires Room/DataStore/notifications; widget, tile, foreground service use the same coordinator.

## Feature status (from source review only; nothing was run)
| Feature | Status |
|---|---|
| Stopwatch start/pause/resume/reset, ms display | Implemented, logic reviewed + unit tests exist, **not run** (6: unable to verify) |
| Monotonic engine, no drift/duplicate tickers | Implemented correctly by review (single ticker job) |
| Lifecycle / process-death restore | Was defective after reboot & race; fixed (uncompiled) |
| Laps: numbering, split, fastest/slowest/avg, rename | Implemented, tests exist, not run |
| Lap deletion (active) | Missing |
| Countdown presets/custom/start/pause/resume/reset | Implemented, not run |
| Completion notification, sound, vibration | Implemented; only reliable while process alive (limitation) |
| History save/search/filter/rename/delete/share/CSV | Implemented, not run |
| Settings (theme, sound, haptics, digit style, reduced motion, keep screen on, AOD dim) | Implemented, not run |
| Widget | Was defective (cold-start race); fixed (uncompiled) |
| Quick Settings Tile | Partially implemented |
| Landscape / NavigationRail | Implemented, not visually verified |
| Accessibility | Partial (content descriptions present), not audited |
| Backup/restore export, onboarding, lap graphs | Missing |

See CHANGELOG.md, KNOWN_LIMITATIONS.md, TEST_REPORT.md.
