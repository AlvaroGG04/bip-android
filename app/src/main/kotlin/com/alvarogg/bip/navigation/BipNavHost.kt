package com.alvarogg.bip.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import com.alvarogg.bip.BuildConfig
import com.alvarogg.bip.feature.arrivals.navigation.arrivalsScreen
import com.alvarogg.bip.feature.favorites.navigation.favoritesScreen
import com.alvarogg.bip.feature.nearby.navigation.NearbyRoute
import com.alvarogg.bip.feature.nearby.navigation.nearbyScreen
import com.alvarogg.bip.feature.nfc.navigation.nfcScreen
import com.alvarogg.bip.ui.BipAppState

@Composable
fun BipNavHost(
    appState: BipAppState,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = appState.navController,
        startDestination = NearbyRoute,
        modifier = modifier,
    ) {
        // A stop opens in the Arrivals tab; Nearby keeps its own stack to come back to.
        nearbyScreen(isMapAvailable = BuildConfig.HAS_MAPS_KEY, onStopClick = appState::navigateToStopArrivals)
        arrivalsScreen()
        favoritesScreen(onStopClick = appState::navigateToStopArrivals)
        nfcScreen()
    }
}
