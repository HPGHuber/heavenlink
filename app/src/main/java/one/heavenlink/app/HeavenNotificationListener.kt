package one.heavenlink.app

import android.content.ComponentName
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** Exposes media sessions from apps the user explicitly authorizes in Android settings. */
class HeavenNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        refreshSessions()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) { refreshSessions() }
    override fun onNotificationRemoved(sbn: StatusBarNotification?) { refreshSessions() }

    private fun refreshSessions() {
        val manager = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
        val component = ComponentName(this, HeavenNotificationListener::class.java)
        try {
            activeControllers = manager.getActiveSessions(component)
        } catch (_: SecurityException) {
            activeControllers = emptyList()
        }
    }

    companion object {
        @Volatile var activeControllers: List<MediaController> = emptyList()
            private set
    }
}
