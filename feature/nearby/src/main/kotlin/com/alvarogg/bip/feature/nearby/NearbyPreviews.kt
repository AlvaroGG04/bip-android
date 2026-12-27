package com.alvarogg.bip.feature.nearby

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.alvarogg.bip.core.designsystem.theme.BipTheme
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.feature.nearby.component.NearbyStopCard

// Fake data shaped like the live EMT answer around Cibeles: previews never call the API.

private val cibeles = Coordinates(latitude = 40.420268, longitude = -3.692139)
private val previewArea = SearchArea(center = cibeles, userLocation = cibeles, isApproximate = false)

private val previewStops = listOf(
    NearbyStopItem(
        stopId = "72",
        name = "Cibeles-Casa de América",
        address = "Pº de Recoletos, 2 (Pza. de Cibeles)",
        coordinates = cibeles,
        distanceMeters = 0,
        lines = listOf("5", "14", "27", "37", "45", "53", "150", "C03", "N1", "N4", "N22", "N24", "N25", "N26"),
    ),
    NearbyStopItem("73", "Cibeles", "Pº de Recoletos, 1", cibeles, 57, listOf("5", "14", "27", "37", "45", "150", "C03")),
    NearbyStopItem("3729", "Cibeles", null, cibeles, 175, listOf("N20", "N21")),
    NearbyStopItem("74", "Cibeles", "C/ Alcalá, 52", cibeles, 185, listOf("34")),
    NearbyStopItem("161", "Puerta de Alcalá", "C/ Alcalá, 47", cibeles, 252, listOf("1", "2", "9", "15", "20", "51", "52", "74", "146")),
)

private val successState = NearbyUiState(content = NearbyContent.Success(previewStops, previewArea))

@Composable
private fun NearbyPreview(uiState: NearbyUiState) {
    BipTheme {
        NearbyScreen(
            uiState = uiState,
            isMapAvailable = true,
            onRequestPermission = {},
            onOpenAppSettings = {},
            onOpenLocationSettings = {},
            onRefresh = {},
            onRetry = {},
            onRefreshErrorShown = {},
            onStopClick = {},
            onViewModeChange = {},
            onStopSelected = {},
            onSearchArea = {},
            onToggleFavorite = {},
        )
    }
}

@Preview(name = "Permission, first time")
@Composable
private fun NearbyPermissionPreview() =
    NearbyPreview(NearbyUiState(content = NearbyContent.PermissionRequired(PermissionPrompt.FirstTime)))

@Preview(name = "Permission, rationale, Spanish", locale = "es")
@Composable
private fun NearbyRationalePreview() =
    NearbyPreview(NearbyUiState(content = NearbyContent.PermissionRequired(PermissionPrompt.Rationale)))

@Preview(name = "Permission, denied for good")
@Composable
private fun NearbyOpenSettingsPreview() =
    NearbyPreview(NearbyUiState(content = NearbyContent.PermissionRequired(PermissionPrompt.OpenSettings)))

@Preview(name = "Location off")
@Composable
private fun NearbyLocationDisabledPreview() = NearbyPreview(NearbyUiState(content = NearbyContent.LocationDisabled))

@Preview(name = "Locating")
@Composable
private fun NearbyLocatingPreview() = NearbyPreview(NearbyUiState(content = NearbyContent.Locating))

@Preview(name = "Loading, Spanish", locale = "es")
@Composable
private fun NearbyLoadingPreview() = NearbyPreview(NearbyUiState(content = NearbyContent.Loading))

@Preview(name = "Success")
@Composable
private fun NearbySuccessPreview() = NearbyPreview(successState)

@Preview(name = "Success, dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NearbySuccessDarkPreview() = NearbyPreview(successState)

@Preview(name = "Success, approximate, Spanish", locale = "es")
@Composable
private fun NearbyApproximatePreview() =
    NearbyPreview(NearbyUiState(content = NearbyContent.Success(previewStops, previewArea.copy(isApproximate = true))))

@Preview(name = "Refreshing")
@Composable
private fun NearbyRefreshingPreview() = NearbyPreview(successState.copy(isRefreshing = true))

@Preview(name = "Empty")
@Composable
private fun NearbyEmptyPreview() = NearbyPreview(NearbyUiState(content = NearbyContent.Empty(previewArea)))

@Preview(name = "Error, no position")
@Composable
private fun NearbyLocationErrorPreview() =
    NearbyPreview(NearbyUiState(content = NearbyContent.Error(NearbyError.LocationUnavailable)))

@Preview(name = "Error, no connection, Spanish", locale = "es")
@Composable
private fun NearbyNetworkErrorPreview() =
    NearbyPreview(NearbyUiState(content = NearbyContent.Error(NearbyError.Data(DataError.NETWORK))))

@Preview(name = "Stop cards", showBackground = true)
@Composable
private fun NearbyStopCardsPreview() {
    BipTheme {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            previewStops.take(3).forEach { NearbyStopCard(item = it, isFavorite = it.stopId == "73", onClick = {}, onToggleFavorite = {}) }
            NearbyStopCard(
                item = NearbyStopItem("5443", "Cibeles-Ayuntamiento con un nombre muy largo", null, cibeles, 196, emptyList()),
                isFavorite = false,
                onClick = {},
                onToggleFavorite = {},
            )
        }
    }
}
