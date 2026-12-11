package com.alvarogg.bip.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import com.alvarogg.bip.feature.arrivals.navigation.arrivalsScreen
import com.alvarogg.bip.feature.arrivals.navigation.navigateToArrivals
import com.alvarogg.bip.feature.favorites.navigation.favoritesScreen
import com.alvarogg.bip.feature.nearby.navigation.NearbyRoute
import com.alvarogg.bip.feature.nearby.navigation.nearbyScreen
import com.alvarogg.bip.feature.nfc.navigation.nfcScreen

@Composable
fun BipNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = NearbyRoute,
        modifier = modifier,
    ) {
        // Arrivals opens on top of the list (not as a tab switch): back returns to the list,
        // and the bottom bar marks Arrivals because that is the destination on screen.
        nearbyScreen(onStopClick = { stopId -> navController.navigateToArrivals(stopId) })
        arrivalsScreen()
        favoritesScreen()
        nfcScreen()
    }
}
