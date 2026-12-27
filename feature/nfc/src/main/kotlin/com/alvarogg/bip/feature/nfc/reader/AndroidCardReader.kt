package com.alvarogg.bip.feature.nfc.reader

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.IsoDep
import androidx.core.content.ContextCompat
import com.alvarogg.bip.core.model.CardReading
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.io.IOException
import java.util.Locale

/**
 * [CardReader] on Android's reader mode, tied to [activity]. It reads only what a card announces to
 * any reader. No command is sent to the card and its content (NDEF included) is never requested, so
 * no personal or payment data can get in.
 */
internal class AndroidCardReader(private val activity: Activity) : CardReader {

    override fun events(): Flow<CardReaderEvent> = callbackFlow {
        val adapter: NfcAdapter? = NfcAdapter.getDefaultAdapter(activity)
        if (adapter == null) {
            trySend(CardReaderEvent.Unavailable)
            awaitClose()
            return@callbackFlow
        }

        fun onAdapterState() {
            if (adapter.isEnabled) {
                // The callback runs on a binder thread, so reading there does not block the UI.
                adapter.enableReaderMode(activity, { tag -> trySend(tag.read()) }, READER_FLAGS, null)
                trySend(CardReaderEvent.Ready)
            } else {
                trySend(CardReaderEvent.Disabled)
            }
        }

        // NFC can be switched from the quick settings with this screen still in front.
        val stateReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.getIntExtra(NfcAdapter.EXTRA_ADAPTER_STATE, NfcAdapter.STATE_OFF)) {
                    NfcAdapter.STATE_ON, NfcAdapter.STATE_OFF -> onAdapterState()
                }
            }
        }
        ContextCompat.registerReceiver(
            activity,
            stateReceiver,
            IntentFilter(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED),
            ContextCompat.RECEIVER_EXPORTED, // sent by the NFC service, which is not the system server
        )
        onAdapterState()

        awaitClose {
            activity.unregisterReceiver(stateReceiver)
            if (!activity.isDestroyed) adapter.disableReaderMode(activity)
        }
    }

    private fun Tag.read(): CardReaderEvent = try {
        CardReaderEvent.CardRead(
            CardReading(
                technologies = techList.map { it.substringAfterLast('.') },
                uid = id.toHex(),
                historicalBytes = IsoDep.get(this)?.announcedBytes()?.takeIf { it.isNotEmpty() }?.toHex(),
            ),
        )
    } catch (_: IOException) {
        CardReaderEvent.CardLost
    } catch (_: SecurityException) {
        // Android's answer when another card has already replaced this one.
        CardReaderEvent.CardLost
    }

    /** Historical bytes of the ATS (type A) or higher layer response (type B). Connecting checks the card is still there. */
    private fun IsoDep.announcedBytes(): ByteArray? = use {
        connect()
        historicalBytes ?: hiLayerResponse
    }

    private companion object {
        /** Every kind of card, and SKIP_NDEF_CHECK so Android does not read their content either. */
        const val READER_FLAGS = NfcAdapter.FLAG_READER_NFC_A or
            NfcAdapter.FLAG_READER_NFC_B or
            NfcAdapter.FLAG_READER_NFC_F or
            NfcAdapter.FLAG_READER_NFC_V or
            NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK
    }
}

/** "04:A2:3B:1C". */
internal fun ByteArray.toHex(): String = joinToString(":") { String.format(Locale.ROOT, "%02X", it) }
