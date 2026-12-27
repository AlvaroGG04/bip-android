package com.alvarogg.bip.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination
import com.alvarogg.bip.navigation.BipNavHost

@Composable
fun BipApp(
    modifier: Modifier = Modifier,
    appState: BipAppState = rememberBipAppState(),
) {
    val currentDestination = appState.currentDestination

    Scaffold(
        modifier = modifier,
        // Each screen draws its own top app bar and handles the status bar inset.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            // Null only before the first screen, which is a tab.
            if (currentDestination == null || currentDestination.isTopLevel()) {
                BipNavigationBar(appState, currentDestination)
            }
        },
    ) { innerPadding ->
        BipNavHost(
            appState = appState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        )
    }
}

@Composable
private fun BipNavigationBar(appState: BipAppState, currentDestination: NavDestination?) {
    NavigationBar {
        appState.topLevelDestinations.forEach { destination ->
            val selected = currentDestination.isInHierarchy(destination)
            NavigationBarItem(
                selected = selected,
                onClick = { appState.navigateToTopLevelDestination(destination) },
                icon = {
                    Icon(
                        painter = painterResource(
                            if (selected) destination.selectedIcon else destination.unselectedIcon,
                        ),
                        contentDescription = null,
                    )
                },
                label = {
                    // With large text the labels do not fit: shrink instead of breaking the word.
                    Text(
                        text = stringResource(destination.labelRes),
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 6.sp,
                            maxFontSize = MaterialTheme.typography.labelMedium.fontSize,
                        ),
                        maxLines = 1,
                    )
                },
            )
        }
    }
}
