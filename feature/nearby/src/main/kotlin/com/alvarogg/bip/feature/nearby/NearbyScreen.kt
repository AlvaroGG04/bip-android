package com.alvarogg.bip.feature.nearby

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alvarogg.bip.core.designsystem.component.BipMessage
import com.alvarogg.bip.core.designsystem.component.BipTopAppBar
import com.alvarogg.bip.core.designsystem.icon.BipIcons
import com.alvarogg.bip.core.domain.usecase.GetNearbyStopsUseCase
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.feature.nearby.component.NearbyMap
import com.alvarogg.bip.feature.nearby.component.NearbyStopCard
import com.google.maps.android.compose.rememberCameraPositionState

/**
 * Owns the Android side of the location permission: checks it every time the screen resumes
 * (so coming back from the settings works), asks for it, and opens the settings when needed.
 */
@Composable
internal fun NearbyScreen(
    isMapAvailable: Boolean,
    onStopClick: (stopId: String) -> Unit,
    modifier: Modifier = Modifier,
    topBarActions: @Composable RowScope.() -> Unit = {},
    viewModel: NearbyViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        viewModel.onPermissionResult(
            granted = results.values.any { it },
            shouldShowRationale = context.shouldShowLocationRationale(),
        )
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onPermissionChecked(granted = context.hasLocationPermission())
    }

    NearbyScreen(
        uiState = uiState,
        isMapAvailable = isMapAvailable,
        onRequestPermission = { permissionLauncher.launch(LOCATION_PERMISSIONS) },
        onOpenAppSettings = context::openAppSettings,
        onOpenLocationSettings = context::openLocationSettings,
        onRefresh = viewModel::onRefresh,
        onRetry = viewModel::onRetry,
        onRefreshErrorShown = viewModel::onRefreshErrorShown,
        onStopClick = onStopClick,
        onViewModeChange = viewModel::onViewModeChange,
        onStopSelected = viewModel::onStopSelected,
        onSearchArea = viewModel::onSearchArea,
        onToggleFavorite = viewModel::onToggleFavorite,
        modifier = modifier,
        topBarActions = topBarActions,
    )
}

