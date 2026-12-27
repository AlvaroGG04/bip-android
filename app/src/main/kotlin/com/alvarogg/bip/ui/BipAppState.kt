package com.alvarogg.bip.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navOptions
import com.alvarogg.bip.feature.arrivals.navigation.ArrivalsRoute
import com.alvarogg.bip.feature.arrivals.navigation.BusToFollow
import com.alvarogg.bip.feature.arrivals.navigation.navigateToArrivals
import com.alvarogg.bip.feature.favorites.navigation.navigateToFavorites
import com.alvarogg.bip.feature.livebus.navigation.LiveBusRoute
import com.alvarogg.bip.feature.livebus.navigation.navigateToLiveBus
import com.alvarogg.bip.feature.nearby.navigation.navigateToNearby
import com.alvarogg.bip.feature.nfc.navigation.navigateToNfc
import com.alvarogg.bip.navigation.TopLevelDestination

@Composable
fun rememberBipAppState(
    navController: NavHostController = rememberNavController(),
): BipAppState = remember(navController) { BipAppState(navController) }

/** App-level UI state: navigation between the top-level destinations. */
@Stable
class BipAppState(val navController: NavHostController) {

    val topLevelDestinations: List<TopLevelDestination> = TopLevelDestination.entries

    val currentDestination: NavDestination?
        @Composable get() = navController.currentBackStackEntryAsState().value?.destination

    /**
     * Each tab keeps its own back stack: going to a tab saves the state of the
     * current one and restores the target's previous state.
     */
    fun navigateToTopLevelDestination(destination: TopLevelDestination) {
        val options = tabNavOptions(restoreState = true)
        when (destination) {
            TopLevelDestination.NEARBY -> navController.navigateToNearby(options)
            TopLevelDestination.ARRIVALS -> navController.navigateToArrivals(navOptions = options)
            TopLevelDestination.FAVORITES -> navController.navigateToFavorites(options)
        }
    }

    /**
     * Opens the arrivals of [stopId] (e.g. a tap on a stop in Nearby) as a switch to the
     * Arrivals tab: the current tab keeps its stack, so back or its tab returns to it.
     */
    fun navigateToStopArrivals(stopId: String) {
        // Drop the Arrivals tab saved earlier (maybe another stop) so it is not restored.
        navController.clearBackStack<ArrivalsRoute>()
        navController.navigateToArrivals(stopId, tabNavOptions(restoreState = false))
    }

    /** On top of the current tab, from the menu of the top bar. */
    fun navigateToNfcReader() = navController.navigateToNfc(navOptions { launchSingleTop = true })

    /** On top of the arrivals of its stop. */
    fun navigateToLiveBus(bus: BusToFollow) = navController.navigateToLiveBus(
        LiveBusRoute(stopId = bus.stopId, busId = bus.busId, line = bus.line, destination = bus.destination),
        navOptions { launchSingleTop = true },
    )

    /** Closes a screen opened on top of a tab. Two quick taps on the arrow close only that one. */
    fun navigateBack() {
        if (!navController.currentDestination.isTopLevel()) navController.popBackStack()
    }

    private fun tabNavOptions(restoreState: Boolean) = navOptions {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        this.restoreState = restoreState
    }
}

/** The bottom bar is only for the tabs: the other screens have a back arrow instead. */
internal fun NavDestination?.isTopLevel(): Boolean =
    TopLevelDestination.entries.any { isInHierarchy(it) }

internal fun NavDestination?.isInHierarchy(destination: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(destination.route) } == true
