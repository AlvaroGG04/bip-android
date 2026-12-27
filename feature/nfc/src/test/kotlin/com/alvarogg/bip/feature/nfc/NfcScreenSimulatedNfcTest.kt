package com.alvarogg.bip.feature.nfc

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import com.alvarogg.bip.core.designsystem.theme.BipTheme
import com.alvarogg.bip.feature.nfc.reader.RealIsoDep
import com.alvarogg.bip.feature.nfc.reader.RealTagTechnology
import com.alvarogg.bip.feature.nfc.reader.SimulatedNfc
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Screen, ViewModel and real reader together, on a simulated NFC adapter. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], shadows = [RealIsoDep::class, RealTagTechnology::class])
class NfcScreenSimulatedNfcTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val nfc = SimulatedNfc()
    private var isScreenOpen by mutableStateOf(true)

    @Test
    fun `it reads only with the screen in front`() {
        nfc.turn(on = true)
        show()
        rule.runOnIdle { assertTrue(nfc.isReading) }

        rule.activityRule.scenario.moveToState(Lifecycle.State.STARTED) // e.g. a dialog of the system on top
        assertFalse(nfc.isReading)

        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.runOnIdle { assertTrue(nfc.isReading) }

        rule.runOnIdle { isScreenOpen = false } // back to the tab under it
        rule.runOnIdle { assertFalse(nfc.isReading) }
    }

    @Test
    fun `a card held to the phone is shown, and one taken away explained`() {
        nfc.turn(on = true)
        show()
        assertText(R.string.feature_nfc_ready_title)

        rule.runOnIdle { nfc.hold(nfc.isoDepCard()) }
        assertText(R.string.feature_nfc_read_title)
        rule.onNodeWithText("04:A2:3B:1C", substring = true).assertIsDisplayed()

        rule.runOnIdle { nfc.hold(nfc.isoDepCard(isGone = true)) }
        assertText(R.string.feature_nfc_lost_title)
    }

    @Test
    fun `turning nfc on in the settings starts reading`() {
        nfc.turn(on = false)
        show()
        assertText(R.string.feature_nfc_disabled_title)

        rule.runOnIdle { nfc.turn(on = true, broadcast = true) }

        assertText(R.string.feature_nfc_ready_title)
    }

    @Test
    fun `a phone without nfc says so`() {
        nfc.removeHardware()
        show()
        assertText(R.string.feature_nfc_unavailable_title)
    }

    private fun show() {
        val viewModel = NfcViewModel(FakeCardScansRepository())
        rule.setContent {
            BipTheme { if (isScreenOpen) NfcScreen(onBack = {}, viewModel = viewModel) }
        }
    }

    private fun assertText(id: Int) {
        rule.onNodeWithText(rule.activity.getString(id)).assertIsDisplayed()
    }
}
