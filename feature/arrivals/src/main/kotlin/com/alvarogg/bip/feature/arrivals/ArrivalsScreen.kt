package com.alvarogg.bip.feature.arrivals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alvarogg.bip.core.designsystem.component.BipFavoriteButton
import com.alvarogg.bip.core.designsystem.component.BipMessage
import com.alvarogg.bip.core.designsystem.component.BipTopAppBar
import com.alvarogg.bip.core.designsystem.icon.BipIcons
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.Stop
import com.alvarogg.bip.feature.arrivals.component.ArrivalCard
import com.alvarogg.bip.feature.arrivals.component.StopSearchBar
import com.alvarogg.bip.feature.arrivals.navigation.BusToFollow

/**
 * Collects the state only while the screen is at least STARTED, which is what pauses the
 * ViewModel's automatic refresh in the background.
 */
@Composable
internal fun ArrivalsScreen(
    onSeeOnMap: ((BusToFollow) -> Unit)?,
    modifier: Modifier = Modifier,
    topBarActions: @Composable RowScope.() -> Unit = {},
    viewModel: ArrivalsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ArrivalsScreen(
        uiState = uiState,
        onSearch = viewModel::onSearch,
        onRefresh = viewModel::onRefresh,
        onRefreshErrorShown = viewModel::onRefreshErrorShown,
        onToggleFavorite = viewModel::onToggleFavorite,
        onSeeOnMap = onSeeOnMap,
        modifier = modifier,
        topBarActions = topBarActions,
    )
}

@Composable
internal fun ArrivalsScreen(
    uiState: ArrivalsUiState,
    onSearch: (String) -> Unit,
    onRefresh: () -> Unit,
    onRefreshErrorShown: () -> Unit,
    onToggleFavorite: (Stop) -> Unit,
    onSeeOnMap: ((BusToFollow) -> Unit)?,
    modifier: Modifier = Modifier,
    topBarActions: @Composable RowScope.() -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val refreshFailedMessage = stringResource(R.string.feature_arrivals_refresh_failed)
    val currentOnRefreshErrorShown by rememberUpdatedState(onRefreshErrorShown)
    LaunchedEffect(uiState.refreshError) {
        if (uiState.refreshError != null) {
            snackbarHostState.showSnackbar(refreshFailedMessage)
            currentOnRefreshErrorShown()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = { BipTopAppBar(title = stringResource(R.string.feature_arrivals_title), actions = topBarActions) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            StopSearchBar(
                initialQuery = uiState.stopId.orEmpty(),
                onSearch = onSearch,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
            ArrivalsBody(
                uiState = uiState,
                onRefresh = onRefresh,
                onToggleFavorite = onToggleFavorite,
                onSeeOnMap = onSeeOnMap,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }
}

@Composable
private fun ArrivalsBody(
    uiState: ArrivalsUiState,
    onRefresh: () -> Unit,
    onToggleFavorite: (Stop) -> Unit,
    onSeeOnMap: ((BusToFollow) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    when (val content = uiState.content) {
        ArrivalsContent.Idle -> BipMessage(
            title = stringResource(R.string.feature_arrivals_idle_title),
            body = stringResource(R.string.feature_arrivals_idle_body),
            icon = painterResource(BipIcons.BusOutlined),
            fillsScreen = true,
            modifier = modifier,
        )

        ArrivalsContent.Loading -> {
            val loading = stringResource(R.string.feature_arrivals_loading)
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.semantics { contentDescription = loading })
            }
        }

        is ArrivalsContent.Success -> RefreshableList(uiState.isRefreshing, onRefresh, modifier) {
            item { StopHeader(content.stop, content.stop.id in uiState.favoriteStopIds, onToggleFavorite) }
            items(content.arrivals) { arrival ->
                ArrivalCard(arrival, onSeeOnMap = arrival.followFrom(content.stop, onSeeOnMap))
            }
        }

        is ArrivalsContent.Empty -> RefreshableList(uiState.isRefreshing, onRefresh, modifier) {
            item { StopHeader(content.stop, content.stop.id in uiState.favoriteStopIds, onToggleFavorite) }
            item {
                BipMessage(
                    title = stringResource(R.string.feature_arrivals_empty_title),
                    body = stringResource(R.string.feature_arrivals_empty_body),
                    icon = painterResource(BipIcons.BusOutlined),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        is ArrivalsContent.Error -> {
            // Trying again cannot fix a stop that does not exist: the way out is the search field.
            val isUnknownStop = content.error == DataError.NOT_FOUND
            BipMessage(
                title = stringResource(
                    if (isUnknownStop) R.string.feature_arrivals_not_found_title else R.string.feature_arrivals_error_title,
                ),
                body = content.error.message(stopId = uiState.stopId),
                icon = painterResource(BipIcons.BusOutlined),
                fillsScreen = true,
                modifier = modifier,
                action = if (isUnknownStop) {
                    null
                } else {
                    { Button(onClick = onRefresh) { Text(stringResource(R.string.feature_arrivals_retry)) } }
                },
            )
        }
    }
}

/** What the card's map button does, or null when this bus cannot be followed. */
private fun ArrivalItem.followFrom(stop: Stop, onSeeOnMap: ((BusToFollow) -> Unit)?): (() -> Unit)? {
    if (onSeeOnMap == null || followableBusId == null) return null
    return { onSeeOnMap(BusToFollow(stop.id, followableBusId, line, destination)) }
}

/** A list that can be pulled down to refresh; also used when empty so the pull still works. */
@Composable
private fun RefreshableList(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
private fun StopHeader(stop: Stop, isFavorite: Boolean, onToggleFavorite: (Stop) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.feature_arrivals_stop_header, stop.id, stop.name),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        BipFavoriteButton(isFavorite = isFavorite, onToggle = { onToggleFavorite(stop) })
    }
}

@Composable
private fun DataError.message(stopId: String?): String = when (this) {
    DataError.NETWORK -> stringResource(R.string.feature_arrivals_error_network)
    DataError.NOT_FOUND -> stringResource(R.string.feature_arrivals_error_not_found, stopId.orEmpty())
    DataError.UNAUTHORIZED -> stringResource(R.string.feature_arrivals_error_unauthorized)
    DataError.SERVER -> stringResource(R.string.feature_arrivals_error_server)
    DataError.UNKNOWN -> stringResource(R.string.feature_arrivals_error_unknown)
}
