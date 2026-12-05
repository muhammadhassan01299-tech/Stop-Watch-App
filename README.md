# Wali Stopwatch — WALI CHRONO
**CONTROL EVERY SECOND.**

> ⚠️ Honest status / Sach: Is project ka code review aur fix ho chuka hai, lekin **abhi tak kisi machine par compile, test ya APK build verify nahi hua.** Pehli GitHub Actions run se pata chalega ke build pass hota hai ya nahi. Screenshots abhi shamil nahi hain (*placeholder: `docs/screenshots/` mein apne phone ke screenshots daalein*).

## 1. App kya hai? / Overview
Offline stopwatch + countdown timer (Android, Kotlin, Jetpack Compose).
- Stopwatch: Start / Pause / Resume / Reset, millisecond display, laps (fastest/slowest/average, lap naam)
- Countdown timer: presets, custom time, notification, sound, vibration
- History: save, search, filter, rename, delete, share, CSV export
- Settings: 4 themes, digit styles, sound/haptics, keep-screen-on, reduced motion
- Home screen widget aur Quick Settings tile (tile abhi sirf state dikhata aur app kholta hai)
- Internet permission nahi — data sirf phone par rehta hai.

## 2. Stack aur structure
Kotlin, Jetpack Compose, MVVM, Room (history), DataStore (settings), Coroutines/StateFlow. minSdk 24, compileSdk 36.1, Gradle 9.3.1, Java 17+.
- `app/src/main/java/com/example/domain/` — stopwatch/timer engine (`TimingCoordinator`)
- `.../data/` — Room database aur DataStore
- `.../ui/` — screens, theme, ViewModel
- `.../system/` — widget, tile, notification, foreground service
- `app/src/test/` — unit tests
- `.github/workflows/android-apk.yml` — cloud APK build

## 3. Android Studio mein kaise chalayein
1. Android Studio (latest) install karein, **File → Open** se is folder ko kholein.
2. Gradle sync ka intezar karein (internet chahiye, pehli baar).
3. Phone/emulator chunein → **Run ▶**.
Note: `gradlew` file is ZIP mein maujood nahi (export mein nahi thi). Zarurat ho to Gradle 9.3.1 ke saath `gradle wrapper --gradle-version 9.3.1` chalayein.

## 4. Tests
`gradle :app:testDebugUnitTest` (ya wrapper ho to `./gradlew :app:testDebugUnitTest`). Robolectric test pehli baar internet se Android jar download karta hai.

## 5. GitHub par upload
1. github.com par naya repository banayein (**Private** behtar hai).
2. Poora project upload/push karein — folder ka andar ka content, `.github/workflows/android-apk.yml` same jagah par rahe.
3. Branch ka naam `main` ya `master` rakhein.

## 6. Cloud APK banana
Repo → **Actions** tab → **Android APK Build** → **Run workflow** (ya koi bhi push khud trigger karta hai) → build ka intezar (kuch minute) → complete hui run kholein → neeche **Artifacts** → `wali-stopwatch-debug-apk` download → ZIP extract → `.apk` milegi.
Ye **debug APK** hai (testing ke liye), Play Store release nahi.

## 7. Phone par install
APK phone par bhejein (USB, Drive, Telegram, etc.) → file par tap karein. Android pooche to us app ke liye **“Install unknown apps” allow karein** (jis app se APK khol rahe hain, jaise Files/Chrome). Install ke baad ye permission wapas band kar dena behtar hai.

## 8. Update ke baad dobara build
Code badlein → commit/push → Actions mein nayi run → nayi APK download.

## 9. Masail / Troubleshooting
- **Workflow nazar nahi aata:** file ka path bilkul `.github/workflows/android-apk.yml` hona chahiye aur default branch mein push hui ho. Actions tab mein workflows enable karein.
- **Build fail:** run kholein, pehla **red** step dekhein, us ka error copy karke madad maangein.
- **Java/Gradle/SDK mismatch:** workflow Java 21 aur Gradle 9.3.1 use karta hai; local mein Java 17+ rakhein.
- **Wrapper missing:** is project mein nahi hai; workflow Gradle khud install karta hai.
- **Artifact nahi mila:** build fail hui ya retention (14 din) khatam ho gayi.
- **Install blocked:** upar step 7 dekhein; Play Protect warning debug APK par aam hai.
- **Notifications nahi aati:** Android 13+ par notification permission allow karein.

## 10. GitHub free limits
Free minutes/storage ki limits aur policies badal sakti hain; “unlimited free” ka wada nahi. Apne GitHub account ki usage page check karein.

## 11. Privacy / Security
API keys, passwords, `.env`, `.jks`/`.keystore` kabhi GitHub par upload na karein aur kisi ko paste na karein (`.gitignore` inhein rokta hai). Release signing ke liye secrets sirf GitHub Secrets mein rakhein — abhi configure nahi hai.

## 12. Changelog aur limitations
Dekhein `CHANGELOG.md`, `KNOWN_LIMITATIONS.md`, `TEST_REPORT.md`, `FINAL_AUDIT_REPORT.md`.
Mukhtasar limitations: package ID abhi AI Studio wala (`com.aistudio.walistopwatch.kxwmzn`); countdown alarm sirf tab pakka jab app process zinda ho; active laps delete nahi hote; UI screens line-by-line audit nahi hue.
