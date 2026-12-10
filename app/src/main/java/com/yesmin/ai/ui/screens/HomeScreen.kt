package com.yesmin.ai.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yesmin.ai.ui.YesminViewModel
import com.yesmin.ai.ui.theme.*

@Composable
fun HomeScreen(viewModel: YesminViewModel) {
    val isListening by viewModel.voice.isListening.collectAsState()
    val isSpeaking by viewModel.voice.isSpeaking.collectAsState()
    val isThinking by viewModel.isThinking.collectAsState()
    val statusBanner by viewModel.statusBanner.collectAsState()
    val messages by viewModel.messages.collectAsState()
    var continuous by remember { mutableStateOf(viewModel.voice.continuousMode) }

    val inf = rememberInfiniteTransition(label = "orb")
    val pulse by inf.animateFloat(
        0.88f, if (isListening || isSpeaking) 1.18f else 1.02f,
        infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p"
    )
    val rot by inf.animateFloat(
        0f, 360f, infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart), label = "r"
    )

    Column(
        modifier = Modifier.fillMaxSize().background(DarkBg).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("YESMIN AI", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = NeonCyan, letterSpacing = 3.sp)
            Text("Personal Companion & JARVIS Core", fontSize = 12.sp, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
            Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.border(1.dp, NeonCyan.copy(0.4f), RoundedCornerShape(20.dp))) {
                Text(
                    text = when {
                        isListening -> "🎙️ सुन रही हूँ जान..."
                        isSpeaking -> "🗣️ YESMIN बोल रही है..."
                        isThinking -> "✨ सोच रही हूँ..."
                        else -> statusBanner
                    },
                    color = NeonCyan, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(240.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2.6f * pulse
                drawCircle(Brush.radialGradient(listOf(if (isListening) SoftPink.copy(0.45f) else NeonCyan.copy(0.35f), NeonPurple.copy(0.15f), Color.Transparent)), r * 1.25f)
                drawArc(NeonCyan, rot, 240f, false, style = Stroke(6f))
                drawArc(NeonPurple, -rot, 180f, false, style = Stroke(4f))
            }
            Box(
                modifier = Modifier.size(110.dp).clip(CircleShape).background(Brush.linearGradient(listOf(NeonBlue, NeonPurple)))
                    .border(2.dp, NeonCyan, CircleShape).clickable { if (isListening) viewModel.voice.stopListening() else viewModel.startVoiceCommand() },
                contentAlignment = Alignment.Center
            ) {
                Icon(if (isListening) Icons.Default.Stop else Icons.Default.Mic, "Mic", tint = Color.White, modifier = Modifier.size(44.dp))
            }
        }

        val lastReply = messages.lastOrNull { it.role == "model" }?.content ?: "Hello ${viewModel.security.userName}! ❤️ माइक दबाकर बात करें।"
        Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Text(lastReply.take(220), color = TextPrimary, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(14.dp).fillMaxWidth())
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = continuous, onCheckedChange = { continuous = it; viewModel.voice.continuousMode = it })
                Spacer(Modifier.width(6.dp))
                Text("Continuous Talk", color = TextSecondary, fontSize = 13.sp)
            }
            if (isSpeaking) {
                Button(onClick = { viewModel.voice.stopSpeaking() }, colors = ButtonDefaults.buttonColors(containerColor = SoftPink)) {
                    Text("चुप हो जाओ")
                }
            }
        }
    }
}
