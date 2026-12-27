package com.alvarogg.bip.feature.livebus

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.alvarogg.bip.core.designsystem.theme.BipTheme
import com.alvarogg.bip.core.domain.livebus.BusReading
import com.alvarogg.bip.core.domain.livebus.LiveBusTrack
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.DataError

// Fake data shaped like real EMT answers. The map is a grey box: previews cannot draw Google Maps.

private val searching = LiveBusUiState(line = "27", destination = "PLAZA CASTILLA")

private val approaching = searching.copy(
    stop = StopOnMap("Emilio Castelar", Coordinates(40.43574, -3.68851)),
    track = LiveBusTrack().next(BusReading(metersLeft = 541, secondsLeft = 123)),
    secondsSinceUpdate = 8,
)

@Composable
private fun LiveBusPreview(uiState: LiveBusUiState) {
    BipTheme {
        LiveBusScreen(
            uiState = uiState,
            onBack = {},
            onRetry = {},
            map = { _, modifier -> Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant)) },
        )
    }
}

@Preview(name = "Loading")
@Composable
private fun LiveBusLoadingPreview() = LiveBusPreview(searching)

@Preview(name = "Error")
@Composable
private fun LiveBusErrorPreview() = LiveBusPreview(searching.copy(error = DataError.NETWORK))

@Preview(name = "Approaching")
@Preview(name = "Approaching, dark, Spanish", locale = "es", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Approaching, large text", fontScale = 2f)
@Preview(name = "Approaching, landscape", widthDp = 800, heightDp = 360)
@Composable
private fun LiveBusApproachingPreview() = LiveBusPreview(approaching)

@Preview(name = "Old data")
@Composable
private fun LiveBusStalePreview() = LiveBusPreview(approaching.copy(secondsSinceUpdate = 47))

@Preview(name = "Waiting to start")
@Composable
private fun LiveBusWaitingPreview() =
    LiveBusPreview(approaching.copy(track = LiveBusTrack().next(BusReading(metersLeft = 0, secondsLeft = 170))))

@Preview(name = "Missing for too long")
@Composable
private fun LiveBusGaveUpPreview() =
    LiveBusPreview(approaching.copy(track = approaching.track.next(null), hasGivenUp = true))

@Preview(name = "Arrived")
@Composable
private fun LiveBusArrivedPreview() =
    LiveBusPreview(approaching.copy(track = approaching.track.next(BusReading(metersLeft = 0, secondsLeft = 0))))
