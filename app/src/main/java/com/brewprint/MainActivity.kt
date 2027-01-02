package com.brewprint

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brewprint.cloud.CloudSync
import com.brewprint.cloud.DraftNotifications
import com.brewprint.cloud.EXTRA_REVIEW_ID
import com.brewprint.cloud.EXTRA_REVIEW_KIND
import androidx.compose.runtime.mutableStateOf
import com.brewprint.ui.ReviewRequest
import com.brewprint.data.BrewRepository
import com.brewprint.data.Appearance
import com.brewprint.timer.BrewTimerService
import com.brewprint.update.Updater
import com.brewprint.timer.EXTRA_OPEN_DRAFT
import com.brewprint.runout.BreakNotification
import com.brewprint.runout.EXTRA_OPEN_BREW
import com.brewprint.scale.ScaleHoldService
import com.brewprint.scale.ScaleLink
import com.brewprint.scale.WidgetScale
import com.brewprint.widget.EXTRA_OPEN_SCALE
import com.brewprint.widget.EXTRA_OPEN_SETTINGS
import com.brewprint.scale.TARE_MILLIS
import android.os.Handler
import android.os.Looper
import com.brewprint.ui.BrewprintApp
import com.brewprint.ui.BrewprintTheme
import com.brewprint.ui.LocalScale
import com.brewprint.ui.ScaleUi

class MainActivity : ComponentActivity() {
    /** Counts requests from the live notification to show the brew in progress. */
    private var openDraft by mutableIntStateOf(0)
    /** Counts requests from the scale widget to show the Scale screen, and Settings for pairing a scale. */
    private var openScale by mutableIntStateOf(0)
    private var openSettings by mutableIntStateOf(0)
    /** Counts requests from a break's notification to show Brew. */
    private var openBrew by mutableIntStateOf(0)
    /** The draft a notification from Claude asked to review. */
    private var review by mutableStateOf<ReviewRequest?>(null)
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = BrewRepository.get(applicationContext)
        CloudSync.start(applicationContext)
        Updater.start(applicationContext, repository.state.value.betaReleases)
        DraftNotifications.createChannel(applicationContext)
        ScaleHoldService.createChannel(applicationContext)
        BreakNotification.createChannel(applicationContext)
        if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_OPEN_DRAFT, false)) openDraft++
        if (savedInstanceState == null) screenFrom(intent)
        if (savedInstanceState == null) reviewFrom(intent)
        setContent {
            val state by repository.state.collectAsStateWithLifecycle()
            val dark = state.appearance == Appearance.DARK || state.appearance == Appearance.SYSTEM && isSystemInDarkTheme()
            SideEffect {
                val style = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT) else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            LaunchedEffect(state.draft?.timer, state.timerSettings) { BrewTimerService.sync(this@MainActivity) }
            // A scale brew's timer starting or ending changes which scales are held.
            LaunchedEffect(state.scale, state.draft?.timer) { ScaleLink.sync(this@MainActivity) }
            LaunchedEffect(state.beans, state.brews) { BreakNotification.update(this@MainActivity, state) }
            val brew = ScaleLink.brew(this@MainActivity)
            val live by brew.live.collectAsStateWithLifecycle()
            // The tare's deadline is checked on time even if the scale sends nothing more.
            val statuses by ScaleLink.status.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalScale provides ScaleUi(live, statuses) {
                brew.tare(System.currentTimeMillis())
                handler.postDelayed({ brew.expireTare(System.currentTimeMillis()) }, TARE_MILLIS + 50)
            }) {
                BrewprintTheme(state.appearance, state.experiments.theme) { BrewprintApp(state, repository, openDraft, review, openScale, openSettings, openBrew) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_DRAFT, false)) openDraft++
        reviewFrom(intent)
        screenFrom(intent)
    }

    private fun screenFrom(intent: Intent) {
        if (intent.getBooleanExtra(EXTRA_OPEN_BREW, false)) openBrew++
        if (intent.getBooleanExtra(EXTRA_OPEN_SCALE, false)) openScale++
        if (intent.getBooleanExtra(EXTRA_OPEN_SETTINGS, false)) openSettings++
    }

    private fun reviewFrom(intent: Intent) {
        val kind = intent.getStringExtra(EXTRA_REVIEW_KIND) ?: return
        val id = intent.getStringExtra(EXTRA_REVIEW_ID) ?: return
        review = ReviewRequest(kind, id, (review?.number ?: 0) + 1)
    }

    override fun onStart() {
        super.onStart()
        BrewTimerService.appOpen = true
        DraftNotifications.appVisible = true
        // The app holds the scales itself while it is on screen, so the widget's hold and its notification end.
        WidgetScale.appOpened(this)
        BrewTimerService.clearFinished(this)
        BrewTimerService.sync(this)
        ScaleLink.sync(this)
        BreakNotification.update(this, BrewRepository.get(applicationContext).state.value)
        CloudSync.requestSync()
    }

    override fun onResume() {
        super.onResume()
        Updater.resumed()
    }

    override fun onStop() {
        BrewTimerService.appOpen = false
        DraftNotifications.appVisible = false
        WidgetScale.appLeaving(this)
        ScaleLink.sync(this)
        super.onStop()
    }
}
