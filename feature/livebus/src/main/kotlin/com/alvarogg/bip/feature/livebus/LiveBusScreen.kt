package com.alvarogg.bip.feature.livebus

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alvarogg.bip.core.designsystem.component.BipMessage
import com.alvarogg.bip.core.designsystem.component.BipTopAppBar
import com.alvarogg.bip.core.designsystem.icon.BipIcons
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.feature.livebus.component.LiveBusMap
import com.alvarogg.bip.feature.livebus.component.LiveBusPanel

/** Collects the state only while the screen is visible, which is what stops the calls to EMT. */
@Composable
internal fun LiveBusScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LiveBusViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LiveBusScreen(uiState = uiState, onBack = onBack, onRetry = viewModel::onRetry, modifier = modifier)
}

/** @param map Replaced in the previews, which cannot draw Google Maps. */
@Composable
internal fun LiveBusScreen(
    uiState: LiveBusUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    map: @Composable (StopOnMap, Modifier) -> Unit = { stop, mapModifier ->
        LiveBusMap(stop, (uiState.route as? RouteState.Ready)?.route, uiState.track, mapModifier)
    },
) {
    Scaffold(
        modifier = modifier,
        topBar = { BipTopAppBar(title = stringResource(R.string.feature_livebus_title), onBack = onBack) },
    ) { innerPadding ->
        val content = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        val stop = uiState.stop
        when {
            stop != null -> MapAndPanel(
                map = { map(stop, it) },
                panel = { LiveBusPanel(uiState, onRetry, it) },
                modifier = content,
            )

            uiState.error != null -> BipMessage(
                title = stringResource(R.string.feature_livebus_error_title),
                body = stringResource(uiState.error.messageRes),
                icon = painterResource(BipIcons.BusOutlined),
                fillsScreen = true,
                modifier = content,
                action = { Button(onClick = onRetry) { Text(stringResource(R.string.feature_livebus_retry)) } },
            )

            else -> {
                val loading = stringResource(R.string.feature_livebus_loading)
                Box(content, contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.semantics { contentDescription = loading })
                }
            }
        }
    }
}

/** The panel goes below the map, or beside it in landscape. It scrolls when the text is large. */
@Composable
private fun MapAndPanel(
    map: @Composable (Modifier) -> Unit,
    panel: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier) {
        if (maxWidth > maxHeight) {
            Row {
                map(Modifier.weight(1f).fillMaxHeight())
                panel(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()))
            }
        } else {
            Column {
                map(Modifier.weight(1f).fillMaxWidth())
                panel(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = this@BoxWithConstraints.maxHeight * MAX_PANEL_FRACTION)
                        .verticalScroll(rememberScrollState()),
                )
            }
        }
    }
}

private const val MAX_PANEL_FRACTION = 0.6f

private val DataError.messageRes: Int
    get() = when (this) {
        DataError.NETWORK -> R.string.feature_livebus_error_network
        DataError.UNAUTHORIZED -> R.string.feature_livebus_error_unauthorized
        DataError.NOT_FOUND, DataError.SERVER, DataError.UNKNOWN -> R.string.feature_livebus_error_other
    }
