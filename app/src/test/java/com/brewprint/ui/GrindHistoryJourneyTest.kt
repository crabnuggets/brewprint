package com.brewprint.ui

import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.brewprint.data.*
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A beans' page shows where each grinder's setting landed, bag by bag, and opens the brews behind it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GrindHistoryJourneyTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val temporary = TemporaryFolder()
    private val screenshots = File(System.getProperty("user.home"), ".cache/brewprint-android/grind-history/screenshots")
    private val today = LocalDate.now()
    private val kii = Beans(name = "Kii", roaster = "Tim Wendelboe", origin = "Kenya")
    private val comandante = Grinder(name = "Comandante", lastSetting = 24)
    private val ode = Grinder(name = "Ode", lastSetting = 9)
    private val filter = Recipe(name = "Three-pulse filter", dose = 15.0, pulses = listOf(Pulse(water = 60.0, pourSeconds = 10, waitSeconds = 30), Pulse(water = 180.0, pourSeconds = 30)))
    private val lastRoast = today.minusDays(33)
    private val thisRoast = today.minusDays(12)
    private val last = "Roasted " + lastRoast.format(java.time.format.DateTimeFormatter.ofPattern(if (lastRoast.year == today.year) "d MMM" else "d MMM uuuu"))
    private val now = "Roasted " + thisRoast.format(java.time.format.DateTimeFormatter.ofPattern(if (thisRoast.year == today.year) "d MMM" else "d MMM uuuu"))

    /** Saves the screen with the whole grind section in view, the line after it at the bottom. */
    private fun capture(name: String) {
        compose.onNodeWithText("Kenya").performScrollTo()
        screenshots.mkdirs()
        val bitmap = compose.runOnIdle {
            val view = compose.activity.window.decorView
            android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888).also { view.draw(android.graphics.Canvas(it)) }
        }
        File(screenshots, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }

    private fun back() { compose.waitForIdle(); compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() } }

    /** A brew [day] days off roast with [batch], made at [hour] that day. */
    private fun BrewRepository.brew(batch: BeanBatch, roast: LocalDate, day: Long, setting: Int, grinder: Grinder = comandante, impression: String = "", nextTime: String = "", hour: Int = 8): BrewRecord {
        val draft = startDraftWith(beansId = kii.id, recipeId = filter.id, batchId = batch.id).getOrThrow().copy(grinder = grinder, setting = setting, stage = DraftStage.REVIEW)
        updateDraft(draft).getOrThrow()
        val saved = saveBrew(draft.id).getOrThrow()
        val at = roast.plusDays(day).atTime(hour, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return saved.copy(startedAt = at, journal = Journal(impression = impression, nextTime = nextTime)).also { updateBrew(it).getOrThrow() }
    }

    /** Kii on the Comandante: five brews with the last bag, six with this one, as on the canvas. */
    private fun seeded(theme: Theme = Theme.MONOCHROME, appearance: Appearance = Appearance.LIGHT): BrewRepository {
        val data = temporary.newFolder("data")
        val repository = BrewRepository(object : ContextWrapper(RuntimeEnvironment.getApplication()) { override fun getFilesDir(): File = data })
        repository.setExperiments(Experiments(theme)).getOrThrow()
        repository.setAppearance(appearance).getOrThrow()
        repository.upsertGrinder(comandante).getOrThrow()
        repository.upsertGrinder(ode).getOrThrow()
        repository.upsertRecipe(filter).getOrThrow()
        repository.saveBeans(kii, lastRoast.toString()).getOrThrow()
        val first = repository.state.value.beans.single { it.id == kii.id }.batches.single()
        listOf(4L to 27, 6L to 26, 9L to 26, 13L to 25, 17L to 25).forEach { (day, ticks) -> repository.brew(first, lastRoast, day, ticks, nextTime = if (day == 9L) "Try one tick coarser" else "") }
        val current = repository.addBeanBatch(kii.id, thisRoast.toString()).getOrThrow()
        listOf(3L to 26, 5L to 26, 7L to 25, 10L to 25, 11L to 24, 12L to 24).forEach { (day, ticks) ->
            repository.brew(current, thisRoast, day, ticks, impression = if (day == 10L) "A little thin; go finer." else "", nextTime = if (day == 10L) "Try one tick finer" else "")
        }
        return repository
    }

    private fun open(repository: BrewRepository) {
        compose.setContent {
            val state by repository.state.collectAsState()
            BrewprintTheme(state.appearance, state.experiments.theme) { BrewprintApp(state, repository) }
        }
        compose.openLibrarySection("beans")
        compose.onNodeWithText("Kii").performClick()
    }

    private val chart get() = compose.onNode(hasContentDescription("Grind by days off roast", substring = true))
    private fun stop(day: Int, roasted: String, ticks: Int, nextTime: Boolean = false) =
        compose.onNodeWithContentDescription("$day days off roast, $roasted, $ticks ticks" + if (nextTime) ", Next time" else "")

    @Test fun `the beans' page shows where the grind landed this bag and the last, and a brew in it opens its record`() {
        open(seeded())
        compose.onNodeWithText("Grind").performScrollTo().assertExists()
        compose.onNodeWithContentDescription("Comandante, now 24 ticks, last bag ended at 25 ticks").assertExists()
        compose.onNodeWithText("Try one tick finer").assertExists()
        chart.performScrollTo().assertContentDescriptionEquals("Grind by days off roast, Comandante. $now, 6 brews, 26 to 24 ticks. $last, 5 brews, 27 to 25 ticks.")
        // With one grinder there is nothing to pick, and the rows don't name it.
        compose.onNode(hasText("Comandante") and isSelectable()).assertDoesNotExist()
        compose.onNodeWithText("Today · 24 ticks · 12 days off roast").assertExists()
        capture("grind-light")
        // Each brew is its own stop; selecting one shows its row beneath the chart.
        stop(10, now, 25, nextTime = true).assert(hasClickAction()).performClick()
        stop(10, now, 25, nextTime = true).assertIsSelected()
        compose.onAllNodesWithText("A little thin; go finer.").assertCountEquals(2)
        capture("grind-selected")
        // A tap on the chart selects the brew nearest it.
        chart.performTouchInput { click(androidx.compose.ui.geometry.Offset(4f, height / 2f)) }
        stop(3, now, 26).assertIsSelected()
        stop(10, now, 25, nextTime = true).performClick()
        // The row under the chart opens the brew's record.
        compose.onAllNodesWithText("A little thin; go finer.")[1].performScrollTo().performClick()
        compose.onNodeWithText("Brew record").assertExists()
        back()
        // Back returns to the beans with the same brew selected.
        stop(10, now, 25, nextTime = true).performScrollTo().assertIsSelected()
    }

    @Test fun `two grinders each keep their own history, picked by a segment that can't be cleared`() {
        val repository = seeded()
        val current = repository.state.value.beans.single { it.id == kii.id }.newestBatch!!
        repository.brew(current, thisRoast, 4, 10, ode)
        repository.brew(current, thisRoast, 8, 9, ode)
        repository.brew(current, thisRoast, 12, 9, ode, hour = 9)
        // A brew from before batches has no roast date, so it isn't drawn.
        val undated = repository.brew(current, thisRoast, 1, 11, ode)
        repository.updateBrew(undated.copy(batchId = null, roastDate = null)).getOrThrow()
        open(repository)
        // The rows name the grinder now that the beans used two.
        compose.onNodeWithText("Today, 09:00 · Ode 9 ticks · 12 days off roast").assertExists()
        compose.onNodeWithText("Grind").performScrollTo()
        // Ode was used last, so it is picked first; the summary leaves its name to the segment.
        compose.onNode(hasText("Ode") and isSelectable()).assertIsSelected()
        compose.onNode(hasText("Comandante") and isSelectable()).assertIsNotSelected()
        compose.onNodeWithContentDescription("Now 9 ticks").assertExists()
        chart.assertContentDescriptionEquals("Grind by days off roast, Ode. $now, 3 brews, 10 to 9 ticks.")
        compose.onNodeWithText("1 brew without a roast date isn't shown.").performScrollTo().assertExists()
        // Tapping the picked segment again keeps it picked, with its brew still selected.
        compose.onNode(hasText("Comandante") and isSelectable()).performClick()
        stop(10, now, 25, nextTime = true).performClick()
        compose.onNode(hasText("Comandante") and isSelectable()).performClick()
        compose.onNode(hasText("Comandante") and isSelectable()).assertIsSelected()
        stop(10, now, 25, nextTime = true).assertIsSelected()
        compose.onNodeWithContentDescription("Now 24 ticks, last bag ended at 25 ticks").assertExists()
        chart.assertContentDescriptionEquals("Grind by days off roast, Comandante. $now, 6 brews, 26 to 24 ticks. $last, 5 brews, 27 to 25 ticks.")
        capture("grind-two-grinders")
    }

    @Test fun `just bought again, the last bag shows alone`() {
        val repository = seeded()
        repository.addBeanBatch(kii.id, today.toString()).getOrThrow()
        open(repository)
        compose.onNodeWithText("Grind").performScrollTo()
        compose.onNodeWithContentDescription("Comandante, last bag ended at 24 ticks").assertExists()
        chart.performScrollTo().assertContentDescriptionEquals("Grind by days off roast, Comandante. $now, 6 brews, 26 to 24 ticks.")
        capture("grind-bought-again")
    }

    @Test fun `two dated brews on a grinder aren't enough for a history`() {
        val data = temporary.newFolder("few")
        val repository = BrewRepository(object : ContextWrapper(RuntimeEnvironment.getApplication()) { override fun getFilesDir(): File = data })
        repository.upsertGrinder(comandante).getOrThrow()
        repository.upsertRecipe(filter).getOrThrow()
        repository.saveBeans(kii, thisRoast.toString()).getOrThrow()
        val batch = repository.state.value.beans.single().batches.single()
        repository.brew(batch, thisRoast, 3, 26)
        repository.brew(batch, thisRoast, 5, 25)
        open(repository)
        compose.onNodeWithText("Brews").performScrollTo().assertExists()
        compose.onNodeWithText("Grind").assertDoesNotExist()
    }

    @Test fun `every theme shows the same summary, marks and order`() {
        val repository = seeded()
        open(repository)
        stop(10, now, 25, nextTime = true).performScrollTo().performClick()
        for ((name, theme, appearance) in listOf(Triple("grind-dark", Theme.MONOCHROME, Appearance.DARK), Triple("grind-blueprint", Theme.BLUEPRINT, Appearance.LIGHT), Triple("grind-blueprint-dark", Theme.BLUEPRINT, Appearance.DARK))) {
            compose.runOnIdle { repository.setExperiments(Experiments(theme)).getOrThrow(); repository.setAppearance(appearance).getOrThrow() }
            compose.onNodeWithContentDescription("Comandante, now 24 ticks, last bag ended at 25 ticks").performScrollTo().assertExists()
            compose.onNodeWithText("Try one tick finer").assertExists()
            stop(10, now, 25, nextTime = true).assertIsSelected()
            compose.onAllNodesWithText("A little thin; go finer.").assertCountEquals(2)
            compose.onNodeWithText("Grind").performScrollTo()
            capture(name)
        }
    }

    @Test @Config(qualifiers = "w360dp-h780dp-xxhdpi") fun `with large text the chart keeps its height`() {
        RuntimeEnvironment.setFontScale(2f)
        open(seeded())
        compose.onNodeWithText("Grind").performScrollTo()
        chart.performScrollTo().assertHeightIsEqualTo(androidx.compose.ui.unit.Dp(128f))
        stop(12, now, 24).assertExists()
        capture("grind-large-text")
    }
}
