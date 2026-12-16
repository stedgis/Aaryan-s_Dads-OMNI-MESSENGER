package com.omnimessenger.notifications

import android.app.PendingIntent
import android.app.RemoteInput
import androidx.compose.runtime.mutableStateListOf

data class InboxMessage(val key:String,val appName:String,val title:String,val body:String,val receivedAt:Long,val replyPendingIntent:PendingIntent?,val remoteInputs:Array<RemoteInput>)
object NotificationStore {
    val messages = mutableStateListOf<InboxMessage>()
    fun upsert(item:InboxMessage) { val i=messages.indexOfFirst { it.key==item.key }; if(i>=0) messages[i]=item else messages.add(0,item) }
    fun remove(key:String) { messages.removeAll { it.key==key } }
    fun clear() = messages.clear()
}
