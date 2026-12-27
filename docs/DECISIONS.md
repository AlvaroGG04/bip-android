# Decisions

Short notes on the choices that are not obvious from the code, and why they were made.

## Build

- **Kotlin stays on 2.4.** Hilt 2.61 reads Kotlin metadata only up to 2.4, so Kotlin 2.5 waits for a
  Hilt release that supports it.
- **maps-compose stays on 10.0.0.** It is compiled with Kotlin 2.5, which Kotlin 2.4 can still read
  (one version ahead). A release that needs newer metadata would not compile here. The fallback is 9.0.1.
- **Lint's version warnings are left visible.** `NewerVersionAvailable`, `GradleDependency` and
  `AndroidGradlePluginVersion` are reminders, not bugs: Kotlin is blocked as explained above, and the
  other updates go in their own change so a feature never hides an upgrade. Nothing is suppressed and
  there is no lint baseline.

## Nearby map

- **The same ViewModel feeds the list and the map**, so both always show the same stops.
- **"Search this area" is a button**, not an automatic reload on every move: it saves calls to EMT's
  API and the stops do not change under the user's finger. It appears after moving more than 250 m
  with enough zoom for the 500 m radius to make sense.
- **Distances are always measured from the user**, also when searching another area.
- **Tapping a marker shows the stop's card and the card opens its arrivals.** With many stops close
  together, a direct jump would open the wrong stop too often.
- **Without a Maps key the app still works**: `BuildConfig.HAS_MAPS_KEY` hides the map and only the
  list is shown. CI builds this way.
- **The list is the accessible alternative to the map.** Markers have a name for screen readers, but
  the list gives each stop as a full sentence.

## Favourites

- **Only the stop's number and name are saved.** It is what both Nearby and Arrivals know, and
  enough to list the stops offline. Arrivals are never stored: an old waiting time is worse than none.
- **Undo saves the stop again with its original date**, so it returns to the same place in the list.
- **Room's SQL is tested on a device** (`:core:database:connectedDebugAndroidTest`), against real
  SQLite. CI has no emulator, so it runs only the unit tests.
- **`FakeFavoritesRepository` lives in `:core:testing`**: three ViewModels and a use case share it.
