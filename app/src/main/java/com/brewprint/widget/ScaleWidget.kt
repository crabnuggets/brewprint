package com.brewprint.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.TextAppearanceSpan
import android.text.style.TypefaceSpan
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.VisibleForTesting
import com.brewprint.MainActivity
import com.brewprint.R
import com.brewprint.data.*
import com.brewprint.scale.ScaleLink
import com.brewprint.scale.WidgetScale
import com.brewprint.timer.EXTRA_OPEN_DRAFT
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch

const val ACTION_TARE = "com.brewprint.widget.TARE"
const val ACTION_POWER = "com.brewprint.widget.POWER"
const val ACTION_POWER_OFF = "com.brewprint.widget.POWER_OFF"
/** The notification's "Turn off scale", which needs no confirmation. */
const val ACTION_TURN_OFF = "com.brewprint.widget.TURN_OFF"
const val ACTION_CONNECT = "com.brewprint.widget.CONNECT"
const val ACTION_CANCEL = "com.brewprint.widget.CANCEL"
const val ACTION_DISCONNECT = "com.brewprint.widget.DISCONNECT"
/** The scale a command was shown for, so a tap that lands after the scale in use changed does nothing. */
const val EXTRA_ADDRESS = "com.brewprint.widget.ADDRESS"
/** The widget hold a "Disconnect", "Cancel" or notification "Turn off scale" belongs to; see [WidgetScale.session]. */
const val EXTRA_SESSION = "com.brewprint.widget.SESSION"
/** The power button tap a widget "Turn off scale" belongs to; see [WidgetScale.attempt]. */
const val EXTRA_ATTEMPT = "com.brewprint.widget.ATTEMPT"

/**
 * A tap on the widget or the "Scale connection" notification. The hold is in the intent's data as well as its extras,
 * so each hold gets its own PendingIntent: a later hold can't update an earlier hold's buttons to its own.
 */
fun widgetIntent(context: Context, action: String, address: String?): Intent =
    Intent(action, Uri.parse("brewprint-widget://hold/${WidgetScale.session}/${WidgetScale.attempt}")).setClass(context, ScaleWidgetReceiver::class.java)
        .putExtra(EXTRA_ADDRESS, address).putExtra(EXTRA_SESSION, WidgetScale.session).putExtra(EXTRA_ATTEMPT, WidgetScale.attempt)
const val EXTRA_OPEN_SCALE = "com.brewprint.OPEN_SCALE"
const val EXTRA_OPEN_SETTINGS = "com.brewprint.OPEN_SETTINGS"

/** The widget's redraws are at most this often, however fast readings arrive. */
private const val DRAW_MILLIS = 250L
/**
 * The smallest cell the full layout, with the Brewprint tile, fits: anything smaller gets the compact layout. Narrower
 * than this, Tare and the power button don't fit side by side either, so the power button goes.
 */
private const val FULL_WIDTH_DP = 140
private const val FULL_HEIGHT_DP = 148
/** Narrower than this, the full layout shows the tile without the scale's name. */
private const val NAME_WIDTH_DP = 150
/** Shorter than this, the full layout uses the short notes and a one-line waiting title. */
private const val TALL_HEIGHT_DP = 160
/** The note's text size; see widget_scale_body. */
private const val NOTE_SP = 12f
/** From this text size the scale's name goes and the notes are short, at any cell size. */
private const val LARGE_TEXT = 1.3f

