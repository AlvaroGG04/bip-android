package com.alvarogg.bip.feature.nfc.reader

import androidx.activity.ComponentActivity
import app.cash.turbine.test
import com.alvarogg.bip.core.model.CardReading
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The real reader on a simulated NFC adapter, on the oldest Android supported and on a recent one. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 36], shadows = [RealIsoDep::class, RealTagTechnology::class])
class AndroidCardReaderTest {

    private val nfc = SimulatedNfc()
    private val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
    private val reader = AndroidCardReader(activity)

    @Test
    fun `an IsoDep card gives its technologies, uid and historical bytes`() = runTest {
        nfc.turn(on = true)
        reader.events().test {
            assertEquals(CardReaderEvent.Ready, awaitItem())

            nfc.hold(nfc.isoDepCard())

            assertEquals(
                CardReaderEvent.CardRead(CardReading(listOf("IsoDep", "NfcA"), "04:A2:3B:1C", historicalBytes = "80:31")),
                awaitItem(),
            )
        }
    }

    @Test
    fun `a Mifare card has no historical bytes`() = runTest {
        nfc.turn(on = true)
        reader.events().test {
            assertEquals(CardReaderEvent.Ready, awaitItem())

            nfc.hold(nfc.mifareClassicCard())

            assertEquals(
                CardReaderEvent.CardRead(CardReading(listOf("NfcA", "MifareClassic"), "1A:2B:3C:4D", historicalBytes = null)),
                awaitItem(),
            )
        }
    }

    @Test
    fun `an unknown kind of card still shows its uid`() = runTest {
        nfc.turn(on = true)
        reader.events().test {
            assertEquals(CardReaderEvent.Ready, awaitItem())

            nfc.hold(nfc.unknownCard())

            assertEquals(CardReaderEvent.CardRead(CardReading(emptyList(), "01:02", historicalBytes = null)), awaitItem())
        }
    }

    @Test
    fun `a card taken away halfway is reported, and the next one is read`() = runTest {
        nfc.turn(on = true)
        reader.events().test {
            assertEquals(CardReaderEvent.Ready, awaitItem())

            nfc.hold(nfc.isoDepCard(isGone = true))
            assertEquals(CardReaderEvent.CardLost, awaitItem())

            nfc.hold(nfc.isoDepCard())
            assertTrue(awaitItem() is CardReaderEvent.CardRead)
        }
    }

    @Test
    fun `no command is ever sent to a card`() = runTest {
        nfc.turn(on = true)
        reader.events().test {
            assertEquals(CardReaderEvent.Ready, awaitItem())
            nfc.hold(nfc.isoDepCard())
            awaitItem()
            nfc.hold(nfc.mifareClassicCard())
            awaitItem()
        }

        assertEquals(emptyList<String>(), nfc.commandsSent)
    }

    @Test
    fun `with nfc off it does not read, and starts when it is turned on`() = runTest {
        nfc.turn(on = false)
        reader.events().test {
            assertEquals(CardReaderEvent.Disabled, awaitItem())
            assertFalse(nfc.isReading)

            nfc.turn(on = true, broadcast = true)

            assertEquals(CardReaderEvent.Ready, awaitItem())
            assertTrue(nfc.isReading)
        }
    }

    @Test
    fun `turning nfc off while waiting for a card is reported`() = runTest {
        nfc.turn(on = true)
        reader.events().test {
            assertEquals(CardReaderEvent.Ready, awaitItem())

            nfc.turn(on = false, broadcast = true)

            assertEquals(CardReaderEvent.Disabled, awaitItem())
        }
    }

    @Test
    fun `a phone without nfc says so`() = runTest {
        nfc.removeHardware()
        reader.events().test { assertEquals(CardReaderEvent.Unavailable, awaitItem()) }
    }

    @Test
    fun `it reads only while collected`() = runTest {
        nfc.turn(on = true)
        assertFalse(nfc.isReading)
        reader.events().test {
            awaitItem()
            assertTrue(nfc.isReading)
        }
        assertFalse(nfc.isReading)
    }
}
