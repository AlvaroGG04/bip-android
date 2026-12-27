package com.alvarogg.bip.feature.livebus.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.alvarogg.bip.feature.livebus.LiveBusScreen
import kotlinx.serialization.Serializable

/** One bus on its way to a stop. [busId] is its fleet number: it stays the same until it arrives. */
@Serializable
data class LiveBusRoute(
    val stopId: String,
    val busId: String,
    val line: String,
    val destination: String,
)

fun NavController.navigateToLiveBus(route: LiveBusRoute, navOptions: NavOptions? = null) =
    navigate(route = route, navOptions = navOptions)

fun NavGraphBuilder.liveBusScreen(onBack: () -> Unit) {
    composable<LiveBusRoute> {
        LiveBusScreen(onBack = onBack)
    }
}
