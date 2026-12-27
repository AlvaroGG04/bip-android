package com.alvarogg.bip.feature.nfc.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.alvarogg.bip.feature.nfc.NfcScreen
import kotlinx.serialization.Serializable

@Serializable
data object NfcRoute

fun NavController.navigateToNfc(navOptions: NavOptions? = null) =
    navigate(route = NfcRoute, navOptions = navOptions)

fun NavGraphBuilder.nfcScreen(onBack: () -> Unit) {
    composable<NfcRoute> {
        NfcScreen(onBack = onBack)
    }
}
