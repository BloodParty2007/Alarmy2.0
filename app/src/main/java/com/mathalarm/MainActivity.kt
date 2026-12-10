package com.mathalarm

import android.Manifest
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AppTheme { Home() } }
    }
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme(),
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Home() {
    val ctx = LocalContext.current
    var alarms by remember { mutableStateOf(Store.load(ctx)) }
    var editing by remember { mutableStateOf<Alarm?>(null) }

    fun commit(list: List<Alarm>) { Store.save(ctx, list); alarms = Store.load(ctx) }

    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) perm.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Alarmy") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = Alarm(0, 7, 0) }) {
                Icon(Icons.Default.Add, "Add alarm")
            }
        }
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (alarms.isEmpty()) item { Text("No alarms yet. Tap + to add one.") }
            items(alarms, key = { it.id }) { a ->
                Card(onClick = { editing = a }, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                LocalTime.of(a.hour, a.minute)
                                    .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)),
                                fontSize = 32.sp
                            )
                            Text("${LEVELS[a.level]} · ${a.count} problem${if (a.count == 1) "" else "s"} · ${TONES.getOrElse(a.tone) { TONES[0] }.name}")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = a.enabled, onCheckedChange = { on ->
                                val u = a.copy(enabled = on)
                                if (on) Scheduler.schedule(ctx, u) else Scheduler.cancel(ctx, u)
                                commit(alarms.map { if (it.id == a.id) u else it })
                            })
                            IconButton(onClick = {
                                Scheduler.cancel(ctx, a)
                                commit(alarms.filter { it.id != a.id })
                            }) { Icon(Icons.Default.Delete, "Delete") }
                        }
                    }
                }
            }
        }
    }

    editing?.let { e ->
        Editor(e, onDismiss = { editing = null }) { s ->
            val saved = if (s.id == 0) s.copy(id = (System.currentTimeMillis() / 1000).toInt()) else s
            Scheduler.schedule(ctx, saved)
            commit(alarms.filter { it.id != saved.id } + saved)
            editing = null
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Editor(a: Alarm, onDismiss: () -> Unit, onSave: (Alarm) -> Unit) {
    val ctx = LocalContext.current
    val t = rememberTimePickerState(a.hour, a.minute, DateFormat.is24HourFormat(ctx))
    var level by remember { mutableIntStateOf(a.level) }
    var count by remember { mutableIntStateOf(a.count) }
    var tone by remember { mutableIntStateOf(a.tone) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) { onDispose { player?.release() } }

    fun preview(i: Int) {
        player?.release()
        player = MediaPlayer.create(ctx, TONES[i].res)?.apply {
            setOnCompletionListener { mp -> mp.release(); if (player === mp) player = null }
            start()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.padding(horizontal = 16.dp),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        confirmButton = {
            TextButton(onClick = {
                onSave(a.copy(hour = t.hour, minute = t.minute, level = level, count = count, tone = tone, enabled = true))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TimePicker(t)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LEVELS.forEachIndexed { i, n ->
                        FilterChip(selected = level == i, onClick = { level = i }, label = { Text(n) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Problems")
                    OutlinedButton(onClick = { if (count > 1) count-- }) { Text("−") }
                    Text("$count", fontSize = 20.sp)
                    OutlinedButton(onClick = { if (count < 10) count++ }) { Text("+") }
                }
                Column(Modifier.fillMaxWidth()) {
                    Text("Ringtone (tap to preview)", style = MaterialTheme.typography.labelLarge)
                    TONES.forEachIndexed { i, tn ->
                        Row(
                            Modifier.fillMaxWidth().clickable { tone = i; preview(i) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = tone == i, onClick = { tone = i; preview(i) })
                            Text(tn.name)
                        }
                    }
                }
            }
        }
    )
}
