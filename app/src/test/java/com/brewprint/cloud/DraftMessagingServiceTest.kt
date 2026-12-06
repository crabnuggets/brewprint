package com.brewprint.cloud

import com.google.firebase.messaging.RemoteMessage
import org.junit.Assert.assertEquals
import org.junit.Test

class DraftMessagingServiceTest {
    @Test fun `the log line says how late the message came, and at what priority`() {
        assertEquals(
            "Drafts message from the server arrived 3.2 s after it was sent, at high priority",
            draftsMessageLine(1_795_400_000_000, 1_795_400_003_240, RemoteMessage.PRIORITY_HIGH, RemoteMessage.PRIORITY_HIGH),
        )
    }

    @Test fun `the log line says when Android lowered the message's priority`() {
        assertEquals(
            "Drafts message from the server arrived 95.0 s after it was sent, at normal priority (sent as high)",
            draftsMessageLine(1_795_400_000_000, 1_795_400_095_000, RemoteMessage.PRIORITY_NORMAL, RemoteMessage.PRIORITY_HIGH),
        )
    }
}
