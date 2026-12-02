package com.brewprint.scale

import android.app.NotificationManager
import android.appwidget.AppWidgetManager
import android.companion.CompanionDeviceManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityManager
import com.brewprint.data.*
import com.brewprint.timer.BrewTimerService
import com.brewprint.widget.ScaleWidget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** How long a power off is given to reach the scale before the widget lets it go. */
private const val POWER_OFF_MILLIS = 600L

/**
 * The scale widget's own hold on the scales, beside the app on screen and a scale brew: see "Scale widget" in
 * docs/ux.md. It waits for a paired scale to come on, then holds the scale in use until 3 minutes pass without use,
 * "Disconnect", the scale turning off, or power off. Everything runs on the main thread.
 */
object WidgetScale {
    private val handler = Handler(Looper.getMainLooper())
    private val mutableHold = MutableStateFlow<WidgetHold?>(null)
    /** What the widget is doing with the scales, or null while it holds none. */
    val hold: StateFlow<WidgetHold?> = mutableHold.asStateFlow()
    private val mutableConfirm = MutableStateFlow(false)
    /** "Turn off scale" is showing in place of "Tare". */
    val confirmOff: StateFlow<Boolean> = mutableConfirm.asStateFlow()
    private var waitingSince = 0L
    /** Counts taps that show "Turn off scale", so a late tap on an earlier one does nothing. */
    var attempt = 0
        private set
    private var confirmUntil = 0L
    /** Counts holds, so a notification or widget tap meant for an earlier hold or wait does nothing. */
    var session = 0
        private set
    private var idle = WidgetIdle(0)
    /** Scales the widget let go: neither wake on scale nor leaving from the Scale screen takes them back. */
    private val released = WidgetReleased()
    /** Scales Brewprint let go when it left from another screen: only wake on scale leaves them be. */
    private val left = WidgetReleased()
    private var app: Context? = null
    private val check = Runnable { app?.let(::check) }
    private val unconfirm = Runnable { mutableConfirm.value = false }
    private var observed: Pair<Boolean, List<String>>? = null

    /** True while the Scale screen is on screen: leaving Brewprint from it hands the scale in use to the widget. */
    @Volatile var weighing = false

    fun placed(context: Context): Boolean =
        AppWidgetManager.getInstance(context)?.getAppWidgetIds(ComponentName(context, ScaleWidget::class.java))?.isNotEmpty() == true

