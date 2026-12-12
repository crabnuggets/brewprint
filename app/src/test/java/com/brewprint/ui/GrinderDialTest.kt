package com.brewprint.ui

import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.brewprint.data.Appearance
import com.brewprint.data.DialFinish
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w411dp-h891dp")
class GrinderDialTest {
    @get:Rule val compose = createComposeRule()

    private fun adjust(label: String, changed: Boolean) {
        val action = compose.onNode(hasContentDescription("Grinder adjustment wheel", substring = true))
            .fetchSemanticsNode().config[SemanticsActions.CustomActions].single { it.label == label }
        compose.runOnIdle { assertEquals(changed, action.action()) }
    }

    @Test fun `one drag event advances every crossed detent`() {
        val settings = mutableListOf<Int>()
        compose.setContent {
            BrewprintTheme(Appearance.LIGHT) {
                GrinderDial(24, 24, DialFinish.METAL, { it?.let(settings::add) }, {}, {})
            }
        }
        compose.onNode(hasContentDescription("Grinder adjustment wheel", substring = true)).performTouchInput {
            down(Offset(1f, height / 2f))
            moveTo(Offset(1f, height * .4f), delayMillis = 16)
            moveTo(Offset(width * .4f, height * .1f), delayMillis = 16)
            up()
        }
        compose.runOnIdle {
            assertTrue("The gesture should cross several detents", settings.size > 1)
            settings.zipWithNext().forEach { (before, after) -> assertEquals(1, kotlin.math.abs(after - before)) }
            assertEquals(settings.size, kotlin.math.abs(settings.last() - 24))
        }
    }

