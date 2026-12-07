# QBrowse 0.1 Beta 2 (UI pass) — Android

An early open-source Android browser prototype using Mozilla GeckoView (MPL-2.0), Jetpack Compose and Kotlin.

## UI pass (beta 2)
- Новый визуальный язык: тёмная и светлая темы, 5 акцентов, 6 обоев (включая своё фото), единый набор иконок Outlined, логотип рисуется кодом.
- Мастер первой настройки (тема, акцент, обои, поиск) и те же настройки в разделе «Настройки».
- Адресная строка следует за навигацией, индикатор загрузки, кнопка стоп/обновить.
- Исправлено: edge-to-edge на Android 15, разбор адресов с двоеточием, пересоздание активности при смене темы системы.
- Не собиралось и не запускалось в среде разработки: требуется сборка в Android Studio.

## Included in this beta candidate
- QBrowse dark start page inspired by the supplied Opera reference (not a copy of Opera assets).
- GeckoView rendering engine; does not depend on Android System WebView.
- URL and search input.
- Search engine selector: DuckDuckGo, Qwant, Mojeek.
- Multiple in-memory tabs with tab overview and close/new actions.
- Back/forward/home controls.
- Basic local history and bookmarks storage using app-private SharedPreferences.
- No account, analytics SDK, advertising SDK, or app-owned telemetry.
- ABI-specific APK outputs to avoid shipping one universal multi-architecture APK.

## Build requirements
- Android Studio with Android Gradle Plugin 8.7.3 support
- JDK 17
- Android SDK Platform 35
- Internet connection for Gradle dependencies and web browsing
- Android 8.0 (API 26) or newer

## Build
1. Open this directory in Android Studio.
2. Wait for Gradle Sync.
3. Choose `app` and a connected device, then Run.
4. For installable APKs use Build → Build Bundle(s) / APK(s) → Build APK(s).
5. Because ABI splits are enabled, Gradle creates separate APKs for supported CPU architectures. Install the matching APK for the test phone.

Command-line build (after installing Gradle):
`gradle :app:assembleDebug`

## Beta limitations — do not mistake these for finished features
- Tabs are in-memory only and are not restored after the app process is killed.
- History/bookmarks are saved locally, but this build does not yet include full history/bookmark management screens.
- The address bar does not yet follow navigation initiated by clicking links inside a page.
- Private browsing, tracker/ad blocking, downloads, password manager, sync, extensions and permissions UI are not implemented.
- No automated device/UI test run has been performed in this environment.
- This is a beta candidate source package, not a verified release APK.

## Privacy and independence
The app itself adds no analytics, advertising, login, or cloud sync. Search providers still receive the search query when selected. Websites receive normal connection metadata when visited. GeckoView is maintained by Mozilla and is an external engine dependency; QBrowse is not independent of every upstream maintainer.

## Security maintenance
GeckoView must be updated regularly. Keep Android target SDK and dependencies current, review Mozilla security advisories, and test every update on physical devices before publishing.

## License
The application source is intended to be released under MPL-2.0. Add the full MPL-2.0 license text before public distribution. GeckoView is separately licensed under MPL-2.0; review all transitive dependency licenses before publishing.
