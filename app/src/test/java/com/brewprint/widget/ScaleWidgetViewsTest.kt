package com.brewprint.widget

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import com.brewprint.R
import com.brewprint.data.WidgetView
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Applies the widget's real RemoteViews, as a launcher would, in each layout. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ScaleWidgetViewsTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val reading = WidgetView.Reading("Dot", 15.24)

    /** 176 x 176; a cell like 154 x 155; 140 x 148, the smallest full layout; compact; and under 140 dp wide. */
    private enum class Size(val compact: Boolean = false, val wide: Boolean = true, val tall: Boolean = true) {
        FULL, SHORT(tall = false), SLIM(wide = false, tall = false), COMPACT(compact = true), NARROW(compact = true)
    }

    private fun render(view: WidgetView, size: Size): View =
        ScaleWidget.build(context, view, size.compact, narrow = size == Size.NARROW, wide = size.wide, tall = size.tall).apply(context, FrameLayout(context))

    private fun View.text(id: Int) = findViewById<TextView>(id).text.toString()
    private fun View.shown(id: Int) = findViewById<View>(id).visibility == View.VISIBLE

    @Test fun `every view applies in every layout`() {
        val views = listOf(
            WidgetView.NoScale, WidgetView.Blocked, WidgetView.NotConnected("Dot"), WidgetView.Waiting("Dot"), reading,
            reading.copy(confirmOff = true), reading.copy(grams = null), reading.copy(taring = true), reading.copy(tareFailed = true),
            reading.copy(brewing = true),
        )
        for (view in views) for (size in Size.entries) assertNotNull("$view $size", render(view, size).findViewById(R.id.widget_button))
    }

    @Test fun `the reading shows with Tare and the power button where it fits`() {
        val full = render(reading, Size.FULL)
        assertEquals("15.2 g", full.text(R.id.widget_grams))
        assertEquals("Tare", full.text(R.id.widget_button))
        assertTrue(full.shown(R.id.widget_power))
        assertEquals("Dot", full.text(R.id.widget_name))
        assertTrue(full.shown(R.id.widget_name))
        assertTrue(render(reading, Size.SHORT).shown(R.id.widget_name))
        assertTrue(render(reading, Size.COMPACT).shown(R.id.widget_power))
        assertFalse(render(reading, Size.NARROW).shown(R.id.widget_power))
    }

    @Test fun `turning off shows where it can be cancelled, and never on the narrowest layout`() {
        val armed = reading.copy(confirmOff = true)
        for (size in listOf(Size.FULL, Size.COMPACT)) {
            val shown = render(armed, size)
            assertEquals("Turn off", shown.text(R.id.widget_button))
            assertEquals("Turn off scale", shown.findViewById<View>(R.id.widget_button).contentDescription)
            assertEquals("Cancel turning off scale", shown.findViewById<View>(R.id.widget_power).contentDescription)
        }
        val narrow = render(armed, Size.NARROW)
        assertEquals("Tare", narrow.text(R.id.widget_button))
        assertFalse(narrow.shown(R.id.widget_power))
    }

    @Test fun `notes shorten on short cells and in the compact layouts, and stay on one line`() {
        val failed = reading.copy(grams = 3.1, tareFailed = true)
        assertEquals("The scale didn't tare", render(failed, Size.FULL).text(R.id.widget_note))
        for (size in listOf(Size.SHORT, Size.SLIM, Size.COMPACT, Size.NARROW)) {
            val shown = render(failed, size)
            assertEquals("$size", "Didn't tare", shown.text(R.id.widget_note))
            assertEquals(1, shown.findViewById<TextView>(R.id.widget_note).maxLines)
        }
    }

    @Test fun `the note's line is kept with no note, so the reading doesn't move`() {
        for (size in Size.entries) assertEquals("$size", View.INVISIBLE, render(reading, size).findViewById<View>(R.id.widget_note_row).visibility)
        assertTrue(render(reading.copy(taring = true), Size.FULL).shown(R.id.widget_note_row))
    }

    @Test fun `a slim cell keeps the tile without the name`() {
        val slim = render(reading, Size.SLIM)
        assertTrue(slim.shown(R.id.widget_top))
        assertEquals(View.INVISIBLE, slim.findViewById<View>(R.id.widget_name).visibility)
        assertTrue(slim.shown(R.id.widget_power))
    }

    @Test fun `Tare does nothing while taring`() {
        assertFalse(render(reading.copy(taring = true), Size.FULL).findViewById<View>(R.id.widget_button).isEnabled)
    }

    @Test fun `on a short cell waiting keeps its title to one line`() {
        assertEquals(1, render(WidgetView.Waiting("Dot"), Size.SHORT).findViewById<TextView>(R.id.widget_title).maxLines)
        assertEquals(2, render(WidgetView.Waiting("Dot"), Size.FULL).findViewById<TextView>(R.id.widget_title).maxLines)
    }

    @Test fun `a title drawn over waiting on a short cell gets its two lines back`() {
        val shown = render(WidgetView.Waiting("Dot"), Size.SHORT)
        ScaleWidget.build(context, WidgetView.Blocked, compact = false, tall = false).reapply(context, shown)
        assertEquals(2, shown.findViewById<TextView>(R.id.widget_title).maxLines)
    }

    @Test fun `no reading has no power button and Tare unavailable`() {
        val silent = render(reading.copy(grams = null), Size.FULL)
        assertEquals("– g", silent.text(R.id.widget_grams))
        assertFalse(silent.shown(R.id.widget_power))
        assertFalse(silent.findViewById<View>(R.id.widget_button).isEnabled)
    }

    @Test fun `titles take the reading's place, and the short label keeps its spoken form`() {
        val blocked = render(WidgetView.Blocked, Size.NARROW)
        assertTrue(blocked.shown(R.id.widget_title_row))
        assertFalse(blocked.shown(R.id.widget_grams))
        assertEquals("Blocked by Android", blocked.text(R.id.widget_title))
        assertEquals("Android settings", blocked.text(R.id.widget_button))
        assertEquals("Open Android settings", blocked.findViewById<View>(R.id.widget_button).contentDescription)
        val waiting = render(WidgetView.Waiting("Dot"), Size.FULL)
        assertTrue(waiting.shown(R.id.widget_top))
        assertEquals(View.INVISIBLE, waiting.findViewById<View>(R.id.widget_name).visibility)
    }
}