@Composable
internal fun NearbyScreen(
    uiState: NearbyUiState,
    isMapAvailable: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onRefreshErrorShown: () -> Unit,
    onStopClick: (stopId: String) -> Unit,
    onViewModeChange: (NearbyViewMode) -> Unit,
    onStopSelected: (stopId: String?) -> Unit,
    onSearchArea: (Coordinates) -> Unit,
    onToggleFavorite: (NearbyStopItem) -> Unit,
    modifier: Modifier = Modifier,
    topBarActions: @Composable RowScope.() -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val refreshFailedMessage = stringResource(R.string.feature_nearby_refresh_failed)
    val currentOnRefreshErrorShown by rememberUpdatedState(onRefreshErrorShown)
    LaunchedEffect(uiState.refreshError) {
        if (uiState.refreshError != null) {
            snackbarHostState.showSnackbar(refreshFailedMessage)
            currentOnRefreshErrorShown()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = { BipTopAppBar(title = stringResource(R.string.feature_nearby_title), actions = topBarActions) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val bodyModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        when (val content = uiState.content) {
            NearbyContent.Initial -> Box(bodyModifier)

            is NearbyContent.PermissionRequired -> PermissionMessage(
                prompt = content.prompt,
                onRequestPermission = onRequestPermission,
                onOpenAppSettings = onOpenAppSettings,
                modifier = bodyModifier,
            )

            NearbyContent.LocationDisabled -> BipMessage(
                title = stringResource(R.string.feature_nearby_location_disabled_title),
                body = stringResource(R.string.feature_nearby_location_disabled_body),
                fillsScreen = true,
                icon = painterResource(BipIcons.NearMeOutlined),
                modifier = bodyModifier,
                action = {
                    Button(onClick = onOpenLocationSettings) {
                        Text(stringResource(R.string.feature_nearby_location_disabled_action))
                    }
                },
            )

            NearbyContent.Locating -> Progress(stringResource(R.string.feature_nearby_locating), bodyModifier)

            NearbyContent.Loading -> Progress(stringResource(R.string.feature_nearby_loading), bodyModifier)

            is NearbyContent.Success, is NearbyContent.Empty -> StopsAnswer(
                uiState = uiState,
                area = checkNotNull(content.area),
                stops = (content as? NearbyContent.Success)?.stops.orEmpty(),
                isMapAvailable = isMapAvailable,
                onRefresh = onRefresh,
                onStopClick = onStopClick,
                onViewModeChange = onViewModeChange,
                onStopSelected = onStopSelected,
                onSearchArea = onSearchArea,
                onToggleFavorite = onToggleFavorite,
                modifier = bodyModifier,
            )

            is NearbyContent.Error -> BipMessage(
                title = stringResource(R.string.feature_nearby_error_title),
                body = content.error.message(),
                fillsScreen = true,
                icon = painterResource(BipIcons.NearMeOutlined),
                modifier = bodyModifier,
                action = {
                    Button(onClick = onRetry) { Text(stringResource(R.string.feature_nearby_retry)) }
                },
            )
        }
    }
}

/** The stops found, as a list or on the map. Without a Maps key there is only the list. */
@Composable
private fun StopsAnswer(
    uiState: NearbyUiState,
    area: SearchArea,
    stops: List<NearbyStopItem>,
    isMapAvailable: Boolean,
    onRefresh: () -> Unit,
    onStopClick: (stopId: String) -> Unit,
    onViewModeChange: (NearbyViewMode) -> Unit,
    onStopSelected: (stopId: String?) -> Unit,
    onSearchArea: (Coordinates) -> Unit,
    onToggleFavorite: (NearbyStopItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Kept here so switching to the list and back does not move the map.
    val cameraPositionState = rememberCameraPositionState()
    Column(modifier) {
        if (isMapAvailable) {
            ViewModeSelector(
                selected = uiState.viewMode,
                onSelect = onViewModeChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        if (isMapAvailable && uiState.viewMode == NearbyViewMode.Map) {
            NearbyMap(
                stops = stops,
                area = area,
                selectedStopId = uiState.selectedStopId,
                isLoading = uiState.isSearchingArea || uiState.isRefreshing,
                cameraPositionState = cameraPositionState,
                onStopSelected = onStopSelected,
                onSearchArea = onSearchArea,
                stopCard = { stop, cardModifier ->
                    NearbyStopCard(
                        item = stop,
                        isFavorite = stop.stopId in uiState.favoriteStopIds,
                        onClick = { onStopClick(stop.stopId) },
                        onToggleFavorite = { onToggleFavorite(stop) },
                        modifier = cardModifier,
                    )
                },
                modifier = Modifier.weight(1f),
            )
        } else {
            RefreshableList(uiState.isRefreshing, onRefresh, Modifier.weight(1f)) {
                if (area.isApproximate) item { ApproximateLocationNote() }
                items(stops, key = { it.stopId }) { stop ->
                    NearbyStopCard(
                        item = stop,
                        isFavorite = stop.stopId in uiState.favoriteStopIds,
                        onClick = { onStopClick(stop.stopId) },
                        onToggleFavorite = { onToggleFavorite(stop) },
                    )
                }
                if (stops.isEmpty()) item { EmptyMessage(area) }
            }
        }
    }
}

@Composable
private fun ViewModeSelector(
    selected: NearbyViewMode,
    onSelect: (NearbyViewMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier) {
        NearbyViewMode.entries.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = mode == selected,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(index, NearbyViewMode.entries.size),
            ) {
                Text(
                    stringResource(
                        when (mode) {
                            NearbyViewMode.List -> R.string.feature_nearby_view_list
                            NearbyViewMode.Map -> R.string.feature_nearby_view_map
                        },
                    ),
                )
            }
        }
    }
}

@Composable
private fun EmptyMessage(area: SearchArea) = BipMessage(
    title = stringResource(R.string.feature_nearby_empty_title),
    body = if (area.isAroundUser) {
        stringResource(R.string.feature_nearby_empty_body, GetNearbyStopsUseCase.RADIUS_METERS)
    } else {
        stringResource(R.string.feature_nearby_empty_area_body)
    },
    icon = painterResource(BipIcons.NearMeOutlined),
    modifier = Modifier.fillMaxWidth(),
)

@Composable
private fun PermissionMessage(
    prompt: PermissionPrompt,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (title, body) = when (prompt) {
        PermissionPrompt.FirstTime ->
            R.string.feature_nearby_permission_title to R.string.feature_nearby_permission_body
        PermissionPrompt.Rationale ->
            R.string.feature_nearby_permission_rationale_title to R.string.feature_nearby_permission_rationale_body
        PermissionPrompt.OpenSettings ->
            R.string.feature_nearby_permission_settings_title to R.string.feature_nearby_permission_settings_body
    }
    BipMessage(
        title = stringResource(title),
        body = stringResource(body),
        fillsScreen = true,
        icon = painterResource(BipIcons.NearMeOutlined),
        modifier = modifier,
        action = {
            if (prompt == PermissionPrompt.OpenSettings) {
                Button(onClick = onOpenAppSettings) {
                    Text(stringResource(R.string.feature_nearby_permission_open_settings))
                }
            } else {
                Button(onClick = onRequestPermission) {
                    Text(stringResource(R.string.feature_nearby_permission_allow))
                }
            }
        },
    )
}

@Composable
private fun Progress(text: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ApproximateLocationNote() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = stringResource(R.string.feature_nearby_approximate),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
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
private fun NearbyError.message(): String = when (this) {
    NearbyError.LocationUnavailable -> stringResource(R.string.feature_nearby_error_location)
    is NearbyError.Data -> when (error) {
        DataError.NETWORK -> stringResource(R.string.feature_nearby_error_network)
        DataError.UNAUTHORIZED -> stringResource(R.string.feature_nearby_error_unauthorized)
        DataError.SERVER -> stringResource(R.string.feature_nearby_error_server)
        DataError.NOT_FOUND, DataError.UNKNOWN -> stringResource(R.string.feature_nearby_error_unknown)
    }
}
