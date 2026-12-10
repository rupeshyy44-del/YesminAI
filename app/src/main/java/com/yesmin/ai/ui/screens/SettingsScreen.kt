package com.yesmin.ai.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yesmin.ai.ui.YesminViewModel
import com.yesmin.ai.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(viewModel: YesminViewModel) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val memories by viewModel.memories.collectAsState()
    val voices by viewModel.voice.availableFemaleVoices.collectAsState()

    var apiKey by remember { mutableStateOf(viewModel.security.getApiKey()) }
    var userName by remember { mutableStateOf(viewModel.security.userName) }
    var model by remember { mutableStateOf(viewModel.security.selectedModel) }
    var lang by remember { mutableStateOf(viewModel.security.preferredLanguage) }
    var pitch by remember { mutableFloatStateOf(viewModel.security.voicePitch) }
    var speed by remember { mutableFloatStateOf(viewModel.security.voiceSpeed) }
    var memConsent by remember { mutableStateOf(viewModel.security.memoryConsentEnabled) }
    var notifRead by remember { mutableStateOf(viewModel.security.announceNotifications) }
    var testResult by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().background(DarkBg).padding(14.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("YESMIN AI Settings", color = NeonCyan, fontSize = 20.sp)

        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            label = { Text("Gemini API Key") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                viewModel.security.saveApiKey(apiKey)
                testResult = "API Key सुरक्षित रूप से सेव हो गई!"
            }) { Text("Save Key") }

            OutlinedButton(onClick = {
                viewModel.security.saveApiKey(apiKey)
                testResult = "कनेक्शन चेक हो रहा है..."
                scope.launch {
                    val res = viewModel.testGeminiKey()
                    testResult = res.getOrElse { it.message ?: "Error" }
                }
            }) { Text("Test API") }
        }
        if (testResult.isNotBlank()) Text(testResult, color = SoftPink, fontSize = 13.sp)

        OutlinedTextField(
            value = userName,
            onValueChange = { userName = it; viewModel.security.userName = it },
            label = { Text("आपका प्यारा नाम (Preferred Name)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Text("AI Model: $model", color = TextPrimary, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("gemini-2.5-flash", "gemini-2.5-pro").forEach { m ->
                FilterChip(selected = model == m, onClick = { model = m; viewModel.security.selectedModel = m }, label = { Text(m) })
            }
        }

        Text("Language: $lang", color = TextPrimary, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Hinglish", "Hindi", "English").forEach { l ->
                FilterChip(selected = lang == l, onClick = { lang = l; viewModel.security.preferredLanguage = l }, label = { Text(l) })
            }
        }

        Text("Female Voice Pitch: ${"%.2f".format(pitch)}", color = TextSecondary, fontSize = 13.sp)
        Slider(value = pitch, onValueChange = { pitch = it; viewModel.security.voicePitch = it; viewModel.voice.applyVoiceSettings() }, valueRange = 0.7f..1.5f)

        Text("Voice Speed: ${"%.2f".format(speed)}", color = TextSecondary, fontSize = 13.sp)
        Slider(value = speed, onValueChange = { speed = it; viewModel.security.voiceSpeed = it; viewModel.voice.applyVoiceSettings() }, valueRange = 0.7f..1.4f)

        if (voices.isNotEmpty()) {
            Text("Female Voice चुनें:", color = TextSecondary, fontSize = 13.sp)
            voices.take(4).forEach { v ->
                TextButton(onClick = { viewModel.security.selectedVoiceName = v.name; viewModel.voice.speak("Hello $userName, मेरी आवाज़ कैसी लगी?") }) {
                    Text(v.name, color = NeonCyan, fontSize = 12.sp)
                }
            }
        }

        HorizontalDivider(color = CardBg)
        Text("Android Permissions Setup", color = NeonPurple, fontSize = 16.sp)
        OutlinedButton(onClick = { ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }, modifier = Modifier.fillMaxWidth()) {
            Text("1. Touch & Screen Control (Accessibility) चालू करें")
        }
        OutlinedButton(onClick = { ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }, modifier = Modifier.fillMaxWidth()) {
            Text("2. Notification Reader Permission चालू करें")
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = notifRead, onCheckedChange = { notifRead = it; viewModel.security.announceNotifications = it })
            Spacer(Modifier.width(8.dp))
            Text("Incoming Notifications बोलकर सुनाएँ", color = TextPrimary, fontSize = 13.sp)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = memConsent, onCheckedChange = { memConsent = it; viewModel.security.memoryConsentEnabled = it })
            Spacer(Modifier.width(8.dp))
            Text("Personal Memory सेव रखें", color = TextPrimary, fontSize = 13.sp)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                val exported = memories.joinToString("\n") { "${it.category}: ${it.fact}" }
                clipboard.setText(AnnotatedString(exported))
                testResult = "Memory क्लिपबोर्ड पर कॉपी हो गई!"
            }) { Text("Export Memory (${memories.size})") }

            OutlinedButton(onClick = { viewModel.clearAllMemories(); viewModel.clearChatHistory() }) {
                Text("Clear Memory/Chat", color = SoftPink)
            }
        }

        Text("YESMIN AI v1.0 • Powered by Google Gemini", color = TextSecondary, fontSize = 11.sp)
    }
}
