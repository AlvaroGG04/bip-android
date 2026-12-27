package com.alvarogg.bip.feature.arrivals

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.alvarogg.bip.core.designsystem.theme.BipTheme
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.Stop
import com.alvarogg.bip.feature.arrivals.component.ArrivalCard

// Fake data shaped like real EMT answers: previews never call the API.

private val previewStop = Stop(id = "72", name = "Cibeles-Casa de América")

private val previewArrivals = listOf(
    ArrivalItem(line = "27", destination = "PLAZA CASTILLA", eta = ArrivalEta.Arriving, followableBusId = "577"),
    ArrivalItem(line = "5", destination = "CHAMARTIN", eta = ArrivalEta.Minutes(3)),
    ArrivalItem(line = "150", destination = "VIRGEN CORTIJO", eta = ArrivalEta.Minutes(12)),
    ArrivalItem(line = "27", destination = "PLAZA CASTILLA", eta = ArrivalEta.BeyondHorizon(45)),
    ArrivalItem(line = "N1", destination = "SANCHINARRO", eta = ArrivalEta.BeyondHorizon(90)),
    ArrivalItem(line = "N22", destination = "BARRIO DE LA PAZ", eta = ArrivalEta.NoEstimate),
)

private val successState = ArrivalsUiState(
    stopId = previewStop.id,
    content = ArrivalsContent.Success(previewStop, previewArrivals),
    favoriteStopIds = setOf(previewStop.id),
)

@Composable
private fun ArrivalsPreview(uiState: ArrivalsUiState) {
    BipTheme {
        ArrivalsScreen(
            uiState = uiState,
            onSearch = {},
            onRefresh = {},
            onRefreshErrorShown = {},
            onToggleFavorite = {},
            onSeeOnMap = {},
        )
    }
}

@Preview(name = "Idle")
@Composable
private fun ArrivalsIdlePreview() = ArrivalsPreview(ArrivalsUiState())

@Preview(name = "Loading")
@Composable
private fun ArrivalsLoadingPreview() =
    ArrivalsPreview(ArrivalsUiState(stopId = previewStop.id, content = ArrivalsContent.Loading))

@Preview(name = "Success")
@Composable
private fun ArrivalsSuccessPreview() = ArrivalsPreview(successState)

@Preview(name = "Success, dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ArrivalsSuccessDarkPreview() = ArrivalsPreview(successState)

@Preview(name = "Success, Spanish", locale = "es")
@Composable
private fun ArrivalsSuccessSpanishPreview() = ArrivalsPreview(successState)

@Preview(name = "Refreshing")
@Composable
private fun ArrivalsRefreshingPreview() = ArrivalsPreview(successState.copy(isRefreshing = true))

@Preview(name = "Empty")
@Composable
private fun ArrivalsEmptyPreview() =
    ArrivalsPreview(ArrivalsUiState(stopId = previewStop.id, content = ArrivalsContent.Empty(previewStop)))

@Preview(name = "Error, no connection")
@Composable
private fun ArrivalsNetworkErrorPreview() =
    ArrivalsPreview(ArrivalsUiState(stopId = previewStop.id, content = ArrivalsContent.Error(DataError.NETWORK)))

@Preview(name = "Error, unknown stop, Spanish", locale = "es")
@Composable
private fun ArrivalsNotFoundPreview() =
    ArrivalsPreview(ArrivalsUiState(stopId = "99999", content = ArrivalsContent.Error(DataError.NOT_FOUND)))

@Preview(name = "Arrival cards", showBackground = true)
@Composable
private fun ArrivalCardsPreview() {
    BipTheme {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            previewArrivals.forEach { ArrivalCard(it) }
            ArrivalCard(
                ArrivalItem(
                    line = "133",
                    destination = "CALLAO - MIRASIERRA POR AVENIDA DE LA ILUSTRACION",
                    eta = ArrivalEta.Minutes(27),
                ),
            )
        }
    }
}
