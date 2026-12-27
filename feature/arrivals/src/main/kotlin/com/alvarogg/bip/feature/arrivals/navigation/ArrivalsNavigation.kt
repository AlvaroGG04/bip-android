package com.alvarogg.bip.feature.arrivals.navigation

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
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

/** A bus the user wants to follow until [stopId]. */
data class BusToFollow(val stopId: String, val busId: String, val line: String, val destination: String)

/** @param onSeeOnMap Null when there is no map to show the bus on; then no button is shown. */
fun NavGraphBuilder.arrivalsScreen(
    onSeeOnMap: ((BusToFollow) -> Unit)?,
    topBarActions: @Composable RowScope.() -> Unit,
) {
    composable<ArrivalsRoute> {
        ArrivalsScreen(onSeeOnMap = onSeeOnMap, topBarActions = topBarActions)
    }
}
