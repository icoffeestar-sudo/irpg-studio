package com.myrpg.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val darkColors = darkColorScheme(
                primary = Color(0xFFF59E0B),
                secondary = Color(0xFF38BDF8),
                background = Color(0xFF0F172A),
                surface = Color(0xFF1E293B),
                surfaceVariant = Color(0xFF334155),
                onPrimary = Color.Black,
                onBackground = Color(0xFFF8FAFC),
                onSurface = Color(0xFFF8FAFC)
            )
            MaterialTheme(colorScheme = darkColors) {
                InflationRpgStudioApp()
            }
        }
    }
}

@Composable
fun InflationRpgStudioApp() {
    val context = LocalContext.current
    var modPack by remember { mutableStateOf(ModStorage.load(context)) }
    val runState = remember {
        PlayRunState(
            initialBp = modPack.startBp,
            initialBestLv = ModStorage.loadBestLv(context),
            initialOwned = ModStorage.loadOwnedItems(context)
        )
    }
    var currentTab by remember { mutableIntStateOf(0) }

    val updateModPack: (ModPack) -> Unit = { newPack ->
        modPack = newPack
        ModStorage.save(context, newPack)
    }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Text("🎮", fontSize = 20.sp) },
                    label = { Text("플레이") }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Text("🛠️", fontSize = 20.sp) },
                    label = { Text("모딩 스튜디오") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            if (currentTab == 0) {
                PlayScreen(modPack = modPack, state = runState)
            } else {
                StudioScreen(modPack = modPack, onUpdate = updateModPack)
            }
        }
    }
}
