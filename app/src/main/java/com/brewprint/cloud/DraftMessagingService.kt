package com.brewprint.cloud

import com.brewprint.data.BrewRepository
import com.brewprint.scale.ScaleLog
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import java.util.Locale
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Receives the server's "drafts changed" message, which carries no draft content: the phone syncs, as it would on
 * opening, and shows its notifications from its own copy of the drafts. See docs/adr/0006.
 */
class DraftMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) = CloudSync.tokenChanged(applicationContext)

    override fun onMessageReceived(message: RemoteMessage) {
        if (message.data["type"] != "drafts") return
        // The app's own log shows whether the server's messages reach this phone, and how late, for "Export data".
        ScaleLog.get(applicationContext).add(draftsMessageLine(message.sentTime, System.currentTimeMillis(), message.priority, message.originalPriority))
        // Android gives a message about 20 seconds. A sync that takes longer runs on, and its drafts are announced
        // when it's done, for as long as Android keeps the app's process.
        val sync = CloudSync.syncNow(applicationContext)
        runBlocking { withTimeoutOrNull(15_000) { sync?.join() } }
        DraftNotifications.update(applicationContext, BrewRepository.get(applicationContext).state.value)
    }
}

/** The app's log line for a "drafts changed" message: how long after the server sent it, and at what priority. */
internal fun draftsMessageLine(sentAt: Long, receivedAt: Long, priority: Int, sentPriority: Int): String {
    fun name(priority: Int) = when (priority) {
        RemoteMessage.PRIORITY_HIGH -> "high"
        RemoteMessage.PRIORITY_NORMAL -> "normal"
        else -> "unknown"
    }
    // Android lowers a high-priority message's priority when it decides the app is using them too often.
    val lowered = if (priority != sentPriority) " (sent as ${name(sentPriority)})" else ""
    val seconds = String.format(Locale.ROOT, "%.1f", (receivedAt - sentAt) / 1000.0)
    return "Drafts message from the server arrived $seconds s after it was sent, at ${name(priority)} priority$lowered"
}
