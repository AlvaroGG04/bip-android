package com.alvarogg.bip.feature.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alvarogg.bip.core.designsystem.component.BipMessage
import com.alvarogg.bip.core.designsystem.component.BipTopAppBar
import com.alvarogg.bip.core.designsystem.icon.BipIcons
import com.alvarogg.bip.core.model.FavoriteStop
import com.alvarogg.bip.feature.favorites.component.FavoriteStopCard

@Composable
internal fun FavoritesScreen(
    onStopClick: (stopId: String) -> Unit,
    modifier: Modifier = Modifier,
    topBarActions: @Composable RowScope.() -> Unit = {},
    viewModel: FavoritesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    FavoritesScreen(
        uiState = uiState,
        onStopClick = onStopClick,
        onRemove = viewModel::onRemove,
        onUndoRemove = viewModel::onUndoRemove,
        onRemovedShown = viewModel::onRemovedShown,
        onRetry = viewModel::onRetry,
        modifier = modifier,
        topBarActions = topBarActions,
    )
}

@Composable
internal fun FavoritesScreen(
    uiState: FavoritesUiState,
    onStopClick: (stopId: String) -> Unit,
    onRemove: (FavoriteStop) -> Unit,
    onUndoRemove: () -> Unit,
    onRemovedShown: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    topBarActions: @Composable RowScope.() -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    RemovedSnackbar(uiState.removed, snackbarHostState, onUndoRemove, onRemovedShown)

    Scaffold(
        modifier = modifier,
        topBar = { BipTopAppBar(title = stringResource(R.string.feature_favorites_title), actions = topBarActions) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val bodyModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        when (val content = uiState.content) {
            FavoritesContent.Loading -> {
                val loading = stringResource(R.string.feature_favorites_loading)
                Box(bodyModifier, contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.semantics { contentDescription = loading })
                }
            }

            FavoritesContent.Empty -> BipMessage(
                title = stringResource(R.string.feature_favorites_empty_title),
                body = stringResource(R.string.feature_favorites_empty_body),
                fillsScreen = true,
                icon = painterResource(BipIcons.StarOutlined),
                modifier = bodyModifier,
            )

            is FavoritesContent.Success -> LazyColumn(
                modifier = bodyModifier,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(content.favorites, key = { it.stop.id }) { favorite ->
                    FavoriteStopCard(
                        stop = favorite.stop,
                        onClick = { onStopClick(favorite.stop.id) },
                        onRemove = { onRemove(favorite) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }

            FavoritesContent.Error -> BipMessage(
                title = stringResource(R.string.feature_favorites_error_title),
                body = stringResource(R.string.feature_favorites_error_body),
                fillsScreen = true,
                icon = painterResource(BipIcons.StarOutlined),
                modifier = bodyModifier,
                action = {
                    Button(onClick = onRetry) { Text(stringResource(R.string.feature_favorites_retry)) }
                },
            )
        }
    }
}

@Composable
private fun RemovedSnackbar(
    removed: FavoriteStop?,
    hostState: SnackbarHostState,
    onUndo: () -> Unit,
    onShown: () -> Unit,
) {
    val message = stringResource(R.string.feature_favorites_removed, removed?.stop?.name.orEmpty())
    val undo = stringResource(R.string.feature_favorites_undo)
    val currentOnUndo by rememberUpdatedState(onUndo)
    val currentOnShown by rememberUpdatedState(onShown)
    LaunchedEffect(removed) {
        if (removed == null) return@LaunchedEffect
        when (hostState.showSnackbar(message, actionLabel = undo, duration = SnackbarDuration.Long)) {
            SnackbarResult.ActionPerformed -> currentOnUndo()
            SnackbarResult.Dismissed -> currentOnShown()
        }
    }
}
