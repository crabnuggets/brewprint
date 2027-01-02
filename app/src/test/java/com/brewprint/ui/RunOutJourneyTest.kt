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
import java.time.format.DateTimeFormatter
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
class RunOutJourneyTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val temporary = TemporaryFolder()
    private val screenshots = File(System.getProperty("user.home"), ".cache/brewprint-android/run-out/screenshots")
    private val kii = Beans(name = "Kii", roaster = "Tim Wendelboe")
    private val recipe = Recipe(name = "Filter", dose = 15.0, pulses = listOf(Pulse(water = 240.0, pourSeconds = 30)))

    private fun capture(name: String) {
        screenshots.mkdirs()
        val bitmap = compose.runOnIdle {
            val view = compose.activity.window.decorView
            android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888).also { view.draw(android.graphics.Canvas(it)) }
        }
        File(screenshots, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }

    private fun BrewRepository.brew(daysAgo: Long): BrewRecord {
        val at = LocalDate.now().minusDays(daysAgo).atTime(0, 0, 1).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val draft = startDraftWith(beansId = kii.id).getOrThrow().copy(startedAt = at, recipe = recipe, stage = DraftStage.REVIEW)
        updateDraft(draft).getOrThrow()
        return saveBrew(draft.id).getOrThrow()
    }

    private fun inDays(days: Long) = LocalDate.now().let { today ->
        today.plusDays(days).let { it.format(DateTimeFormatter.ofPattern(if (it.year == today.year) "EEE, d MMM" else "EEE, d MMM uuuu")) }.replace(' ', '\u00A0')
    }

    private fun back() { compose.waitForIdle(); compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() } }

    @Test fun `a bag weight brings the run-out date, which a break holds until the user says it isn't one`() {
        val data = temporary.newFolder("data")
        val repository = BrewRepository(object : ContextWrapper(RuntimeEnvironment.getApplication()) { override fun getFilesDir(): File = data })
        repository.upsertGrinder(Grinder(name = "Comandante C40", lastSetting = 22)).getOrThrow()
        repository.upsertRecipe(recipe).getOrThrow()
        repository.saveBeans(kii, null).getOrThrow()
        repository.brew(daysAgo = 5)
        repository.brew(daysAgo = 4)
        compose.setContent {
            val state by repository.state.collectAsState()
            BrewprintTheme(Appearance.LIGHT) { BrewprintApp(state, repository) }
        }
        compose.onNodeWithText("No brews logged", substring = true).assertDoesNotExist()

        compose.openLibrarySection("beans")
        compose.onNodeWithText("Kii").performClick()
        compose.onNodeWithContentDescription("Edit beans").performClick()
        compose.onNodeWithText("Bag weight, g, optional").performTextInput("200.55")
        compose.onNodeWithText("Save beans").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("200.55").performTextReplacement("200")
        capture("edit-beans")
        compose.onNodeWithText("Save beans").performScrollTo().performClick()
        compose.onNodeWithText("200\u00A0g", substring = true).performScrollTo().assertExists()
        back()
        back()
        compose.onNode(hasText("Brew") and isSelectable()).performClick()

        // Three whole days without a brew, and 170 g left at 15 g a day.
        compose.onNodeWithText("Looks like a break from brewing").assertExists()
        capture("break")
        compose.onNodeWithText("Not a break").performClick()
        compose.onNodeWithText("Beans run out around ${inDays(8)}").assertExists()
        compose.onNodeWithText("Counting your usual pace since", substring = true).assertExists()
        capture("not-a-break")
        compose.onNodeWithText("On a break").performClick()
        compose.onNodeWithText("Looks like a break from brewing").assertExists()
        compose.runOnIdle { repository.brew(daysAgo = 0) }
        compose.onNodeWithText("Beans run out around ${inDays(10)}").assertExists()
        compose.onNodeWithText("At your current pace").assertExists()
        compose.onNodeWithText("On a break").assertDoesNotExist()
        capture("run-out")
    }
}
