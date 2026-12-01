package com.neonglass.keyboard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.neonglass.keyboard.settings.KeyboardSettings
import com.neonglass.keyboard.settings.SettingsRepository
import com.neonglass.keyboard.ui.theme.GlassCard
import com.neonglass.keyboard.ui.theme.NeonColors
import com.neonglass.keyboard.ui.theme.NeonPrimaryButton
import com.neonglass.keyboard.ui.theme.SectionHeader
import com.neonglass.keyboard.ui.theme.SettingsSwitchRow

@Composable
fun HomeAndTestScreen(
    settings: KeyboardSettings,
    settingsRepository: SettingsRepository,
    onRestartOnboarding: () -> Unit
) {
    val context = LocalContext.current
    var imeStatus by remember { mutableStateOf(ImeStatusHelper.getStatus(context)) }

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

    var standardText by remember { mutableStateOf("") }
    var multilineText by remember { mutableStateOf("") }
    var searchText by remember { mutableStateOf("") }
    var emailText by remember { mutableStateOf("") }
    var numberText by remember { mutableStateOf("") }
    var passwordText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Vaalisaran Keyboard",
            color = NeonColors.TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        GlassCard(accentColor = if (imeStatus.isSelectedAsDefault) NeonColors.Green else NeonColors.Cyan) {
            SectionHeader("Activation Status", "Offline • Zero Internet Permission")
            Text(
                text = if (imeStatus.isEnabledInSettings) "System IME: Enabled ✓" else "System IME: Disabled",
                color = if (imeStatus.isEnabledInSettings) NeonColors.Green else NeonColors.Pink,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (imeStatus.isSelectedAsDefault) "Default Keyboard: Active ✓" else "Default Keyboard: Not selected",
                color = if (imeStatus.isSelectedAsDefault) NeonColors.Green else NeonColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeonPrimaryButton(
                    text = "Enable IME",
                    onClick = { ImeStatusHelper.openEnableKeyboardSettings(context) },
                    modifier = Modifier.weight(1f)
                )
                NeonPrimaryButton(
                    text = "Select Default",
                    onClick = { ImeStatusHelper.showInputMethodPicker(context) },
                    containerColor = NeonColors.Purple,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(onClick = onRestartOnboarding, modifier = Modifier.fillMaxWidth()) {
                Text("Run Setup Guide Again", color = NeonColors.Cyan)
            }
        }

        GlassCard(accentColor = if (settings.privacyModeEnabled) NeonColors.Purple else NeonColors.Blue) {
            SettingsSwitchRow(
                title = "Quick Privacy Mode",
                subtitle = "Disables suggestions, autocorrect, dictionary, clipboard, and emoji recents",
                checked = settings.privacyModeEnabled,
                onCheckedChange = { enabled ->
                    settingsRepository.updateAsync { it.copy(privacyModeEnabled = enabled) }
                }
            )
        }

        GlassCard {
            SectionHeader("Test Typing Playground", "Verify layouts, editor actions, and password field protection")
            OutlinedTextField(
                value = standardText,
                onValueChange = { standardText = it },
                label = { Text("Standard Text (Auto-caps & Suggestions)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = multilineText,
                onValueChange = { multilineText = it },
                label = { Text("Multiline Notes (Enter inserts newline)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                label = { Text("Search Field (🔍 Action)") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = emailText,
                onValueChange = { emailText = it },
                label = { Text("Email Field (No autocorrect)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = numberText,
                onValueChange = { numberText = it },
                label = { Text("Numeric Field (Number Pad)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = passwordText,
                onValueChange = { passwordText = it },
                label = { Text("Password Field (Forces Secure Restricted Mode)") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

