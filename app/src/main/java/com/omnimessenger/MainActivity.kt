package com.omnimessenger

import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.omnimessenger.notifications.InboxMessage
import com.omnimessenger.notifications.NotificationStore
import android.os.Bundle as AndroidBundle

private val Ink=Color(0xFF101316)
private val Panel=Color(0xFF1B2226)
private val Emerald=Color(0xFF39D98A)

class MainActivity:ComponentActivity() {
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme=darkColorScheme(background=Ink,surface=Panel,primary=Emerald)) {
                OmniScreen()
            }
        }
    }
}

@Composable
private fun OmniScreen() {
    val context= LocalContext.current
    val messages=NotificationStore.messages
    var selected by remember { mutableStateOf<InboxMessage?>(null) }
    var reply by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    Surface(Modifier.fillMaxSize(),color=Ink) {
        Column(Modifier.fillMaxSize().padding(18.dp)) {
            Text("OMNI",color=Emerald,style=MaterialTheme.typography.labelLarge)
            Text("Messenger",style=MaterialTheme.typography.headlineLarge,color=Color.White)
            Text("Your local notification inbox",color=Color.LightGray)
            Spacer(Modifier.height(16.dp))
            Row {
                Button(onClick={context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))}) { Text("Notification access") }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick={NotificationStore.clear();selected=null}) { Text("Clear") }
            }
            if(status.isNotBlank()) Text(status,color=Emerald)
            Text("INBOX · ${messages.size}",color=Emerald,modifier=Modifier.padding(vertical=12.dp))
            if(messages.isEmpty()) Text("No notifications yet. Enable access and wait for a new message.",color=Color.LightGray)
            LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                items(messages,key={it.key}) { m ->
                    Card(Modifier.fillMaxWidth().clickable { selected=m;reply="";status="" },colors=CardDefaults.cardColors(containerColor=Panel)) {
                        Column(Modifier.padding(14.dp)) {
                            Text(m.appName,color=Emerald)
                            Text(m.title,color=Color.White,style=MaterialTheme.typography.titleMedium)
                            Text(m.body,color=Color.LightGray)
                            Text(if(m.replyPendingIntent!=null) "Quick reply available · tap to review" else "Notification only",color=Color.Gray)
                        }
                    }
                }
            }
        }
    }
    selected?.let { m ->
        AlertDialog(onDismissRequest={selected=null;confirm=false},title={Text("Review message")},
            text={Column { Text(m.appName,color=Emerald);Text(m.title);Text(m.body)
                if(m.replyPendingIntent!=null && m.remoteInputs.isNotEmpty()) OutlinedTextField(value=reply,onValueChange={reply=it},label={Text("Write a reply")})
                else Text("This notification has no supported quick-reply action. Reply in the original app.")
            }},
            confirmButton={if(m.replyPendingIntent!=null && m.remoteInputs.isNotEmpty()) TextButton(enabled=reply.isNotBlank(),onClick={confirm=true}) { Text("Review reply") }},
            dismissButton={TextButton(onClick={selected=null}) { Text("Close") }})
    }
    if(confirm && selected!=null) {
        AlertDialog(onDismissRequest={confirm=false},title={Text("Send this reply?")},text={Text(reply)},
            confirmButton={TextButton(onClick={
                val item=selected!!
                try {
                    val intent=Intent()
                    val results=Bundle()
                    item.remoteInputs.filter { it.allowFreeFormInput }.forEach { results.putCharSequence(it.resultKey,reply) }
                    RemoteInput.addResultsToIntent(item.remoteInputs,intent,results)
                    item.replyPendingIntent?.send(context,0,intent)
                    status="Reply handed to the original app; delivery is not guaranteed."
                } catch(_:Exception) { status="Could not send: this notification action may have expired." }
                confirm=false;selected=null
            }) { Text("Send now") }},
            dismissButton={TextButton(onClick={confirm=false}) { Text("Cancel") }})
    }
}
