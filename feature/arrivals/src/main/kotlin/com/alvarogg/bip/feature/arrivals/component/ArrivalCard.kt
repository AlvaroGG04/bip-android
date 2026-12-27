package com.alvarogg.bip.feature.arrivals.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alvarogg.bip.core.designsystem.component.BipLineBadge
import com.alvarogg.bip.feature.arrivals.ArrivalEta
import com.alvarogg.bip.feature.arrivals.ArrivalItem
import com.alvarogg.bip.feature.arrivals.R

/**
 * One bus: line badge, destination and time left. Read as one sentence by screen readers.
 *
 * @param onSeeOnMap Shows the button to follow the bus; null when it cannot be followed.
 */
@Composable
internal fun ArrivalCard(
    item: ArrivalItem,
    modifier: Modifier = Modifier,
    onSeeOnMap: (() -> Unit)? = null,
) {
    val description = stringResource(
        R.string.feature_arrivals_card_description,
        item.line,
        item.destination,
        item.eta.description(),
    )
    Card(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .clearAndSetSemantics { contentDescription = description }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BipLineBadge(line = item.line)
            Spacer(Modifier.width(16.dp))
            Text(
                text = item.destination,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(16.dp))
            EtaText(eta = item.eta)
        }
        if (onSeeOnMap != null) {
            TextButton(
                onClick = onSeeOnMap,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(end = 8.dp, bottom = 4.dp),
            ) {
                Text(stringResource(R.string.feature_arrivals_see_on_map))
            }
        }
    }
}

@Composable
private fun EtaText(eta: ArrivalEta) {
    val arriving = eta is ArrivalEta.Arriving
    Text(
        text = eta.label(),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = if (arriving) FontWeight.Bold else null,
        color = when (eta) {
            ArrivalEta.Arriving -> MaterialTheme.colorScheme.primary
            ArrivalEta.NoEstimate -> MaterialTheme.colorScheme.onSurfaceVariant
            else -> MaterialTheme.colorScheme.onSurface
        },
    )
}

/** Short text on the card: "Arriving", "3 min", "+45 min", "No estimate". */
@Composable
internal fun ArrivalEta.label(): String = when (this) {
    ArrivalEta.Arriving -> stringResource(R.string.feature_arrivals_eta_arriving)
    is ArrivalEta.Minutes -> stringResource(R.string.feature_arrivals_eta_minutes, minutes)
    is ArrivalEta.BeyondHorizon -> stringResource(R.string.feature_arrivals_eta_beyond, minutes)
    ArrivalEta.NoEstimate -> stringResource(R.string.feature_arrivals_eta_no_estimate)
}

/** Full words for screen readers: "arrives in 3 minutes". */
@Composable
private fun ArrivalEta.description(): String = when (this) {
    ArrivalEta.Arriving -> stringResource(R.string.feature_arrivals_eta_arriving_description)
    is ArrivalEta.Minutes ->
        pluralStringResource(R.plurals.feature_arrivals_eta_minutes_description, minutes, minutes)
    is ArrivalEta.BeyondHorizon ->
        pluralStringResource(R.plurals.feature_arrivals_eta_beyond_description, minutes, minutes)
    ArrivalEta.NoEstimate -> stringResource(R.string.feature_arrivals_eta_no_estimate_description)
}
