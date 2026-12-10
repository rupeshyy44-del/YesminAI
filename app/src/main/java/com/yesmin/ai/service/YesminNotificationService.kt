package com.yesmin.ai.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class CapturedNotification(
    val appName: String,
    val title: String,
    val text: String,
    val time: Long = System.currentTimeMillis()
)

class YesminNotificationService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        isConnected = true
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        isConnected = false
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName ?: return
        if (pkg == packageName || pkg == "android" || pkg == "com.android.systemui") return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getString("android.title")?.trim() ?: ""
        val text = extras.getCharSequence("android.text")?.toString()?.trim() ?: ""
        if (title.isBlank() && text.isBlank()) return

        val appLabel = runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(pkg.substringAfterLast("."))

        val item = CapturedNotification(appLabel, title, text)
        _latestNotification.value = item
        onNewNotificationAnnounce?.invoke(item)
    }

    companion object {
        @Volatile
        var isConnected: Boolean = false

        private val _latestNotification = MutableStateFlow<CapturedNotification?>(null)
        val latestNotification: StateFlow<CapturedNotification?> = _latestNotification

        var onNewNotificationAnnounce: ((CapturedNotification) -> Unit)? = null
    }
}
