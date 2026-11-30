package com.brewprint.ui

import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.brewprint.data.*
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScaleScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val temporary = TemporaryFolder()
    private val screenshots = File(System.getProperty("user.home"), ".cache/brewprint-android/scale-screen/screenshots")
    private lateinit var repository: BrewRepository
    private var live by mutableStateOf(ScaleLive(connected = true, grams = 18.4, steady = true))
    private var tares = 0
    private val recipe = Recipe(name = "Three pours", dose = 15.0, pulses = listOf(Pulse(water = 240.0, pourSeconds = 40)))

    private fun open(paired: Boolean = true, appearance: Appearance = Appearance.LIGHT, theme: Theme = Theme.MONOCHROME, draft: (BrewDraft) -> BrewDraft = { it }, brewing: Boolean = false) {
        val directory = temporary.newFolder("data")
        repository = BrewRepository(object : ContextWrapper(RuntimeEnvironment.getApplication()) {
            override fun getFilesDir(): File = directory
        })
        val beans = Beans(name = "Ethiopia", roaster = "Sample")
        repository.upsertBeans(beans).getOrThrow()
        repository.upsertGrinder(Grinder(name = "Hand grinder", lastSetting = 24)).getOrThrow()
        repository.upsertRecipe(recipe).getOrThrow()
        if (paired) repository.pairScale(PairedScale("AA:BB:CC:DD:EE:FF", "TIMEMORE Dot")).getOrThrow()
        if (brewing) repository.updateDraft(draft(repository.startDraft().getOrThrow().copy(beans = beans, recipe = recipe, stage = DraftStage.SHEET))).getOrThrow()
        compose.setContent {
            val state by repository.state.collectAsState()
            CompositionLocalProvider(LocalScale provides ScaleUi(live) { tares++ }) {
                BrewprintTheme(appearance, theme) { BrewprintApp(state, repository) }
            }
        }
    }

    private fun capture(name: String) {
        screenshots.mkdirs()
        val bitmap = compose.runOnIdle {
            val view = compose.activity.window.decorView
            android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888).also { view.draw(android.graphics.Canvas(it)) }
        }
        File(screenshots, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }

    private fun shows(text: String) = compose.onNodeWithText(text).assertIsDisplayed()

    @Test fun `the scale weighs and tares without a brew`() {
        open()
        capture("home-on")
        compose.onNodeWithContentDescription("Scale, TIMEMORE Dot, 18.4 grams").assertHasClickAction().performClick()
        compose.onNodeWithContentDescription("On scale, 18.4 grams").assertIsDisplayed()
        capture("scale-live")
        // "Tare" can be used again and again; nothing is saved and no brew begins.
        compose.onNodeWithText("Tare").performClick()
        live = ScaleLive(connected = true, grams = 18.4, steady = true, taring = true)
        shows("Taring")
        compose.onNodeWithText("Tare").assertIsNotEnabled()
        capture("scale-taring")
        live = ScaleLive(connected = true, grams = 0.0, steady = true)
        compose.onNodeWithContentDescription("On scale, 0.0 grams").assertIsDisplayed()
        compose.onNodeWithText("Tare").performClick()
        assertEquals(2, tares)
        live = ScaleLive(connected = true, grams = 18.4, steady = true, tareFailed = true)
        shows("The scale didn't tare")
        compose.onNodeWithText("Tare").assertIsEnabled()
        capture("scale-tare-failed")
        assertNull(repository.state.value.draft)
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithContentDescription("Scale, TIMEMORE Dot, 18.4 grams").assertIsDisplayed()
    }

    @Test fun `a scale that is off or silent offers no tare`() {
        live = ScaleLive(connected = false)
        open()
        capture("home-off")
        compose.onNodeWithContentDescription("Scale, TIMEMORE Dot, off").performClick()
        shows("Turn the scale on")
        shows("It connects by itself.")
        compose.onNodeWithContentDescription("TIMEMORE Dot, not connected").assertIsDisplayed()
        compose.onNodeWithText("Tare").assertIsNotEnabled()
        capture("scale-off")
        live = ScaleLive(connected = true, grams = null, silent = true)
        shows("No scale reading")
        compose.onNodeWithText("Tare").assertIsNotEnabled()
        capture("scale-no-reading")
    }

    @Test fun `a brew using the scale is offered instead of a tare`() {
        live = ScaleLive(connected = true, grams = 152.6, steady = true)
        open(brewing = true, draft = { it.copy(scale = ScaleData(), scaleStep = ScaleStep.ARMED) })
        compose.onNodeWithContentDescription("Scale, TIMEMORE Dot, 152.6 grams").performClick()
        shows("Brew in progress")
        shows("No tare here, so the brew's targets stay right.")
        compose.onNodeWithText("Tare").assertDoesNotExist()
        capture("scale-brewing")
        compose.onNodeWithText("Resume brew").performClick()
        shows("Brew sheet")
        assertEquals(0, tares)
    }

    @Test fun `a brew that has not touched the scale leaves the tare`() {
        open(brewing = true)
        compose.onNodeWithContentDescription("Scale, TIMEMORE Dot, 18.4 grams").performScrollTo().performClick()
        compose.onNodeWithText("Tare").assertIsEnabled()
    }

    @Test fun `without a paired scale Brew has no scale line`() {
        open(paired = false)
        compose.onAllNodes(hasContentDescription("Scale,", substring = true)).assertCountEquals(0)
    }

    @Test fun `nearby devices blocked by Android offers its settings`() {
        compose.setContent {
            BrewprintTheme(Appearance.LIGHT) { ScaleScreen(PairedScale("AA:BB:CC:DD:EE:FF", "TIMEMORE Dot"), ScaleLive(connected = false), brewing = false, onTare = {}, onResumeBrew = {}, allowedCheck = { false }) {} }
        }
        shows("Blocked by Android")
        shows("Open Android settings")
        compose.onNodeWithText("Tare").assertDoesNotExist()
        capture("scale-blocked")
    }

    @Test fun `the scale screen in dark appearance`() {
        open(appearance = Appearance.DARK)
        capture("home-on-dark")
        compose.onNodeWithContentDescription("Scale, TIMEMORE Dot, 18.4 grams").performClick()
        compose.onNodeWithContentDescription("On scale, 18.4 grams").assertIsDisplayed()
        capture("scale-live-dark")
    }

    @Test fun `the scale screen in the blueprint`() {
        open(theme = Theme.BLUEPRINT)
        compose.onNodeWithContentDescription("Scale, TIMEMORE Dot, 18.4 grams").performClick()
        compose.onNodeWithContentDescription("On scale, 18.4 grams").assertIsDisplayed()
        capture("scale-live-blueprint")
    }

    @Test fun `resuming a brew from the scale screen keeps the screen on`() {
        open(brewing = true, draft = { it.copy(scale = ScaleData(), scaleStep = ScaleStep.ARMED) })
        live = ScaleLive(connected = true, grams = 0.0, steady = true, zeroed = true)
        compose.onNodeWithContentDescription("Scale, TIMEMORE Dot, 0.0 grams").performScrollTo().performClick()
        compose.onNodeWithText("Resume brew").performClick()
        shows("Waiting for the first pour")
        // The armed sheet holds the screen on, and the scale screen leaving does not let go of it.
        compose.runOnIdle { assert(compose.activity.window.decorView.findViewById<android.view.View>(android.R.id.content).let { content -> generateSequence(content) { (it as? android.view.ViewGroup)?.getChildAt(0) }.any { it.keepScreenOn } }) }
    }

    @Config(qualifiers = "w320dp-h640dp-xxhdpi")
    @Test fun `a long reading fits a small phone at the largest text`() {
        RuntimeEnvironment.setFontScale(2f)
        live = ScaleLive(connected = true, grams = 1952.6, steady = true)
        open()
        compose.onNodeWithContentDescription("Scale, TIMEMORE Dot, 1952.6 grams").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        // The digits and the unit sit on one line inside the screen, with room to spare on both sides.
        val reading = compose.onNodeWithContentDescription("On scale, 1952.6 grams").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val screen = compose.onRoot().fetchSemanticsNode().boundsInRoot
        assert(reading.left > 0f && reading.right < screen.right && reading.width < screen.width * .9f) { "$reading in $screen" }
        compose.onNodeWithText("Tare").assertIsDisplayed()
        capture("scale-small-largest")
    }

    private fun tab(name: String) = compose.onNode(hasText(name) and isSelectable())

    @Test fun `the scale pill shows the reading on other screens and opens the scale`() {
        open()
        // Brew has its scale card, so it has no pill.
        compose.onAllNodesWithContentDescription("Scale, 18.4 grams").assertCountEquals(0)
        tab("History").performClick()
        compose.onNodeWithContentDescription("Scale, 18.4 grams").assertIsDisplayed().assertHasClickAction()
        capture("pill-history")
        live = ScaleLive(connected = true, grams = 152.6, steady = true)
        compose.onNodeWithContentDescription("Scale, 152.6 grams").performClick()
        compose.onNodeWithContentDescription("On scale, 152.6 grams").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        tab("History").assertIsSelected()
        compose.onNodeWithContentDescription("Scale, 152.6 grams").assertIsDisplayed()
    }

    @Test fun `closing the scale returns to the recipe it was opened from`() {
        open()
        compose.openLibrarySection("recipes")
        compose.onNodeWithText("Three pours").performClick()
        // A short name stays on the row beside the pill.
        val pill = compose.onNodeWithContentDescription("Scale, 18.4 grams").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val title = compose.onNode(hasText("Three pours") and isHeading()).fetchSemanticsNode().boundsInRoot
        assert(title.top < pill.bottom) { "$title below $pill" }
        capture("pill-recipe")
        compose.onNodeWithContentDescription("Scale, 18.4 grams").performClick()
        compose.onNodeWithText("Tare").performClick()
        assertEquals(1, tares)
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithContentDescription("Edit recipe").assertIsDisplayed()
        compose.onNode(hasText("Three pours") and isHeading()).assertIsDisplayed()
    }

    @Test fun `opening the scale from an editor lets go of the keyboard`() {
        open()
        compose.openLibrarySection("recipes")
        compose.onNodeWithText("Add recipe").performClick()
        compose.onAllNodes(hasSetTextAction())[0].performClick().assertIsFocused()
        compose.onNodeWithContentDescription("Scale, 18.4 grams").performClick()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onAllNodes(isFocused()).assertCountEquals(0)
    }

    @Config(qualifiers = "w360dp-h740dp-xxhdpi")
    @Test fun `a text action at large text leaves the pill clear of Back`() {
        RuntimeEnvironment.setFontScale(2f)
        open()
        compose.openLibrarySection("recipes")
        val back = compose.onNodeWithContentDescription("Back").fetchSemanticsNode().boundsInRoot
        val pill = compose.onNodeWithContentDescription("Scale, 18.4 grams").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assert(pill.left >= back.right) { "$pill over $back" }
        capture("pill-add-action-large-text")
    }

    @Test fun `the pill never crosses the header actions as the header slides away and back`() {
        open()
        repository.upsertRecipe(Recipe(name = "Ten pulses", dose = 15.0, pulses = List(10) { Pulse(water = 24.0, pourSeconds = 5, waitSeconds = if (it < 9) 10 else 0) })).getOrThrow()
        compose.openLibrarySection("recipes")
        compose.onNodeWithText("Ten pulses").performScrollTo().performClick()
        compose.waitForIdle()
        val pill = compose.onNodeWithContentDescription("Scale, 18.4 grams")
        val edit = compose.onNodeWithContentDescription("Edit recipe")
        val start = pill.fetchSemanticsNode().boundsInRoot
        val corner = compose.onRoot().fetchSemanticsNode().boundsInRoot.right - with(compose.density) { 16.dp.toPx() }
        // A short swipe with the clock held, so every frame of the slide is checked, not only its end.
        fun slide(gesture: androidx.compose.ui.test.TouchInjectionScope.() -> Unit) {
            compose.mainClock.autoAdvance = false
            compose.onRoot().performTouchInput(gesture)
            var between = 0
            repeat(30) {
                compose.mainClock.advanceTimeByFrame()
                val now = pill.fetchSemanticsNode().boundsInRoot
                val action = edit.fetchSemanticsNode().boundsInRoot
                if (now.left > start.left + 1f && now.right < corner - 1f) between++
                assert(!now.overlaps(action)) { "The pill at $now crosses Edit at $action" }
            }
            assert(between > 0) { "No frame caught the pill on its way" }
            compose.mainClock.autoAdvance = true
            compose.waitForIdle()
        }
        slide { swipeUp(startY = bottom * .8f, endY = bottom * .3f, durationMillis = 32L) }
        assertEquals(corner, pill.fetchSemanticsNode().boundsInRoot.right, 1f)
        slide { swipeDown(startY = bottom * .3f, endY = bottom * .5f, durationMillis = 32L) }
        assertEquals(start, pill.fetchSemanticsNode().boundsInRoot)
    }

    @Test fun `the pill says when the scale is off`() {
        live = ScaleLive(connected = false)
        open()
        tab("Settings").performClick()
        compose.onNodeWithContentDescription("Scale, off").assertIsDisplayed()
        live = ScaleLive(connected = true, grams = null, silent = true)
        compose.onNodeWithContentDescription("Scale, no reading").assertIsDisplayed()
        capture("pill-no-reading")
    }

    @Test fun `without a paired scale no screen has the pill`() {
        open(paired = false)
        for (destination in listOf("History", "Library", "Settings")) {
            tab(destination).performClick()
            compose.onAllNodes(hasContentDescription("Scale,", substring = true)).assertCountEquals(0)
        }
    }

    @Config(qualifiers = "w360dp-h740dp-xxhdpi")
    @Test fun `a long recipe name moves below the pill instead of squeezing beside it`() {
        open()
        val name = "Gesha washed, two pours"
        repository.upsertRecipe(Recipe(name = name, dose = 15.0, pulses = listOf(Pulse(water = 225.0, pourSeconds = 40)))).getOrThrow()
        compose.openLibrarySection("recipes")
        compose.onNodeWithText(name).performScrollTo().performClick()
        val pill = compose.onNodeWithContentDescription("Scale, 18.4 grams").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val title = compose.onNode(hasText(name) and isHeading()).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        // Beneath the row, on one line at full width.
        assert(title.top >= pill.bottom) { "$title beside $pill" }
        assert(title.height < pill.height) { "$title wraps" }
        capture("pill-long-name-360")
    }
}
