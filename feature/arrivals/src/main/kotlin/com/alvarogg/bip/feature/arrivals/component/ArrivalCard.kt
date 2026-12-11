package com.alvarogg.bip.feature.arrivals.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alvarogg.bip.feature.arrivals.ArrivalEta
import com.alvarogg.bip.feature.arrivals.ArrivalItem
import com.alvarogg.bip.feature.arrivals.R

/** One bus: line badge, destination and time left. Read as one sentence by screen readers. */
@Composable
internal fun ArrivalCard(
    item: ArrivalItem,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(
        R.string.feature_arrivals_card_description,
        item.line,
        item.destination,
        item.eta.description(),
    )
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LineBadge(line = item.line)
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
    }
}

@Composable
private fun LineBadge(line: String) {
    Surface(
        modifier = Modifier.defaultMinSize(minWidth = 48.dp),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Text(
            text = line,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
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