    /** Whether the connection notification can show. Wake on scale needs it, so a hold is never invisible. */
    private fun canNotify(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        if (!manager.areNotificationsEnabled()) return false
        return manager.getNotificationChannel(ScaleHoldService.CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    private fun connected(state: AppState): Boolean = state.scale?.address?.let { ScaleLink.status.value[it]?.on } == true

    /** "Connect" on the widget: the scale in use if it is on, otherwise the first paired scale that comes on. */
    fun connect(context: Context) {
        released.clear()
        left.clear()
        start(context)
    }

    private fun start(context: Context) {
        val app = context.applicationContext
        this.app = app
        val state = BrewRepository.get(app).state.value
        if (state.scale == null || !ScaleLink.allowed(app)) return
        val now = System.currentTimeMillis()
        session++
        waitingSince = now
        idle = WidgetIdle(now)
        mutableHold.value = if (connected(state)) WidgetHold.HOLDING else WidgetHold.WAITING
        ScaleHoldService.start(app)
        ScaleLink.sync(app)
        schedule()
    }

    /**
     * Lets the scales go. [stayedOn] is true when the scale in use is still on, as after "Disconnect" or 3 minutes
     * without use: its next report from Android, which comes once it advertises again, is then ignored.
     */
    fun release(context: Context, stayedOn: Boolean) {
        if (mutableHold.value == null) return
        val app = context.applicationContext
        val state = BrewRepository.get(app).state.value
        if (stayedOn) state.scale?.address?.let(released::add)
        mutableHold.value = null
        mutableConfirm.value = false
        handler.removeCallbacks(check)
        handler.removeCallbacks(unconfirm)
        ScaleLink.sync(app)
    }

    /**
     * "Cancel" from a wait or "Disconnect" from a hold, numbered [from]. One from an earlier hold, or a "Cancel" that
     * lands once the scale has come on, does nothing.
     */
    fun releaseFrom(context: Context, from: Int, phase: WidgetHold) {
        if (from == session && mutableHold.value == phase) release(context, stayedOn = phase == WidgetHold.HOLDING)
    }

    /** Android reports a paired scale has come on: wake on scale. */
    fun appeared(context: Context, address: String) {
        if (released.has(address) || left.has(address)) return
        val app = context.applicationContext
        val state = BrewRepository.get(app).state.value
        if (mutableHold.value != null || BrewTimerService.appOpen || state.scaleBrewRunning(System.currentTimeMillis())) return
        if (state.pairedScales.none { it.address.equals(address, ignoreCase = true) }) return
        if (!placed(app) || !canNotify(app)) return
        start(app)
    }

    /** Android reports a paired scale has gone. */
    fun gone(address: String) {
        released.gone(address)
        left.gone(address)
    }

    /**
     * Brewprint is leaving the screen. From the Scale screen, with a widget placed, the widget takes over the scale in
     * use. Otherwise the scales are let go as before, and their reports once they advertise again are ignored.
     */
    fun appLeaving(context: Context) {
        val app = context.applicationContext
        val state = BrewRepository.get(app).state.value
        if (!placed(app) || state.scaleBrewRunning(System.currentTimeMillis())) return
        val inUse = state.scale?.address
        if (weighing && connected(state) && mutableHold.value == null && inUse != null && !released.has(inUse)) return start(app)
        if (mutableHold.value == null) ScaleLink.status.value.filterValues { it.on }.keys.forEach(left::add)
    }

    /** Brewprint came on screen: it holds the scales itself, so the widget lets go and its notification goes. */
    fun appOpened(context: Context) = release(context, stayedOn = false)

    /** A tap on the widget. */
    fun used() {
        idle.use(System.currentTimeMillis())
        schedule()
    }

    /** A reading from the scale in use, which counts as use once it moves far enough. */
    fun reading(grams: Double, now: Long) {
        if (mutableHold.value == WidgetHold.HOLDING) idle.reading(grams, now)
    }

    /** The paired scales' connections changed: the scale waited for came on, or the scale held went. */
    fun statusChanged() {
        val app = app ?: return
        val state = BrewRepository.get(app).state.value
        when (mutableHold.value) {
            WidgetHold.WAITING -> if (connected(state)) {
                idle = WidgetIdle(System.currentTimeMillis())
                mutableHold.value = WidgetHold.HOLDING
                ScaleLink.sync(app)
                schedule()
            }
            WidgetHold.HOLDING -> if (!connected(state)) release(app, stayedOn = false)
            null -> {}
        }
        // A confirmation belongs to the connection it was shown for.
        if (!connected(state)) { handler.removeCallbacks(unconfirm); mutableConfirm.value = false }
    }

    /** The hold's service ended without a release, as when Android stopped it. */
    fun serviceEnded(context: Context) = release(context, stayedOn = false)

    private fun schedule() {
        handler.removeCallbacks(check)
        val at = when (mutableHold.value) {
            WidgetHold.WAITING -> waitingSince + WIDGET_HOLD_MILLIS
            WidgetHold.HOLDING -> idle.endsAt()
            null -> return
        }
        handler.postDelayed(check, (at - System.currentTimeMillis()).coerceAtLeast(0) + 50)
    }

    private fun check(context: Context) {
        val now = System.currentTimeMillis()
        when (mutableHold.value) {
            WidgetHold.WAITING -> if (now >= waitingSince + WIDGET_HOLD_MILLIS) release(context, stayedOn = false) else schedule()
            WidgetHold.HOLDING -> if (now >= idle.endsAt()) release(context, stayedOn = true) else schedule()
            null -> {}
        }
    }

    /** The power button: shows "Turn off scale" in place of "Tare", or puts "Tare" back. */
    fun togglePower(context: Context) {
        if (!connected(BrewRepository.get(context.applicationContext).state.value)) return
        used()
        handler.removeCallbacks(unconfirm)
        mutableConfirm.value = !mutableConfirm.value
        if (!mutableConfirm.value) return
        val accessibility = context.getSystemService(AccessibilityManager::class.java)
        val wait = if (Build.VERSION.SDK_INT >= 29 && accessibility != null) {
            accessibility.getRecommendedTimeoutMillis(WIDGET_CONFIRM_MILLIS.toInt(), AccessibilityManager.FLAG_CONTENT_CONTROLS or AccessibilityManager.FLAG_CONTENT_TEXT).toLong()
        } else WIDGET_CONFIRM_MILLIS
        attempt++
        confirmUntil = System.currentTimeMillis() + wait
        handler.postDelayed(unconfirm, wait)
    }

    /** "Turn off scale" for [address]: ignored once a brew is using the scale, or for a scale no longer in use. */
    fun powerOff(context: Context, address: String?, from: Int? = null, shown: Int? = null) {
        val app = context.applicationContext
        // A tap on "Turn off scale" that lands after it timed out, was cancelled or the scale went does nothing. The
        // notification's own "Turn off scale" needs no confirmation, but only works for the hold that posted it.
        // The widget's must be the "Turn off scale" showing now, from the latest power button tap, within its time.
        val confirmed = if (from != null) from == session && mutableHold.value == WidgetHold.HOLDING
        else mutableConfirm.value && shown == attempt && System.currentTimeMillis() <= confirmUntil
        if (!confirmed || !BrewRepository.get(app).state.value.widgetMayCommand(address)) return
        handler.removeCallbacks(unconfirm)
        mutableConfirm.value = false
        ScaleLink.powerOff()
        val hold = session
        handler.postDelayed({ if (session == hold) release(app, stayedOn = false) }, POWER_OFF_MILLIS)
    }

    /** "Tare" for [address], with the same guard as [powerOff]. */
    fun tare(context: Context, address: String?) {
        val app = context.applicationContext
        val state = BrewRepository.get(app).state.value
        if (!state.widgetMayCommand(address) || !connected(state)) return
        used()
        val brew = ScaleLink.brew(app)
        brew.tare(System.currentTimeMillis())
        handler.postDelayed({ brew.expireTare(System.currentTimeMillis()) }, TARE_MILLIS + 50)
    }

    /** Asks Android to report the paired scales coming and going while a widget is placed (Android 12 and later). */
    fun observe(context: Context) {
        if (Build.VERSION.SDK_INT < 31) return
        val app = context.applicationContext
        val manager = app.getSystemService(CompanionDeviceManager::class.java) ?: return
        val paired = BrewRepository.get(app).state.value.pairedScales.map { it.address }
        val watch = placed(app)
        // Asked again only when the paired scales or the widgets change; Android keeps the request across restarts.
        if (observed == watch to paired) return
        observed = watch to paired
        @Suppress("DEPRECATION") // The request form needs Android 16; this one works from Android 12.
        paired.forEach { address -> runCatching { if (watch) manager.startObservingDevicePresence(address) else manager.stopObservingDevicePresence(address) } }
    }
}
