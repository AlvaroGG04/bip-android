package com.alvarogg.bip.feature.nfc

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alvarogg.bip.core.designsystem.component.BipMessage
import com.alvarogg.bip.core.designsystem.component.BipTopAppBar
import com.alvarogg.bip.core.designsystem.icon.BipIcons
import com.alvarogg.bip.feature.nfc.component.CardReadingCard
import com.alvarogg.bip.feature.nfc.component.CardScanCard
import com.alvarogg.bip.feature.nfc.reader.AndroidCardReader
import com.alvarogg.bip.feature.nfc.reader.CardReader

/** The reader is on only between resume and pause, that is, while this screen is in front. */
@Composable
internal fun NfcScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NfcViewModel = hiltViewModel(),
    createReader: (Activity) -> CardReader = ::AndroidCardReader,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current
    LifecycleResumeEffect(activity) {
        if (activity != null) viewModel.onVisible(createReader(activity))
        onPauseOrDispose { viewModel.onHidden() }
    }

    NfcScreen(
        uiState = uiState,
        onBack = onBack,
        onOpenNfcSettings = context::openNfcSettings,
        onClearHistory = viewModel::onClearHistory,
        modifier = modifier,
    )
}

@Composable
internal fun NfcScreen(
    uiState: NfcUiState,
    onBack: () -> Unit,
    onOpenNfcSettings: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { BipTopAppBar(title = stringResource(R.string.feature_nfc_title), onBack = onBack) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "content") {
                ReaderContent(
                    content = uiState.content,
                    onOpenNfcSettings = onOpenNfcSettings,
                    // Read aloud when a card is held, without moving the focus.
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            if (uiState.history.isNotEmpty()) {
                item(key = "header") { HistoryHeader(onClearHistory) }
                items(uiState.history, key = { it.id }) { scan ->
                    CardScanCard(scan, modifier = Modifier.animateItem())
                }
            }
        }
    }
}

@Composable
private fun ReaderContent(content: NfcContent, onOpenNfcSettings: () -> Unit, modifier: Modifier = Modifier) {
    val icon = painterResource(BipIcons.Nfc)
    when (content) {
        NfcContent.Starting -> Unit

        NfcContent.Unavailable -> BipMessage(
            title = stringResource(R.string.feature_nfc_unavailable_title),
            body = stringResource(R.string.feature_nfc_unavailable_body),
            icon = icon,
            modifier = modifier,
        )

        NfcContent.Disabled -> BipMessage(
            title = stringResource(R.string.feature_nfc_disabled_title),
            body = stringResource(R.string.feature_nfc_disabled_body),
            icon = icon,
            modifier = modifier,
            action = {
                Button(onClick = onOpenNfcSettings) { Text(stringResource(R.string.feature_nfc_disabled_action)) }
            },
        )

        NfcContent.Ready -> BipMessage(
            title = stringResource(R.string.feature_nfc_ready_title),
            body = stringResource(R.string.feature_nfc_ready_body),
            icon = icon,
            modifier = modifier,
        )

        is NfcContent.Read -> CardReadingCard(content.reading, modifier)

        NfcContent.CardLost -> BipMessage(
            title = stringResource(R.string.feature_nfc_lost_title),
            body = stringResource(R.string.feature_nfc_lost_body),
            icon = icon,
            modifier = modifier,
        )
    }
}

@Composable
private fun HistoryHeader(onClearHistory: () -> Unit) {
    var isConfirming by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = Modifier.padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.feature_nfc_history_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        TextButton(onClick = { isConfirming = true }) { Text(stringResource(R.string.feature_nfc_history_clear)) }
    }
    if (isConfirming) {
        AlertDialog(
            onDismissRequest = { isConfirming = false },
            title = { Text(stringResource(R.string.feature_nfc_clear_title)) },
            text = { Text(stringResource(R.string.feature_nfc_clear_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        isConfirming = false
                        onClearHistory()
                    },
                ) { Text(stringResource(R.string.feature_nfc_clear_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { isConfirming = false }) {
                    Text(stringResource(R.string.feature_nfc_clear_cancel))
                }
            },
        )
    }
}

private fun Context.openNfcSettings() {
    try {
        startActivity(Intent(Settings.ACTION_NFC_SETTINGS))
    } catch (_: ActivityNotFoundException) {
        // Some manufacturers have no page of its own for NFC.
        startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
    }
}
