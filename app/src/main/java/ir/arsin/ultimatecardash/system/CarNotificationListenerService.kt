package ir.arsin.ultimatecardash.system

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import ir.arsin.ultimatecardash.core.LiveNotificationItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Genuine Android NotificationListenerService for ArsinUltimateCarDash (v3.2.0):
 * Streams REAL live notifications (WhatsApp, Telegram, SMS, Calls, Media, System)
 * directly into the automotive HUD & Phone/Notifications center with 1-tap TTS readout.
 */
class CarNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        _connected.value = true
        refreshActive()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _connected.value = false
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return
        val item = toItem(sbn) ?: return
        _latestIncoming.value = item
        refreshActive()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        refreshActive()
    }

    private fun refreshActive() {
        runCatching {
            val list = activeNotifications
                ?.mapNotNull { toItem(it) }
                ?.sortedByDescending { it.postTimeMs }
                ?.take(30)
                .orEmpty()
            _notifications.value = list
        }
    }

    private fun toItem(sbn: StatusBarNotification): LiveNotificationItem? {
        if (sbn.packageName == packageName) return null
        val n = sbn.notification ?: return null
        // Skip silent ongoing background system foreground notifications (like USB/VPN status) unless call/messaging
        val isOngoing = (n.flags and Notification.FLAG_ONGOING_EVENT) != 0
        val cat = n.category.orEmpty()
        if (isOngoing && cat != Notification.CATEGORY_CALL && cat != Notification.CATEGORY_MESSAGE) return null

        val extras = n.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
            ?.ifBlank { extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty() }
            .orEmpty()
        if (title.isBlank() && text.isBlank()) return null

        val appLabel = runCatching {
            val ai = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(ai).toString()
        }.getOrElse { sbn.packageName.substringAfterLast('.') }

        return LiveNotificationItem(
            key = sbn.key,
            packageName = sbn.packageName,
            appName = appLabel,
            title = title.ifBlank { appLabel },
            body = text,
            timeLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(sbn.postTime)),
            postTimeMs = sbn.postTime,
            isCall = cat == Notification.CATEGORY_CALL
        )
    }

    companion object {
        private val _connected = MutableStateFlow(false)
        val connected: StateFlow<Boolean> = _connected.asStateFlow()

        private val _notifications = MutableStateFlow<List<LiveNotificationItem>>(emptyList())
        val notifications: StateFlow<List<LiveNotificationItem>> = _notifications.asStateFlow()

        private val _latestIncoming = MutableStateFlow<LiveNotificationItem?>(null)
        val latestIncoming: StateFlow<LiveNotificationItem?> = _latestIncoming.asStateFlow()

        fun dismissIncomingBanner() {
            _latestIncoming.value = null
        }

        fun removeLocal(key: String) {
            _notifications.value = _notifications.value.filterNot { it.key == key }
        }

        fun isPermissionGranted(context: Context): Boolean = runCatching {
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
            val expected = ComponentName(context, CarNotificationListenerService::class.java).flattenToString()
            flat.contains(expected) || flat.contains(context.packageName)
        }.getOrDefault(false)

        fun openNotificationAccessSettings(context: Context) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
}
