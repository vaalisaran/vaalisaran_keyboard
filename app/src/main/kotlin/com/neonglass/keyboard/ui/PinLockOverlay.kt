package com.neonglass.keyboard.ui

import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.neonglass.keyboard.security.SettingsLockManager
import com.neonglass.keyboard.ui.theme.GlassCard
import com.neonglass.keyboard.ui.theme.NeonColors
import com.neonglass.keyboard.ui.theme.NeonPrimaryButton

@Composable
fun PinLockOverlay(
    lockManager: SettingsLockManager,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showRecovery by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NeonColors.DeepNavy, NeonColors.DarkBlue)))
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlassCard(accentColor = NeonColors.Purple) {
            Text(
                text = "Vaalisaran Settings Locked",
                color = NeonColors.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Your keyboard continues to work normally. Enter your PIN to open settings.",
                color = NeonColors.TextSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = pin,
                onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin = it },
                label = { Text("PIN (4-8 digits)") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (errorMsg != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(errorMsg!!, color = NeonColors.Pink, fontSize = 13.sp)
            }
            Spacer(modifier = Modifier.height(14.dp))
            NeonPrimaryButton(
                text = "Unlock",
                onClick = {
                    if (lockManager.verifyPin(pin)) {
                        errorMsg = null
                        onUnlocked()
                    } else {
                        errorMsg = "Incorrect PIN"
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (lockManager.isBiometricEnabled() && context is FragmentActivity) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        val executor = ContextCompat.getMainExecutor(context)
                        val prompt = BiometricPrompt(
                            context,
                            executor,
                            object : BiometricPrompt.AuthenticationCallback() {
                                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                    lockManager.recordUnlock()
                                    onUnlocked()
                                }
                            }
                        )
                        val info = BiometricPrompt.PromptInfo.Builder()
                            .setTitle("Unlock NeonGlass Settings")
                            .setNegativeButtonText("Use PIN")
                            .build()
                        prompt.authenticate(info)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Unlock with Biometrics", color = NeonColors.Cyan)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = { showRecovery = !showRecovery }) {
                Text("Forgot PIN / Local Recovery", color = NeonColors.TextMuted, fontSize = 12.sp)
            }

            if (showRecovery) {
                Text(
                    "Security limitation: Because NeonGlass is 100% offline with no account or cloud recovery, resetting the PIN locally removes Settings Lock protection on this device.",
                    color = NeonColors.TextMuted,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        lockManager.resetLockForRecovery()
                        onUnlocked()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reset Settings Lock", color = NeonColors.Pink)
                }
            }
        }
    }
}