    @Test fun `direct entry accepts both endpoints and rejects non whole or out of range values`() {
        val settings = mutableListOf<Int?>()
        compose.setContent {
            BrewprintTheme(Appearance.LIGHT) {
                GrinderDial(24, 24, DialFinish.METAL, settings::add, {}, {})
            }
        }
        // The number beside the wheel is the only place to type: no text field shows until it is tapped.
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
        compose.onNodeWithText("Enter value, ticks").assertDoesNotExist()
        compose.onNode(hasClickAction() and hasText("24") and hasText("ticks")).performClick()
        val field = compose.onNode(hasSetTextAction())
        field.assertIsFocused().assertTextEquals("24")
        compose.onNodeWithText("0\u2013200").assertExists()
        for (invalid in listOf("-1", "201", "24.0", "24.5", "1e1", "abc", "")) {
            field.performTextReplacement(invalid)
            field.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error))
            // An invalid entry never reaches the brew, so it keeps its last valid setting.
            compose.runOnIdle { assertTrue(settings.isEmpty()) }
        }
        for (valid in listOf(0, 200)) {
            field.performTextReplacement(valid.toString())
            field.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error).not())
            compose.runOnIdle { assertEquals(valid, settings.last()) }
        }
        field.performTextReplacement("")
        field.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error))
        compose.onNodeWithText("Enter whole ticks from 0 to 200. This brew uses 200 ticks.").assertExists()
        compose.onNodeWithText("0\u2013200").assertDoesNotExist()
        compose.runOnIdle { assertEquals(200, settings.last()) }
        // Done ends typing and shows the brew's last valid setting again.
        field.performImeAction()
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
        compose.onNode(hasClickAction() and hasText("200") and hasText("ticks")).assertExists()
        compose.onNodeWithText("0\u2013200").assertExists()
        compose.runOnIdle { assertEquals(200, settings.last()) }
    }

    @Test fun `turning the wheel ends typing and replaces the typed number`() {
        var setting by mutableStateOf<Int?>(24)
        compose.setContent {
            BrewprintTheme(Appearance.LIGHT) {
                GrinderDial(setting, 24, DialFinish.METAL, { setting = it }, {}, {})
            }
        }
        compose.onNode(hasClickAction() and hasText("24") and hasText("ticks")).performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("240")
        adjust("Increase grind setting", changed = true)
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
        compose.onNode(hasClickAction() and hasText("25") and hasText("ticks")).assertExists()
        compose.runOnIdle { assertEquals(25, setting) }
        // At the end of the range the wheel cannot change the setting, but it still ends typing.
        compose.runOnIdle { setting = 200 }
        compose.onNode(hasClickAction() and hasText("200") and hasText("ticks")).performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("201")
        adjust("Increase grind setting", changed = false)
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
        compose.onNode(hasClickAction() and hasText("200") and hasText("ticks")).assertExists()
    }

    @Test fun `a setting not chosen yet starts empty without an error`() {
        compose.setContent {
            BrewprintTheme(Appearance.LIGHT) {
                GrinderDial(null, null, DialFinish.METAL, {}, {}, {})
            }
        }
        compose.onNode(hasClickAction() and hasText("\u2014") and hasText("ticks")).performClick()
        compose.onNode(hasSetTextAction()).assertTextEquals("").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error).not())
        compose.onNodeWithText("0\u2013200").assertExists()
    }

    @Test fun `wheel exposes accessible adjustments without visible increase decrease buttons`() {
        val settings = mutableListOf<Int>()
        compose.setContent {
            BrewprintTheme(Appearance.DARK) {
                GrinderDial(24, 24, DialFinish.METAL, { it?.let(settings::add) }, {}, {})
            }
        }
        compose.onNodeWithText("+").assertDoesNotExist()
        compose.onNodeWithText("-").assertDoesNotExist()
        compose.onNodeWithText("\u2212").assertDoesNotExist()
        compose.onNodeWithText("Increase").assertDoesNotExist()
        compose.onNodeWithText("Decrease").assertDoesNotExist()
        compose.onNodeWithContentDescription("Increase grind setting").assertDoesNotExist()
        compose.onNodeWithContentDescription("Decrease grind setting").assertDoesNotExist()
        val wheel = compose.onNode(hasContentDescription("Grinder adjustment wheel", substring = true))
        val range = wheel.fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]
        assertEquals(0f..200f, range.range)
        assertEquals(199, range.steps)
        adjust("Increase grind setting", true)
        wheel.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "25 ticks"))
        adjust("Decrease grind setting", true)
        compose.runOnIdle { assertEquals(listOf(25, 24), settings) }
        wheel.performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(200f)) }
        adjust("Increase grind setting", false)
        wheel.performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(!it(201f)) }
        wheel.performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(0f)) }
        adjust("Decrease grind setting", false)
        wheel.performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(!it(-1f)) }
        wheel.performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(!it(Float.NaN)) }
        compose.runOnIdle { assertEquals(listOf(25, 24, 200, 0), settings) }
    }

    @Test fun `wheel drag stops at upper bound without extra value events`() {
        val settings = mutableListOf<Int>()
        compose.setContent {
            BrewprintTheme(Appearance.LIGHT) {
                GrinderDial(199, 24, DialFinish.METAL, { it?.let(settings::add) }, {}, {})
            }
        }
        val wheel = compose.onNode(hasContentDescription("Grinder adjustment wheel", substring = true))
        repeat(2) {
            wheel.performTouchInput {
                down(Offset(1f, height / 2f))
                moveTo(Offset(1f, height * .4f), delayMillis = 16)
                moveTo(Offset(width * .4f, height * .1f), delayMillis = 16)
                up()
            }
        }
        compose.runOnIdle { assertEquals(listOf(200), settings) }
    }

    @Test fun `unchanged wheel bound emits neither value nor haptic`() {
        val settings = mutableListOf<Int?>()
        lateinit var view: View
        compose.setContent {
            view = LocalView.current
            BrewprintTheme(Appearance.LIGHT) {
                GrinderDial(200, 24, DialFinish.METAL, settings::add, {}, {})
            }
        }
        val before = shadowOf(view).lastHapticFeedbackPerformed()
        val wheel = compose.onNode(hasContentDescription("Grinder adjustment wheel", substring = true))
        wheel.performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(!it(200f)) }
        adjust("Increase grind setting", false)
        wheel.performTouchInput {
            down(Offset(1f, height / 2f))
            moveTo(Offset(1f, height * .4f), delayMillis = 16)
            moveTo(Offset(width * .4f, height * .1f), delayMillis = 16)
            up()
        }
        compose.runOnIdle {
            assertTrue(settings.isEmpty())
            assertEquals(before, shadowOf(view).lastHapticFeedbackPerformed())
        }
    }
}
