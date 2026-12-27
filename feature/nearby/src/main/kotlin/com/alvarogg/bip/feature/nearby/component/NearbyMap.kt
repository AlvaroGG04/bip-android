package com.alvarogg.bip.feature.nearby.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.feature.nearby.NearbyStopItem
import com.alvarogg.bip.feature.nearby.R
import com.alvarogg.bip.feature.nearby.SearchArea
import com.alvarogg.bip.feature.nearby.hasLocationPermission
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.clustering.ClusterItem
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.ComposeMapColorScheme
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MapsComposeExperimentalApi
import com.google.maps.android.compose.clustering.Clustering
import kotlinx.coroutines.launch

/**
 * The stops as clustered markers. Tapping one shows its card, and the card opens its arrivals.
 * Moving away from the last search offers a new one instead of loading on every move.
 */
@OptIn(MapsComposeExperimentalApi::class) // Clustering
@Composable
internal fun NearbyMap(
    stops: List<NearbyStopItem>,
    area: SearchArea,
    selectedStopId: String?,
    isLoading: Boolean,
    cameraPositionState: CameraPositionState,
    onStopSelected: (stopId: String?) -> Unit,
    onSearchArea: (Coordinates) -> Unit,
    onStopClick: (stopId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val markers = remember(stops) { stops.map(::StopMarker) }
    val selectedStop = stops.firstOrNull { it.stopId == selectedStopId }
    CenterOnNewArea(area, cameraPositionState)

    Box(modifier) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            contentDescription = stringResource(R.string.feature_nearby_map_description),
            properties = MapProperties(isMyLocationEnabled = context.hasLocationPermission()),
            uiSettings = MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false),
            mapColorScheme = ComposeMapColorScheme.FOLLOW_SYSTEM,
            onMapClick = { onStopSelected(null) },
            // Keeps the Google logo visible above the card.
            contentPadding = PaddingValues(bottom = if (selectedStop == null) 0.dp else 136.dp),
        ) {
            Clustering(
                items = markers,
                onClusterClick = { cluster ->
                    scope.launch {
                        val zoom = cameraPositionState.position.zoom + CLUSTER_ZOOM_STEP
                        cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(cluster.position, zoom))
                    }
                    true
                },
                onClusterItemClick = { marker ->
                    onStopSelected(marker.stop.stopId)
                    true
                },
            )
        }

        TopOverlay(
            isEmpty = stops.isEmpty(),
            area = area,
            isLoading = isLoading,
            cameraPositionState = cameraPositionState,
            onSearchArea = onSearchArea,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(12.dp),
        )

        if (selectedStop != null) {
            NearbyStopCard(
                item = selectedStop,
                onClick = { onStopClick(selectedStop.stopId) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
            )
        }
    }
}

/** Progress, the "search this area" button or the "no stops" note: one at a time. */
@Composable
private fun TopOverlay(
    isEmpty: Boolean,
    area: SearchArea,
    isLoading: Boolean,
    cameraPositionState: CameraPositionState,
    onSearchArea: (Coordinates) -> Unit,
    modifier: Modifier = Modifier,
) {
    val offerSearch by remember(area, cameraPositionState) {
        derivedStateOf {
            !cameraPositionState.isMoving && shouldOfferAreaSearch(
                cameraCenter = cameraPositionState.position.target.toCoordinates(),
                searchCenter = area.center,
                zoom = cameraPositionState.position.zoom,
            )
        }
    }
    when {
        isLoading -> {
            val loading = stringResource(R.string.feature_nearby_loading)
            Surface(modifier, shape = MaterialTheme.shapes.extraLarge, shadowElevation = 2.dp) {
                CircularProgressIndicator(
                    Modifier
                        .padding(8.dp)
                        .size(24.dp)
                        .semantics { contentDescription = loading },
                )
            }
        }

        offerSearch -> ElevatedButton(
            onClick = { onSearchArea(cameraPositionState.position.target.toCoordinates()) },
            modifier = modifier,
        ) {
            Text(stringResource(R.string.feature_nearby_search_area))
        }

        isEmpty -> Surface(
            modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
            shape = MaterialTheme.shapes.small,
            shadowElevation = 2.dp,
        ) {
            Text(
                text = stringResource(R.string.feature_nearby_empty_title),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/**
 * Moves the camera to each new search once. Saved, so coming back to the map (or rotating) keeps
 * the camera where the user left it.
 */
@Composable
private fun CenterOnNewArea(area: SearchArea, cameraPositionState: CameraPositionState) {
    var centeredOn by rememberSaveable { mutableStateOf<String?>(null) }
    val center = area.center.toString()
    LaunchedEffect(center) {
        if (centeredOn == center) return@LaunchedEffect
        centeredOn = center
        // After "search this area" the camera is already there: keep the user's zoom.
        val target = cameraPositionState.position.target.toCoordinates()
        if (target.distanceTo(area.center) > 0) {
            cameraPositionState.position = CameraPosition.fromLatLngZoom(area.center.toLatLng(), INITIAL_ZOOM)
        }
    }
}

private data class StopMarker(val stop: NearbyStopItem) : ClusterItem {
    override val position: LatLng = stop.coordinates.toLatLng()
    override val title: String = stop.name
    override val snippet: String? = null
    override val zIndex: Float? = null
}

private fun Coordinates.toLatLng() = LatLng(latitude, longitude)

private fun LatLng.toCoordinates() = Coordinates(latitude = latitude, longitude = longitude)

private const val INITIAL_ZOOM = 16f
private const val CLUSTER_ZOOM_STEP = 2f