fun openScaleIntent(context: Context): Intent =
    Intent(context, MainActivity::class.java).putExtra(EXTRA_OPEN_SCALE, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

/** The 2x2 scale widget. See "Scale widget" in docs/ux.md; [WidgetScale] holds the scale for it. */
class ScaleWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        watch(context)
        draw(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = draw(context)

    override fun onEnabled(context: Context) = WidgetScale.observe(context)

    override fun onDisabled(context: Context) {
        WidgetScale.observe(context)
        WidgetScale.release(context, stayedOn = false)
    }

    companion object {
        private var watching = false

        /** Redraws the widgets whenever what they show changes, for as long as the process lives. */
        fun watch(context: Context) {
            if (watching) return
            watching = true
            val app = context.applicationContext
            val brew = ScaleLink.brew(app)
            MainScope().launch {
                combine(BrewRepository.get(app).state, brew.live, ScaleLink.status, WidgetScale.hold, WidgetScale.confirmOff) { _, _, _, _, _ -> }
                    .conflate()
                    .collect { draw(app); delay(DRAW_MILLIS) }
            }
            // Nothing is drawn while the screen is off; it is drawn again as soon as it comes on.
            app.registerReceiver(object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) = draw(context)
            }, IntentFilter(Intent.ACTION_SCREEN_ON))
        }

        fun draw(context: Context) {
            val app = context.applicationContext
            val manager = AppWidgetManager.getInstance(app) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(app, ScaleWidget::class.java))
            if (ids.isEmpty()) return
            val view = view(app)
            // Readings aren't drawn with the screen off, but a release is, in case Brewprint is gone when it comes on.
            if (view is WidgetView.Reading && app.getSystemService(PowerManager::class.java)?.isInteractive == false) return
            ids.forEach { id -> runCatching { manager.updateAppWidget(id, views(app, view, manager.getAppWidgetOptions(id))) } }
        }

        private fun view(context: Context): WidgetView {
            val state = BrewRepository.get(context).state.value
            val connected = state.scale?.address?.let { ScaleLink.status.value[it]?.on } == true
            return widgetView(state, ScaleLink.brew(context).live.value, connected, ScaleLink.allowed(context), WidgetScale.hold.value, WidgetScale.confirmOff.value)
        }

        /** The full layout where it fits, and the compact one on a short or narrow cell. See [build]. */
        private fun views(context: Context, view: WidgetView, options: Bundle): RemoteViews {
            if (Build.VERSION.SDK_INT >= 31) {
                fun size(width: Int, height: Int) = SizeF(width.toFloat(), height.toFloat())
                return RemoteViews(mapOf(
                    size(0, 0) to build(context, view, compact = true, narrow = true),
                    size(FULL_WIDTH_DP, 0) to build(context, view, compact = true),
                    size(FULL_WIDTH_DP, FULL_HEIGHT_DP) to build(context, view, compact = false, wide = false, tall = false),
                    size(NAME_WIDTH_DP, FULL_HEIGHT_DP) to build(context, view, compact = false, tall = false),
                    size(FULL_WIDTH_DP, TALL_HEIGHT_DP) to build(context, view, compact = false, wide = false),
                    size(NAME_WIDTH_DP, TALL_HEIGHT_DP) to build(context, view, compact = false),
                ))
            }
            // In portrait the cell is the narrowest width and the tallest height Android gives.
            val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
            val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
            val narrow = width in 1 until FULL_WIDTH_DP
            return build(context, view, compact = narrow || height in 1 until FULL_HEIGHT_DP, narrow = narrow,
                wide = width !in 1 until NAME_WIDTH_DP, tall = height !in 1 until TALL_HEIGHT_DP)
        }

        /**
         * The widget for one cell size. [compact] has no header; [narrow] has no power button. In the full layout, a
         * cell that isn't [wide] shows the tile without the scale's name, and one that isn't [tall] uses the short
         * notes. Large text does both at any size.
         */
        @VisibleForTesting
        internal fun build(context: Context, shown: WidgetView, compact: Boolean, narrow: Boolean = false, wide: Boolean = true, tall: Boolean = true): RemoteViews {
            // With no power button to cancel it, the narrowest layout never shows "Turn off", even if a wider
            // copy of the widget asked for it.
            val view = if (narrow && shown is WidgetView.Reading) shown.copy(confirmOff = false) else shown
            val views = RemoteViews(context.packageName, if (compact) R.layout.widget_scale_compact else R.layout.widget_scale)
            val address = BrewRepository.get(context).state.value.scale?.address
            val large = context.resources.configuration.fontScale >= LARGE_TEXT
            if (!compact) {
                // The tile stays at the top end when the name goes.
                val name = (view as? WidgetView.NotConnected)?.name ?: (view as? WidgetView.Reading)?.name
                views.setViewVisibility(R.id.widget_name, if (name != null && wide && !large) View.VISIBLE else View.INVISIBLE)
                if (name != null) views.setTextViewText(R.id.widget_name, name)
            }
            // The body: the reading with its note, or a title.
            views.setContentDescription(R.id.widget_body, view.spoken)
            val open = if (view == WidgetView.NoScale) Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) else openScaleIntent(context)
            views.setOnClickPendingIntent(R.id.widget_body, activity(context, 1, open))
            if (view is WidgetView.Reading) {
                views.setViewVisibility(R.id.widget_grams, View.VISIBLE)
                views.setViewVisibility(R.id.widget_title_row, View.GONE)
                val dim = view.grams == null || view.taring
                views.setTextViewText(R.id.widget_grams, reading(context, view.grams))
                views.color(context, R.id.widget_grams, "setTextColor", if (dim) R.color.widget_dim else R.color.widget_on)
                // The note's line is kept when there is no note, so the reading doesn't move.
                val short = compact || !tall || large
                val note = view.note(short)
                views.setViewVisibility(R.id.widget_note_row, if (note != null) View.VISIBLE else View.INVISIBLE)
                views.setViewVisibility(R.id.widget_note_spinner, if (view.taring && view.grams != null) View.VISIBLE else View.GONE)
                // A failed tare asks for a look, so it is set apart from the passing notes: in the reading's tone, at medium.
                val warn = note != null && note != view.copy(tareFailed = false).note(short)
                views.setTextViewText(R.id.widget_note, if (warn && note != null) SpannableString(note).apply { setSpan(TypefaceSpan("sans-serif-medium"), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) } else note.orEmpty())
                views.color(context, R.id.widget_note, "setTextColor", if (warn) R.color.widget_on else R.color.widget_dim)
                // In the compact layout the note stops growing at 1.3 times, so it keeps to its line under the reading.
                if (compact) views.setTextViewTextSize(R.id.widget_note, TypedValue.COMPLEX_UNIT_DIP, NOTE_SP * minOf(context.resources.configuration.fontScale, LARGE_TEXT))
            } else {
                views.setViewVisibility(R.id.widget_grams, View.GONE)
                views.setViewVisibility(R.id.widget_note_row, View.GONE)
                views.setViewVisibility(R.id.widget_title_row, View.VISIBLE)
                views.setViewVisibility(R.id.widget_title_spinner, if (view is WidgetView.Waiting) View.VISIBLE else View.GONE)
                views.setTextViewText(R.id.widget_title, view.title)
                // On a short cell "Turn the scale on" keeps to one line, under a smaller spinner, so it fits above the action.
                // Both are set every time, since a launcher may reapply these views over the last ones it drew.
                if (!compact) {
                    views.setInt(R.id.widget_title, "setMaxLines", if (!tall && view is WidgetView.Waiting) 1 else 2)
                    if (Build.VERSION.SDK_INT >= 31) {
                        val spinner = if (tall) 16f else 14f
                        views.setViewLayoutWidth(R.id.widget_title_spinner, spinner, TypedValue.COMPLEX_UNIT_DIP)
                        views.setViewLayoutHeight(R.id.widget_title_spinner, spinner, TypedValue.COMPLEX_UNIT_DIP)
                        views.setViewLayoutMargin(R.id.widget_title_spinner, RemoteViews.MARGIN_BOTTOM, if (tall) 6f else 4f, TypedValue.COMPLEX_UNIT_DIP)
                    }
                }
            }
            // The one action. One that does nothing now, such as Tare while taring, is quieter than one that does.
            val button = view.button()
            views.setTextViewText(R.id.widget_button, button.label)
            views.setContentDescription(R.id.widget_button, button.spoken)
            views.setInt(R.id.widget_button, "setBackgroundResource",
                if (!button.enabled) R.drawable.widget_button_off else if (button.primary) R.drawable.widget_button_primary else R.drawable.widget_button_soft)
            views.color(context, R.id.widget_button, "setTextColor", if (!button.enabled) R.color.widget_off_text else if (button.primary) R.color.widget_inverse else R.color.widget_on)
            views.setBoolean(R.id.widget_button, "setEnabled", button.enabled)
            views.setOnClickPendingIntent(R.id.widget_button, action(context, button.action, address))
            // The power button: it stays while "Turn off scale" waits, filled, so tapping it again cancels.
            val power = if (narrow) WidgetPower.HIDDEN else view.power
            views.setViewVisibility(R.id.widget_power, if (power == WidgetPower.HIDDEN) View.GONE else View.VISIBLE)
            if (power != WidgetPower.HIDDEN) {
                val armed = power == WidgetPower.ARMED
                views.setContentDescription(R.id.widget_power, if (armed) "Cancel turning off scale" else "Turn off scale")
                views.setOnClickPendingIntent(R.id.widget_power, broadcast(context, ACTION_POWER, address))
                views.setInt(R.id.widget_power, "setBackgroundResource", if (armed) R.drawable.widget_button_primary else R.drawable.widget_button_soft)
                views.color(context, R.id.widget_power_icon, "setColorFilter", if (armed) R.color.widget_inverse else R.color.widget_on)
            }
            return views
        }

        /**
         * "15.2 g", with the number semibold and the unit smaller, regular and lighter, or "– g" with no reading: a
         * regular dash, with a full space before the unit. The view is regular and the number is the span: a regular
         * span on a semibold view would be drawn fake bold.
         */
        private fun reading(context: Context, grams: Double?): CharSequence {
            val number = grams?.let(::widgetGrams)
            val text = SpannableString(if (number != null) "$number g" else "– g")
            val unit = number?.length ?: (text.length - 1)
            if (number != null) text.setSpan(TextAppearanceSpan(context, R.style.WidgetStrong), 0, unit, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            text.setSpan(RelativeSizeSpan(0.4f), unit, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            text.setSpan(ForegroundColorSpan(context.getColor(R.color.widget_dim)), unit, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            return text
        }

        /** Sets a color from a resource, resolved by the launcher from Android 12 so it follows a change of appearance at once. */
        private fun RemoteViews.color(context: Context, id: Int, method: String, color: Int) {
            if (Build.VERSION.SDK_INT >= 31) setColor(id, method, color) else setInt(id, method, context.getColor(color))
        }

        private fun action(context: Context, action: WidgetAction, address: String?): PendingIntent = when (action) {
            WidgetAction.TARE -> broadcast(context, ACTION_TARE, address)
            WidgetAction.TURN_OFF -> broadcast(context, ACTION_POWER_OFF, address)
            WidgetAction.CONNECT -> broadcast(context, ACTION_CONNECT, address)
            WidgetAction.CANCEL -> broadcast(context, ACTION_CANCEL, address)
            WidgetAction.RESUME_BREW -> activity(context, 2, Intent(context, MainActivity::class.java).putExtra(EXTRA_OPEN_DRAFT, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            WidgetAction.PAIR -> activity(context, 3, Intent(context, MainActivity::class.java).putExtra(EXTRA_OPEN_SETTINGS, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            WidgetAction.ANDROID_SETTINGS -> activity(context, 4, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }

        private fun broadcast(context: Context, action: String, address: String?): PendingIntent =
            PendingIntent.getBroadcast(context, action.hashCode(), widgetIntent(context, action, address), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        private fun activity(context: Context, code: Int, intent: Intent): PendingIntent =
            PendingIntent.getActivity(context, code, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
}

/** Taps on the widget's buttons and the "Scale connection" notification's actions. Not exported, so only they reach it. */
class ScaleWidgetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val address = intent.getStringExtra(EXTRA_ADDRESS)
        val session = intent.getIntExtra(EXTRA_SESSION, -1)
        when (intent.action) {
            ACTION_TARE -> WidgetScale.tare(context, address)
            ACTION_POWER -> WidgetScale.togglePower(context)
            ACTION_POWER_OFF -> WidgetScale.powerOff(context, address, shown = intent.getIntExtra(EXTRA_ATTEMPT, -1))
            ACTION_TURN_OFF -> WidgetScale.powerOff(context, address, from = session)
            ACTION_CONNECT -> WidgetScale.connect(context)
            ACTION_CANCEL -> WidgetScale.releaseFrom(context, session, WidgetHold.WAITING)
            ACTION_DISCONNECT -> WidgetScale.releaseFrom(context, session, WidgetHold.HOLDING)
        }
        ScaleWidget.watch(context)
        ScaleWidget.draw(context)
    }
}
