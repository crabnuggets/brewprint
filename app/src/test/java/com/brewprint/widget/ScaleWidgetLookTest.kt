package com.brewprint.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import com.brewprint.data.WidgetView
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Draws the widget in each state and cell size, in light, dark and at the largest text, to compare with the design
 * canvas's Scale widget boards. The sheets go to ~/.cache/brewprint-android/widget.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScaleWidgetLookTest {
    private val directory = File(System.getProperty("user.home"), ".cache/brewprint-android/widget")
    private val reading = WidgetView.Reading("TIMEMORE Dot", 18.4)

    private class Cell(val width: Int, val height: Int) {
        val compact get() = width < 140 || height < 148
    }

    private val states = listOf(
        reading, reading.copy(taring = true), reading.copy(tareFailed = true), reading.copy(confirmOff = true),
        reading.copy(grams = null), reading.copy(brewing = true), reading.copy(grams = -999.9, tareFailed = true),
        WidgetView.NotConnected("TIMEMORE Dot"), WidgetView.Waiting("TIMEMORE Dot"), WidgetView.NoScale, WidgetView.Blocked,
    )
    private val cells = listOf(Cell(176, 176), Cell(154, 155), Cell(140, 148), Cell(176, 110), Cell(110, 110))

    @Test fun light() = sheet("light")

    @Test @Config(qualifiers = "+night") fun dark() = sheet("dark")

    @Test fun `largest text`() {
        RuntimeEnvironment.setFontScale(1.3f)
        sheet("large")
    }

    private fun sheet(name: String) {
        val context: Context = RuntimeEnvironment.getApplication()
        val density = context.resources.displayMetrics.density
        val gap = (16 * density).toInt()
        val width = cells.sumOf { (it.width * density).toInt() + gap } + gap
        val height = states.size * ((176 * density).toInt() + gap) + gap
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(if (name == "dark") 0xFF000000.toInt() else 0xFFD8D8DE.toInt())
        states.forEachIndexed { row, state ->
            var x = gap
            cells.forEach { cell ->
                val views = ScaleWidget.build(context, state, cell.compact, narrow = cell.width < 140, wide = cell.width >= 150, tall = cell.height >= 160)
                val frame = FrameLayout(context)
                frame.addView(views.apply(context, frame))
                val w = (cell.width * density).toInt()
                val h = (cell.height * density).toInt()
                frame.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
                frame.layout(0, 0, w, h)
                canvas.save()
                canvas.translate(x.toFloat(), (gap + row * ((176 * density).toInt() + gap)).toFloat())
                frame.draw(canvas)
                canvas.restore()
                x += w + gap
            }
        }
        directory.mkdirs()
        File(directory, "$name.png").outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        bitmap.recycle()
    }
}
