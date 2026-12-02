package com.brewprint.scale

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.os.Build
import android.os.IBinder
import com.brewprint.R
import com.brewprint.data.BrewRepository
import com.brewprint.data.WidgetHold
import com.brewprint.widget.ACTION_CANCEL
import com.brewprint.widget.ACTION_DISCONNECT
import com.brewprint.widget.ACTION_TURN_OFF
import com.brewprint.widget.widgetIntent
import com.brewprint.widget.openScaleIntent
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

private const val NOTIFICATION_ID = 3

/**
 * Keeps the scale widget's hold on the scale with the app closed, as Android requires a foreground service for a
 * Bluetooth connection in the background, and shows it as the ongoing "Scale connection" notification.
 */
class ScaleHoldService : Service() {
    companion object {
        const val CHANNEL = "scale-connection"

        fun createChannel(context: Context) {
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(
                NotificationChannel(CHANNEL, "Scale connection", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "While the scale widget keeps the scale connected"
                    setShowBadge(false)
                },
            )
        }

        fun start(context: Context) {
            runCatching { context.startForegroundService(Intent(context, ScaleHoldService::class.java)) }
                .onFailure { WidgetScale.serviceEnded(context) }
        }
    }

    private val scope = MainScope()
    private var stopping = false
    /** The latest start, so stopping never drops a newer one that Android has not delivered yet. */
    private var lastStartId = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel(this)
        val repository = BrewRepository.get(this)
        scope.launch { combine(WidgetScale.hold, repository.state) { hold, state -> hold to state.scale?.name }.collect { (hold, name) -> render(hold, name) } }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        render(WidgetScale.hold.value, BrewRepository.get(this).state.value.scale?.name)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        // Android stopped the service while the widget still held the scale: let it go, so nothing claims to hold it.
        if (!stopping) WidgetScale.serviceEnded(this)
        super.onDestroy()
    }

    private fun render(hold: WidgetHold?, name: String?) {
        // Once stopping, this instance is done: a new hold gets a new service.
        if (stopping) return
        val notification = notification(hold, name ?: "The scale")
        val started = runCatching {
            if (Build.VERSION.SDK_INT >= 29) startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
            else startForeground(NOTIFICATION_ID, notification)
        }.isSuccess
        if (hold != null && started) return
        // A service started with startForegroundService must become foreground once before it may stop, and stops only
        // after its start has arrived. If a newer start is on its way, it renders again when it arrives.
        if (lastStartId != 0 && stopSelfResult(lastStartId)) {
            stopping = true
            scope.cancel()
            stopForeground(STOP_FOREGROUND_REMOVE)
        }
        if (!started) WidgetScale.serviceEnded(this)
    }

    private fun notification(hold: WidgetHold?, name: String): Notification {
        val address = BrewRepository.get(this).state.value.scale?.address
        val builder = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_scale)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(PendingIntent.getActivity(this, 10, openScaleIntent(this), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        return if (hold == WidgetHold.HOLDING) {
            builder.setContentTitle("$name is connected")
                .setContentText("Releases the scale after 3 minutes without use.")
                .action("Turn off scale", ACTION_TURN_OFF, address)
                .action("Disconnect", ACTION_DISCONNECT, address)
                .build()
        } else {
            builder.setContentTitle("Waiting for the scale")
                .setContentText("Turn the scale on.")
                .action("Cancel", ACTION_CANCEL, address)
                .build()
        }
    }

    private fun Notification.Builder.action(label: String, action: String, address: String?): Notification.Builder {
        val intent = widgetIntent(this@ScaleHoldService, action, address)
        val pending = PendingIntent.getBroadcast(this@ScaleHoldService, action.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return addAction(Notification.Action.Builder(Icon.createWithResource(this@ScaleHoldService, R.drawable.ic_scale), label, pending).build())
    }
}
