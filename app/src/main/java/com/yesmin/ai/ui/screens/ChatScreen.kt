package com.yesmin.ai.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yesmin.ai.ui.YesminViewModel
import com.yesmin.ai.ui.theme.*

@Composable
fun ChatScreen(viewModel: YesminViewModel) {
    val messages by viewModel.messages.collectAsState()
    val isThinking by viewModel.isThinking.collectAsState()
    var input by remember { mutableStateOf("") }
    var imgBytes by remember { mutableStateOf<ByteArray?>(null) }
    val ctx = LocalContext.current
    val listState = rememberLazyListState()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { imgBytes = ctx.contentResolver.openInputStream(it)?.use { s -> s.readBytes() } }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    Column(modifier = Modifier.fillMaxSize().background(DarkBg).padding(12.dp)) {
        Text("YESMIN Chat & Vision", color = NeonCyan, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))

        LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth()) {
            items(messages) { msg ->
                val isUser = msg.role == "user"
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start) {
                    Surface(color = if (isUser) NeonBlue.copy(0.35f) else CardBg, shape = RoundedCornerShape(14.dp), modifier = Modifier.widthIn(max = 300.dp)) {
                        Text(msg.content, color = TextPrimary, fontSize = 14.sp, modifier = Modifier.padding(12.dp))
                    }
                }
            }
        }

        if (isThinking) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = NeonCyan)
        if (imgBytes != null) Text("📷 इमेज अटैच की गई है", color = SoftPink, fontSize = 12.sp)

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            IconButton(onClick = { picker.launch("image/*") }) { Icon(Icons.Default.Image, "Image", tint = NeonCyan) }
            OutlinedTextField(value = input, onValueChange = { input = it }, placeholder = { Text("YESMIN से कुछ पूछें...", color = TextSecondary) }, modifier = Modifier.weight(1f), singleLine = true)
            IconButton(onClick = { viewModel.startVoiceCommand() }) { Icon(Icons.Default.Mic, "Voice", tint = SoftPink) }
            IconButton(onClick = {
                if (input.isNotBlank() || imgBytes != null) {
                    viewModel.sendUserPrompt(input, imageBytes = imgBytes)
                    input = ""; imgBytes = null
                }
            }) { Icon(Icons.Default.Send, "Send", tint = NeonCyan) }
        }
    }
}
