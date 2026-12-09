package com.invisibleline.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.invisibleline.app.ui.main.MainViewModel
import com.invisibleline.app.ui.screens.CapsuleScreen
import com.invisibleline.app.ui.screens.GoldenCardsScreen
import com.invisibleline.app.ui.screens.HomeScreen
import com.invisibleline.app.ui.screens.PairingScreen
import com.invisibleline.app.ui.screens.SettingsScreen
import com.invisibleline.app.ui.theme.AmoledBlack
import com.invisibleline.app.ui.theme.InvisibleLineTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                InvisibleLineTheme {
                    InvisibleLineRoot()
                }
            }
        }
    }
}

@Composable
fun InvisibleLineRoot(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    val qrString by viewModel.pairingQrString.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val tabs = listOf(
        "خط نامرئی" to Icons.Rounded.Home,
        "کپسول شبانه" to Icons.Rounded.AutoAwesome,
        "کارت طلایی" to Icons.Rounded.Style,
        "جفت‌سازی" to Icons.Rounded.QrCode2,
        "تنظیمات" to Icons.Rounded.Settings
    )

    Scaffold(
        containerColor = AmoledBlack,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF0A0C10)) {
                tabs.forEachIndexed { index, (label, icon) ->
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
        when (selectedTab) {
            0 -> HomeScreen(
                state = state,
                onIntent = viewModel::onIntent,
                modifier = Modifier.padding(innerPadding)
            )
            1 -> CapsuleScreen(
                state = state,
                onIntent = viewModel::onIntent,
                modifier = Modifier.padding(innerPadding)
            )
            2 -> GoldenCardsScreen(
                state = state,
                onIntent = viewModel::onIntent,
                modifier = Modifier.padding(innerPadding)
            )
            3 -> PairingScreen(
                isPaired = state.isPaired,
                roomId = state.settings.roomId,
                qrString = qrString,
                onIntent = viewModel::onIntent,
                modifier = Modifier.padding(innerPadding)
            )
            4 -> SettingsScreen(
                state = state,
                onIntent = viewModel::onIntent,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
