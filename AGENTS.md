# Instructions for AI coding agents

This file is the one set of rules for every agent working in this repository: Codex, Gemini in Android Studio,
Antigravity, Claude Code, Cursor and others. `CLAUDE.md` and `GEMINI.md` only point here. Change the rules here.

## The project

CarVolf Console, the app for CarVolf **super admins** (platform staff, not garage staff) to manage the backend:
garages, approvals, plans and subscriptions, master data, features, console users and branding. Kotlin
Multiplatform with Compose Multiplatform: Android now, iOS later. It is the mobile twin of the web console
(`apps/volfconsole` in `CarVolf/BMS-CarVolf`, https://volfconsole.carvolf.com).

| Module | What it holds |
|---|---|
| `shared` | API client (Ktor), models, session and sign-in logic. No UI. |
| `composeApp` | Screens and view models for Android and iOS (Compose Multiplatform, Koin, type-safe navigation). |
| `androidApp` | `MainActivity` (the only activity; it shows the splash), encrypted session storage, build types. |

- **Package and application ID: `com.carvolf.volfconsole`** everywhere (debug: `com.carvolf.volfconsole.debug`).
  Never rename it.
- **App name: CarVolf Console.**
- **App version:** change it only when the owner asks for a new version, never as part of another change or pull
  request, not even for a new release build. `versionName` in `androidApp/build.gradle.kts` starts with "CV-". Each new
  version adds one to the last number only: CV-1.6.2, CV-1.6.3 … CV-1.6.10, CV-1.6.11. Don't move to CV-1.7 unless the
  owner asks. Add one to `versionCode` in the same change and never lower it, or Android refuses the update.
- This is a separate app from CarVolf BMS (`com.carvolf.carvolfbms`, repository `CarVolf_BMS-App`). Don't mix code
  or screens between them.
- The server is `CarVolf/API-CarVolf`: the console API (`/api/console/v1`) lives in `apps/carvolf-api`, over
  `packages/core`. Its `main` deploys to production as the Vercel project `api-carvolf` (https://api.carvolf.com),
  so merging there releases. It answers only while `CONSOLE_API_ENABLED=true` is set on that project; otherwise every
  console route returns 404. `volfconsole.carvolf.com` forwards `/api/*` to it. A new console endpoint is built and
  merged there first (bearer sign-in with the TOTP step, platform-admin check on every route, audit log), then the
  client here. An area without its endpoint shows "Not Connected Yet". Release builds always use
  `https://volfconsole.carvolf.com`.
- "Open Garage" (support mode) is browser-only by design on the web. Don't bring it to the app.
- Never show sample data that could pass for real garages, plans or people.

## Copied from CarVolf BMS

GhostM (`composeApp/.../app/ghostm/`, `docs/design-system.md`), `ui/Status.kt`, sign-in, fingerprint unlock, the
Keystore session store and the API client core were copied from `CarVolf_BMS-App` at commit `1f41fd3`
(8 Dec 2026) and renamed to `com.carvolf.volfconsole`. They are now two copies that will drift. When GhostM changes in
one app, port the change to the other in the same week. A shared library is the long-term fix.

## Build and test

Use Android Studio's bundled JDK and the Android SDK:

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew :shared:testAndroidHostTest :androidApp:assembleDebug :composeApp:compileKotlinIosSimulatorArm64
```

All three must pass before a change is done; then commit and push. Add or update tests in `shared/src/commonTest` for
logic changes. **Build for iOS too** (owner's rule, 23 Dec 2026; it
replaces the 17 Dec rule to skip it). The iOS compile needs a Mac but not Xcode; on another system, say it was not run.
CI (`.github/workflows/build.yml`) runs the Android tests and debug build (on Linux) on every pull request to `main`
and every push to `main`. Actions minutes are limited, and macOS minutes cost 10x, so:

- A pull request compiles for iOS only when it has the `ios` label. Leave it off when the local
  iOS compile passed; add it when you could not run that. Pushes to `main` don't compile for iOS (since
  24 Dec 2026: GitHub often had no free Mac), so nothing on GitHub catches an iOS break after a merge. The local
  compile is the check: never skip it. Before a release, start the build by hand (Actions → Build → Run workflow).
- Draft pull requests and changes that touch only Markdown, `docs/` or `.claude/` run nothing.
- The debug APK is uploaded only from `main` and hand-started runs, not from pull requests.

To see a console area on a phone or emulator without signing in (debug builds only), pass a `ConsoleSection` name:

```bash
adb shell am start -n com.carvolf.volfconsole.debug/com.carvolf.volfconsole.android.MainActivity --es section Garages
```

Look at what you changed on a device before calling UI work done; a passing build doesn't show layout bugs.

**One activity.** `MainActivity` is the launcher and shows the splash itself: the system splash (`installSplashScreen()`,
theme `Theme.CarVolf.Starting`) is an empty background, and the animation is `app/splash/SplashScreen.kt`, drawn over
the app in Compose. Never add a separate splash activity: two launch activities show the splash twice.

## Design system (GhostM): read `docs/design-system.md` before building a screen

The short version:

1. Screens use `Gm*` components only, never Material `Button`, `Card`, `TextField`, `AlertDialog` and so on.
2. No raw values in screens: colours from `GmTheme.colors`, text from `GmType`, sizes from `GmSpacing`, `GmRadius`,
   `GmControlSize`, `GmIconSize`. No hex, no `16.dp` in a feature file.
3. One `Primary` button per screen; everything else `Outline` or `Ghost`. Nothing fully rounded.
4. Status labels and tones come only from `composeApp/.../app/ui/Status.kt` (`Statuses.<group>`), which mirrors the
   web's `status.ts`. A group the web doesn't have yet is a `localStatusGroup` and should be added to the web.
5. Destructive actions (delete, deactivate, archive, cancel, revert, disconnect) open a `GmConfirmDialog` first.
6. Every create action (Add, New, Invite: anything that starts a new record) is a `GmFab`, bottom end, shown only to
   people who may create. Never an Add button in the top bar, above a list or in a row. On a screen with tabs or
   filter views, the FAB creates for the current view and hides on views with nothing to create.
7. `GmEmptyState` is a full-height lazy list: never put it inside `GmPageColumn`'s scroll.
8. Icons come from `GmIcons` (Lucide). A new component goes in `ghostm/components/`, the showcase
   (`GhostMScreen.kt`) and `docs/design-system.md` in the same change.

## Git

- Work on a branch, never on `main`. Open a pull request against `main` on `github.com/CarVolf/CarVolf-Console-App`
  (private, owned by the CarVolf GitHub account since 11 Dec 2026; before that `XCarVolf/CarVolf_Console-App`, which
  is no longer used).
- Never force-push and never rewrite pushed history.
- Never commit `local.properties`, keystores, `google-services.json`, `.env` files or any secret. `local.properties`
  holds the SDK path and debug server settings and stays on each machine.
- Small commits with a plain message saying what changed and why.

## When several agents work at once

Give each agent its own branch, or its own git worktree, and its own set of files. Two agents editing the same file
at the same time overwrite each other. Shared files that cause conflicts: `sections/Sections.kt`, `Status.kt`,
`GmIcons`, `docs/design-system.md`.
