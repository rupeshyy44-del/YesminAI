package com.yesmin.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yesmin.ai.domain.ActionType
import com.yesmin.ai.domain.YesminAction
import com.yesmin.ai.ui.YesminViewModel
import com.yesmin.ai.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ControlScreen(viewModel: YesminViewModel) {
    val tasks by viewModel.tasksAndNotes.collectAsState()
    var newTask by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(DarkBg).padding(14.dp)) {
        Text("JARVIS Phone & Touch Control", color = NeonCyan, fontSize = 18.sp)
        Spacer(Modifier.height(10.dp))

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickBtn("YouTube") { viewModel.executeDirectAction(YesminAction(ActionType.OPEN_APP, "YouTube")) }
            QuickBtn("WhatsApp") { viewModel.executeDirectAction(YesminAction(ActionType.OPEN_APP, "WhatsApp")) }
            QuickBtn("Instagram") { viewModel.executeDirectAction(YesminAction(ActionType.OPEN_APP, "Instagram")) }
            QuickBtn("Torch ON") { viewModel.executeDirectAction(YesminAction(ActionType.TOGGLE_FLASHLIGHT, "ON")) }
            QuickBtn("Torch OFF") { viewModel.executeDirectAction(YesminAction(ActionType.TOGGLE_FLASHLIGHT, "OFF")) }
            QuickBtn("Battery") { viewModel.executeDirectAction(YesminAction(ActionType.CHECK_BATTERY)) }
            QuickBtn("Time/Date") { viewModel.executeDirectAction(YesminAction(ActionType.READ_TIME_DATE)) }
            QuickBtn("Scroll Down") { viewModel.executeDirectAction(YesminAction(ActionType.SCREEN_SCROLL, "DOWN")) }
            QuickBtn("Back") { viewModel.executeDirectAction(YesminAction(ActionType.NAVIGATE_SYSTEM, "BACK")) }
            QuickBtn("Home") { viewModel.executeDirectAction(YesminAction(ActionType.NAVIGATE_SYSTEM, "HOME")) }
            QuickBtn("Read Screen") { viewModel.executeDirectAction(YesminAction(ActionType.READ_SCREEN)) }
        }

        Spacer(Modifier.height(16.dp))
        Text("Daily To-Do & Notes", color = NeonPurple, fontSize = 16.sp)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
            OutlinedTextField(value = newTask, onValueChange = { newTask = it }, placeholder = { Text("नया काम या नोट लिखें...", color = TextSecondary) }, modifier = Modifier.weight(1f), singleLine = true)
            IconButton(onClick = { viewModel.addManualTask(newTask, "TODO"); newTask = "" }) {
                Icon(Icons.Default.Add, "Add", tint = NeonCyan)
            }
        }

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(tasks) { item ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Checkbox(checked = item.isCompleted, onCheckedChange = { viewModel.toggleTask(item) })
                    Text(item.title, color = TextPrimary, modifier = Modifier.weight(1f))
                    IconButton(onClick = { viewModel.deleteTask(item) }) {
                        Icon(Icons.Default.Delete, "Delete", tint = SoftPink)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickBtn(label: String, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, colors = ButtonDefaults.filledTonalButtonColors(containerColor = CardBg, contentColor = NeonCyan)) {
        Text(label, fontSize = 12.sp)
    }
}
