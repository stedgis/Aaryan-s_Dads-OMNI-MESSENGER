package com.omnimessenger

import android.app.RemoteInput
import android.content.Intent
import android.content.ComponentName
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.omnimessenger.notifications.InboxMessage
import com.omnimessenger.notifications.NotificationStore

private val Ink = Color(0xFF101316)
private val Panel = Color(0xFF1B2226)
private val Panel2 = Color(0xFF222C30)
private val Emerald = Color(0xFF39D98A)
private val Muted = Color(0xFF9EAAA7)

class MainActivity : ComponentActivity() {
    private var notificationAccessEnabled by mutableStateOf(false)

    private fun refreshNotificationAccess() {
        val enabledListeners = Settings.Secure.getString(
            contentResolver, "enabled_notification_listeners"
        ).orEmpty()
        val expected = ComponentName(this, com.omnimessenger.notifications.OmniNotificationListener::class.java)
        notificationAccessEnabled = enabledListeners.split(":").any { entry ->
            ComponentName.unflattenFromString(entry) == expected
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        refreshNotificationAccess()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Ink, surface = Panel, primary = Emerald,
                onBackground = Color.White, onSurface = Color.White
            )) { OmniScreen(notificationAccessEnabled) }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshNotificationAccess()
    }
}

@Composable
private fun OmniScreen(notificationAccessEnabled: Boolean) {
    val context = LocalContext.current
    val messages = NotificationStore.messages
    var selected by remember { mutableStateOf<InboxMessage?>(null) }
    var reply by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var showInbox by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }
    var selectedPackages by remember {
        mutableStateOf(context.getSharedPreferences("omni_prefs", 0)
            .getStringSet("selected_packages", emptySet())?.toSet() ?: emptySet())
    }
    val launchableApps = remember {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        context.packageManager.queryIntentActivities(launcher, 0)
            .map { it.activityInfo.packageName to it.loadLabel(context.packageManager).toString() }
            .distinctBy { it.first }
            .filter { it.first != context.packageName }
            .sortedBy { it.second.lowercase() }
    }

    val platforms = messages.map { it.appName }.distinct().sorted()
    val replyReady = messages.count { it.replyPendingIntent != null && it.remoteInputs.isNotEmpty() }
    val filtered = messages.filter {
        query.isBlank() || listOf(it.appName, it.title, it.body).any { value ->
            value.contains(query, ignoreCase = true)
        }
    }

    Surface(Modifier.fillMaxSize(), color = Ink) {
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("OMNI", color = Emerald, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text("Messenger", color = Color.White, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text("YOUR UNIFIED COMMUNICATION HUB", color = Muted, style = MaterialTheme.typography.labelSmall)
                }
                Surface(color = if (notificationAccessEnabled) Color(0xFF173B2D) else Panel2, shape = RoundedCornerShape(50)) {
                    Text(if (notificationAccessEnabled) "  CONNECTED  " else "  SETUP NEEDED  ",
                        color = if (notificationAccessEnabled) Emerald else Muted,
                        modifier = Modifier.padding(vertical = 7.dp), style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(Modifier.height(16.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(15.dp)) {
                    Text(if (notificationAccessEnabled) "NOTIFICATION ACCESS CONNECTED" else "ONE-STEP PERMISSION SETUP",
                        color = Emerald, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text(
                        if (notificationAccessEnabled) "Permission is enabled. Choose your apps, then send a test message to create a notification."
                        else "Tap below, switch OmniMessenger on in Android settings, then return here. The status will update automatically.",
                        color = Muted, style = MaterialTheme.typography.bodySmall
                    )
                    if (!notificationAccessEnabled) {
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }, modifier = Modifier.fillMaxWidth()) { Text("Enable required access") }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("MESSAGES", messages.size.toString(), "▤", Modifier.weight(1f))
                StatCard("REPLY READY", replyReady.toString(), "↗", Modifier.weight(1f))
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("PLATFORMS", color = Emerald, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { showAppPicker = true }) { Text("Choose apps", color = Emerald) }
                    TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) {
                        Text("Permission", color = Emerald)
                    }
                }
            }
            if (selectedPackages.isNotEmpty()) {
                Text(selectedPackages.size.toString() + " apps selected", color = Muted, style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(bottom = 8.dp))
            } else {
                Text("No app filter: notifications from all apps are accepted", color = Muted,
                    style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(bottom = 8.dp))
            }
            if (platforms.isEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("＋", color = Emerald, style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Connect your notifications", color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text("Allow OmniMessenger to read notifications from apps you choose.", color = Muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            } else {
                platforms.forEach { app ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = Panel2, shape = RoundedCornerShape(10.dp)) {
                            Text(app.take(1).uppercase(), color = Emerald, modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp), fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(app, color = Color.White, modifier = Modifier.weight(1f))
                        Text("Notifications received", color = Muted, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (showInbox) "ALL CONVERSATIONS" else "RECENT ACTIVITY", color = Emerald, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                TextButton(onClick = { showInbox = !showInbox }) { Text(if (showInbox) "Dashboard" else "View all", color = Emerald) }
            }
            if (messages.isNotEmpty()) {
                Surface(color = Panel, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    BasicTextField(value = query, onValueChange = { query = it }, singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        decorationBox = { inner -> if (query.isEmpty()) Text("Search messages or apps…", color = Muted); inner() })
                }
                Spacer(Modifier.height(8.dp))
            }
            if (messages.isEmpty()) {
                Column(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("✉", color = Muted, style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.height(8.dp))
                    Text("Your inbox is waiting", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text("New notifications will appear here when access is enabled.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(12.dp))
                    if (!notificationAccessEnabled) {
                        Button(onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) {
                            Text("Open permission settings")
                        }
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(if (showInbox) filtered else filtered.take(4), key = { it.key }) { item ->
                        Card(onClick = { selected = item; reply = ""; status = "" },
                            colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(item.appName, color = Emerald, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text(if (item.replyPendingIntent != null) "REPLY AVAILABLE" else "NOTIFICATION", color = Muted, style = MaterialTheme.typography.labelSmall)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(item.title.ifBlank { "New message" }, color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text(item.body, color = Muted, maxLines = 2, style = MaterialTheme.typography.bodyMedium)
                                Text("Tap to review  →", color = Emerald, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 8.dp))
                            }
                        }
                    }
                }
            }
            if (status.isNotBlank()) Text(status, color = Emerald, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
            if (messages.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { NotificationStore.clear(); query = ""; status = "Local inbox cleared." }) { Text("Clear inbox", color = Muted) }
                }
            }
        }
    }

    if (showAppPicker) {
        val draft = remember(showAppPicker) { selectedPackages.toMutableStateList() }
        AlertDialog(
            onDismissRequest = { showAppPicker = false },
            title = { Text("Choose notification apps") },
            text = {
                Column {
                    Text("Select the apps OmniMessenger should keep notifications from. Android permission remains system-wide; these choices filter what OmniMessenger stores.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        items(launchableApps, key = { it.first }) { app ->
                            Row(Modifier.fillMaxWidth().clickable {
                                if (draft.contains(app.first)) draft.remove(app.first) else draft.add(app.first)
                            }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = draft.contains(app.first), onCheckedChange = {
                                    if (it) draft.add(app.first) else draft.remove(app.first)
                                })
                                Text(app.second, color = Color.White)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    selectedPackages = draft.toSet()
                    context.getSharedPreferences("omni_prefs", 0).edit()
                        .putStringSet("selected_packages", selectedPackages).apply()
                    showAppPicker = false
                    status = if (selectedPackages.isEmpty()) "App filter cleared: all apps allowed." else "App selection saved."
                }) { Text("Save selection") }
            },
            dismissButton = { TextButton(onClick = { showAppPicker = false }) { Text("Cancel") } }
        )
    }

    selected?.let { item ->
        AlertDialog(onDismissRequest = { selected = null; confirm = false },
            title = { Text("Review message") },
            text = { Column {
                Text(item.appName, color = Emerald)
                Text(item.title, fontWeight = FontWeight.Bold)
                Text(item.body)
                Spacer(Modifier.height(10.dp))
                if (item.replyPendingIntent != null && item.remoteInputs.isNotEmpty()) {
                    OutlinedTextField(value = reply, onValueChange = { reply = it }, label = { Text("Write a reply") })
                } else {
                    Text("This notification has no supported quick-reply action. Reply in the original app.", color = Muted)
                }
            } },
            confirmButton = { if (item.replyPendingIntent != null && item.remoteInputs.isNotEmpty()) TextButton(enabled = reply.isNotBlank(), onClick = { confirm = true }) { Text("Review reply") } },
            dismissButton = { TextButton(onClick = { selected = null }) { Text("Close") } }
        )
    }
    if (confirm && selected != null) {
        AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Send this reply?") }, text = { Text(reply) },
            confirmButton = { TextButton(onClick = {
                val item = selected!!
                try {
                    val intent = Intent()
                    val results = Bundle()
                    item.remoteInputs.filter { it.allowFreeFormInput }.forEach { results.putCharSequence(it.resultKey, reply) }
                    RemoteInput.addResultsToIntent(item.remoteInputs, intent, results)
                    item.replyPendingIntent?.send(context, 0, intent)
                    status = "Reply handed to the original app; delivery is not guaranteed."
                } catch (_: Exception) {
                    status = "Could not send: this notification action may have expired."
                }
                confirm = false
                selected = null
            }) { Text("Send now") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, symbol: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(symbol, color = Emerald, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.width(7.dp))
                Text(label, color = Muted, style = MaterialTheme.typography.labelSmall)
            }
            Text(value, color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
    }
}
