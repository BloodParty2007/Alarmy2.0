package com.mathalarm

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class RingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // Softer screen: gentler on eyes at wake-up and cheaper on battery.
        window.attributes = window.attributes.also { it.screenBrightness = 0.4f }

        val alarm = Store.get(this, intent.getIntExtra("id", -1)) ?: Alarm(-1, 0, 0)
        val canSnooze = !intent.getBooleanExtra("snoozed", false) && alarm.id != -1

        setContent {
            // Pure black background: OLED pixels switch off.
            MaterialTheme(colorScheme = darkColorScheme(surface = Color.Black, background = Color.Black)) {
                RingScreen(
                    a = alarm,
                    canSnooze = canSnooze,
                    onSnooze = {
                        Scheduler.snooze(this, alarm.id)
                        stopService(Intent(this, AlarmService::class.java))
                        finish()
                    },
                    onDone = {
                        stopService(Intent(this, AlarmService::class.java))
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
fun RingScreen(a: Alarm, canSnooze: Boolean, onSnooze: () -> Unit, onDone: () -> Unit) {
    BackHandler(true) { } // back does nothing
    var problem by remember { mutableStateOf(MathGen.make(a.level)) }
    var solved by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableStateOf(false) }

    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Solve ${solved + 1} of ${a.count}", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(20.dp))
            Text("${problem.text} = ?", fontSize = 44.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(24.dp))

            problem.options.forEach { opt ->
                Button(
                    onClick = {
                        if (opt == problem.answer) {
                            if (solved + 1 >= a.count) onDone()
                            else { solved++; problem = MathGen.make(a.level); wrong = false }
                        } else {
                            wrong = true; problem = MathGen.make(a.level)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(64.dp)
                ) { Text("$opt", fontSize = 28.sp) }
                Spacer(Modifier.height(12.dp))
            }

            Text(
                if (wrong) "Wrong, here's a new one" else " ",
                color = MaterialTheme.colorScheme.error
            )
            if (canSnooze) {
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onSnooze) { Text("Snooze ${Scheduler.SNOOZE_MINUTES} min") }
            }
        }
    }
}
