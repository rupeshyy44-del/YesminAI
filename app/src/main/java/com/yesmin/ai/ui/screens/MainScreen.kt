package com.yesmin.ai.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.yesmin.ai.ui.YesminViewModel
import com.yesmin.ai.ui.theme.*

@Composable
fun MainScreen(viewModel: YesminViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val pendingAction by viewModel.pendingAction.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.greetOnOpen()
    }

    pendingAction?.let { act ->
        AlertDialog(
            onDismissRequest = { viewModel.cancelPendingAction() },
            title = { Text("Confirmation चाहिए जान ❤️", color = NeonCyan) },
            text = { Text("क्या मैं यह एक्शन कर दूँ?\nAction: ${act.type.name}\nTarget: ${act.target}\n${act.extra}") },
            confirmButton = {
                Button(onClick = { viewModel.confirmPendingAction() }) { Text("हाँ, कर दो") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelPendingAction() }) { Text("रुक जाओ", color = SoftPink) }
            }
        )
    }

    Scaffold(
        containerColor = DarkBg,
        bottomBar = {
            NavigationBar(containerColor = CardBg) {
                val items = listOf(
                    Triple("Home", Icons.Default.AutoAwesome, 0),
                    Triple("Chat", Icons.Default.Chat, 1),
                    Triple("Control", Icons.Default.PhoneAndroid, 2),
                    Triple("Coding", Icons.Default.Code, 3),
                    Triple("Settings", Icons.Default.Settings, 4)
                )
                items.forEach { (label, icon, index) ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        androidx.compose.foundation.layout.Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> HomeScreen(viewModel)
                1 -> ChatScreen(viewModel)
                2 -> ControlScreen(viewModel)
                3 -> CodingScreen(viewModel)
                4 -> SettingsScreen(viewModel)
            }
        }
    }
}
