package com.alvarogg.bip.feature.nfc

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.alvarogg.bip.core.designsystem.theme.BipTheme
import com.alvarogg.bip.core.model.CardReading
import com.alvarogg.bip.core.model.CardScan

// Made-up card: no preview or test uses the identifier of a real one.
private val previewReading = CardReading(
    technologies = listOf("IsoDep", "NfcA"),
    uid = "04:11:22:33:44:55:66",
    historicalBytes = "AA:BB:CC",
)

private val previewHistory = listOf(
    CardScan(2, 1_798_365_600_000, listOf("IsoDep", "NfcA"), "3fa9c1d2e4"),
    CardScan(1, 1_798_362_000_000, listOf("MifareUltralight", "NfcA"), "b71e00c5aa"),
)

@Composable
private fun NfcPreview(uiState: NfcUiState) {
    BipTheme {
        NfcScreen(uiState = uiState, onBack = {}, onOpenNfcSettings = {}, onClearHistory = {})
    }
}

@Preview(name = "Ready, with history")
@Composable
private fun NfcReadyPreview() = NfcPreview(NfcUiState(NfcContent.Ready, previewHistory))

@Preview(name = "Card read")
@Composable
private fun NfcReadPreview() = NfcPreview(NfcUiState(NfcContent.Read(previewReading), previewHistory))

@Preview(name = "Card read, dark, Spanish", uiMode = Configuration.UI_MODE_NIGHT_YES, locale = "es")
@Composable
private fun NfcReadDarkPreview() = NfcPreview(NfcUiState(NfcContent.Read(previewReading.copy(uid = "08:12:34:56"))))

@Preview(name = "Card lost")
@Composable
private fun NfcCardLostPreview() = NfcPreview(NfcUiState(NfcContent.CardLost))

@Preview(name = "NFC off, Spanish", locale = "es")
@Composable
private fun NfcDisabledPreview() = NfcPreview(NfcUiState(NfcContent.Disabled))

@Preview(name = "No NFC")
@Composable
private fun NfcUnavailablePreview() = NfcPreview(NfcUiState(NfcContent.Unavailable))
