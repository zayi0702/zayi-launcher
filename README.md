# Zayi Launcher

A personal Android home-screen launcher for an e-ink
reader (Bigme B6). One user. Local only. No account.
No server. No sign-in.

Design read: an e-ink home screen for one reader. The main
job is to open a book app fast, with no motion and no
colour. Pure black on pure white. White on black is a
toggle. Static screens replace in one update. Premium is
print quality: serif clock and titles, sharp square
corners like the icon mark, one spacing rhythm, matching
bordered icon tiles. Full audit and tokens: DESIGN-1.0.2.md.

## What it does

- Real launcher. It can be the default home app. The Home
  button goes to the home screen. Back on Home does
  nothing.
- Home screen: clock (HH:mm, updates once per minute),
  date, battery percent with charging, Wi-Fi name or Off.
  Android can hide the Wi-Fi name. Then the line says
  Wi-Fi on. Each extra has a show/hide toggle.
- Favorite apps on Home, in the order picked. Large icons
  with names under them.
- All apps drawer in pages. Previous and Next buttons and
  a page count, for example 2 / 5. No scroll. No swipe.
- Search by app name. Names that start with the text come
  first. Big rows, paged.
- Press and hold an app: Add or Remove favorite, App
  info, Uninstall, Hide or Show app. Big bordered buttons.
- Hidden apps stay out of All apps and Search. Settings
  lists them. Show puts an app back.
- Settings: white-on-black toggle, normal or big icons,
  show/hide date, battery, and Wi-Fi, hidden apps,
  set-as-home-app button, version, Check for updates,
  Changelog. A red dot shows on Settings when an update
  waits.
- Icons show in black and white. On inverted screens the
  icons invert too.
- In-app updates from GitHub Releases only. No own-server
  mirror. The changelog shows before download. Download
  and Install are separate states. The downloaded file is
  kept, size-checked, and hash-checked. Interrupted
  downloads resume.
- Errors use plain words. No codes.

## Design choices, with reasons

- Pure black `#000` on pure white `#FFF`. Reason: e-ink
  contrast. Colour meaning is banned. The one red dot is
  the update signal the brief asks for.
- No animation, no ripple, no shadows, no gradients.
  Reason: e-ink redraw is slow and ghosts. A press shows
  the next screen in one update.
- Paging, not scrolling. Reason: a page replaces whole.
  Scroll smears on e-ink.
- Tap targets at least 56dp, bordered buttons. Reason:
  the border shows what can be tapped, with no colour.
- Press inverts in one frame. Focus border is 4dp.
  Disabled is grey. Loading shows static blocks and a
  progress bar. Reason: every state must read on e-ink
  with no motion and no colour.
- Settings and Changelog page. Nothing scrolls.
  Reason: scroll smears on e-ink.
- The clock updates once per minute. Reason: no needless
  redraws. Battery and Wi-Fi refresh with it.
- `QUERY_ALL_PACKAGES` in the manifest. Reason: a launcher
  must list every launchable app for the drawer,
  favorites, search, and hidden apps. Personal app, not a
  store app.
- One module, manual navigation, manual wiring. Reason:
  one user, v1 scope. Same shape as Zayi Recipes.

## Build

Needs JDK 17, Android SDK platform 35, build-tools 35.
Versions are pinned in `gradle/libs.versions.toml`: Kotlin
2.1.20, AGP 8.9.2, Gradle 8.13, compile and target SDK 35,
min SDK 26.

```
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

Debug builds use application id `id.zayi.launcher.debug`.

Release signing reads `keystore.properties` in the project
root:

```
storeFile=/path/to/release.keystore
storePassword=...
keyAlias=...
keyPassword=...
```

That file and every keystore are git-ignored from commit
one. Without the file, release builds are unsigned. Every
release must use the same signing key, or Android refuses
the update.

Before a release: bump `versionCode` and `versionName` in
`app/build.gradle.kts`, build, secret-scan the tree and
the APK, publish on GitHub Releases with the changelog
and a `SHA-256: <hex>` line. The update repo is fixed in
the app (`zayi0702/zayi-launcher`).

## Public repo rules

- No tokens, passwords, or keystores in code, config, or
  commit messages. Ever.
- `.gitignore` covers `local.properties`, `*.keystore`,
  `*.jks`, and env files from commit one.
- Secret-scan before every push and every release.
