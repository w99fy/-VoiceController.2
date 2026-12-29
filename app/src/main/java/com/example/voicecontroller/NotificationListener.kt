package com.example.voicecontroller

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn?.let {
            val title = it.notification.extras.getString("android.title") ?: ""
            val text = it.notification.extras.getString("android.text") ?: ""
            lastNotification = "$title: $text"
        }
    }
    companion object {
        var lastNotification: String = "لا توجد إشعارات"
    }
}
