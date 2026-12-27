package com.alvarogg.bip.feature.livebus.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alvarogg.bip.core.designsystem.icon.BipIcons
import com.alvarogg.bip.core.domain.livebus.LiveBusStatus
import com.alvarogg.bip.core.domain.livebus.LiveBusTrack
import com.alvarogg.bip.core.domain.livebus.RouteToStop
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.feature.livebus.LiveBusViewModel
import com.alvarogg.bip.feature.livebus.R
import com.alvarogg.bip.feature.livebus.StopOnMap
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.ComposeMapColorScheme
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import kotlin.math.roundToInt

/** The stop, and the bus with the streets left between them when there is a [route] to place it on. */
@Composable
internal fun LiveBusMap(
    stop: StopOnMap,
    route: RouteToStop?,
    track: LiveBusTrack,
    modifier: Modifier = Modifier,
) {
    var isMapLoaded by remember { mutableStateOf(false) }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(stop.coordinates.toLatLng(), STOP_ZOOM)
    }
    val drawnMeters = drivenMeters(track)
    val stretch = remember(route, drawnMeters) {
        drawnMeters?.let { route?.stretch(it.toDouble()) }.orEmpty().map { it.toLatLng() }
    }

    // Frames the bus and the stop when the bus appears or is relocated, and after a rotation, which
    // changes the shape of the map. In between, the camera is the user's.
    val framing = track.relocations.takeIf { stretch.isNotEmpty() }
    var framed by remember { mutableStateOf<Int?>(null) }
    val padding = with(LocalDensity.current) { FRAME_PADDING.roundToPx() }
    LaunchedEffect(isMapLoaded, framing) {
        if (!isMapLoaded || framing == null || framed == framing) return@LaunchedEffect
        val bounds = LatLngBounds.builder().apply { stretch.forEach(::include) }.include(stop.coordinates.toLatLng()).build()
        cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(bounds, padding))
        framed = framing
    }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        contentDescription = stringResource(R.string.feature_livebus_map_description),
        properties = MapProperties(maxZoomPreference = MAX_ZOOM),
        uiSettings = MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false),
        mapColorScheme = ComposeMapColorScheme.FOLLOW_SYSTEM,
        onMapLoaded = { isMapLoaded = true },
    ) {
        Marker(
            state = rememberUpdatedMarkerState(stop.coordinates.toLatLng()),
            contentDescription = stop.name,
            title = stop.name,
        )
        if (stretch.isNotEmpty()) {
            Polyline(points = stretch, color = MaterialTheme.colorScheme.primary, width = LINE_WIDTH)
            BusMarker(stretch.first())
        }
    }
}

@Composable
private fun BusMarker(position: LatLng) {
    val background = MaterialTheme.colorScheme.primary
    val foreground = MaterialTheme.colorScheme.onPrimary
    MarkerComposable(
        // Drawn again only when the theme changes, not on every move.
        keys = arrayOf(background, foreground),
        state = rememberUpdatedMarkerState(position),
        contentDescription = stringResource(R.string.feature_livebus_bus_marker),
        title = stringResource(R.string.feature_livebus_bus_marker),
        anchor = Offset(0.5f, 0.5f),
        zIndex = 1f,
    ) {
        Box(
            Modifier
                .background(background, CircleShape)
                .border(2.dp, foreground, CircleShape)
                .padding(8.dp),
        ) {
            Icon(painterResource(BipIcons.Bus), contentDescription = null, Modifier.size(20.dp), tint = foreground)
        }
    }
}

/**
 * The meters left to draw, whole. The bus drives from where it is to the last known place during one
 * refresh, so it is always moving towards something EMT has said, never ahead of it: without new
 * answers it gets there and stops. A relocation starts over at the new place.
 */
@Composable
private fun drivenMeters(track: LiveBusTrack): Int? {
    val target = track.markerMeters?.toFloat() ?: return null
    val meters = remember(track.relocations) { Animatable(target) }
    val duration = if (track.status == LiveBusStatus.ARRIVED) ARRIVAL_MILLIS else REFRESH_MILLIS
    LaunchedEffect(meters, target, duration) {
        meters.animateTo(target, tween(duration, easing = LinearEasing))
    }
    val whole by remember(meters) { derivedStateOf { meters.value.roundToInt() } }
    return whole
}

private fun Coordinates.toLatLng() = LatLng(latitude, longitude)

private val REFRESH_MILLIS = LiveBusViewModel.REFRESH_INTERVAL.inWholeMilliseconds.toInt()
private const val ARRIVAL_MILLIS = 2_000
private const val STOP_ZOOM = 16f
private const val MAX_ZOOM = 18f
private const val LINE_WIDTH = 14f
private val FRAME_PADDING = 56.dp
