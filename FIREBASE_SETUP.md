# Firebase setup

Firebase Authentication and Data Connect are wired for both targets (Android + Desktop JVM).

## What runs where

| Concern | Android | Desktop (JVM) |
|---|---|---|
| Firebase project | `ttrpgapp-f67f4` via `google-services.json` | `1:587019326995:web:5c46cceb773bfb1bfc11e6` via `FirebaseOptions` |
| SDK | Android Firebase SDK through GitLive | `firebase-java-sdk` through GitLive |
| Auth | GitLive `firebase-auth` | GitLive `firebase-auth` (REST under the hood) |
| Data Connect | shared Ktor client | shared Ktor client |

Data Connect has no JVM SDK, so `DataConnectClient` calls the same REST endpoints the official SDKs use:
`POST https://firebasedataconnect.googleapis.com/v1/projects/…/connectors/example:executeQuery|executeMutation`
with `X-Firebase-Auth-Token` = the Firebase ID token.

## Entry points

- `desktopApp/…/main.kt` — calls `initFirebase()` before `application { }`.
- `androidApp/…/MainActivity.kt` — registers the activity for Credential Manager and calls `initFirebase()` (a no-op, `FirebaseInitProvider` already ran).

Neither will work unless the module is initialized first: `AppGraph` builds `Firebase.auth` eagerly.

## Username + password

Firebase has no username login, so usernames are mapped to synthetic emails:

- register: `createUserWithEmailAndPassword("$username@myttrpgapp.invalid", password)`
- login: `signInWithEmailAndPassword("$username@myttrpgapp.invalid", password)`

Uniqueness comes from Firebase itself (one account per email). `.invalid` is a reserved TLD, so nothing is ever delivered. The real address is written to the Data Connect `users` row through `UpsertMyProfile` on registration; that write is best effort while the schema is being reshaped.

Normalization (trim, lowercase, `[a-z0-9_]`, 3–20 chars) lives in `UsernameRules`.

Password reset by email is not possible with alias addresses. It needs an Admin SDK endpoint that maps username → real email.

## Google sign-in (Android)

Configured and ready:

- debug keystore SHA-1 `EE:D0:48:47:E9:82:1D:8D:8B:6D:B5:C3:86:A9:10:D9:02:E8:AF:C8` registered on the Android app;
- the Google provider is enabled in the project;
- `google-services.json` contains the OAuth clients, so the plugin generates `default_web_client_id`.

The auth screen shows "Continue with Google" only when that resource exists, so a missing OAuth client hides the button instead of failing. Desktop returns `isAvailable = false` until a system-browser + PKCE loopback flow is added.

## Running against the emulator suite

```powershell
cd D:\Projects\Курсач\firestore-ttrpgapp
firebase emulators:start --only auth,dataconnect
```

- Desktop: `FIREBASE_EMULATOR=1 ./gradlew :desktopApp:run` (or set the variable in the IDE run configuration).
- Android: set `AndroidFirebaseDebug.USE_EMULATORS = true` in
  `shared/src/androidMain/…/data/firebase/AndroidFirebaseDebug.kt`. Android reaches the host via `10.0.2.2`.

Emulator ports: Auth `9099`, Data Connect `9399`.

## Using the Data Connect client

```kotlin
val data = AppGraph.dataConnectClient.executeQuery(
    operationName = "GetMyProfile",
)
```

Queries and mutations must exist in `firestore-ttrpgapp/dataconnect/example/*.gql` and carry an `@auth(level: USER)` (or `PUBLIC` where intended) directive.

## Known gaps (next milestones)

1. **Schema reshaping** — the domain models still need columns/tables the schema lacks (`promise`, `might`, `quest`, campaign pricing/dates, `character_relationships`, `quintessences`, …) and every update/delete mutation needs an ownership check.
2. **Int ids** — models use `Int`, the schema uses UUIDs. Planned approach: UUID primary keys plus a `legacy_id` filled from a Postgres sequence (fallback: a local UUID↔Int map).
3. **Offline-first** — Room KMP + an outbox queue on top of `DataConnectClient`; Data Connect itself has no offline support.
4. **Desktop OAuth**, password reset, and Koin for dependency injection.

## Build notes

- `JAVA_HOME` is not set globally on this machine; Gradle needs it, e.g.
  `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"`.
- The project path contains Cyrillic characters, which trips AGP's path check, hence
  `android.overridePathCheck=true` in `gradle.properties`.
