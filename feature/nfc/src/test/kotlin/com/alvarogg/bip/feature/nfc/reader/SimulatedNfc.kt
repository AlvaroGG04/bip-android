package com.alvarogg.bip.feature.nfc.reader

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.os.Bundle
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowNfcAdapter
import java.lang.reflect.Proxy

/**
 * The NFC of a phone, simulated by Robolectric: Android's own classes ([Tag], [IsoDep]) run, and
 * only the chip and its system service are fake. It proves the app handles what Android announces,
 * not that a real card is announced this way.
 *
 * Tests need `@Config(shadows = [RealIsoDep::class, RealTagTechnology::class])`.
 */
class SimulatedNfc {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val adapter get() = shadowOf(NfcAdapter.getDefaultAdapter(context))

    init {
        shadowOf(context.packageManager).setSystemFeature(PackageManager.FEATURE_NFC, true)
    }

    /** Commands the app sent to a card: it must never send any. */
    val commandsSent = mutableListOf<String>()

    val isReading: Boolean get() = adapter.isInReaderMode

    fun removeHardware() = ShadowNfcAdapter.setNfcHardwareExists(false)

    /** With [broadcast], as when the user switches NFC with the app open. */
    fun turn(on: Boolean, broadcast: Boolean = false) {
        adapter.setEnabled(on)
        if (!broadcast) return
        context.sendBroadcast(
            Intent(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED).putExtra(
                NfcAdapter.EXTRA_ADAPTER_STATE,
                if (on) NfcAdapter.STATE_ON else NfcAdapter.STATE_OFF,
            ),
        )
        shadowOf(Looper.getMainLooper()).idle()
    }

    fun hold(tag: Tag) = adapter.dispatchTagDiscovered(tag)

    /** A contactless smart card, such as a bank or transport card. */
    fun isoDepCard(isGone: Boolean = false) = tag(
        uid = byteArrayOf(0x04, 0xA2.toByte(), 0x3B, 0x1C),
        technologies = mapOf(
            TECH_ISO_DEP to Bundle().apply { putByteArray("histbytes", byteArrayOf(0x80.toByte(), 0x31)) },
            TECH_NFC_A to nfcAExtras(),
        ),
        isGone = isGone,
    )

    fun mifareClassicCard() = tag(
        uid = byteArrayOf(0x1A, 0x2B, 0x3C, 0x4D),
        technologies = mapOf(TECH_NFC_A to nfcAExtras(), TECH_MIFARE_CLASSIC to Bundle()),
    )

    /** A kind of card this version of Android gives no technology for. */
    fun unknownCard() = tag(uid = byteArrayOf(0x01, 0x02), technologies = emptyMap())

    private fun nfcAExtras() = Bundle().apply {
        putShort("sak", 0x20)
        putByteArray("atqa", byteArrayOf(0x04, 0x00))
    }

    /** Uses the hidden constructor, the one the NFC service uses; its parameters vary with the version. */
    private fun tag(uid: ByteArray, technologies: Map<Int, Bundle>, isGone: Boolean = false): Tag {
        val constructor = Tag::class.java.declaredConstructors.maxBy { it.parameterCount }
        val arguments = constructor.parameterTypes.map { type ->
            when {
                type == ByteArray::class.java -> uid
                type == IntArray::class.java -> technologies.keys.toIntArray()
                type == Int::class.javaPrimitiveType -> SERVICE_HANDLE
                type == Long::class.javaPrimitiveType -> 0L
                type.isArray -> technologies.values.toTypedArray()
                else -> tagService(type, isGone)
            }
        }
        constructor.isAccessible = true
        return constructor.newInstance(*arguments.toTypedArray()) as Tag
    }

    /** The system service behind a tag. A card that is gone fails to connect, as in Android. */
    private fun tagService(type: Class<*>, isGone: Boolean): Any =
        Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { _, method, _ ->
            if (method.name.startsWith("transceive") || method.name.startsWith("ndef")) commandsSent += method.name
            when (method.returnType) {
                Int::class.javaPrimitiveType -> if (method.name == "connect" && isGone) ERROR_IO else SUCCESS
                Boolean::class.javaPrimitiveType -> !isGone
                Long::class.javaPrimitiveType -> 0L
                else -> null
            }
        }

    private companion object {
        // android.nfc.tech.TagTechnology, hidden from the SDK.
        const val TECH_NFC_A = 1
        const val TECH_ISO_DEP = 3
        const val TECH_MIFARE_CLASSIC = 8

        const val SERVICE_HANDLE = 1

        // android.nfc.ErrorCodes
        const val SUCCESS = 0
        const val ERROR_IO = -1
    }
}

/** Robolectric replaces [IsoDep] with one that does nothing. An empty shadow brings Android's own code back. */
@Implements(IsoDep::class)
class RealIsoDep

/** The same for its parent class, which connects to the card. */
@Implements(className = "android.nfc.tech.BasicTagTechnology", isInAndroidSdk = false)
class RealTagTechnology
