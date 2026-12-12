package com.brewprint.ui

import android.content.ContextWrapper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import com.brewprint.data.*
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A recipe's page in the Library: its figures, details and pours, on a tall screen so a screenshot holds the page. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w411dp-h1500dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RecipePageTest {
    private val screenshots = File(System.getProperty("user.home"), ".cache/brewprint-android/recipes/screenshots")
    @get:Rule val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    @get:Rule val temporary = TemporaryFolder()

    private val kurasu = Recipe(name = "Kurasu Iced Pour-Over", dose = 16.0, drinkStyle = DrinkStyle.ICED, iceGrams = 70.0, waterTempC = 91, targetFinishSeconds = 130,
        grindDescription = "Medium-fine", sourceUrl = "https://kurasu.kyoto/pages/iced", notes = "Put the ice in the server before the first pour. Swirl the server before serving.",
        pulses = listOf(Pulse(water = 40.0, pourSeconds = 10, waitSeconds = 35, notes = "Stir gently 3 times"), Pulse(water = 60.0, pourSeconds = 15, waitSeconds = 15, notes = "Swirl the brewer once"),
            Pulse(water = 50.0, pourSeconds = 15)))
    private val batch = Recipe(name = "Competition batch brew, six pours", dose = 62.5, waterTempC = 96, targetFinishSeconds = 690,
        grindDescription = "Medium-coarse, a touch finer than for a French press, 30 clicks on the C40", sourceUrl = "https://perfectdailygrind.com/batch",
        pulses = listOf(Pulse("Bloom", 125.0, 20, 40, "Stir until no dry grounds are left"), Pulse(water = 175.0, pourSeconds = 30, waitSeconds = 90),
            Pulse("Centre pour, slow and low, in small circles", 175.0, 30, 90), Pulse(water = 175.0, pourSeconds = 30, waitSeconds = 90),
            Pulse(water = 175.0, pourSeconds = 30, waitSeconds = 150), Pulse(water = 175.0, pourSeconds = 30, notes = "Swirl once the bed is level")))

    private fun show(recipe: Recipe, name: String, appearance: Appearance = Appearance.LIGHT, theme: Theme = Theme.MONOCHROME, fontScale: Float = 1f) {
        val data = temporary.newFolder("data")
        val repository = BrewRepository(object : ContextWrapper(RuntimeEnvironment.getApplication()) { override fun getFilesDir(): File = data })
        repository.upsertRecipe(recipe).getOrThrow()
        compose.setContent {
            val state by repository.state.collectAsState()
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) { BrewprintTheme(appearance, theme) { BrewprintApp(state, repository) } }
        }
        compose.openLibrarySection("recipes")
        compose.onNodeWithText(recipe.name).performClick()
        compose.onNodeWithText("Pours").assertExists()
        screenshots.mkdirs()
        val bitmap = compose.runOnIdle {
            val view = compose.activity.window.decorView
            android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888).also { view.draw(android.graphics.Canvas(it)) }
        }
        File(screenshots, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }

    /** The left and right edges of a figure, to tell whether two share a row. */
    private fun bounds(description: String) = compose.onNodeWithContentDescription(description).fetchSemanticsNode().boundsInRoot

    @Test fun `an iced recipe leads with its coffee, water and ratio, then its details, pours and source`() {
        show(kurasu, "recipe-page-iced")
        val coffee = bounds("Coffee dose, 16 grams")
        val water = bounds("Total brew water, 150 grams, plus 70 grams of ice")
        val ratio = bounds("Brew ratio 1 to 9.4, 1 to 13.8 with ice")
        // Three across.
        assert(coffee.top == water.top && water.top == ratio.top && coffee.right <= water.left && water.right <= ratio.left)
        compose.onNodeWithText("+ 70 g ice", useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription("Water temperature 91 degrees Celsius").assertExists()
        compose.onNodeWithContentDescription("Target finish 2 minutes 10 seconds into the brew").assertExists()
        compose.onNodeWithContentDescription("Pulse 1, starts at the first pour, pour to 40 grams total. Add 40 grams over 10 seconds, then wait 35 seconds. Stir gently 3 times.").assertExists()
        compose.onNodeWithContentDescription("Pulse 3, starts 1 minute 15 seconds into the brew, pour to 150 grams total. Add 50 grams over 15 seconds.").assertExists()
        compose.onNodeWithContentDescription("Scheduled pours end 1 minute 30 seconds into the brew. Allow for drawdown.").assertExists()
        // The source ends the page, under the preparation notes.
        val notes = compose.onNodeWithText("Preparation notes").fetchSemanticsNode().boundsInRoot
        assert(compose.onNodeWithContentDescription("Open the recipe's source, kurasu.kyoto").fetchSemanticsNode().boundsInRoot.top > notes.bottom)
    }

    @Test fun `an iced recipe without an ice amount still says it has ice`() {
        show(Recipe(name = "Flash brew, one pour", dose = 20.0, drinkStyle = DrinkStyle.ICED, waterTempC = 94, pulses = listOf(Pulse(water = 200.0, pourSeconds = 45))), "recipe-page-one-pour")
        compose.onNodeWithContentDescription("Total brew water, 200 grams, plus ice").assertExists()
        compose.onNodeWithContentDescription("Brew ratio 1 to 10").assertExists()
        compose.onNodeWithContentDescription("Pulse 1, starts at the first pour, pour to 200 grams total. Add 200 grams over 45 seconds.").assertExists()
    }

    @Test fun `a hot recipe with no details shows only its figures`() {
        show(Recipe(name = "Three-pulse filter", dose = 15.0, pulses = listOf(Pulse("Bloom", 60.0, 10, 30), Pulse(water = 90.0, pourSeconds = 20, waitSeconds = 20), Pulse(water = 90.0, pourSeconds = 20))), "recipe-page-hot")
        compose.onNodeWithContentDescription("Total brew water, 240 grams").assertExists()
        compose.onNodeWithText("Water temp").assertDoesNotExist()
        compose.onNodeWithText("Source").assertDoesNotExist()
    }

    @Test fun `capture the recipe page in the blueprint`() = show(kurasu, "recipe-page-blueprint-dark", Appearance.DARK, Theme.BLUEPRINT)

    @Config(qualifiers = "w411dp-h2000dp-xxhdpi")
    @Test fun `long values keep three figures across where they fit, and a long grind size goes under its label`() {
        show(batch, "recipe-page-long")
        val coffee = bounds("Coffee dose, 62.5 grams")
        val ratio = bounds("Brew ratio 1 to 16")
        assert(coffee.top == ratio.top)
        // The grind size runs to two lines under its label, so its row is more than twice as tall as a one-line row.
        assert(bounds("Grind size, Medium-coarse, a touch finer than for a French press, 30 clicks on the C40").height > bounds("Target finish 11 minutes 30 seconds into the brew").height * 2)
    }

    private val icedBatch = batch.copy(name = "Batch brew", drinkStyle = DrinkStyle.ICED, iceGrams = 250.0, grindDescription = "", targetFinishSeconds = null)

    @Config(qualifiers = "w360dp-h1500dp-xxhdpi")
    @Test fun `figures that do not fit three across put the ratio on its own row`() {
        show(icedBatch, "recipe-page-narrow")
        val coffee = bounds("Coffee dose, 62.5 grams")
        val water = bounds("Total brew water, 1000 grams, plus 250 grams of ice")
        val ratio = bounds("Brew ratio 1 to 16, 1 to 20 with ice")
        assert(coffee.top == water.top && ratio.top >= water.bottom && ratio.left == coffee.left)
    }

    @Config(qualifiers = "w360dp-h2000dp-xxhdpi")
    @Test fun `capture the recipe page with text at 130 percent`() = show(kurasu, "recipe-page-large-text", fontScale = 1.3f)

    @Config(qualifiers = "w320dp-h4000dp-xxhdpi")
    @Test fun `figures that do not fit two across stack`() {
        show(icedBatch, "recipe-page-stacked", fontScale = 2f)
        val coffee = bounds("Coffee dose, 62.5 grams")
        val water = bounds("Total brew water, 1000 grams, plus 250 grams of ice")
        val ratio = bounds("Brew ratio 1 to 16, 1 to 20 with ice")
        assert(water.top >= coffee.bottom && ratio.top >= water.bottom)
    }
}
