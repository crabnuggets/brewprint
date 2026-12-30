package com.brewprint.ui

import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.brewprint.data.*
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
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

/** Setup shows the last brew of the chosen beans and recipe with its "Next time", and the brew sheet repeats the reminder. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NextTimeAtSetupJourneyTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val temporary = TemporaryFolder()
    private val screenshots = File(System.getProperty("user.home"), ".cache/brewprint-android/next-time-at-setup/screenshots")
    private val today = LocalDate.now()
    private val ethiopia = Beans(name = "Ethiopia natural", roaster = "Sample Roaster")
    private val kenya = Beans(name = "Kenya washed", roaster = "Sample Roaster")
    private val filter = Recipe(name = "Three-pulse filter", dose = 15.0, pulses = listOf(Pulse(water = 60.0, pourSeconds = 10, waitSeconds = 30), Pulse(water = 90.0, pourSeconds = 20, waitSeconds = 20), Pulse(water = 90.0, pourSeconds = 20)))
    private val iced = Recipe(name = "Iced pour-over", dose = 20.0, pulses = listOf(Pulse(water = 200.0, pourSeconds = 40)))
    private val hot = filter.copy(id = newId(), name = "Single pour")
    private val hand = Grinder(name = "Hand grinder", lastSetting = 24)
    private val comandante = Grinder(name = "Comandante", lastSetting = 18)
    private val reminder = "Try one tick finer"
    private val day by lazy { brewDay(at(9), withTime = false) }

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
    private fun at(daysAgo: Long) = today.minusDays(daysAgo).atTime(8, 30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun BrewRepository.brew(beans: Beans, recipe: Recipe, grinder: Grinder, setting: Int, daysAgo: Long, nextTime: String = ""): BrewRecord {
        val draft = startDraftWith(beansId = beans.id, recipeId = recipe.id).getOrThrow().copy(grinder = grinder, setting = setting, stage = DraftStage.REVIEW)
        updateDraft(draft).getOrThrow()
        val saved = saveBrew(draft.id).getOrThrow().copy(startedAt = at(daysAgo), journal = Journal(impression = "Bright", nextTime = nextTime))
        updateBrew(saved).getOrThrow()
        return saved
    }

    private fun repository(theme: Theme = Theme.MONOCHROME, seed: BrewRepository.() -> Unit): BrewRepository {
        val data = temporary.newFolder()
        val repository = BrewRepository(object : ContextWrapper(RuntimeEnvironment.getApplication()) { override fun getFilesDir(): File = data })
        repository.upsertGrinder(hand).getOrThrow()
        repository.upsertGrinder(comandante).getOrThrow()
        repository.setDefaultGrinder(hand.id).getOrThrow()
        repository.upsertRecipe(filter).getOrThrow()
        repository.upsertRecipe(iced).getOrThrow()
        repository.upsertRecipe(hot).getOrThrow()
        repository.saveBeans(ethiopia, null).getOrThrow()
        repository.saveBeans(kenya, null).getOrThrow()
        repository.setExperiments(Experiments(theme)).getOrThrow()
        repository.seed()
        return repository
    }

    private fun open(repository: BrewRepository, fontScale: Float = 1f) = compose.setContent {
        val state by repository.state.collectAsState()
        val density = androidx.compose.ui.platform.LocalDensity.current
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density.density, fontScale)) {
            BrewprintTheme(Appearance.LIGHT, state.experiments.theme) { BrewprintApp(state, repository) }
        }
    }

    /** New brew from the navigation, then the Ethiopia beans from the picker. */
    private fun newBrewWithEthiopia() {
        compose.onNodeWithText("New brew").performClick()
        compose.onNodeWithText("Beans").performClick()
        compose.onNodeWithText("Ethiopia natural").performClick()
        card().assertExists()
    }

    private fun chooseRecipe(recipe: Recipe) {
        compose.onNodeWithText("Recipe").performClick()
        compose.onNodeWithText(recipe.name).performClick()
    }

    // The card is one stop for screen readers, so its words are read from what they hear.
    private fun card() = compose.onNode(hasClickAction() and hasContentDescription("Last brew with these beans", substring = true))
    private fun spoken() = card().fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()

    @Test fun `setup shows the last brew of the chosen beans, starts at its ticks, and the sheet repeats its reminder`() {
        val repository = repository {
            brew(ethiopia, filter, hand, 22, 9, reminder)
            brew(kenya, filter, hand, 26, 1)
        }
        open(repository)
        newBrewWithEthiopia()
        // The grind setting starts at that brew's, not at the 26 the other beans left the grinder at.
        compose.onNodeWithContentDescription("Grind setting, 22 ticks").assertExists()
        compose.onNodeWithText("From your last brew with these beans and recipe, ${day.replace(' ', '\u00A0')}").assertExists()
        compose.onNodeWithText("Use 22 ticks").assertDoesNotExist()
        // The recipe is the one chosen now, so it isn't named. The card opens the brew; the offer is its own button.
        assertEquals("Last brew with these beans and recipe, $day, Hand grinder, 22 ticks. Next time: $reminder", spoken())
        assertEquals("Open brew", card().fetchSemanticsNode().config[SemanticsActions.OnClick].label)
        capture("setup-last-brew")
        // With another setting chosen, it no longer comes from that brew, and the card offers the way back.
        compose.onNodeWithText("Use 26 ticks").performScrollTo().performClick()
        compose.onNodeWithText("From your last brew", substring = true).assertDoesNotExist()
        capture("setup-setting-changed")
        compose.onNodeWithText("Use 22 ticks").performScrollTo().assert(hasClickAction()).performClick()
        compose.onNodeWithContentDescription("Grind setting, 22 ticks").assertExists()
        compose.runOnIdle { assertEquals(22, repository.state.value.draft?.setting) }
        // Once the setting matches, there is nothing to offer.
        compose.onNodeWithText("Use 22 ticks").assertDoesNotExist()
        compose.onNodeWithText("Use this plan").performClick()
        compose.onNodeWithText("Brew sheet").assertExists()
        compose.onNodeWithText(reminder).assertExists()
        capture("sheet-next-time")
        // Not while the timer runs.
        compose.onNodeWithText("Start timer").performClick()
        compose.onNodeWithText(reminder).assertDoesNotExist()
    }

    @Test fun `the card opens the brew's record, and Back returns to setup as it was`() {
        val repository = repository {
            brew(ethiopia, filter, hand, 22, 9, reminder)
            brew(kenya, filter, hand, 26, 1)
        }
        open(repository)
        newBrewWithEthiopia()
        compose.onNodeWithText("Recipe").performClick()
        compose.onNodeWithText("Iced pour-over").performClick()
        card().performClick()
        compose.onNodeWithText("Brew record").assertExists()
        back()
        compose.onNodeWithText("New brew").assertExists()
        compose.onNodeWithText("Iced pour-over").assertExists()
        compose.onNodeWithText("Ethiopia natural").assertExists()
        // "Resume brew" on the record's beans returns to setup beneath them, even after opening a brew from those beans.
        card().performClick()
        compose.onNodeWithContentDescription("Beans, Ethiopia natural").performScrollTo().performClick()
        compose.onNode(hasClickAction() and hasText("22 ticks", substring = true)).performScrollTo().performClick()
        compose.onNodeWithText("Brew record").assertExists()
        back()
        compose.onNodeWithText("Resume brew").performScrollTo().performClick()
        compose.onNodeWithText("Use this plan").assertExists()
        // Leaving setup now keeps the brew to resume, as any changed setup is kept.
        back()
        compose.runOnIdle {
            val draft = repository.state.value.draft
            assertEquals(ethiopia.id, draft?.beans?.id)
            assertEquals(iced.id, draft?.recipe?.id)
        }
        compose.onNodeWithText("Most recent brew").assertExists()
    }

    @Test fun `the record a saved brew opens goes back to Brew, not to a brew started since`() {
        val repository = repository {
            brew(ethiopia, filter, hand, 22, 9, reminder)
            brew(kenya, filter, hand, 26, 1)
        }
        open(repository)
        newBrewWithEthiopia()
        compose.onNodeWithText("Use this plan").performClick()
        compose.onNodeWithText("Finish without timing").performClick()
        compose.onNodeWithText("Save brew").performClick()
        compose.onNodeWithText("Brew record").assertExists()
        compose.onNodeWithContentDescription("Beans, Ethiopia natural").performScrollTo().performClick()
        compose.onNodeWithText("Brew with these beans").performScrollTo().performClick()
        compose.onNodeWithText("Recipe").performClick()
        compose.onNodeWithText("Iced pour-over").performClick()
        back()
        compose.onNodeWithText("Brew with these beans").assertExists()
        back()
        compose.onNodeWithText("Brew record").assertExists()
        back()
        compose.onNodeWithText("Use this plan").assertDoesNotExist()
        compose.onNodeWithText("Most recent brew").assertExists()
    }

    @Test fun `another grinder's ticks are a fact only`() {
        open(repository {
            brew(ethiopia, filter, comandante, 22, 9, reminder)
            brew(kenya, filter, hand, 26, 1)
        })
        newBrewWithEthiopia()
        compose.onNodeWithText("Use 22 ticks").assertDoesNotExist()
        compose.onNodeWithContentDescription("Grind setting, 26 ticks").assertExists()
        compose.onNodeWithText("From your last brew with this recipe, yesterday").assertExists()
        assertEquals("Last brew with these beans and recipe, $day, Comandante, 22 ticks. Next time: $reminder", spoken())
        capture("setup-other-grinder")
    }

    @Test fun `the card and the grind setting follow the recipe, and another recipe's reminder never reaches this brew`() {
        open(repository {
            brew(ethiopia, filter, hand, 22, 9, reminder)
            brew(ethiopia, iced, hand, 16, 1, "Stop pour 1 at 40 g")
        })
        newBrewWithEthiopia()
        // The iced brew is newer and left the grinder at 16, but the card and the setting keep to the recipe chosen.
        chooseRecipe(filter)
        compose.onNodeWithContentDescription("Grind setting, 22 ticks").assertExists()
        assertEquals("Last brew with these beans and recipe, $day, Hand grinder, 22 ticks. Next time: $reminder", spoken())
        // Where the dial sits is a fact: the iced recipe's ticks aren't offered.
        compose.onNodeWithText("Last recorded setting: 16 ticks").assertExists()
        compose.onNodeWithText("Use 16 ticks").assertDoesNotExist()
        capture("setup-recipe-changed")
        chooseRecipe(iced)
        compose.onNodeWithContentDescription("Grind setting, 16 ticks").assertExists()
        assertEquals("Last brew with these beans and recipe, yesterday, Hand grinder, 16 ticks. Next time: Stop pour 1 at 40 g", spoken())
        // A recipe never brewed starts at the last recorded setting. The card is a fact about another recipe, with no reminder on the sheet.
        chooseRecipe(hot)
        assertEquals("Last brew with these beans, yesterday, Hand grinder, 16 ticks, Iced pour-over. Next time: Stop pour 1 at 40 g", spoken())
        compose.onNodeWithContentDescription("Grind setting, 16 ticks").assertExists()
        compose.onNodeWithText("No brews with this recipe yet").assertExists()
        capture("setup-other-recipe")
        compose.onNodeWithText("Use this plan").performClick()
        compose.onNodeWithText("Brew sheet").assertExists()
        compose.onNodeWithText("Stop pour 1 at 40 g").assertDoesNotExist()
    }

    @Test fun `without a reminder the card shows its facts, and the sheet adds nothing`() {
        open(repository {
            brew(ethiopia, filter, hand, 24, 1)
            brew(kenya, filter, hand, 24, 0)
        })
        newBrewWithEthiopia()
        compose.onNodeWithText("Use 24 ticks").assertDoesNotExist()
        assertEquals("Last brew with these beans and recipe, yesterday, Hand grinder, 24 ticks", spoken())
        capture("setup-no-reminder")
        compose.onNodeWithText("Use this plan").performClick()
        compose.onNodeWithText("Brew sheet").assertExists()
        compose.onNodeWithText("Next time").assertDoesNotExist()
    }

    @Test fun `Claude's notes waiting are marked, and only saved notes count`() {
        val repository = repository {
            val last = brew(ethiopia, filter, hand, 22, 1)
            brew(kenya, filter, hand, 26, 0)
            applyDrafts(emptyList(), listOf(JournalDraft(last.id, Journal(impression = "Juicy", nextTime = "Claude's reminder")))).getOrThrow()
        }
        open(repository)
        newBrewWithEthiopia()
        // Claude's own reminder waits for its review.
        assertEquals("Last brew with these beans and recipe, yesterday, Hand grinder, 22 ticks. Notes from Claude to review", spoken())
        capture("setup-claude-notes")
        // Saved, the notes' reminder is the brew's own.
        compose.runOnIdle {
            val brewId = repository.state.value.journalDrafts.single().brewId
            repository.saveDraftedNotes(brewId, repository.state.value.journalDrafts.single().journal).getOrThrow()
        }
        compose.waitForIdle()
        assertEquals("Last brew with these beans and recipe, yesterday, Hand grinder, 22 ticks. Next time: Claude's reminder", spoken())
    }

    @Test fun `first brew of new beans shows no card`() {
        open(repository { brew(kenya, filter, hand, 26, 1, reminder) })
        compose.onNodeWithText("New brew").performClick()
        card().assertExists()
        compose.onNodeWithText("Beans").performClick()
        compose.onNodeWithText("Ethiopia natural").performClick()
        compose.onNodeWithText("Ethiopia natural").assertExists()
        card().assertDoesNotExist()
    }

    @Test fun `repeating an older brew shows the newer brew of its beans`() {
        val repository = repository {
            brew(ethiopia, filter, hand, 20, 9, "Older reminder")
            brew(ethiopia, filter, hand, 22, 2, reminder)
            brew(kenya, filter, hand, 26, 1)
        }
        open(repository)
        compose.runOnIdle { repository.repeatBrew(repository.state.value.brews.single { it.setting == 20 }.id).getOrThrow() }
        compose.onNodeWithText("Brew in progress").performClick()
        assertEquals("Last brew with these beans and recipe, ${brewDay(at(2), withTime = false)}, Hand grinder, 22 ticks. Next time: $reminder", spoken())
        // The repeat chose 20; the grind panel offers the recorded 26 and the card the last brew's 22.
        compose.onNodeWithText("Use 26 ticks").assertExists()
        compose.onNodeWithText("Use 22 ticks").assertExists()
    }

    @Test fun `after Repeat from a record, the card's record and Back lead out of setup, not round in a loop`() {
        open(repository {
            brew(ethiopia, filter, hand, 22, 9, reminder)
            brew(kenya, filter, hand, 26, 1)
        })
        compose.onNode(hasText("History") and isSelectable()).performClick()
        compose.onNodeWithText("Ethiopia natural").performClick()
        compose.onNodeWithText("Repeat").performScrollTo().performClick()
        card().performClick()
        compose.onNodeWithText("Brew record").assertExists()
        back()
        compose.onNodeWithText("Use this plan").assertExists()
        back()
        compose.onNodeWithText("Use this plan").assertDoesNotExist()
        compose.onNodeWithText("Brew record").assertDoesNotExist()
        compose.onNodeWithText("Your saved brews will appear here.").assertDoesNotExist()
        compose.onNode(hasText("History") and isSelectable()).assertIsSelected()
    }

    @Config(qualifiers = "w320dp-h864dp-xxhdpi")
    @Test fun `narrow with large text, setup shows the reminder in full and the sheet keeps the first pour in view`() {
        val long = "Try one tick finer, and pour the bloom slower so the bed stays flat"
        open(repository {
            brew(ethiopia, filter, hand, 22, 9, long)
            brew(kenya, filter, hand, 26, 1)
            // The scale offer follows the plan at this size on a phone; this test scales text without the phone's setting.
            dismissScaleOffer().getOrThrow()
        }, fontScale = 1.5f)
        newBrewWithEthiopia()
        assertEquals("Last brew with these beans and recipe, $day, Hand grinder, 22 ticks. Next time: $long", spoken())
        capture("setup-last-brew-narrow")
        compose.onNodeWithText("From your last brew with these beans and recipe, ${day.replace(' ', '\u00A0')}").performScrollTo().assertIsDisplayed()
        capture("setup-last-brew-narrow-grind")
        compose.onNodeWithText("Use this plan").performClick()
        // The sheet cuts the reminder at two lines.
        val layout = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        compose.onNode(hasText(long), useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layout)
        assertEquals(2, layout.single().lineCount)
        assertEquals(true, layout.single().hasVisualOverflow)
        compose.onNodeWithContentDescription("Pulse 1, starts at the first pour", substring = true).assertIsDisplayed()
        capture("sheet-next-time-narrow")
    }

    @Test fun `in the blueprint the reminder is in red pencil`() {
        open(repository(Theme.BLUEPRINT) {
            brew(ethiopia, filter, hand, 22, 9, reminder)
            brew(kenya, filter, hand, 26, 1)
        })
        newBrewWithEthiopia()
        capture("setup-last-brew-blueprint")
        compose.onNodeWithText("Use this plan").performClick()
        compose.onNodeWithText(reminder).assertExists()
        capture("sheet-next-time-blueprint")
    }

    @Test fun `the last brew is the newest of those beans with that recipe, or with any`() {
        val brews = listOf(
            BrewRecord(id = "old", startedAt = 1, beans = ethiopia, grinder = hand, setting = 20, recipe = filter, journal = Journal(nextTime = "old")),
            BrewRecord(id = "other", startedAt = 3, beans = kenya, grinder = hand, setting = 26, recipe = filter),
            BrewRecord(id = "new", startedAt = 2, beans = ethiopia, grinder = hand, setting = 22, recipe = filter),
        )
        assertEquals("new", lastBrewOf(brews, ethiopia.id, filter.id)?.id)
        assertEquals("other", lastBrewOf(brews.reversed(), kenya.id, filter.id)?.id)
        // The recipe chosen wins over a newer brew of another; without one, the newest of any stands in.
        val withIced = brews + BrewRecord(id = "iced", startedAt = 4, beans = ethiopia, grinder = hand, setting = 16, recipe = iced)
        assertEquals("new", lastBrewOf(withIced, ethiopia.id, filter.id)?.id)
        assertEquals("iced", lastBrewOf(withIced, ethiopia.id, hot.id)?.id)
        assertEquals("iced", lastBrewOf(withIced, ethiopia.id, null)?.id)
        assertNull(lastBrewOf(brews, "unknown", filter.id))
        assertNull(lastBrewOf(brews, null, filter.id))
    }
}
