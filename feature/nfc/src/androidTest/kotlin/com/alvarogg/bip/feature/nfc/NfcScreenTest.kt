package com.alvarogg.bip.feature.nfc

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarogg.bip.core.designsystem.theme.BipTheme
import com.alvarogg.bip.core.model.CardReading
import com.alvarogg.bip.feature.nfc.reader.CardReaderEvent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The real screen and ViewModel with a fake reader: emulators have no NFC. */
@RunWith(AndroidJUnit4::class)
class NfcScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val reader = FakeCardReader()
    private val card = CardReading(listOf("IsoDep", "NfcA"), uid = "04:11:22:33", historicalBytes = "AA:BB")

    @Test
    fun showsTheCardInFull_andTheHistoryWithoutItsUid() {
        show(reader)
        assertText(R.string.feature_nfc_ready_title)

        rule.runOnIdle { reader.send(CardReaderEvent.CardRead(card)) }

        assertText(R.string.feature_nfc_read_title)
        rule.onNodeWithText("04:11:22:33", substring = true).assertIsDisplayed() // one node: not in the history
        rule.onNodeWithText("AA:BB", substring = true).assertIsDisplayed()
        assertText(R.string.feature_nfc_history_title)
    }

    @Test
    fun clearsTheHistoryAfterConfirming() {
        show(reader)
        rule.runOnIdle { reader.send(CardReaderEvent.CardRead(card)) }

        rule.onNodeWithText(text(R.string.feature_nfc_history_clear)).performClick()
        rule.onNodeWithText(text(R.string.feature_nfc_clear_confirm)).performClick()

        rule.onNodeWithText(text(R.string.feature_nfc_history_title)).assertDoesNotExist()
    }

    @Test
    fun explainsACardTakenAwayTooSoon() {
        show(reader)

        rule.runOnIdle { reader.send(CardReaderEvent.CardLost) }

        assertText(R.string.feature_nfc_lost_title)
    }

    @Test
    fun offersTheSettingsWhenNfcIsOff() {
        show(FakeCardReader(CardReaderEvent.Disabled))

        assertText(R.string.feature_nfc_disabled_title)
        assertText(R.string.feature_nfc_disabled_action)
    }

    @Test
    fun theReaderIsOffWhenTheScreenIsNotInFront() {
        show(reader)
        rule.runOnIdle { assertTrue(reader.isOn) }

        rule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        rule.runOnIdle { assertFalse(reader.isOn) }

        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.runOnIdle { assertTrue(reader.isOn) }
    }

    private fun show(reader: FakeCardReader) {
        val viewModel = NfcViewModel(FakeCardScansRepository())
        rule.setContent {
            BipTheme { NfcScreen(onBack = {}, viewModel = viewModel, createReader = { reader }) }
        }
    }

    private fun assertText(id: Int) {
        rule.onNodeWithText(text(id)).assertIsDisplayed()
    }

    private fun text(id: Int) = rule.activity.getString(id)
}
