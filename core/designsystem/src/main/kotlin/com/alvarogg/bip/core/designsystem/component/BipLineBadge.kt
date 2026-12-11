package com.alvarogg.bip.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.alvarogg.bip.core.designsystem.theme.BipTheme

/** Size of a [BipLineBadge]: [Regular] next to an arrival, [Small] in rows of several lines. */
enum class BipLineBadgeSize { Regular, Small }

/** A bus line label ("27", "N1", "C03") on the brand colour, the way stop signs show it. */
@Composable
fun BipLineBadge(
    line: String,
    modifier: Modifier = Modifier,
    size: BipLineBadgeSize = BipLineBadgeSize.Regular,
) {
    val regular = size == BipLineBadgeSize.Regular
    Surface(
        modifier = modifier.defaultMinSize(minWidth = if (regular) 48.dp else 32.dp),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Text(
            text = line,
            modifier = if (regular) {
                Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            } else {
                Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            },
            style = if (regular) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BipLineBadgePreview() {
    BipTheme {
        Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            BipLineBadge("27")
            BipLineBadge("N25")
            BipLineBadge("27", size = BipLineBadgeSize.Small)
            BipLineBadge("C03", size = BipLineBadgeSize.Small)
            BipLineBadge("001", size = BipLineBadgeSize.Small)
        }
    }
}
