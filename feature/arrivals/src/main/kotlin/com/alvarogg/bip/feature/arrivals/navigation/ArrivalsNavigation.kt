package com.alvarogg.bip.feature.arrivals.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.alvarogg.bip.feature.arrivals.ArrivalsScreen
import kotlinx.serialization.Serializable

/** Arrivals for a stop. [stopId] is null when the user opens the tab without picking a stop. */
@Serializable
data class ArrivalsRoute(val stopId: String? = null)

fun NavController.navigateToArrivals(stopId: String? = null, navOptions: NavOptions? = null) =
    navigate(route = ArrivalsRoute(stopId), navOptions = navOptions)

fun NavGraphBuilder.arrivalsScreen() {
    composable<ArrivalsRoute> {
        ArrivalsScreen()
    }
}
