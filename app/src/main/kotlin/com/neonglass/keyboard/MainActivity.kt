package com.neonglass.keyboard

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.fragment.app.FragmentActivity
import com.neonglass.keyboard.ui.AllSettingsScreen
import com.neonglass.keyboard.ui.HomeAndTestScreen
import com.neonglass.keyboard.ui.OnboardingFlow
import com.neonglass.keyboard.ui.PinLockOverlay
import com.neonglass.keyboard.ui.PrivacyAndSecurityScreen
import com.neonglass.keyboard.ui.ThemeStudioScreen
import com.neonglass.keyboard.ui.theme.NeonColors
import com.neonglass.keyboard.ui.theme.NeonGlassAppTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : FragmentActivity() {

    private val requestedTabFlow = MutableStateFlow<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntentTab(intent)
        val app = application as NeonGlassApp

        setContent {
            val settings by app.settingsRepository.settings.collectAsState()
            NeonGlassAppTheme(isLightMode = settings.settingsLightTheme) {
                NeonGlassMainRoot(app, requestedTabFlow)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntentTab(intent)
    }

    private fun handleIntentTab(intent: Intent?) {
        val tab = intent?.getIntExtra(EXTRA_OPEN_TAB, -1) ?: -1
        if (tab in 0..3) {
            requestedTabFlow.value = tab
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
    }
}

@Composable
private fun NeonGlassMainRoot(
    app: NeonGlassApp,
    requestedTabFlow: MutableStateFlow<Int?>
) {
    val settings by app.settingsRepository.settings.collectAsState()
    val customThemes by app.settingsRepository.customThemes.collectAsState()
    val requestedTab by requestedTabFlow.collectAsState()

    var isLocked by remember { mutableStateOf(app.settingsLockManager.shouldRequireUnlock()) }
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(requestedTab) {
        val tab = requestedTab
        if (tab != null && tab in 0..3) {
            selectedTab = tab
            requestedTabFlow.value = null
        }
    }

    if (isLocked) {
        PinLockOverlay(
            lockManager = app.settingsLockManager,
            onUnlocked = { isLocked = false }
        )
        return
    }

    if (!settings.onboardingCompleted) {
        OnboardingFlow(
            settings = settings,
            settingsRepository = app.settingsRepository,
            onFinish = {
                app.settingsRepository.updateAsync { it.copy(onboardingCompleted = true) }
            }
        )
        return
    }

    Scaffold(
        containerColor = NeonColors.DeepNavy,
        bottomBar = {
            NavigationBar(containerColor = NeonColors.DarkGlass) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Palette, contentDescription = "Themes") },
                    label = { Text("Themes") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Lock, contentDescription = "Privacy") },
                    label = { Text("Privacy") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(NeonColors.DeepNavy, NeonColors.DarkBlue)))
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> HomeAndTestScreen(
                    settings = settings,
                    settingsRepository = app.settingsRepository,
                    onRestartOnboarding = {
                        app.settingsRepository.updateAsync { it.copy(onboardingCompleted = false) }
                    }
                )
                1 -> ThemeStudioScreen(
                    settings = settings,
                    customThemes = customThemes,
                    settingsRepository = app.settingsRepository
                )
                2 -> AllSettingsScreen(app = app, settings = settings)
                3 -> PrivacyAndSecurityScreen(app = app, settings = settings)
            }
        }
    }
}

