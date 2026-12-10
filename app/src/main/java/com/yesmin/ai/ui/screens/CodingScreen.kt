package com.yesmin.ai.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yesmin.ai.ui.YesminViewModel
import com.yesmin.ai.ui.theme.*

@Composable
fun CodingScreen(viewModel: YesminViewModel) {
    val messages by viewModel.messages.collectAsState()
    val isThinking by viewModel.isThinking.collectAsState()
    var prompt by remember { mutableStateOf("") }
    var fileContent by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    val ctx = LocalContext.current

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            fileContent = ctx.contentResolver.openInputStream(it)?.bufferedReader()?.use { r -> r.readText() }?.take(6000) ?: ""
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(DarkBg).padding(14.dp)) {
        Text("YESMIN Coding Studio", color = NeonCyan, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            placeholder = { Text("जैसे: Python calculator banao ya error debug karo...", color = TextSecondary) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { filePicker.launch("*/*") }) {
                Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Code File चुनें")
            }
            Button(
                onClick = {
                    val fullQuery = if (fileContent.isNotBlank()) "$prompt\n\nCode File:\n$fileContent" else prompt
                    if (fullQuery.isNotBlank()) {
                        viewModel.sendUserPrompt(fullQuery, isCodingMode = true)
                        prompt = ""; fileContent = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonBlue)
            ) { Text("Generate / Debug") }
        }

        if (fileContent.isNotBlank()) {
            Text("📄 फ़ाइल लोड हो गई है (${fileContent.length} chars)", color = SoftPink, fontSize = 12.sp)
        }
        if (isThinking) LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), color = NeonCyan)

        Spacer(Modifier.height(10.dp))
        val latestAnswer = messages.lastOrNull { it.role == "model" }?.content ?: "यहाँ आपका जनरेट किया गया कोड दिखेगा।"

        Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { clipboard.setText(AnnotatedString(latestAnswer)) }) {
                        Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp), tint = NeonCyan)
                        Spacer(Modifier.width(4.dp))
                        Text("Copy Output", color = NeonCyan, fontSize = 12.sp)
                    }
                }
                Box(modifier = Modifier.verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState())) {
                    Text(latestAnswer, color = TextPrimary, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                }
            }
        }
    }
}
