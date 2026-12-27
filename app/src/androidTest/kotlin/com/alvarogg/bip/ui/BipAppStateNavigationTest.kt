package com.alvarogg.bip.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.testing.TestNavHostController
import androidx.navigation.toRoute
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarogg.bip.feature.arrivals.navigation.ArrivalsRoute
import com.alvarogg.bip.feature.arrivals.navigation.BusToFollow
import com.alvarogg.bip.feature.favorites.navigation.FavoritesRoute
import com.alvarogg.bip.feature.livebus.navigation.LiveBusRoute
import com.alvarogg.bip.feature.nearby.navigation.NearbyRoute
import com.alvarogg.bip.feature.nfc.navigation.NfcRoute
import com.alvarogg.bip.navigation.TopLevelDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Navigation between the bottom bar tabs and a stop opened from Nearby, run against
 * the real routes with placeholder screens (no Hilt, no network).
 */
@RunWith(AndroidJUnit4::class)
class BipAppStateNavigationTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var navController: TestNavHostController
    private lateinit var appState: BipAppState

    @Before
    fun setUp() {
        composeTestRule.setContent {
            navController = TestNavHostController(LocalContext.current).apply {
                navigatorProvider.addNavigator(ComposeNavigator())
            }
            appState = rememberBipAppState(navController)
            // Same routes and start destination as BipNavHost.
            NavHost(navController = navController, startDestination = NearbyRoute) {
                composable<NearbyRoute> { Text("Nearby") }
                composable<ArrivalsRoute> { Text("Arrivals") }
                composable<FavoritesRoute> { Text("Favorites") }
                composable<NfcRoute> { Text("NFC") }
                composable<LiveBusRoute> { Text("Live bus") }
            }
        }
    }

    @Test
    fun openStop_thenNearbyTab_showsNearby() {
        openStop("72")
        tapTab(TopLevelDestination.NEARBY)

        assertCurrentIsNearby()
    }

    @Test
    fun openStop_showsItsArrivals_withArrivalsTabSelected() {
        openStop("72")

        assertCurrentArrivalsStop("72")
        composeTestRule.runOnIdle {
            val destination = navController.currentDestination
            assertTrue(destination.isInHierarchy(TopLevelDestination.ARRIVALS))
            assertFalse(destination.isInHierarchy(TopLevelDestination.NEARBY))
        }
    }

    @Test
    fun openStop_thenSystemBack_showsNearby() {
        openStop("72")
        composeTestRule.runOnIdle {
            composeTestRule.activity.onBackPressedDispatcher.onBackPressed()
        }

        assertCurrentIsNearby()
    }

    @Test
    fun openStop_thenNearbyTab_thenArrivalsTab_showsTheSameStop() {
        openStop("72")
        tapTab(TopLevelDestination.NEARBY)
        tapTab(TopLevelDestination.ARRIVALS)

        assertCurrentArrivalsStop("72")
    }

    @Test
    fun openAnotherStop_replacesTheSavedArrivalsTab() {
        openStop("62")
        tapTab(TopLevelDestination.NEARBY)
        openStop("72")

        assertCurrentArrivalsStop("72")

        tapTab(TopLevelDestination.NEARBY)
        tapTab(TopLevelDestination.ARRIVALS)

        assertCurrentArrivalsStop("72")
    }

    @Test
    fun openStop_thenNearbyTab_keepsTheSameNearbyEntry() {
        val nearbyEntryId = composeTestRule.runOnIdle {
            navController.getBackStackEntry<NearbyRoute>().id
        }

        openStop("72")
        tapTab(TopLevelDestination.NEARBY)

        composeTestRule.runOnIdle {
            assertEquals(nearbyEntryId, navController.getBackStackEntry<NearbyRoute>().id)
        }
    }

    @Test
    fun nfcReader_opensOnTopOfTheTab_andBackReturnsToTheSameStop() {
        openStop("72")
        composeTestRule.runOnIdle { appState.navigateToNfcReader() }
        composeTestRule.runOnIdle {
            assertTrue(navController.currentDestination?.hasRoute<NfcRoute>() == true)
            assertFalse("the bottom bar is only for the tabs", navController.currentDestination.isTopLevel())
        }

        composeTestRule.runOnIdle { appState.navigateBack() }
        assertCurrentArrivalsStop("72")
    }

    @Test
    fun liveBus_opensWithItsBus_andBackReturnsToTheSameStop() {
        val bus = BusToFollow(stopId = "72", busId = "577", line = "27", destination = "PLAZA CASTILLA / NORTE")
        openStop("72")
        composeTestRule.runOnIdle { appState.navigateToLiveBus(bus) }
        composeTestRule.runOnIdle {
            assertEquals(
                LiveBusRoute(stopId = "72", busId = "577", line = "27", destination = "PLAZA CASTILLA / NORTE"),
                navController.currentBackStackEntry?.toRoute<LiveBusRoute>(),
            )
            assertFalse("the bottom bar is only for the tabs", navController.currentDestination.isTopLevel())
        }

        composeTestRule.runOnIdle { appState.navigateBack() }
        assertCurrentArrivalsStop("72")
    }

    @Test
    fun tappingTheBackArrowTwice_closesOnlyTheReader() {
        composeTestRule.runOnIdle { appState.navigateToNfcReader() }
        composeTestRule.runOnIdle {
            appState.navigateBack()
            appState.navigateBack()
        }

        assertCurrentIsNearby()
    }

    private fun openStop(stopId: String) = composeTestRule.runOnIdle {
        appState.navigateToStopArrivals(stopId)
    }

    private fun tapTab(destination: TopLevelDestination) = composeTestRule.runOnIdle {
        appState.navigateToTopLevelDestination(destination)
    }

    private fun assertCurrentIsNearby() = composeTestRule.runOnIdle {
        val destination = navController.currentDestination
        assertTrue(
            "Expected Nearby, but the current destination is ${destination?.route}",
            destination?.hasRoute<NearbyRoute>() == true,
        )
    }

    private fun assertCurrentArrivalsStop(stopId: String) = composeTestRule.runOnIdle {
        val entry = checkNotNull(navController.currentBackStackEntry)
        assertTrue(
            "Expected Arrivals, but the current destination is ${entry.destination.route}",
            entry.destination.hasRoute<ArrivalsRoute>(),
        )
        assertEquals(stopId, entry.toRoute<ArrivalsRoute>().stopId)
    }
}
