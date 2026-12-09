package com.alvarogg.bip.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.alvarogg.bip.R
import com.alvarogg.bip.core.designsystem.icon.BipIcons
import com.alvarogg.bip.feature.arrivals.navigation.ArrivalsRoute
import com.alvarogg.bip.feature.favorites.navigation.FavoritesRoute
import com.alvarogg.bip.feature.nearby.navigation.NearbyRoute
import com.alvarogg.bip.feature.nfc.navigation.NfcRoute
import kotlin.reflect.KClass

/** Destinations shown in the bottom navigation bar, in display order. */
enum class TopLevelDestination(
    @param:DrawableRes val selectedIcon: Int,
    @param:DrawableRes val unselectedIcon: Int,
    @param:StringRes val labelRes: Int,
    val route: KClass<*>,
) {
    NEARBY(
        selectedIcon = BipIcons.NearMe,
        unselectedIcon = BipIcons.NearMeOutlined,
        labelRes = R.string.nav_nearby,
        route = NearbyRoute::class,
    ),
    ARRIVALS(
        selectedIcon = BipIcons.Bus,
        unselectedIcon = BipIcons.BusOutlined,
        labelRes = R.string.nav_arrivals,
        route = ArrivalsRoute::class,
    ),
    FAVORITES(
        selectedIcon = BipIcons.Star,
        unselectedIcon = BipIcons.StarOutlined,
        labelRes = R.string.nav_favorites,
        route = FavoritesRoute::class,
    ),
    NFC(
        selectedIcon = BipIcons.Nfc,
        unselectedIcon = BipIcons.Nfc,
        labelRes = R.string.nav_nfc,
        route = NfcRoute::class,
    ),
}
