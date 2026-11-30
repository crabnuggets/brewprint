package com.brewprint.ui

import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.brewprint.data.*
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w411dp-h891dp")
class JournalDraftJourneyTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val temporary = TemporaryFolder()

    private val kii = Beans(name = "Kii", roaster = "Tim Wendelboe", expectedNotes = "Blackcurrant, hibiscus")
    private val gesha = Beans(name = "Gesha Village", roaster = "Sample Roaster")
    private val grinder = Grinder(name = "Comandante", lastSetting = 24)
    private val plan = Recipe(name = "Three pours", dose = 15.0, pulses = listOf(Pulse(water = 240.0, pourSeconds = 40)))
    private val claude = Journal(impression = "Bright but a little thin", aroma = "Like blackcurrant jam", flavorTags = listOf("Fruity"), body = "Light")

    private lateinit var older: BrewRecord
    private lateinit var recent: BrewRecord

    private fun repository(): BrewRepository {
        val data = temporary.newFolder("data")
        val repository = BrewRepository(object : ContextWrapper(RuntimeEnvironment.getApplication()) {
            override fun getFilesDir(): File = data
        })
        repository.upsertGrinder(grinder).getOrThrow()
        repository.upsertRecipe(plan).getOrThrow()
        fun brew(beans: Beans, startedAt: Long, journal: Journal): BrewRecord {
            repository.upsertBeans(beans).getOrThrow()
            val draft = repository.startDraft().getOrThrow().copy(beans = beans, grinder = grinder, setting = 24, recipe = plan, startedAt = startedAt, journal = journal)
            repository.updateDraft(draft).getOrThrow()
            return repository.saveBrew(draft.id).getOrThrow()
        }
        val now = System.currentTimeMillis()
        older = brew(gesha, now - 86_400_000L, Journal(impression = "Floral"))
        recent = brew(kii, now, Journal())
        // Everything so far is in the account, so only what the test does waits to upload.
        repository.state.value.let { repository.markPushed(it.sync.pending.associateWith(it::syncData)).getOrThrow() }
        repository.applyDrafts(emptyList(), listOf(JournalDraft(recent.id, claude), JournalDraft(older.id, Journal(impression = "Floral", body = "Full")))).getOrThrow()
        return repository
    }

    private fun show(repository: BrewRepository) = compose.setContent {
        val state by repository.state.collectAsState()
        BrewprintTheme(Appearance.LIGHT) { BrewprintApp(state, repository) }
    }

    // Brew shows the card both brews share first, then the most recent brew's card with its own review.
    private fun reviewRecent() = compose.onAllNodesWithContentDescription("Review tasting notes from Claude")[1].performScrollTo().performClick()

    private fun back() {
        compose.waitForIdle()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
    }

    @Test fun `Claude's tasting notes are reviewed, edited and saved on the brew`() {
        val repository = repository()
        repository.saveNoteEdit(older.id, Journal(impression = "Half-typed")).getOrThrow()
        show(repository)
        // Unsaved edits on a brew with Claude's notes waiting don't get a second way in.
        compose.onNodeWithText("Resume tasting notes · Gesha Village").assertDoesNotExist()
        // The most recent brew's card shows Claude's notes with their review inside; with notes for two brews, a card
        // they share comes first.
        compose.onNode(hasText("Tasting notes from Claude") and hasText("2 brews to review")).assertIsDisplayed()
        compose.onNodeWithText("Kii · Gesha Village").assertIsDisplayed()
        compose.onNodeWithText("Bright but a little thin").assertIsDisplayed()
        compose.onNodeWithText("Light body · Fruity").assertIsDisplayed()
        reviewRecent()

        compose.onNodeWithText("Review tasting notes").assertIsDisplayed()
        compose.onNodeWithText("Claude filled these in from your conversation. Check them, change anything, then save.").assertIsDisplayed()
        compose.onNodeWithText("Bright but a little thin").assertExists()
        // Guided fields Claude filled in show without opening "Explore the taste".
        compose.onNodeWithText("Like blackcurrant jam").performScrollTo().assertIsDisplayed()
        compose.onNode(hasText("Reminder") and hasSetTextAction()).performScrollTo().performTextInput("Two ticks finer")
        compose.onNodeWithText("Save notes").performClick()

        compose.onNodeWithText("Most recent brew").assertIsDisplayed()
        compose.onNodeWithText("Edit tasting notes").assertIsDisplayed()
        val state = repository.state.value
        assertEquals(claude.copy(nextTime = "Two ticks finer"), state.brews.first { it.id == recent.id }.journal)
        assertEquals(listOf(older.id), state.journalDrafts.map { it.brewId })
        assertTrue("drafts/${recent.id}" in state.sync.pending)
    }

    @Test fun `Claude's tasting notes can be left for later or discarded from the record`() {
        val repository = repository()
        show(repository)
        compose.onNode(hasText("History") and isSelectable()).performClick()
        // History marks both brews with Claude's notes waiting, in place of their notes.
        compose.onAllNodesWithText("Notes from Claude to review").assertCountEquals(2)
        compose.onNodeWithText("Floral").assertDoesNotExist()
        compose.onNodeWithText("Gesha Village").performClick()
        // The record shows Claude's notes, not the brew's own, with their review inside the box.
        compose.onNodeWithText("Floral").assertIsDisplayed()
        compose.onNodeWithText("Full body").assertIsDisplayed()
        compose.onNodeWithText("Edit tasting notes").assertDoesNotExist()
        compose.onNodeWithContentDescription("Review tasting notes from Claude").performClick()
        compose.onNodeWithText("Review tasting notes").assertIsDisplayed()
        // Back without changes leaves the draft waiting.
        back()
        compose.onNodeWithText("Discard changes?").assertDoesNotExist()
        compose.onNodeWithText("Brew record").assertIsDisplayed()

        compose.onNodeWithContentDescription("Review tasting notes from Claude").performClick()
        // Back after a change asks first, and still leaves the draft waiting.
        compose.onNode(hasText("Reminder") and hasSetTextAction()).performScrollTo().performTextInput("Coarser")
        back()
        compose.onNodeWithText("Discard").performClick()
        compose.onNodeWithContentDescription("Review tasting notes from Claude").performClick()
        compose.onNodeWithText("Coarser").assertDoesNotExist()

        compose.onNodeWithContentDescription("Discard draft").performClick()
        compose.onNodeWithText("Discard Claude's notes?").assertIsDisplayed()
        compose.onNodeWithText("Keep draft").performClick()
        compose.onNodeWithContentDescription("Discard draft").performClick()
        compose.onNodeWithText("Discard").performClick()

        compose.onNodeWithText("Brew record").assertIsDisplayed()
        compose.onNodeWithText("Edit tasting notes").assertIsDisplayed()
        val state = repository.state.value
        assertEquals(Journal(impression = "Floral"), state.brews.first { it.id == older.id }.journal)
        assertEquals(listOf(recent.id), state.journalDrafts.map { it.brewId })
        assertTrue("drafts/${older.id}" in state.sync.pending && "brews/${older.id}" !in state.sync.pending)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test fun `several brews' notes open as a stack to swipe right to save and left to discard, with Undo`() {
        val repository = repository()
        show(repository)
        compose.onAllNodesWithContentDescription("Review tasting notes from Claude")[0].performClick()
        compose.onNodeWithText("Notes from Claude").assertIsDisplayed()
        compose.onNodeWithText("2 brews to review").assertIsDisplayed()
        // The newest brew is on top; tapping it opens its review, and Back returns to the stack.
        val top = { impression: String -> compose.onNode(hasText(impression) and hasClickAction()) }
        top("Bright but a little thin").assertIsDisplayed()
        compose.onNodeWithText("Floral").assertDoesNotExist()
        top("Bright but a little thin").performClick()
        compose.onNodeWithText("Review tasting notes").assertIsDisplayed()
        back()
        compose.onNodeWithText("Notes from Claude").assertIsDisplayed()

        // Left discards, but only once Undo is gone: Undo puts the card back on top.
        top("Bright but a little thin").performTouchInput { swipeLeft() }
        compose.onNodeWithText("Claude's notes discarded").assertExists()
        top("Floral").assertIsDisplayed()
        compose.onNodeWithText("Undo").performClick()
        top("Bright but a little thin").assertIsDisplayed()
        compose.runOnIdle { assertEquals(2, repository.state.value.journalDrafts.size) }

        // Right saves Claude's notes as they are, as "Save" beneath does, when the Undo window ends.
        top("Bright but a little thin").performTouchInput { swipeRight() }
        compose.onNodeWithText("Notes saved").assertExists()
        compose.onNodeWithText("Undo").performClick()
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Notes saved").assertExists()
        compose.mainClock.advanceTimeBy(UNDO_MILLIS + 1_000)
        compose.waitForIdle()
        compose.runOnIdle {
            val state = repository.state.value
            assertEquals(claude, state.brews.first { it.id == recent.id }.journal)
            assertEquals(listOf(older.id), state.journalDrafts.map { it.brewId })
        }

        // Screen readers discard without swiping; with nothing left to review, the stack returns to Brew.
        top("Floral").performCustomAccessibilityActionWithLabel("Discard Claude's notes")
        compose.onNodeWithText("Most recent brew").assertIsDisplayed()
        // Opening a brew ends the Undo window, so the brew shows what was written.
        compose.onNodeWithText("View brew").performClick()
        compose.onNodeWithText("Claude's notes discarded").assertDoesNotExist()
        compose.runOnIdle {
            val state = repository.state.value
            assertEquals(Journal(impression = "Floral"), state.brews.first { it.id == older.id }.journal)
            assertTrue(state.journalDrafts.isEmpty())
            assertTrue("drafts/${older.id}" in state.sync.pending && "brews/${older.id}" !in state.sync.pending)
        }
    }

    @Test fun `a correction from Claude replaces an untouched review, and a draft resolved elsewhere closes it`() {
        val repository = repository()
        show(repository)
        reviewRecent()
        compose.onNodeWithText("Bright but a little thin").assertExists()

        val corrected = claude.copy(impression = "Bright and juicy")
        compose.runOnIdle { repository.applyDrafts(emptyList(), listOf(JournalDraft(recent.id, corrected))).getOrThrow() }
        compose.onNodeWithText("Bright and juicy").assertExists()
        compose.onNodeWithText("Bright but a little thin").assertDoesNotExist()

        // Saved or discarded on another phone: the account no longer has it.
        compose.runOnIdle { repository.applyDrafts(emptyList(), emptyList()).getOrThrow() }
        compose.onNodeWithText("Most recent brew").assertIsDisplayed()
        compose.onNodeWithText("Review tasting notes").assertDoesNotExist()
        assertEquals(Journal(), repository.state.value.brews.first { it.id == recent.id }.journal)
    }
}
