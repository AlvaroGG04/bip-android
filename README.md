# Bip

Real-time EMT Madrid bus arrivals and an NFC card reader for Android, built with
Kotlin and Jetpack Compose.

> Work in progress. A full README with screenshots and an architecture diagram is coming.

## Tech stack

Kotlin · Jetpack Compose + Material 3 · Navigation Compose · MVVM + Clean Architecture ·
multi-module Gradle with a version catalog and convention plugins · Coroutines + Flow ·
Hilt · Retrofit + OkHttp + kotlinx.serialization · Room · GitHub Actions CI.

## Modules

| Module | Purpose |
| --- | --- |
| `:app` | Application, `MainActivity`, navigation, Hilt entry point |
| `:core:model` | Plain Kotlin models and `DataResult` |
| `:core:domain` | Repository interfaces and use cases (pure Kotlin) |
| `:core:data` | Repository implementations and mappers |
| `:core:network` | EMT MobilityLabs API client |
| `:core:database` | Room database |
| `:core:designsystem` | Theme, icons and reusable composables |
| `:feature:nearby` | Nearby stops (list + map) |
| `:feature:arrivals` | Real-time arrivals for a stop |
| `:feature:favorites` | Saved stops, available offline |
| `:feature:nfc` | NFC card reader and scan history |

Shared Gradle configuration lives in `build-logic/` as convention plugins.

## How to run

1. Install Android Studio (it brings the Android SDK and a JDK).
2. Register for free at [EMT MobilityLabs](https://mobilitylabs.emtmadrid.es) to get a client id and pass key.
3. Copy `local.properties.example` to `local.properties` and fill in your values.
   `local.properties` is git-ignored: never commit it.
4. Open the project in Android Studio and run the `app` configuration, or from a terminal:

   ```sh
   ./gradlew installDebug
   ```

## License

[MIT](LICENSE)
