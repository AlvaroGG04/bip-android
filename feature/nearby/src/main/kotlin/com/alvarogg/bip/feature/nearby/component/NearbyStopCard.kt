package com.alvarogg.bip.feature.nearby.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alvarogg.bip.core.designsystem.component.BipFavoriteButton
import com.alvarogg.bip.core.designsystem.component.BipLineBadge
import com.alvarogg.bip.core.designsystem.component.BipLineBadgeSize
import com.alvarogg.bip.core.designsystem.component.favoriteActionLabel
import com.alvarogg.bip.feature.nearby.NearbyStopItem
import com.alvarogg.bip.feature.nearby.R

/**
 * One stop: name and distance, number and address (many stops share a name), and its lines.
 * Tapping it opens its arrivals. Screen readers hear it as one sentence and one action, with the
 * star as an extra action.
 */
@Composable
internal fun NearbyStopCard(
    item: NearbyStopItem,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val distance = pluralStringResource(R.plurals.feature_nearby_distance_description, item.distanceMeters, item.distanceMeters)
    val description = if (item.lines.isEmpty()) {
        stringResource(R.string.feature_nearby_stop_description_no_lines, item.name, item.stopId, distance)
    } else {
        stringResource(R.string.feature_nearby_stop_description, item.name, item.stopId, distance, item.lines.joinToString(", "))
    }
    val actionLabel = stringResource(R.string.feature_nearby_open_arrivals)
    val favoriteLabel = favoriteActionLabel(isFavorite)

    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick(label = actionLabel) { onClick(); true }
                customActions = listOf(CustomAccessibilityAction(favoriteLabel) { onToggleFavorite(); true })
            },
    ) {
        Column(Modifier.padding(start = 16.dp, top = 4.dp, end = 4.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.feature_nearby_distance, item.distanceMeters),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                BipFavoriteButton(isFavorite = isFavorite, onToggle = onToggleFavorite)
            }
            Text(
                text = listOfNotNull(stringResource(R.string.feature_nearby_stop_number, item.stopId), item.address)
                    .joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(end = 12.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.lines.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                LineBadges(item.lines)
            }
        }
    }
}

@Composable
private fun LineBadges(lines: List<String>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        lines.take(MAX_VISIBLE_LINES).forEach { BipLineBadge(line = it, size = BipLineBadgeSize.Small) }
        if (lines.size > MAX_VISIBLE_LINES) {
            Text(
                text = stringResource(R.string.feature_nearby_more_lines, lines.size - MAX_VISIBLE_LINES),
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .padding(horizontal = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Two rows at most on a phone; the rest is summed up as "+N". */
private const val MAX_VISIBLE_LINES = 10
