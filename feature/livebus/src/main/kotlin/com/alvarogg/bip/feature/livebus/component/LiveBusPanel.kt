package com.alvarogg.bip.feature.livebus.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alvarogg.bip.core.designsystem.component.BipLineBadge
import com.alvarogg.bip.core.domain.livebus.BusReading
import com.alvarogg.bip.core.domain.livebus.LiveBusStatus
import com.alvarogg.bip.feature.livebus.LiveBusUiState
import com.alvarogg.bip.feature.livebus.R
import com.alvarogg.bip.feature.livebus.RouteState

/** What the map cannot say: which bus, how far, how old the data is and what is wrong with it. */
@Composable
internal fun LiveBusPanel(
    uiState: LiveBusUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BipLineBadge(uiState.line)
            Column {
                Text(uiState.destination, style = MaterialTheme.typography.titleMedium)
                uiState.stop?.let { stop ->
                    Text(
                        text = stringResource(R.string.feature_livebus_stop, stop.name),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (uiState.track.status == LiveBusStatus.ARRIVED) {
            Text(
                text = stringResource(R.string.feature_livebus_arrived),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        } else {
            Estimate(uiState)
        }
        uiState.notice()?.let { Notice(it) }
        if (uiState.hasGivenUp) {
            Button(onClick = onRetry) { Text(stringResource(R.string.feature_livebus_retry)) }
        }
    }
}

/** "Estimated position" is always next to the numbers: none of them is a GPS reading. */
@Composable
private fun Estimate(uiState: LiveBusUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.feature_livebus_estimated),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        // The meters of a bus that has not left yet mean nothing.
        val reading = uiState.track.reading
        if (reading != null && uiState.track.markerMeters != null) {
            Text(
                text = "${stringResource(R.string.feature_livebus_meters, reading.metersLeft)} · ${reading.time()}",
                style = MaterialTheme.typography.titleLarge,
            )
        }
        uiState.secondsSinceUpdate?.let { seconds ->
            Text(
                text = pluralStringResource(R.plurals.feature_livebus_updated, seconds, seconds),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Whole minutes rounded down, like in Arrivals. */
@Composable
private fun BusReading.time(): String {
    val seconds = secondsLeft
    return when {
        seconds == null -> stringResource(R.string.feature_livebus_no_time)
        seconds < 60 -> stringResource(R.string.feature_livebus_under_a_minute)
        else -> stringResource(R.string.feature_livebus_minutes, seconds / 60)
    }
}

/** The most important warning, one at a time. */
@Composable
private fun LiveBusUiState.notice(): String? = when {
    track.status == LiveBusStatus.ARRIVED -> null
    hasLeftTheStart -> stringResource(R.string.feature_livebus_left)
    hasGivenUp -> stringResource(R.string.feature_livebus_gave_up)
    isStale && track.markerMeters != null -> stringResource(R.string.feature_livebus_stale)
    error != null -> stringResource(R.string.feature_livebus_update_failed)
    track.status == LiveBusStatus.MISSING -> stringResource(R.string.feature_livebus_missing)
    track.status == LiveBusStatus.WAITING_TO_START -> stringResource(R.string.feature_livebus_waiting)
    route == RouteState.Missing -> stringResource(R.string.feature_livebus_no_route)
    isBeforeRoute -> stringResource(R.string.feature_livebus_before_route)
    else -> null
}

@Composable
private fun Notice(text: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(text, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}
