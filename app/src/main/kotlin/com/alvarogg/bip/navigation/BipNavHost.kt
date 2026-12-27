package com.alvarogg.bip.navigation

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import com.alvarogg.bip.BuildConfig
import com.alvarogg.bip.feature.arrivals.navigation.arrivalsScreen
import com.alvarogg.bip.feature.favorites.navigation.favoritesScreen
import com.alvarogg.bip.feature.livebus.navigation.liveBusScreen
import com.alvarogg.bip.feature.nearby.navigation.NearbyRoute
import com.alvarogg.bip.feature.nearby.navigation.nearbyScreen
import com.alvarogg.bip.feature.nfc.navigation.nfcScreen
import com.alvarogg.bip.ui.BipAppState
import com.alvarogg.bip.ui.BipOverflowMenu

@Composable
fun BipNavHost(
    appState: BipAppState,
    modifier: Modifier = Modifier,
) {
    val menu: @Composable RowScope.() -> Unit = { BipOverflowMenu(onOpenNfc = appState::navigateToNfcReader) }
    NavHost(
        navController = appState.navController,
        startDestination = NearbyRoute,
        modifier = modifier,
    ) {
        // A stop opens in the Arrivals tab; Nearby keeps its own stack to come back to.
        nearbyScreen(
            isMapAvailable = BuildConfig.HAS_MAPS_KEY,
            onStopClick = appState::navigateToStopArrivals,
            topBarActions = menu,
        )
        arrivalsScreen(
            onSeeOnMap = if (BuildConfig.HAS_MAPS_KEY) appState::navigateToLiveBus else null,
            topBarActions = menu,
        )
        liveBusScreen(onBack = appState::navigateBack)
        favoritesScreen(onStopClick = appState::navigateToStopArrivals, topBarActions = menu)
        nfcScreen(onBack = appState::navigateBack)
    }
}
