# CarVolf Console (Android and iOS app)

The app for CarVolf super admins to manage the platform: garages, approvals, plans, master data, features, console
users and branding. It is the mobile twin of the web console (https://volfconsole.carvolf.com, `apps/volfconsole` in
`CarVolf/BMS-CarVolf`).

AI agents (Codex, Gemini, Antigravity, Claude Code and others): read [AGENTS.md](AGENTS.md) first.

| Module | What it holds |
|---|---|
| `shared` | API client (Ktor), models, session and sign-in logic. No UI. |
| `composeApp` | Screens and view models shared by Android and iOS (Compose Multiplatform, Koin). |
| `androidApp` | The Android app: `MainActivity`, Keystore-encrypted session storage, build types. |
| `iosApp` | Not created yet. It needs Xcode; `composeApp` already builds the `ComposeApp` framework for it. |

Package and application ID: `com.carvolf.volfconsole` (debug builds `com.carvolf.volfconsole.debug`).

## Status

The app shell is in place: sign-in, fingerprint unlock, a bottom tab for Garages, Approvals, Plans and Master Data,
and Account with Features, Console Users and Branding. **None of it reaches the server yet**: the web console has no
mobile API, and console accounts need two-step sign-in. Each area says "Not Connected Yet" until its endpoint exists.

## Design system

Every screen is built from **GhostM**, copied from the CarVolf BMS app. Read
[docs/design-system.md](docs/design-system.md) before building a screen; debug builds show every component under
Account → Developer → GhostM.

## Open in Android Studio

1. File → Open → this folder. Let Gradle sync finish.
2. Pick the `androidApp` run configuration and an emulator, then Run.

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :shared:testAndroidHostTest :androidApp:assembleDebug
```

## Which server the app uses

Release builds always use `https://volfconsole.carvolf.com`. Debug builds read `local.properties` (gitignored):

```properties
sdk.dir=/Users/<you>/Library/Android/sdk
# Default: the local console app (BMS-CarVolf, apps/volfconsole, `next dev --port 6001`) as the emulator sees it.
carvolf.apiBaseUrl=http://10.0.2.2:6001
```

On a phone connected by USB, forward the port and use `http://localhost:6001`:

```bash
~/Library/Android/sdk/platform-tools/adb reverse tcp:6001 tcp:6001
```

Only debug builds allow plain HTTP (to `10.0.2.2` and `localhost`).
