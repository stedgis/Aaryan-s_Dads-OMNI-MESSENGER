package com.omnimessenger.notifications

import android.app.Notification
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class OmniNotificationListener : NotificationListenerService() {
    private val handler=Handler(Looper.getMainLooper())
    override fun onNotificationPosted(sbn:StatusBarNotification) {
        if(sbn.packageName==packageName) return
        val selected = getSharedPreferences("omni_prefs", MODE_PRIVATE)
            .getStringSet("selected_packages", emptySet()) ?: emptySet()
        if(selected.isNotEmpty() && !selected.contains(sbn.packageName)) return
        val n=sbn.notification ?: return
        if(n.flags and Notification.FLAG_ONGOING_EVENT != 0) return
        val e=n.extras ?: return
        val title=e.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body=(e.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: e.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
        if(title.isBlank() && body.isBlank()) return
        val action=n.actions?.firstOrNull { a -> a.remoteInputs?.any { it.allowFreeFormInput }==true }
        val inputs=action?.remoteInputs?.filter { it.allowFreeFormInput }?.toTypedArray() ?: emptyArray()
        val item=InboxMessage(sbn.key,sbn.packageName.substringAfterLast('.'),title.ifBlank { sbn.packageName },body,sbn.postTime,action?.actionIntent,inputs)
        handler.post { NotificationStore.upsert(item) }
    }
    override fun onNotificationRemoved(sbn:StatusBarNotification) { handler.post { NotificationStore.remove(sbn.key) } }
}
