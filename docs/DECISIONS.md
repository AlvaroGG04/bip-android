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

## Live bus

The position is **estimated** and the screen always says so. EMT has no usable GPS position, so the bus is
placed on its route by the meters it has left. This was decided with measurements, not by assumption.

**Why not the coordinates.** Each bus in the arrivals answer has a point, but the same point is repeated for
about 240 s (10th percentile 240 s, 90th 250 s). In the last three minutes a bus shows one or two different
points; one reached the stop with its point still 891 m away. Version 3 of the endpoint sends the same data,
and no documented endpoint gives vehicle positions. The app does not even read that field.

**What was measured instead.** On Sunday 27 December 2026, from 08:00 to 08:25, five stops were asked every
10 s. The thresholds were written down before collecting the daytime data. In the last three minutes of the
22 buses (11 lines) followed until they arrived:

| Meters left (`DistanceBus`) | Threshold | Measured |
| --- | --- | --- |
| Change between two answers | more than 50 % | 100 % of 292 |
| Go up | at most 15 %, median rise 50 m or less | 11 %, median 35 m, maximum 91 m |
| Last value is 50 m or less | at least 80 % of buses | 82 % (18 of 22) |

The last one passed narrowly: the other four buses vanished from the answers with 55, 80, 118 and 228 m left.
Part of the change is EMT counting down at a constant speed between real positions, so changing often does not
mean being exact. At night, with only four buses, the meters went up in 20 % of the answers and only three of
the four ended near 0: that sample would not have passed. One Sunday morning is also not a weekday rush hour.

What the app does with it:

- **A rise of up to 100 m leaves the bus still**, just above the 91 m maximum. A bigger one puts it in the
  new place at once. It is never animated backwards.
- **The bus is always driving towards the last known place, never beyond it.** Each move lasts as long as the
  refresh, 12 s. Without new answers it gets there and stops; after 30 s the screen says the data is old.
- **0 m is not always an arrival.** A bus waiting at the end of its line also has 0 m, with minutes left. Less
  than 0.5 m/s with over a minute left counts as waiting, and at the first stop of a line nothing arrives.
- **A bus that vanishes with 100 m and 30 s or less has arrived.** Further away the screen says that EMT gives no
  data and that it may have arrived. After two minutes without it, the app stops asking.
- **Without the route there is no bus on the map**, only the stop, the meters and the time: there is nothing to
  place it on.
- **Routes are kept in Room for a week**, about 100 KB per line that is not downloaded each time. An old copy is
  still used without a connection.
- **The route comes from the stop's answer**, which has the internal code of each line and its direction. The
  label is not enough: line "1" is `001` and line "001" is `361`.
- **EMT allows 250,000 calls a day** for the whole app. Following a bus is 5 a minute, only while the screen is
  visible, and the button appears only at three minutes or less.

## Favourites

- **Only the stop's number and name are saved.** It is what both Nearby and Arrivals know, and
  enough to list the stops offline. Arrivals are never stored: an old waiting time is worse than none.
- **Undo saves the stop again with its original date**, so it returns to the same place in the list.
- **Room's SQL is tested on a device** (`:core:database:connectedDebugAndroidTest`), against real
  SQLite. CI has no emulator, so it runs only the unit tests.
- **The database has migrations from the start.** Version 2 adds the NFC history with an
  `AutoMigration`, and `MigrationTest` checks that the favourites survive it.
- **`FakeFavoritesRepository` lives in `:core:testing`**: three ViewModels and a use case share it.

## NFC

- **It is in the menu of the top bar, not in the bottom bar.** The app is about buses and the reader is
  a technical demo. It opens on top of the current tab, with a back arrow and without the bottom bar.
- **It is tested with Robolectric, not yet with real cards.** Android's own `Tag` and `IsoDep` classes
  run, built with the hidden constructor the NFC service uses, on API 26 and 36. Only the chip and its
  service are fake. Robolectric replaces `IsoDep` with an empty one, so the tests put the real one back
  (`RealIsoDep`). What this cannot show: antenna, timing and what each real card announces.
- **`CardReader` is an interface whose only function is a cold flow**: collecting it turns the reader
  on and cancelling turns it off. "On only while the screen is visible" is then one line in the
  ViewModel, and tests use `FakeCardReader`.
- **The reader is passed to `onVisible()` instead of injected.** Android's reader mode needs an
  `Activity`, which a ViewModel must not keep. It is dropped in `onHidden()`. For the same reason
  `AndroidCardReader` lives in `:feature:nfc` and not in `:core:data`.
- **Only what a card announces is read**: technologies, UID and the ATS historical bytes. The app
  sends no application command, and `FLAG_READER_SKIP_NDEF_CHECK` stops Android from reading NDEF
  content. The cost is that `Ndef` never appears in the list of technologies.
- **The history keeps HMAC-SHA256(salt, UID)**, with 32 random bytes per installation. It tells
  "same card" but the hash cannot be compared between devices. Someone with full access to the phone's
  private storage would have the salt too and could try every short UID; for a history of technologies
  that is an acceptable limit.
- **Phones, IDs and bank cards often use a random UID.** The screen says so, because each scan of
  them looks like a different card in the history.

## Privacy and polish

- **No backup, on any Android version.** `dataExtractionRules` (12+) and `fullBackupContent` (older)
  exclude everything: the NFC history, its salt and whatever may be added later. The favourites share
  the database with the history, so they are not backed up either. The EMT token is only in memory.
- **"Stop not found" has no retry button**, unlike the other errors: trying again cannot fix it.
- **Large text:** messages scroll when they do not fit, and the tab names shrink instead of breaking
  in the middle of a word. Checked at 200 % and in landscape.
- **The launcher icon is one colour**, so the same drawable is the monochrome layer of themed icons.
- **The home-screen widget is not in v1.** It is in the README's roadmap.
