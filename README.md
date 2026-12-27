# Bip

[![CI](https://github.com/AlvaroGG04/bip-android/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/AlvaroGG04/bip-android/actions/workflows/ci.yml)

Android app with real-time bus arrivals in Madrid. Written from scratch in Kotlin and Jetpack Compose,
as a portfolio project. It also includes an NFC reader as a technical demo.

Built with AI-assisted development.

| Nearby | Map | Arrivals | Live bus | Favourites | Dark mode |
| --- | --- | --- | --- | --- | --- |
| ![Nearby stops in a list](docs/screenshots/nearby-list.png) | ![Nearby stops on a map](docs/screenshots/nearby-map.png) | ![Arrivals of a stop](docs/screenshots/arrivals.png) | ![A bus on its way to the stop](docs/screenshots/live-bus.png) | ![Favourite stops](docs/screenshots/favourites.png) | ![The map in dark mode](docs/screenshots/nearby-map-dark.png) |

## What it does

- **Nearby:** the stops around you, in a list or on a map with clustered markers. Move the map and
  search that area; distances are still measured from you.
- **Arrivals:** the next buses at a stop, refreshed every 30 seconds while the screen is visible.
- **Live bus:** a bus three minutes away or less can be followed on the map until it arrives. Its position is
  estimated from the meters EMT says it has left, placed on the streets of its line, because EMT's own
  coordinates change only every four minutes ([the measurements](docs/DECISIONS.md#live-bus)).
- **Favourites:** saved stops, available without a connection. Removing one can be undone.

In English and Spanish, with light and dark themes, and support for screen readers and large text.

### Technical demo: NFC reader

In the menu of the top bar. It shows what any card announces to a reader (technologies, UID and ATS
historical bytes) and keeps a history of scans. It never reads the content of the card, and the history
stores only a salted hash of the UID.

> **Not tested with real cards yet.** The reader runs in the tests against a simulated NFC adapter
> (Robolectric): IsoDep, Mifare and unknown cards, a card taken away halfway, NFC off and a phone
> without NFC. That checks the app's logic, not how a real antenna and real cards behave.

## Architecture

MVVM with Clean Architecture, in Gradle modules. Features know the domain, never the data layer or
each other. `:app` puts everything together with Hilt and owns the navigation.

```mermaid
graph TD
    app[":app"] --> features
    app --> data[":core:data"]

    subgraph features["Features: Compose screens and ViewModels"]
        nearby[":feature:nearby"]
        arrivals[":feature:arrivals"]
        livebus[":feature:livebus"]
        favorites[":feature:favorites"]
        nfc[":feature:nfc"]
    end

    features --> designsystem[":core:designsystem"]
    features --> domain[":core:domain<br/>use cases, repository interfaces"]

    data -. implements .-> domain
    data --> network[":core:network<br/>Retrofit, EMT login"]
    data --> database[":core:database<br/>Room"]

    domain --> model[":core:model"]
```

State goes down and events go up. For example, in Arrivals:

```mermaid
sequenceDiagram
    participant S as ArrivalsScreen
    participant V as ArrivalsViewModel
    participant U as GetStopArrivalsUseCase
    participant R as ArrivalsRepository
    participant A as EMT API

    S->>V: onSearch("72")
    V->>U: invoke("72")
    U->>R: getStopArrivals("72")
    R->>A: POST arrivals (accessToken header)
    A-->>R: DTO
    R-->>U: DataResult of domain models
    U-->>V: sorted, soonest first
    V-->>S: StateFlow of ArrivalsUiState
```

Shared Gradle configuration lives in `build-logic/` as convention plugins. The reasons behind the
main choices are in [docs/DECISIONS.md](docs/DECISIONS.md).

## Tech stack

| | |
| --- | --- |
| Language and UI | Kotlin, Jetpack Compose, Material 3, Navigation Compose |
| Async | Coroutines, Flow |
| Dependency injection | Hilt |
| Network | Retrofit, OkHttp, kotlinx.serialization |
| Storage | Room, with exported schemas and tested migrations |
| Device | Google Maps Compose, Fused Location Provider, NFC reader mode |
| Tests | JUnit 4, MockK, Turbine, MockWebServer, Robolectric, Compose UI tests |
| Build and CI | Version catalog, convention plugins, GitHub Actions (build, unit tests, lint) |

## How to run it

1. Install Android Studio, which brings the Android SDK and a JDK.
2. Register for free at [EMT MobilityLabs](https://mobilitylabs.emtmadrid.es) to get a client id and
   a pass key.
3. Copy `local.properties.example` to `local.properties` and fill in your values. The file is
   git-ignored: never commit it. The Google Maps key is optional; without it the app hides both maps.
4. Run the `app` configuration in Android Studio, or:

   ```sh
   ./gradlew installDebug
   ```

The NFC reader needs a phone with NFC: emulators have none.

### Tests

```sh
# Unit tests, the same as in CI
./gradlew testDebugUnitTest :core:model:test :core:domain:test

# With a device or an emulator: Room and its migration, navigation, and the NFC screen with a fake reader
./gradlew connectedDebugAndroidTest
```

## Roadmap

- Home-screen widget with the arrivals of a favourite stop.
- Interurban buses of the Madrid region.

## Credits

Bus data from [EMT Madrid MobilityLabs](https://mobilitylabs.emtmadrid.es). This is a personal project,
not affiliated with EMT Madrid. Icons from Material Icons (Apache 2.0).

## License

[MIT](LICENSE)
