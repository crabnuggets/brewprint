package com.brewprint.ui

import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.brewprint.data.*
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The scale record's plan as brewed, and comparing a brew with another brew of its recipe. Screenshots for review are
 * saved under ~/.cache/brewprint-android/pour-curve.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PourCurveJourneyTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val temporary = TemporaryFolder()
    private val directory = File(System.getProperty("user.home"), ".cache/brewprint-android/pour-curve/screenshots")
    private val now = 1_800_000_000_000L
    private val day = 86_400_000L
    private lateinit var repository: BrewRepository

    // The owner's ten-pulse brew: 30 g a pulse, pulses 6 to 10 started late.
    private val recipe = Recipe(name = "Ten-pulse", dose = 20.0, pulses = listOf(Pulse("Bloom", 30.0, 5, 25)) +
        List(8) { Pulse(water = 30.0, pourSeconds = 5, waitSeconds = 10) } + Pulse(water = 30.0, pourSeconds = 5))
    private val other = Recipe(name = "Three-pulse", dose = 15.0, pulses = listOf(Pulse("Bloom", 45.0, 10, 30), Pulse(water = 105.0, pourSeconds = 15, waitSeconds = 20), Pulse(water = 90.0, pourSeconds = 15)))
    private val late = listOf(0, 30, 45, 60, 75, 99, 128, 159, 186, 216)
    private val onTime = recipe.schedule().map { it.startSeconds }
    private val ethiopia = Beans(name = "Ethiopia natural", roaster = "Sample Roaster")
    private val kii = Beans(name = "Kii", roaster = "Sample Roaster")
    private val grinder = Grinder(name = "Comandante C40", lastSetting = 24)

    /** One reading a second: water rises over 8 s, a little slower than each 5 s pour planned, to [reached], and holds until the next. */
    private fun curve(starts: List<Int>, reached: List<Double>, seconds: Int) = (0..seconds).map { second ->
        val index = starts.indexOfLast { it <= second }
        val from = if (index == 0) 0.0 else reached[index - 1]
        from + (reached[index] - from) * minOf(1.0, (second - starts[index]) / 8.0)
    }

    private fun BrewRepository.brew(at: Long, beans: Beans, setting: Int, brewed: Recipe = recipe, recipeId: String = recipe.id, starts: List<Int>? = null, reached: List<Double> = emptyList(), total: Int = 0, impression: String = ""): BrewRecord {
        val draft = startDraft().getOrThrow().copy(beans = beans, grinder = grinder, setting = setting, recipe = recipe, startedAt = at)
        updateDraft(draft).getOrThrow()
        val saved = saveBrew(draft.id).getOrThrow()
        val record = saved.copy(recipe = brewed.copy(id = recipeId), journal = Journal(impression = impression),
            timing = starts?.let { BrewTiming(totalSeconds = total, pulseStarts = it) },
            scale = starts?.let { ScaleData(weighedDose = brewed.dose, water = reached.last(), reached = reached, curve = curve(it, reached, total)) })
        updateBrew(record).getOrThrow()
        return record
    }

    private val reached = listOf(30.8, 61.2, 91.0, 121.1, 151.6, 182.0, 211.7, 242.3, 272.9, 304.2)
    private lateinit var latest: BrewRecord
    private lateinit var kiiBrew: BrewRecord

    /** This brew, an earlier one in Kii, one with longer waits, an older one, a later one, and two that can't be compared. */
    private fun seedBrews(withOthers: Boolean = true) {
        latest = repository.brew(now - 3_600_000, ethiopia, 24, starts = late, reached = reached, total = 270, impression = "Bright and sweet.")
        if (!withOthers) return
        kiiBrew = repository.brew(now - 40 * day, kii, 25, starts = onTime, reached = listOf(30.2, 60.4, 90.6, 120.5, 150.8, 180.6, 210.9, 240.7, 270.6, 300.8), total = 250, impression = "Round and sweet. Keep this.")
        val slower = recipe.copy(pulses = recipe.pulses.mapIndexed { index, pulse -> if (index in 1..8) pulse.copy(waitSeconds = 15) else pulse })
        repository.brew(now - 42 * day, ethiopia, 23, brewed = slower, starts = slower.schedule().map { it.startSeconds }, reached = listOf(30.0, 60.0, 90.0, 120.0, 150.0, 180.0, 210.0, 240.0, 270.0, 299.6), total = 260, impression = "Stronger, a bit heavy.")
        repository.brew(now - 50 * day, kii, 25, starts = onTime, reached = reached.map { it - 1 }, total = 255, impression = "A little thin; go finer.")
        repository.brew(now + 2 * day, ethiopia, 24, starts = onTime, reached = reached, total = 262, impression = "Brighter; keep 24.")
        // No scale, and another recipe: neither is offered.
        repository.brew(now - 2 * day, ethiopia, 24, starts = null)
        repository.upsertRecipe(other).getOrThrow()
        repository.brew(now - 3 * day, ethiopia, 24, brewed = other, recipeId = other.id, starts = other.schedule().map { it.startSeconds }, reached = listOf(45.0, 150.0, 240.0), total = 150)
    }

    private var theme by androidx.compose.runtime.mutableStateOf(Theme.MONOCHROME)
    private var appearance by androidx.compose.runtime.mutableStateOf(Appearance.LIGHT)

    private fun open(withOthers: Boolean = true) {
        val data = temporary.newFolder("data")
        repository = BrewRepository(object : ContextWrapper(RuntimeEnvironment.getApplication()) {
            override fun getFilesDir(): File = data
        })
        repository.upsertBeans(ethiopia).getOrThrow()
        repository.upsertBeans(kii).getOrThrow()
        repository.upsertGrinder(grinder).getOrThrow()
        repository.upsertRecipe(recipe).getOrThrow()
        seedBrews(withOthers)
        compose.setContent {
            val state by repository.state.collectAsState()
            CompositionLocalProvider(LocalClock provides { now }, LocalScale provides ScaleUi(ScaleLive())) {
                BrewprintTheme(appearance, theme) { BrewprintApp(state, repository) }
            }
        }
        compose.onNodeWithText("History").performClick()
        compose.onNode(hasText("Bright and sweet.")).performClick()
    }

    private fun tap(text: String) = (if (compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()) compose.onNodeWithContentDescription(text) else compose.onNodeWithText(text)).apply { if (!isDisplayed()) performScrollTo() }.performClick()

    private fun capture(name: String) {
        val bitmap = compose.runOnIdle {
            val view = compose.activity.window.decorView
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
        }
        directory.mkdirs()
        File(directory, "$name.png").outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        bitmap.recycle()
    }

    private fun at(brew: BrewRecord, pattern: String) = Instant.ofEpochMilli(brew.startedAt).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern(pattern))
    private val chart get() = compose.onNode(hasContentDescription("Water over brew time", substring = true))
    private fun description() = chart.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.ContentDescription].single()

    @Test fun `a record whose recipe has no other scale brew offers no Compare`() {
        open(withOthers = false)
        chart.performScrollTo()
        compose.onNodeWithContentDescription("Compare with another brew").assertDoesNotExist()
        assertTrue(description().startsWith("Water over brew time against the plan as brewed. Ended at 304.2 grams, planned 300 grams. Pulses started up to 1 minute 6 seconds late."))
    }

    @Test fun `Compare draws the latest earlier brew, which Change and Stop comparing replace and remove`() {
        open()
        tap("Compare with another brew")
        val named = "Compared with the ${at(kiiBrew, "d MMM uuuu")} brew at ${at(kiiBrew, "HH:mm")}, Kii, water 300.8 grams, 4 minutes 10 seconds"
        compose.onNodeWithContentDescription(named).assertExists()
        assertTrue(description(), description().endsWith("Compared with the ${at(kiiBrew, "d MMM uuuu")} brew, which ended at 300.8 grams and took 4 minutes 10 seconds."))
        compose.onNodeWithText("Compared brew used a different plan.").assertDoesNotExist()
        compose.onNodeWithText("Compared").assertDoesNotExist() // the legend is hidden from screen readers; the chart says it
        compose.onNodeWithContentDescription("Stop comparing").assertHasClickAction()
        chart.performScrollTo()
        compose.onNodeWithContentDescription(named).performScrollTo()
        capture("record-compare-light")
        compose.runOnIdle { appearance = Appearance.DARK }
        capture("record-compare-dark")
        compose.runOnIdle { theme = Theme.BLUEPRINT; appearance = Appearance.LIGHT }
        capture("record-compare-blueprint-light")
        compose.runOnIdle { appearance = Appearance.DARK }
        capture("record-compare-blueprint-dark")
        compose.runOnIdle { theme = Theme.MONOCHROME; appearance = Appearance.LIGHT }

        // "Compare with" lists this recipe's other scale brews, newest first, with the compared one selected.
        tap("Change comparison")
        compose.onNodeWithText("Compare with").assertExists()
        compose.onNodeWithText("Other scale brews with this recipe").assertExists()
        val rows = compose.onAllNodes(isSelectable()).fetchSemanticsNodes().map { node -> node.config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString(" | ") }
        assertEquals(4, rows.size)
        assertTrue(rows.toString(), rows[0].contains("Brighter; keep 24."))
        assertTrue(rows.toString(), rows[1].contains("Round and sweet. Keep this."))
        assertTrue(rows.toString(), rows[2].contains("23 ticks · Different plan"))
        assertTrue(rows.toString(), rows[3].contains("A little thin; go finer."))
        compose.onNode(isSelectable() and hasText("Round and sweet. Keep this.")).assertIsSelected()
        compose.onNode(isSelectable() and hasText("Brighter; keep 24.")).assertIsNotSelected()
        capture("compare-with-light")

        // A brew made to another plan is drawn, and the record says so.
        compose.onNode(isSelectable() and hasText("Stronger, a bit heavy.")).performClick()
        compose.onNodeWithText("Compared brew used a different plan.").apply { performScrollTo() }.assertExists()
        assertTrue(description(), description().endsWith("which ended at 299.6 grams and took 4 minutes 20 seconds. Compared brew used a different plan."))

        tap("Stop comparing")
        compose.onNodeWithContentDescription("Compare with another brew").assertExists()
        assertFalse(description().contains("Compared"))
    }

    @Test fun `reopening the record starts without a comparison`() {
        open()
        tap("Compare with another brew")
        compose.onNodeWithContentDescription("Stop comparing").assertExists()
        compose.waitForIdle(); compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Your saved brews will appear here.").assertDoesNotExist()
        compose.onNodeWithText("Timing and water").assertDoesNotExist()
        compose.onNode(hasText("Bright and sweet.")).performClick()
        chart.performScrollTo()
        compose.onNodeWithContentDescription("Compare with another brew").assertExists()
        compose.onNodeWithContentDescription("Stop comparing").assertDoesNotExist()
    }

    @Config(qualifiers = "w360dp-h780dp-xxhdpi")
    @Test fun `with large text on a 360 dp phone the comparison wraps and every control can be reached`() {
        RuntimeEnvironment.setFontScale(1.3f)
        open()
        tap("Compare with another brew")
        tap("Change comparison")
        compose.onNode(isSelectable() and hasText("Stronger, a bit heavy.")).performClick()
        compose.onNodeWithText("Compared brew used a different plan.").performScrollTo()
        compose.onNodeWithContentDescription("Change comparison").assertIsDisplayed()
        compose.onNodeWithContentDescription("Stop comparing").assertIsDisplayed()
        capture("record-compare-360-large-text-light")
    }
}
