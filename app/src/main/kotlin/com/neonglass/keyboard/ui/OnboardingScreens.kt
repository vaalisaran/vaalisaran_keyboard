package com.neonglass.keyboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.neonglass.keyboard.settings.EnglishLayoutType
import com.neonglass.keyboard.settings.KeyboardSettings
import com.neonglass.keyboard.settings.SettingsRepository
import com.neonglass.keyboard.settings.TamilInputMode
import com.neonglass.keyboard.themes.BuiltInThemes
import com.neonglass.keyboard.ui.theme.GlassCard
import com.neonglass.keyboard.ui.theme.NeonColors
import com.neonglass.keyboard.ui.theme.NeonPrimaryButton
import com.neonglass.keyboard.ui.theme.SettingsSliderRow
import com.neonglass.keyboard.ui.theme.SettingsSwitchRow

@Composable
fun OnboardingFlow(
    settings: KeyboardSettings,
    settingsRepository: SettingsRepository,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    var imeStatus by remember { mutableStateOf(ImeStatusHelper.getStatus(context)) }
    var testInput by remember { mutableStateOf("") }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                imeStatus = ImeStatusHelper.getStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val totalSteps = 10
    val titles = listOf(
        "Welcome to Vaalisaran Keyboard",
        "Keyboard Features",
        "Privacy & Zero-Network Promise",
        "Choose Your Neon Theme",
        "Language Setup",
        "Enable in Android Settings",
        "Select Default Keyboard",
        "Test Your Keyboard",
        "Quick Customization",
        "Setup Complete"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(NeonColors.DeepNavy, NeonColors.DarkBlue)
                )
            )
            .padding(20.dp)
    ) {
        // Step progress indicator
        Text(
            text = "STEP ${step + 1} OF $totalSteps",
            color = NeonColors.Cyan,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = titles[step],
            color = NeonColors.TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (step) {
                0 -> {
                    GlassCard(accentColor = NeonColors.Cyan) {
                        Text(
                            "Futuristic Neon Glassmorphism Keyboard",
                            color = NeonColors.TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Designed for fast, responsive everyday typing with complete offline privacy, English & Tamil support, smart offline suggestions, and deep customization.",
                            color = NeonColors.TextSecondary,
                            fontSize = 14.sp
                        )
                    }
                }
                1 -> {
                    GlassCard {
                        val features = listOf(
                            "• Real English (QWERTY/QWERTZ/AZERTY) & Tamil (Phonetic + Native)",
                            "• Offline autocorrect with instant Backspace undo & 3-word suggestions",
                            "• Categorized Emoji picker with search, skin tones & favorites",
                            "• Optional manual Clipboard manager (OFF by default)",
                            "• 7 Neon Glass themes + Custom Theme Studio",
                            "• Automatic Password & Sensitive-field protection"
                        )
                        features.forEach {
                            Text(it, color = NeonColors.TextSecondary, fontSize = 14.sp, modifier = Modifier.padding(vertical = 4.dp))
                        }
                    }
                }
                2 -> {
                    GlassCard(accentColor = NeonColors.Green) {
                        Text(
                            "100% Offline • No Internet Permission",
                            color = NeonColors.Green,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "NeonGlass Keyboard does NOT request the Android INTERNET permission. It has zero analytics, zero ads, zero telemetry, and never logs or uploads what you type.",
                            color = NeonColors.TextSecondary,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Password fields automatically disable suggestions, autocorrect, dictionary learning, and clipboard access.",
                            color = NeonColors.TextMuted,
                            fontSize = 13.sp
                        )
                    }
                }
                3 -> {
                    BuiltInThemes.all.forEach { theme ->
                        val selected = settings.activeThemeId == theme.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(theme.backgroundStartColor))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) Color(theme.accentColor) else Color(theme.keyBorderColor).copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    settingsRepository.updateAsync { it.copy(activeThemeId = theme.id) }
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(theme.name, color = Color(theme.keyTextColor), fontWeight = FontWeight.SemiBold)
                                Text(theme.keyAppearanceStyle.displayName, color = Color(theme.keyMutedTextColor), fontSize = 12.sp)
                            }
                            if (selected) {
                                Text("ACTIVE", color = Color(theme.accentColor), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
                4 -> {
                    GlassCard {
                        SettingsSwitchRow(
                            title = "English",
                            subtitle = "Layout: ${settings.englishLayout.displayName}",
                            checked = settings.englishEnabled,
                            onCheckedChange = { enabled ->
                                settingsRepository.updateAsync { it.copy(englishEnabled = enabled) }
                            }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EnglishLayoutType.entries.forEach { layout ->
                                OutlinedButton(onClick = {
                                    settingsRepository.updateAsync { it.copy(englishLayout = layout) }
                                }) {
                                    Text(
                                        layout.displayName,
                                        color = if (settings.englishLayout == layout) NeonColors.Cyan else NeonColors.TextSecondary
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        SettingsSwitchRow(
                            title = "Tamil (தமிழ்)",
                            subtitle = "Mode: ${settings.tamilInputMode.displayName}",
                            checked = settings.tamilEnabled,
                            onCheckedChange = { enabled ->
                                settingsRepository.updateAsync { it.copy(tamilEnabled = enabled) }
                            }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TamilInputMode.entries.forEach { mode ->
                                OutlinedButton(onClick = {
                                    settingsRepository.updateAsync { it.copy(tamilInputMode = mode) }
                                }) {
                                    Text(
                                        if (mode == TamilInputMode.PHONETIC) "Phonetic" else "Native",
                                        color = if (settings.tamilInputMode == mode) NeonColors.Cyan else NeonColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
                5 -> {
                    GlassCard {
                        Text(
                            "Why Android requires manual activation",
                            color = NeonColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "For your security, Android does not allow apps to enable third-party keyboards silently. Tap below to open System Keyboard Settings and toggle Vaalisaran Keyboard ON.",
                            color = NeonColors.TextSecondary,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (imeStatus.isEnabledInSettings) "Status: Enabled in Android Settings ✓" else "Status: Not enabled yet",
                            color = if (imeStatus.isEnabledInSettings) NeonColors.Green else NeonColors.Pink,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        NeonPrimaryButton(
                            text = "Open Android Keyboard Settings",
                            onClick = { ImeStatusHelper.openEnableKeyboardSettings(context) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                6 -> {
                    GlassCard {
                        Text(
                            "Select NeonGlass as Default Keyboard",
                            color = NeonColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Tap below to open Android's Input Method Picker and choose Vaalisaran Keyboard. You can switch keyboards anytime using the 🌐 key or system keyboard icon.",
                            color = NeonColors.TextSecondary,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (imeStatus.isSelectedAsDefault) "Status: Active Default Keyboard ✓" else "Status: Another keyboard is currently default",
                            color = if (imeStatus.isSelectedAsDefault) NeonColors.Green else NeonColors.Cyan,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        NeonPrimaryButton(
                            text = "Choose Default Keyboard",
                            onClick = { ImeStatusHelper.showInputMethodPicker(context) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                7 -> {
                    GlassCard {
                        Text(
                            "Tap the box below to test typing with NeonGlass Keyboard:",
                            color = NeonColors.TextSecondary,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = testInput,
                            onValueChange = { testInput = it },
                            label = { Text("Type here to test...") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                8 -> {
                    GlassCard {
                        SettingsSliderRow(
                            title = "Keyboard Height",
                            valueLabel = "${settings.keyboardHeightPercent}%",
                            value = settings.keyboardHeightPercent.toFloat(),
                            valueRange = 75f..130f,
                            onValueChange = { v ->
                                settingsRepository.updateAsync { it.copy(keyboardHeightPercent = v.toInt()) }
                            }
                        )
                        SettingsSwitchRow(
                            title = "Show Number Row",
                            checked = settings.showNumberRow,
                            onCheckedChange = { v -> settingsRepository.updateAsync { it.copy(showNumberRow = v) } }
                        )
                        SettingsSwitchRow(
                            title = "Haptic Feedback",
                            checked = settings.hapticsEnabled,
                            onCheckedChange = { v -> settingsRepository.updateAsync { it.copy(hapticsEnabled = v) } }
                        )
                    }
                }
                9 -> {
                    GlassCard(accentColor = NeonColors.Green) {
                        Text(
                            "You're Ready to Type!",
                            color = NeonColors.Green,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "NeonGlass Keyboard is configured. You can customize themes, Privacy Mode, Settings Lock, and personal dictionary anytime from the NeonGlass app or the ⚙ key on your keyboard.",
                            color = NeonColors.TextSecondary,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (step > 0) {
                TextButton(onClick = { step-- }) {
                    Text("Back", color = NeonColors.TextSecondary)
                }
            } else {
                TextButton(onClick = onFinish) {
                    Text("Skip", color = NeonColors.TextMuted)
                }
            }

            if (step < totalSteps - 1) {
                NeonPrimaryButton(
                    text = "Next",
                    onClick = { step++ },
                    modifier = Modifier.width(130.dp)
                )
            } else {
                NeonPrimaryButton(
                    text = "Finish Setup",
                    onClick = onFinish,
                    containerColor = NeonColors.Green,
                    modifier = Modifier.width(160.dp)
                )
            }
        }
    }
}

