# Bip – Android app (Kotlin + Jetpack Compose)

## What this project is
Bip is a personal portfolio app by Alvaro Gonzalez Garcia (Android Engineer).
It shows real-time EMT Madrid bus arrivals and includes an NFC card reader.
Goal: demonstrate modern Android skills to recruiters: Kotlin, Jetpack Compose,
Clean Architecture, Coroutines/Flow, Hilt, Room, Retrofit, testing and CI.

The author works with Android payment terminals (PAX A920) in public transport,
using Java. This project is written from scratch in Kotlin. Never copy or
reproduce code from his employer.

## Tech stack (do not change without asking)
- Kotlin, minSdk 26, targetSdk/compileSdk latest stable
- Jetpack Compose + Material 3, Navigation Compose
- MVVM + Clean Architecture (data / domain / ui layers)
- Multi-module Gradle with version catalog (libs.versions.toml)
- Coroutines + Flow (StateFlow for UI state)
- Hilt for dependency injection
- Retrofit + OkHttp + kotlinx.serialization for networking
- Room for offline storage (favourites, NFC scan history)
- Google Maps Compose for the map, Fused Location Provider for GPS
- Glance for the home-screen widget (optional, last)
- Tests: JUnit 5 or JUnit 4, MockK, Turbine, kotlinx-coroutines-test
- CI: GitHub Actions (build + unit tests + lint on every push and PR)

## Module structure
```
:app                      -> Application, MainActivity, navigation, Hilt setup
:core:model               -> plain Kotlin data classes (Stop, Arrival, CardScan)
:core:domain              -> repository interfaces + use cases (pure Kotlin)
:core:data                -> repository implementations, mappers
:core:network             -> Retrofit API for EMT MobilityLabs, auth interceptor, DTOs
:core:database            -> Room database, DAOs, entities
:core:designsystem        -> theme, colors, typography, reusable composables
:feature:nearby           -> nearby stops (list + map)
:feature:arrivals         -> real-time arrivals for a stop
:feature:favorites        -> saved stops, offline
:feature:nfc              -> NFC card reader + scan history
```

## Coding rules
- UI state: one immutable `UiState` data class per screen, exposed as `StateFlow`
  from the ViewModel; events go in as functions (e.g. `onRefresh()`).
- Composables are stateless where possible; screen-level composable collects state
  with `collectAsStateWithLifecycle()`.
- Use cases have a single `operator fun invoke`.
- Map DTO -> domain model in the data layer; the UI never sees DTOs or entities.
- Errors: wrap results in a sealed `Result`/`DataResult` type; show friendly
  messages in the UI (loading / content / empty / error states on every screen).
- No hard-coded strings in UI: use `strings.xml` (Spanish + English).
- Secrets (EMT client id / passkey) go in `local.properties`, read via
  BuildConfig. Never commit them. `local.properties` must be in `.gitignore`.
- Write unit tests for every ViewModel and use case.
- Keep commits small, with clear messages in English.

## EMT MobilityLabs API
- Free registration at https://mobilitylabs.emtmadrid.es to get credentials.
- Verify endpoints and auth flow in the official docs before coding; expected:
  - Login -> returns an `accessToken` used in the `accessToken` header.
  - Stops around a point (lon, lat, radius).
  - Arrivals for a stop id.
- Handle token expiry with an OkHttp interceptor/authenticator that logs in again.

## NFC feature
- Read any NFC tag/card with `NfcAdapter` reader mode (`enableReaderMode`).
- Show: technologies detected (IsoDep, MifareClassic, MifareUltralight, NfcA...),
  tag UID in hex, and for IsoDep cards the ATS/historical bytes if available.
- Do NOT read or store personal or payment data (no PAN, names or balances).
- Save each scan (time, tech list, UID hash) in Room and show a history list.
- Handle: NFC not available, NFC disabled (button to open settings), tag lost.

## Roadmap (do these in order, one step per session)
1. Project setup: modules, version catalog, Hilt, theme, navigation, CI workflow.
2. Network: EMT auth + arrivals endpoint, DTOs, mappers, repository, tests.
3. Arrivals screen: enter/select stop id, list of lines and minutes, pull to refresh.
4. Nearby stops: location permission, stops around me, list + map.
5. Favorites: Room, save/remove stops, offline list, tests.
6. NFC reader: reader mode, results screen, history in Room, tests.
7. Polish: empty/error states, dark mode, Spanish/English strings, app icon.
8. Widget (optional): Glance widget with arrivals for the first favourite stop.
9. README: description, GIFs, screenshots, architecture diagram, how to run,
   tech stack. Pin the repo on GitHub.

## Repo
- GitHub repo name: `bip-android` (public).
- Package name: `com.alvarogg.bip`
- License: MIT.
