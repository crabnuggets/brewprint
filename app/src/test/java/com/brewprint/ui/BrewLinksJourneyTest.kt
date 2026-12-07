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
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A recipe's and beans' pages list their brews, a batch opens its own, and a brew record opens its beans and recipe. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BrewLinksJourneyTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val temporary = TemporaryFolder()
    private val screenshots = File(System.getProperty("user.home"), ".cache/brewprint-android/brew-links/screenshots")
    private val today = LocalDate.now()
    private val kii = Beans(name = "Kii", roaster = "Tim Wendelboe", origin = "Kenya")
    private val ethiopia = Beans(name = "Ethiopia natural", roaster = "Sample Roaster")
    private val filter = Recipe(name = "Three-pulse filter", dose = 15.0, pulses = listOf(Pulse(water = 60.0, pourSeconds = 10, waitSeconds = 30), Pulse(water = 90.0, pourSeconds = 20, waitSeconds = 20), Pulse(water = 90.0, pourSeconds = 20)))
    private val iced = Recipe(name = "Iced pour-over", dose = 20.0, pulses = listOf(Pulse(water = 200.0, pourSeconds = 40)))

    private fun capture(name: String) {
        screenshots.mkdirs()
        val bitmap = compose.runOnIdle {
            val view = compose.activity.window.decorView
            android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888).also { view.draw(android.graphics.Canvas(it)) }
        }
        File(screenshots, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }

    private fun back() { compose.waitForIdle(); compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() } }

    private fun BrewRepository.brew(beans: Beans, recipe: Recipe, daysAgo: Long, time: String, setting: Int, impression: String = "", batchId: String? = null) {
        val draft = startDraftWith(beansId = beans.id, recipeId = recipe.id, batchId = batchId).getOrThrow().copy(setting = setting, stage = DraftStage.REVIEW)
        updateDraft(draft).getOrThrow()
        val saved = saveBrew(draft.id).getOrThrow()
        val at = today.minusDays(daysAgo).atTime(java.time.LocalTime.parse(time)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        updateBrew(saved.copy(startedAt = at, journal = Journal(impression = impression))).getOrThrow()
    }

    /** Kii has two batches: three brews with the current one, two with the one before. Five brews used the filter recipe. */
    private fun seeded(): BrewRepository {
        val data = temporary.newFolder("data")
        val repository = BrewRepository(object : ContextWrapper(RuntimeEnvironment.getApplication()) { override fun getFilesDir(): File = data })
        repository.upsertGrinder(Grinder(name = "Hand grinder", lastSetting = 24)).getOrThrow()
        repository.upsertRecipe(iced).getOrThrow()
        repository.saveBeans(ethiopia, null).getOrThrow()
        repository.saveBeans(kii, today.minusDays(20).toString()).getOrThrow()
        val first = repository.state.value.beans.single { it.id == kii.id }.batches.single()
        // The recipe was 1:15 for its first brew, and is 1:16 now.
        repository.upsertRecipe(filter.copy(dose = 16.0)).getOrThrow()
        repository.brew(ethiopia, filter, 4, "08:10", 23, "Stronger, a bit heavy.")
        repository.upsertRecipe(filter).getOrThrow()
        repository.brew(kii, filter, 6, "08:20", 25, "Round and sweet. Keep this.", first.id)
        repository.brew(kii, iced, 6, "16:05", 22, batchId = first.id)
        val current = repository.addBeanBatch(kii.id, today.minusDays(12).toString()).getOrThrow()
        repository.brew(kii, filter, 2, "07:55", 25, "A little thin; go finer.", current.id)
        repository.brew(kii, filter, 2, "15:10", 25, batchId = current.id)
        repository.brew(kii, filter, 0, "08:30", 24, batchId = current.id)
        return repository
    }

    private fun open(repository: BrewRepository) = compose.setContent {
        val state by repository.state.collectAsState()
        BrewprintTheme(Appearance.LIGHT) { BrewprintApp(state, repository) }
    }

    @Test fun `a recipe lists its brews, and a record opened from them returns to the recipe`() {
        open(seeded())
        compose.openLibrarySection("recipes")
        compose.onNodeWithText("Three-pulse filter").performClick()
        // The three most recent, leading with the beans. Two on one day show their time.
        compose.onNodeWithText("Brews").assertExists()
        compose.onNodeWithText("Today · 24 ticks").assertExists()
        compose.onNodeWithText("15:10 · 25 ticks", substring = true).assertExists()
        compose.onNodeWithText("07:55 · 25 ticks", substring = true).assertExists()
        compose.onNodeWithText("A little thin; go finer.").assertExists()
        compose.onNodeWithText("Pours").assertExists()
        // A brew with no notes has no notes line here.
        compose.onNodeWithText("Add tasting notes").assertDoesNotExist()
        capture("recipe-brews")
        compose.onNodeWithText("Today · 24 ticks").performClick()
        compose.onNodeWithText("Brew record").assertExists()
        back()
        compose.onNodeWithContentDescription("See all 5 brews").assertExists().performClick()
        // The full list: History's rows by day, with the ratio only on the brew planned at another one.
        compose.onNodeWithText("5 brews").assertExists()
        compose.onNodeWithText("Today").assertExists()
        compose.onAllNodesWithText("Add tasting notes").assertCountEquals(2)
        compose.onNodeWithText("23 ticks · Ratio 1:15").performScrollTo().assertExists()
        compose.onNodeWithContentDescription("23 ticks, Brew ratio 1 to 15").assertExists()
        compose.onNodeWithText("Ratio 1:16", substring = true).assertDoesNotExist()
        capture("recipe-brews-all")
        // From a record opened in the list, Back returns to the list.
        compose.onNodeWithText("Stronger, a bit heavy.").performClick()
        compose.onNodeWithText("Brew record").assertExists()
        back()
        compose.onNodeWithText("5 brews").assertExists()
        // The record's recipe is the page beneath, so its link goes back there and closes the list between.
        compose.onNodeWithText("Stronger, a bit heavy.").performClick()
        compose.onNodeWithContentDescription("Recipe, Three-pulse filter").performScrollTo().assert(hasClickAction()).performClick()
        compose.onNodeWithText("Brew record").assertDoesNotExist()
        compose.onNodeWithText("5 brews").assertDoesNotExist()
        compose.onNodeWithText("Brew with this recipe").assertExists()
        back()
        compose.onNodeWithText("Iced pour-over").assertExists()
    }

    @Test fun `a record opens its beans above it, and Back returns to the record`() {
        val repository = seeded()
        open(repository)
        compose.onNode(hasText("History") and isSelectable()).performClick()
        compose.onNodeWithText("Three-pulse filter · 24 ticks").performClick()
        compose.onNodeWithText("Beans as brewed").performScrollTo().assertExists()
        capture("record-links")
        compose.onNodeWithContentDescription("Beans, Kii").performScrollTo().assert(hasClickAction()).performClick()
        compose.onNodeWithText("Brew with these beans").assertExists()
        compose.onNodeWithContentDescription("See all 5 brews").assertExists()
        capture("beans-brews")
        // A brew opened from those beans links back to them rather than opening them twice.
        compose.onNodeWithText("Today · 24 ticks · 12 days off roast").performClick()
        compose.onNodeWithContentDescription("Beans, Kii").performScrollTo().performClick()
        compose.onNodeWithText("Brew with these beans").assertExists()
        back()
        compose.onNodeWithText("Brew record").assertExists()
        back()
        compose.onNode(hasText("History") and isSelectable()).assertIsSelected()
        // Beans deleted since the brew have no page to open.
        compose.runOnIdle { repository.deleteBeans(ethiopia.id).getOrThrow() }
        compose.onNodeWithText("Three-pulse filter · 23 ticks").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Beans, Ethiopia natural").performScrollTo().assert(hasClickAction().not())
        compose.onNodeWithContentDescription("Recipe, Three-pulse filter").assert(hasClickAction())
    }

    @Test fun `a batch opens its brews, and the list stays open after its last brew is deleted`() {
        open(seeded())
        compose.openLibrarySection("beans")
        compose.onNodeWithText("Kii").performClick()
        compose.onNode(hasContentDescription("3 brews, current", substring = true)).performScrollTo().assert(hasClickAction())
        capture("beans-batches")
        compose.onNode(hasContentDescription("2 brews", substring = true) and hasClickAction()).performScrollTo().performClick()
        compose.onNodeWithText("· 2 brews", substring = true).assertExists()
        compose.onNodeWithText("Iced pour-over").assertExists()
        compose.onNodeWithText("25 ticks · 14 days off roast").assertExists()
        capture("batch-brews")
        // One is deleted from its record, which returns to the list; the other from its row, as in History.
        compose.onAllNodes(hasText("days off roast", substring = true))[0].performClick()
        compose.onNodeWithText("Delete brew").performScrollTo().performClick()
        compose.onNodeWithText("· 1 brew", substring = true).assertExists()
        compose.onNode(hasText("days off roast", substring = true)).fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.CustomActions]
            .first { it.label == "Delete" }.let { delete -> compose.runOnIdle { delete.action() } }
        compose.onNodeWithText("No brews left.").assertExists()
        compose.onNodeWithText("Undo").assertExists()
        capture("batch-brews-empty")
        back()
        // The batch has no brews now, so its row no longer opens.
        compose.onNodeWithText("Brew with these beans").assertExists()
        compose.onNode(hasContentDescription("0 brews", substring = true)).assertDoesNotExist()
    }

    @Test fun `a record deleted from the page above it is not returned to`() {
        open(seeded())
        compose.onNode(hasText("History") and isSelectable()).performClick()
        compose.onNodeWithText("Three-pulse filter · 24 ticks").performClick()
        compose.onNodeWithContentDescription("Beans, Kii").performScrollTo().performClick()
        compose.onNodeWithContentDescription("See all 5 brews").performClick()
        compose.onNode(hasText("24 ticks · 12 days off roast", substring = true)).fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.CustomActions]
            .first { it.label == "Delete" }.let { delete -> compose.runOnIdle { delete.action() } }
        back()
        compose.onNodeWithText("Brew with these beans").assertExists()
        // Back from the beans would return to the record just deleted, so it goes on to where that record was opened.
        back()
        compose.onNodeWithText("Brew record").assertDoesNotExist()
        compose.onNode(hasText("History") and isSelectable()).assertIsSelected()
    }

    @Test fun `a row's day drops the year this year, and the ratio shows only when it changed`() {
        val at = { date: LocalDate -> date.atTime(8, 30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }
        val day = LocalDate.of(2026, 12, 6)
        assertEquals("Today", brewDay(at(day), false, day))
        assertEquals("Yesterday, 08:30", brewDay(at(day.minusDays(1)), true, day))
        assertEquals("4 Dec", brewDay(at(day.minusDays(2)), false, day))
        assertEquals("28 Dec 2025", brewDay(at(LocalDate.of(2025, 12, 28)), false, day))
        val brew = BrewRecord(beans = kii, grinder = Grinder(name = "Hand grinder"), setting = 23, recipe = filter.copy(dose = 16.0))
        assertEquals("23 ticks · Ratio 1:15", recipeRowText(brew, filter).facts)
        assertEquals("23 ticks", recipeRowText(brew, filter.copy(dose = 16.0)).facts)
        // A weighed dose a little off the recipe's keeps the ratio to one decimal, so nothing is added.
        assertEquals("23 ticks", recipeRowText(brew.copy(recipe = filter.copy(dose = 15.01, pulses = listOf(Pulse(water = 240.0, pourSeconds = 30)))), filter).facts)
    }
}
