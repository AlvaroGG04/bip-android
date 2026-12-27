package com.alvarogg.bip.feature.nfc.component

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.alvarogg.bip.core.model.CardScan
import com.alvarogg.bip.feature.nfc.R

/** A past scan. The start of the hash is enough to spot the same card twice. */
@Composable
internal fun CardScanCard(scan: CardScan, modifier: Modifier = Modifier) {
    val scannedAt = DateUtils.formatDateTime(
        LocalContext.current,
        scan.scannedAtMillis,
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH,
    )
    Card(
        modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(scan.technologies.joinToString(", "), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(
                    R.string.feature_nfc_history_item,
                    scannedAt,
                    scan.uidHash.take(VISIBLE_HASH_LENGTH),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private const val VISIBLE_HASH_LENGTH = 8
