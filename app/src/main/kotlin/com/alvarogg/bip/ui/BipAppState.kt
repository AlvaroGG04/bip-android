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
import com.alvarogg.bip.feature.arrivals.navigation.navigateToArrivals
import com.alvarogg.bip.feature.favorites.navigation.navigateToFavorites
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
        val options = navOptions {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
        when (destination) {
            TopLevelDestination.NEARBY -> navController.navigateToNearby(options)
            TopLevelDestination.ARRIVALS -> navController.navigateToArrivals(navOptions = options)
            TopLevelDestination.FAVORITES -> navController.navigateToFavorites(options)
            TopLevelDestination.NFC -> navController.navigateToNfc(options)
        }
    }
}

internal fun NavDestination?.isInHierarchy(destination: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(destination.route) } == true
