package com.neonglass.keyboard.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neonglass.keyboard.settings.KeyboardSettings
import com.neonglass.keyboard.settings.SettingsRepository
import com.neonglass.keyboard.themes.BackgroundType
import com.neonglass.keyboard.themes.BuiltInThemes
import com.neonglass.keyboard.themes.KeyAppearanceStyle
import com.neonglass.keyboard.themes.KeyboardTheme
import com.neonglass.keyboard.themes.NeonPalette
import com.neonglass.keyboard.themes.ThemeSerializer
import com.neonglass.keyboard.ui.theme.GlassCard
import com.neonglass.keyboard.ui.theme.NeonColors
import com.neonglass.keyboard.ui.theme.NeonPrimaryButton
import com.neonglass.keyboard.ui.theme.SectionHeader
import com.neonglass.keyboard.ui.theme.SettingsSliderRow

@Composable
fun ThemeStudioScreen(
    settings: KeyboardSettings,
    customThemes: List<KeyboardTheme>,
    settingsRepository: SettingsRepository
) {
    val context = LocalContext.current
    val activeTheme = settings.resolveTheme(customThemes)
    var showExportDialog by remember { mutableStateOf<String?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val base = if (activeTheme.isBuiltIn) {
                settingsRepository.duplicateTheme(activeTheme, "${activeTheme.name} Photo")
            } else activeTheme
            val updated = base.copy(
                backgroundType = BackgroundType.CUSTOM_IMAGE,
                customBackgroundUri = uri.toString()
            )
            settingsRepository.saveCustomTheme(updated)
            settingsRepository.updateAsync { it.copy(activeThemeId = updated.id) }
        }
    }

    val accentSwatches = listOf(
        NeonPalette.NEON_BLUE,
        NeonPalette.NEON_CYAN,
        NeonPalette.NEON_PURPLE,
        NeonPalette.NEON_VIOLET,
        NeonPalette.NEON_PINK,
        NeonPalette.NEON_GREEN
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Theme Gallery & Studio",
            color = NeonColors.TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        // Live Multi-Row Keyboard Preview
        GlassCard(accentColor = Color(activeTheme.accentColor)) {
            SectionHeader("Live Theme Preview", activeTheme.name)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(activeTheme.backgroundStartColor), Color(activeTheme.backgroundEndColor))
                        )
                    )
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Suggestion bar preview
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(activeTheme.suggestionBarBackgroundColor))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf("Vaalisaran", "Keyboard", "✨").forEach { word ->
                        Text(word, color = Color(activeTheme.suggestionTextColor), fontSize = 12.sp)
                    }
                }
                // Letters row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf("1", "Q", "W", "E", "R", "@").forEachIndexed { idx, ch ->
                        val textCol = when (idx) {
                            0 -> Color(activeTheme.numberKeyTextColor)
                            5 -> Color(activeTheme.symbolKeyTextColor)
                            else -> Color(activeTheme.keyTextColor)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(activeTheme.cornerRadiusDp.dp))
                                .background(Color(activeTheme.keyBackgroundColor).copy(alpha = activeTheme.keyTransparency))
                                .border(
                                    activeTheme.keyBorderThicknessDp.dp,
                                    Color(activeTheme.keyBorderColor).copy(alpha = activeTheme.borderIntensity),
                                    RoundedCornerShape(activeTheme.cornerRadiusDp.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(ch, color = textCol, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                }
                // Special keys row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val specials = listOf(
                        "⇧" to Color(activeTheme.shiftKeyBackgroundColor),
                        "Space" to Color(activeTheme.spacebarBackgroundColor),
                        "⌫" to Color(activeTheme.backspaceKeyBackgroundColor),
                        "↵" to Color(activeTheme.enterKeyBackgroundColor)
                    )
                    specials.forEachIndexed { idx, (lbl, bg) ->
                        Box(
                            modifier = Modifier
                                .weight(if (idx == 1) 2.5f else 1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(activeTheme.cornerRadiusDp.dp))
                                .background(bg.copy(alpha = activeTheme.keyTransparency))
                                .border(
                                    activeTheme.keyBorderThicknessDp.dp,
                                    Color(activeTheme.keyBorderColor).copy(alpha = activeTheme.borderIntensity),
                                    RoundedCornerShape(activeTheme.cornerRadiusDp.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(lbl, color = Color(activeTheme.keyTextColor), fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Built-in & Custom Theme List
        GlassCard {
            SectionHeader("Themes", "Offline built-in presets & your local custom themes")
            (BuiltInThemes.all + customThemes).forEach { theme ->
                val isSelected = theme.id == activeTheme.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(theme.backgroundStartColor))
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) Color(theme.accentColor) else Color(theme.keyBorderColor).copy(alpha = 0.35f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { settingsRepository.updateAsync { it.copy(activeThemeId = theme.id) } }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (theme.isBuiltIn) theme.name else "${theme.name} (Custom)",
                            color = Color(theme.keyTextColor),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${theme.keyAppearanceStyle.displayName} • ${theme.backgroundType.displayName}",
                            color = Color(theme.keyMutedTextColor),
                            fontSize = 12.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = {
                            val dup = settingsRepository.duplicateTheme(theme, "${theme.name} Copy")
                            settingsRepository.updateAsync { it.copy(activeThemeId = dup.id) }
                        }) {
                            Text("Duplicate", color = NeonColors.Cyan, fontSize = 12.sp)
                        }
                        if (!theme.isBuiltIn) {
                            TextButton(onClick = { settingsRepository.deleteCustomTheme(theme.id) }) {
                                Text("Delete", color = NeonColors.Pink, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Customize Active Theme (auto-forks built-in into custom if edited)
        fun updateActiveTheme(transform: (KeyboardTheme) -> KeyboardTheme) {
            val base = if (activeTheme.isBuiltIn) {
                settingsRepository.duplicateTheme(activeTheme, "${activeTheme.name} Custom")
            } else activeTheme
            val next = transform(base)
            settingsRepository.saveCustomTheme(next)
            settingsRepository.updateAsync { it.copy(activeThemeId = next.id) }
        }

        GlassCard {
            SectionHeader("Full Colour Customizer (HEX & RGB)", "Customize every keyboard element independently")
            val colorTargets = listOf(
                "Background Start" to activeTheme.backgroundStartColor,
                "Background End" to activeTheme.backgroundEndColor,
                "Key Background" to activeTheme.keyBackgroundColor,
                "Letter Text" to activeTheme.keyTextColor,
                "Number Text" to activeTheme.numberKeyTextColor,
                "Symbol Text" to activeTheme.symbolKeyTextColor,
                "Special Key" to activeTheme.specialKeyBackgroundColor,
                "Shift Key" to activeTheme.shiftKeyBackgroundColor,
                "Enter Key" to activeTheme.enterKeyBackgroundColor,
                "Backspace Key" to activeTheme.backspaceKeyBackgroundColor,
                "Spacebar" to activeTheme.spacebarBackgroundColor,
                "Suggestion Bar" to activeTheme.suggestionBarBackgroundColor,
                "Suggestion Text" to activeTheme.suggestionTextColor,
                "Key Border" to activeTheme.keyBorderColor,
                "Key Pressed" to activeTheme.keyPressedColor,
                "Popup Key" to activeTheme.popupBackgroundColor,
                "Glow / Shadow" to activeTheme.shadowColor
            )
            var selectedTargetIdx by remember { mutableIntStateOf(0) }
            val currentColorLong = colorTargets[selectedTargetIdx].second
            var hexInput by remember(selectedTargetIdx, currentColorLong) {
                mutableStateOf("#" + (currentColorLong and 0xFFFFFFL).toString(16).uppercase().padStart(6, '0'))
            }

            fun applyTargetColor(newColor: Long) {
                updateActiveTheme { t ->
                    when (selectedTargetIdx) {
                        0 -> t.copy(backgroundStartColor = newColor)
                        1 -> t.copy(backgroundEndColor = newColor)
                        2 -> t.copy(keyBackgroundColor = newColor)
                        3 -> t.copy(keyTextColor = newColor)
                        4 -> t.copy(numberKeyTextColor = newColor)
                        5 -> t.copy(symbolKeyTextColor = newColor)
                        6 -> t.copy(specialKeyBackgroundColor = newColor)
                        7 -> t.copy(shiftKeyBackgroundColor = newColor)
                        8 -> t.copy(enterKeyBackgroundColor = newColor)
                        9 -> t.copy(backspaceKeyBackgroundColor = newColor)
                        10 -> t.copy(spacebarBackgroundColor = newColor)
                        11 -> t.copy(suggestionBarBackgroundColor = newColor)
                        12 -> t.copy(suggestionTextColor = newColor)
                        13 -> t.copy(keyBorderColor = newColor, accentColor = newColor)
                        14 -> t.copy(keyPressedColor = newColor)
                        15 -> t.copy(popupBackgroundColor = newColor)
                        else -> t.copy(shadowColor = newColor)
                    }
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                colorTargets.forEachIndexed { idx, (label, _) ->
                    OutlinedButton(onClick = { selectedTargetIdx = idx }) {
                        Text(
                            label,
                            color = if (selectedTargetIdx == idx) NeonColors.Cyan else NeonColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(currentColorLong))
                        .border(1.dp, Color.White, RoundedCornerShape(8.dp))
                )
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { hexInput = it },
                    label = { Text("HEX (#RRGGBB)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                NeonPrimaryButton(
                    text = "Apply",
                    onClick = {
                        val cleaned = hexInput.trim().removePrefix("#")
                        val parsed = cleaned.toLongOrNull(16)
                        if (parsed != null) {
                            val argb = if (cleaned.length <= 6) (0xFF000000L or parsed) else parsed
                            applyTargetColor(argb)
                        }
                    }
                )
            }
            val r = ((currentColorLong shr 16) and 0xFF).toFloat()
            val g = ((currentColorLong shr 8) and 0xFF).toFloat()
            val b = (currentColorLong and 0xFF).toFloat()
            SettingsSliderRow("Red", "${r.toInt()}", r, 0f..255f) { nv ->
                applyTargetColor((0xFF000000L) or (nv.toLong() shl 16) or (g.toLong() shl 8) or b.toLong())
            }
            SettingsSliderRow("Green", "${g.toInt()}", g, 0f..255f) { nv ->
                applyTargetColor((0xFF000000L) or (r.toLong() shl 16) or (nv.toLong() shl 8) or b.toLong())
            }
            SettingsSliderRow("Blue", "${b.toInt()}", b, 0f..255f) { nv ->
                applyTargetColor((0xFF000000L) or (r.toLong() shl 16) or (g.toLong() shl 8) or nv.toLong())
            }
        }

        GlassCard {
            SectionHeader("Customize Active Theme", "Edits save as a local custom theme")
            Text("Neon Accent Color", color = NeonColors.TextSecondary, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                accentSwatches.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (activeTheme.accentColor == hex) 2.5.dp else 1.dp,
                                color = Color.White,
                                shape = CircleShape
                            )
                            .clickable {
                                updateActiveTheme {
                                    it.copy(accentColor = hex, keyBorderColor = hex)
                                }
                            }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Key Style", color = NeonColors.TextSecondary, fontSize = 13.sp)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KeyAppearanceStyle.entries.forEach { style ->
                    OutlinedButton(onClick = { updateActiveTheme { it.copy(keyAppearanceStyle = style) } }) {
                        Text(
                            style.displayName,
                            color = if (activeTheme.keyAppearanceStyle == style) NeonColors.Cyan else NeonColors.TextSecondary
                        )
                    }
                }
            }

            SettingsSliderRow(
                title = "Key Transparency",
                valueLabel = "${(activeTheme.keyTransparency * 100).toInt()}%",
                value = activeTheme.keyTransparency,
                valueRange = 0.25f..1.0f,
                onValueChange = { v -> updateActiveTheme { it.copy(keyTransparency = v) } }
            )
            SettingsSliderRow(
                title = "Neon Glow Intensity",
                valueLabel = "${(activeTheme.glowIntensity * 100).toInt()}%",
                value = activeTheme.glowIntensity,
                valueRange = 0f..1f,
                onValueChange = { v -> updateActiveTheme { it.copy(glowIntensity = v) } }
            )
            SettingsSliderRow(
                title = "Border Intensity",
                valueLabel = "${(activeTheme.borderIntensity * 100).toInt()}%",
                value = activeTheme.borderIntensity,
                valueRange = 0f..1f,
                onValueChange = { v -> updateActiveTheme { it.copy(borderIntensity = v) } }
            )
            SettingsSliderRow(
                title = "Corner Radius",
                valueLabel = "${activeTheme.cornerRadiusDp.toInt()}dp",
                value = activeTheme.cornerRadiusDp,
                valueRange = 0f..22f,
                onValueChange = { v -> updateActiveTheme { it.copy(cornerRadiusDp = v) } }
            )

            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeonPrimaryButton(
                    text = "Pick Background Photo",
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                if (activeTheme.customBackgroundUri != null) {
                    OutlinedButton(onClick = {
                        updateActiveTheme {
                            it.copy(backgroundType = BackgroundType.GRADIENT, customBackgroundUri = null)
                        }
                    }) {
                        Text("Remove Photo", color = NeonColors.Pink)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showExportDialog = ThemeSerializer.exportToJson(activeTheme) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Export JSON", color = NeonColors.Cyan)
                }
                OutlinedButton(
                    onClick = { showImportDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Import JSON", color = NeonColors.Cyan)
                }
                OutlinedButton(
                    onClick = { settingsRepository.updateAsync { it.copy(activeThemeId = BuiltInThemes.cyberGlass.id) } },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Reset", color = NeonColors.TextSecondary)
                }
            }
        }
    }

    if (showExportDialog != null) {
        AlertDialog(
            onDismissRequest = { showExportDialog = null },
            title = { Text("Exported Theme JSON") },
            text = {
                OutlinedTextField(
                    value = showExportDialog!!,
                    onValueChange = {},
                    readOnly = true,
                    maxLines = 12
                )
            },
            confirmButton = {
                TextButton(onClick = { showExportDialog = null }) { Text("Close") }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Theme JSON") },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    label = { Text("Paste theme JSON") },
                    maxLines = 10
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val imported = ThemeSerializer.importFromJson(importText)
                    if (imported != null) {
                        settingsRepository.saveCustomTheme(imported)
                        settingsRepository.updateAsync { it.copy(activeThemeId = imported.id) }
                    }
                    importText = ""
                    showImportDialog = false
                }) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }
}

