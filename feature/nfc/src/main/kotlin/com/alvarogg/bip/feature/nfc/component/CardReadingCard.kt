package com.alvarogg.bip.feature.nfc.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alvarogg.bip.core.model.CardReading
import com.alvarogg.bip.feature.nfc.R

/** The card just read: technologies, full UID and historical bytes. */
@Composable
internal fun CardReadingCard(reading: CardReading, modifier: Modifier = Modifier) {
    ElevatedCard(modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.feature_nfc_read_title), style = MaterialTheme.typography.titleLarge)
            Field(stringResource(R.string.feature_nfc_technologies), reading.technologies.joinToString(", "))
            Field(stringResource(R.string.feature_nfc_uid), reading.uid, isCode = true)
            if (reading.hasRandomUid) Note(stringResource(R.string.feature_nfc_uid_random))
            reading.historicalBytes?.let { Field(stringResource(R.string.feature_nfc_ats), it, isCode = true) }
            Note(stringResource(R.string.feature_nfc_privacy))
        }
    }
}

@Composable
private fun Field(label: String, value: String, isCode: Boolean = false) {
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontFamily = if (isCode) FontFamily.Monospace else null,
        )
    }
}

@Composable
private fun Note(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)
