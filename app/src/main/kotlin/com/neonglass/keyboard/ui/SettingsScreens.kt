package com.neonglass.keyboard.ui

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neonglass.keyboard.NeonGlassApp
import com.neonglass.keyboard.settings.EnglishLayoutType
import com.neonglass.keyboard.settings.EnterKeyBehavior
import com.neonglass.keyboard.settings.HapticStrength
import com.neonglass.keyboard.settings.KeyboardPosition
import com.neonglass.keyboard.settings.KeyboardSettings
import com.neonglass.keyboard.settings.SoundTheme
import com.neonglass.keyboard.settings.TamilInputMode
import com.neonglass.keyboard.themes.KeyFontStyle
import com.neonglass.keyboard.ui.theme.GlassCard
import com.neonglass.keyboard.ui.theme.NeonColors
import com.neonglass.keyboard.ui.theme.NeonPrimaryButton
import com.neonglass.keyboard.ui.theme.SectionHeader
import com.neonglass.keyboard.ui.theme.SettingsSliderRow
import com.neonglass.keyboard.ui.theme.SettingsSwitchRow
import kotlinx.coroutines.launch

@Composable
fun AllSettingsScreen(
    app: NeonGlassApp,
    settings: KeyboardSettings
) {
    val repo = app.settingsRepository
    val dictRepo = app.personalDictionaryRepository
    val dictWords by dictRepo.words.collectAsState()
    val scope = rememberCoroutineScope()

    var newWordInput by remember { mutableStateOf("") }
    var showImportDictDialog by remember { mutableStateOf(false) }
    var importDictText by remember { mutableStateOf("") }
    var showExportDictDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Keyboard Settings",
            color = NeonColors.TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        // 1. Typing Settings
        GlassCard {
            SectionHeader("Typing & Smart Assistance", "All processing runs 100% offline")
            SettingsSwitchRow("Autocorrect", "Correct common typos on Space/Enter", settings.autocorrectEnabled) { v ->
                repo.updateAsync { it.copy(autocorrectEnabled = v) }
            }
            SettingsSwitchRow("Word Suggestions", "Show 3-word completion bar", settings.suggestionsEnabled) { v ->
                repo.updateAsync { it.copy(suggestionsEnabled = v) }
            }
            SettingsSwitchRow("Suggestion Bar Visible", null, settings.showSuggestionStrip) { v ->
                repo.updateAsync { it.copy(showSuggestionStrip = v) }
            }
            SettingsSwitchRow("Next-Word Prediction", "Local bigram prediction", settings.nextWordPredictionEnabled) { v ->
                repo.updateAsync { it.copy(nextWordPredictionEnabled = v) }
            }
            SettingsSwitchRow("Emoji Suggestions", "Suggest matching emojis while typing", settings.emojiSuggestionsEnabled) { v ->
                repo.updateAsync { it.copy(emojiSuggestionsEnabled = v) }
            }
            SettingsSwitchRow("Auto Spacing After Punctuation", "Automatically add a space after , . ! ?", settings.autoSpacingAfterPunctuation) { v ->
                repo.updateAsync { it.copy(autoSpacingAfterPunctuation = v) }
            }
            SettingsSwitchRow("Auto Capitalization", "Capitalize start of sentences", settings.autoCapitalizationEnabled) { v ->
                repo.updateAsync { it.copy(autoCapitalizationEnabled = v) }
            }
            SettingsSwitchRow("Double-Space Period", "Double-tap Space inserts '. '", settings.doubleSpacePeriodEnabled) { v ->
                repo.updateAsync { it.copy(doubleSpacePeriodEnabled = v) }
            }
            SettingsSwitchRow("Smart Quotes", "Context-aware curly quotes", settings.smartQuotesEnabled) { v ->
                repo.updateAsync { it.copy(smartQuotesEnabled = v) }
            }
            SettingsSwitchRow("Gesture / Glide Typing", "Offline geometric path decoder", settings.gestureTypingEnabled) { v ->
                repo.updateAsync { it.copy(gestureTypingEnabled = v) }
            }
            SettingsSwitchRow("Spacebar Cursor Control", "Swipe spacebar left/right to move cursor", settings.spacebarCursorControlEnabled) { v ->
                repo.updateAsync { it.copy(spacebarCursorControlEnabled = v) }
            }
            SettingsSwitchRow("Backspace Key Repeat", "Hold backspace for continuous delete", settings.keyRepeatEnabled) { v ->
                repo.updateAsync { it.copy(keyRepeatEnabled = v) }
            }
            SettingsSliderRow(
                title = "Long-Press Delay",
                valueLabel = "${settings.longPressDelayMs} ms",
                value = settings.longPressDelayMs.toFloat(),
                valueRange = 180f..700f,
                onValueChange = { v -> repo.updateAsync { it.copy(longPressDelayMs = v.toInt()) } }
            )
            SettingsSliderRow(
                title = "Backspace Repeat Speed",
                valueLabel = "${settings.backspaceRepeatSpeedMs} ms",
                value = settings.backspaceRepeatSpeedMs.toFloat(),
                valueRange = 25f..140f,
                onValueChange = { v -> repo.updateAsync { it.copy(backspaceRepeatSpeedMs = v.toInt()) } }
            )
            Text("Enter Key Behavior", color = NeonColors.TextSecondary, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EnterKeyBehavior.entries.forEach { behavior ->
                    OutlinedButton(onClick = { repo.updateAsync { it.copy(enterKeyBehavior = behavior) } }) {
                        Text(
                            if (behavior == EnterKeyBehavior.CONTEXT_ACTION) "Context Action" else "Always Newline",
                            color = if (settings.enterKeyBehavior == behavior) NeonColors.Cyan else NeonColors.TextSecondary
                        )
                    }
                }
            }
        }

        // 2. Layout & Sizing
        GlassCard {
            SectionHeader("Layout & Key Sizing", "Adjust geometry, spacing, and accessibility")
            SettingsSwitchRow("Show Number Row", "Dedicated 1–0 row above letters", settings.showNumberRow) { v ->
                repo.updateAsync { it.copy(showNumberRow = v) }
            }
            SettingsSwitchRow("Show Emoji Key", null, settings.showEmojiKey) { v ->
                repo.updateAsync { it.copy(showEmojiKey = v) }
            }
            SettingsSwitchRow("Show Language Switch Key", null, settings.showLanguageKey) { v ->
                repo.updateAsync { it.copy(showLanguageKey = v) }
            }
            SettingsSwitchRow("Show Voice Input Key", "Show microphone shortcut on toolbar", settings.showVoiceKey) { v ->
                repo.updateAsync { it.copy(showVoiceKey = v) }
            }
            SettingsSwitchRow("Light Settings UI", "Switch companion app between Dark & Light themes", settings.settingsLightTheme) { v ->
                repo.updateAsync { it.copy(settingsLightTheme = v) }
            }
            SettingsSwitchRow("Show Comma Key", null, settings.showCommaKey) { v ->
                repo.updateAsync { it.copy(showCommaKey = v) }
            }
            SettingsSwitchRow("Show Period Key", null, settings.showPeriodKey) { v ->
                repo.updateAsync { it.copy(showPeriodKey = v) }
            }
            SettingsSliderRow(
                title = "Keyboard Height",
                valueLabel = "${settings.keyboardHeightPercent}%",
                value = settings.keyboardHeightPercent.toFloat(),
                valueRange = 75f..130f,
                onValueChange = { v -> repo.updateAsync { it.copy(keyboardHeightPercent = v.toInt()) } }
            )
            SettingsSliderRow(
                title = "Keyboard Width",
                valueLabel = "${settings.keyboardWidthPercent}%",
                value = settings.keyboardWidthPercent.toFloat(),
                valueRange = 75f..100f,
                onValueChange = { v -> repo.updateAsync { it.copy(keyboardWidthPercent = v.toInt()) } }
            )
            SettingsSliderRow(
                title = "Key Spacing",
                valueLabel = "${settings.keySpacingDp.toInt()} dp",
                value = settings.keySpacingDp,
                valueRange = 1f..10f,
                onValueChange = { v -> repo.updateAsync { it.copy(keySpacingDp = v) } }
            )
            SettingsSliderRow(
                title = "Key Label Size",
                valueLabel = "${settings.keyLabelSizeSp.toInt()} sp",
                value = settings.keyLabelSizeSp,
                valueRange = 14f..28f,
                onValueChange = { v -> repo.updateAsync { it.copy(keyLabelSizeSp = v) } }
            )
            Text("Keyboard Position", color = NeonColors.TextSecondary, fontSize = 13.sp)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KeyboardPosition.entries.forEach { pos ->
                    OutlinedButton(onClick = { repo.updateAsync { it.copy(keyboardPosition = pos) } }) {
                        Text(
                            pos.displayName,
                            color = if (settings.keyboardPosition == pos) NeonColors.Cyan else NeonColors.TextSecondary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text("Font Style", color = NeonColors.TextSecondary, fontSize = 13.sp)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KeyFontStyle.entries.forEach { style ->
                    OutlinedButton(onClick = { repo.updateAsync { it.copy(keyFontStyle = style) } }) {
                        Text(
                            style.displayName,
                            color = if (settings.keyFontStyle == style) NeonColors.Cyan else NeonColors.TextSecondary
                        )
                    }
                }
            }
            SettingsSwitchRow("High Contrast Key Borders", "Accessibility contrast boost", settings.highContrastKeys) { v ->
                repo.updateAsync { it.copy(highContrastKeys = v) }
            }
            SettingsSwitchRow("Reduced Motion", "Disables key preview bubble animations", settings.reducedMotion) { v ->
                repo.updateAsync { it.copy(reducedMotion = v) }
            }
        }

        // 3. Sound & Haptics
        GlassCard {
            SectionHeader("Sound & Haptics", "Typing sounds are OFF by default")
            SettingsSwitchRow("Haptic Feedback", "Vibrate on key press", settings.hapticsEnabled) { v ->
                repo.updateAsync { it.copy(hapticsEnabled = v) }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HapticStrength.entries.forEach { str ->
                    OutlinedButton(onClick = { repo.updateAsync { it.copy(hapticStrength = str) } }) {
                        Text(
                            str.displayName,
                            color = if (settings.hapticStrength == str) NeonColors.Cyan else NeonColors.TextSecondary
                        )
                    }
                }
            }
            SettingsSwitchRow("Distinct Special Key Haptics", "Slightly stronger feedback for Shift/Enter/Del", settings.specialKeyHapticsDistinct) { v ->
                repo.updateAsync { it.copy(specialKeyHapticsDistinct = v) }
            }
            if (settings.hapticStrength == HapticStrength.CUSTOM) {
                SettingsSliderRow("Custom Vibration Duration", "${settings.vibrationDurationMs} ms", settings.vibrationDurationMs.toFloat(), 5f..60f) { v ->
                    repo.updateAsync { it.copy(vibrationDurationMs = v.toInt()) }
                }
                SettingsSliderRow("Custom Vibration Intensity", "${settings.vibrationIntensity}/255", settings.vibrationIntensity.toFloat(), 1f..255f) { v ->
                    repo.updateAsync { it.copy(vibrationIntensity = v.toInt()) }
                }
            }
            SettingsSwitchRow("Vibrate on Normal Keys", null, settings.vibrateNormalKeys) { v -> repo.updateAsync { it.copy(vibrateNormalKeys = v) } }
            SettingsSwitchRow("Vibrate on Spacebar", null, settings.vibrateSpacebar) { v -> repo.updateAsync { it.copy(vibrateSpacebar = v) } }
            SettingsSwitchRow("Vibrate on Backspace", null, settings.vibrateBackspace) { v -> repo.updateAsync { it.copy(vibrateBackspace = v) } }
            SettingsSwitchRow("Vibrate on Special Keys", null, settings.vibrateSpecialKeys) { v -> repo.updateAsync { it.copy(vibrateSpecialKeys = v) } }
            SettingsSwitchRow("Vibrate on Long Press", null, settings.vibrateOnLongPress) { v -> repo.updateAsync { it.copy(vibrateOnLongPress = v) } }
            SettingsSwitchRow("Vibrate on Key Release", null, settings.vibrateOnKeyRelease) { v -> repo.updateAsync { it.copy(vibrateOnKeyRelease = v) } }
            SettingsSwitchRow("Typing Sounds", "Play key click audio", settings.soundEnabled) { v ->
                repo.updateAsync { it.copy(soundEnabled = v) }
            }
            SettingsSwitchRow("Quiet Mode", "Silence all keyboard sounds immediately", settings.quietMode) { v ->
                repo.updateAsync { it.copy(quietMode = v) }
            }
            SettingsSwitchRow("Sound: Normal Keys", null, settings.soundNormalKeys) { v -> repo.updateAsync { it.copy(soundNormalKeys = v) } }
            SettingsSwitchRow("Sound: Spacebar", null, settings.soundSpacebar) { v -> repo.updateAsync { it.copy(soundSpacebar = v) } }
            SettingsSwitchRow("Sound: Backspace", null, settings.soundBackspace) { v -> repo.updateAsync { it.copy(soundBackspace = v) } }
            SettingsSwitchRow("Sound: Enter", null, settings.soundEnter) { v -> repo.updateAsync { it.copy(soundEnter = v) } }
            SettingsSliderRow(
                title = "Sound Volume",
                valueLabel = "${(settings.soundVolume * 100).toInt()}%",
                value = settings.soundVolume,
                valueRange = 0.05f..1f,
                onValueChange = { v -> repo.updateAsync { it.copy(soundVolume = v) } }
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SoundTheme.entries.forEach { st ->
                    OutlinedButton(onClick = { repo.updateAsync { it.copy(soundTheme = st) } }) {
                        Text(
                            st.displayName,
                            color = if (settings.soundTheme == st) NeonColors.Cyan else NeonColors.TextSecondary
                        )
                    }
                }
            }
        }

        // 4. Language Settings
        GlassCard {
            SectionHeader("Languages", "English & Tamil offline input")
            SettingsSwitchRow("English", null, settings.englishEnabled) { v ->
                repo.updateAsync { it.copy(englishEnabled = v) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EnglishLayoutType.entries.forEach { l ->
                    OutlinedButton(onClick = { repo.updateAsync { it.copy(englishLayout = l) } }) {
                        Text(l.displayName, color = if (settings.englishLayout == l) NeonColors.Cyan else NeonColors.TextSecondary)
                    }
                }
            }
            SettingsSwitchRow("Tamil (தமிழ்)", null, settings.tamilEnabled) { v ->
                repo.updateAsync { it.copy(tamilEnabled = v) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TamilInputMode.entries.forEach { m ->
                    OutlinedButton(onClick = { repo.updateAsync { it.copy(tamilInputMode = m) } }) {
                        Text(
                            if (m == TamilInputMode.PHONETIC) "Phonetic" else "Native Tamil99",
                            color = if (settings.tamilInputMode == m) NeonColors.Cyan else NeonColors.TextSecondary
                        )
                    }
                }
            }
            SettingsSwitchRow("Mixed Tamil-English Suggestions", "Keep Roman word option in Tamil Phonetic mode", settings.mixedTamilEnglishEnabled) { v ->
                repo.updateAsync { it.copy(mixedTamilEnglishEnabled = v) }
            }
        }

        // 5. Personal Dictionary
        GlassCard {
            SectionHeader("Personal Dictionary", "Local-only • Opt-in • No automatic typing capture")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newWordInput,
                    onValueChange = { newWordInput = it },
                    label = { Text("Add custom word") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                NeonPrimaryButton(
                    text = "Add",
                    onClick = {
                        if (dictRepo.addWord(newWordInput)) newWordInput = ""
                    }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("Saved words (${dictWords.size}):", color = NeonColors.TextSecondary, fontSize = 13.sp)
            dictWords.take(15).forEach { word ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(word, color = NeonColors.TextPrimary)
                    TextButton(onClick = { dictRepo.removeWord(word) }) {
                        Text("Remove", color = NeonColors.Pink, fontSize = 12.sp)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showImportDictDialog = true }, modifier = Modifier.weight(1f)) {
                    Text("Import", color = NeonColors.Cyan)
                }
                OutlinedButton(onClick = { showExportDictDialog = true }, modifier = Modifier.weight(1f)) {
                    Text("Export", color = NeonColors.Cyan)
                }
                OutlinedButton(onClick = { dictRepo.clearAll() }, modifier = Modifier.weight(1f)) {
                    Text("Clear", color = NeonColors.Pink)
                }
            }
        }

        // 6. Clipboard Settings
        GlassCard {
            SectionHeader("Clipboard Manager", "Default OFF • Manual access only • No background monitoring")
            SettingsSwitchRow(
                title = "Enable Manual Clipboard",
                subtitle = "Only reads clipboard when you explicitly tap Paste in the clipboard panel",
                checked = settings.clipboardEnabled,
                onCheckedChange = { v ->
                    repo.updateAsync { it.copy(clipboardEnabled = v, clipboardConsentGiven = if (!v) false else it.clipboardConsentGiven) }
                }
            )
            SettingsSwitchRow(
                title = "Store Local Clipboard History",
                subtitle = "Requires consent; never stored in Privacy Mode or password fields",
                checked = settings.clipboardHistoryEnabled,
                enabled = settings.clipboardEnabled,
                onCheckedChange = { v -> repo.updateAsync { it.copy(clipboardHistoryEnabled = v) } }
            )
            SettingsSliderRow(
                title = "Max History Entries",
                valueLabel = "${settings.clipboardMaxEntries}",
                value = settings.clipboardMaxEntries.toFloat(),
                valueRange = 5f..50f,
                onValueChange = { v -> repo.updateAsync { it.copy(clipboardMaxEntries = v.toInt()) } }
            )
            SettingsSliderRow(
                title = "Auto-Expire History",
                valueLabel = "${settings.clipboardExpirationMinutes} min",
                value = settings.clipboardExpirationMinutes.toFloat(),
                valueRange = 5f..240f,
                onValueChange = { v -> repo.updateAsync { it.copy(clipboardExpirationMinutes = v.toInt()) } }
            )
            OutlinedButton(onClick = { app.clipboardController.clearAll() }, modifier = Modifier.fillMaxWidth()) {
                Text("Clear Clipboard History", color = NeonColors.Pink)
            }
        }

        // 7. Toolbar Customization
        GlassCard {
            SectionHeader("Toolbar Customization", "Show, hide, and reorder toolbar icons")
            settings.toolbarOrder.forEachIndexed { idx, item ->
                val isVisible = item !in settings.hiddenToolbarItems
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${item.icon}  ${item.displayName}", color = NeonColors.TextPrimary, modifier = Modifier.weight(1f))
                    Row {
                        TextButton(
                            enabled = idx > 0,
                            onClick = {
                                val list = settings.toolbarOrder.toMutableList()
                                val tmp = list[idx - 1]
                                list[idx - 1] = list[idx]
                                list[idx] = tmp
                                repo.updateAsync { it.copy(toolbarOrder = list) }
                            }
                        ) { Text("▲", color = NeonColors.Cyan) }
                        TextButton(
                            enabled = idx < settings.toolbarOrder.lastIndex,
                            onClick = {
                                val list = settings.toolbarOrder.toMutableList()
                                val tmp = list[idx + 1]
                                list[idx + 1] = list[idx]
                                list[idx] = tmp
                                repo.updateAsync { it.copy(toolbarOrder = list) }
                            }
                        ) { Text("▼", color = NeonColors.Cyan) }
                        TextButton(onClick = {
                            val hidden = settings.hiddenToolbarItems.toMutableSet()
                            if (isVisible) hidden.add(item) else hidden.remove(item)
                            repo.updateAsync { it.copy(hiddenToolbarItems = hidden) }
                        }) {
                            Text(if (isVisible) "Hide" else "Show", color = if (isVisible) NeonColors.Pink else NeonColors.Green)
                        }
                    }
                }
            }
        }

        // 8. Text Shortcuts & Abbreviations
        val shortcutsRepo = app.textShortcutRepository
        val shortcuts by shortcutsRepo.shortcuts.collectAsState()
        var abbrInput by remember { mutableStateOf("") }
        var expInput by remember { mutableStateOf("") }
        GlassCard {
            SectionHeader("Text Shortcuts & Abbreviations", "Expand short codes when you press Space")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = abbrInput,
                    onValueChange = { abbrInput = it },
                    label = { Text("Code (e.g. omw)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = expInput,
                    onValueChange = { expInput = it },
                    label = { Text("Expansion") },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            NeonPrimaryButton(
                text = "Add Shortcut",
                onClick = {
                    if (shortcutsRepo.addShortcut(abbrInput, expInput)) {
                        abbrInput = ""
                        expInput = ""
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            shortcuts.forEach { sc ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${sc.abbreviation} → ${sc.expansion}", color = NeonColors.TextSecondary, modifier = Modifier.weight(1f))
                    TextButton(onClick = { shortcutsRepo.removeShortcut(sc.abbreviation) }) {
                        Text("Remove", color = NeonColors.Pink, fontSize = 12.sp)
                    }
                }
            }
        }

        // 9. Emoji, PUA & GIF Settings
        val puaList by app.emojiRepository.customPua.collectAsState()
        var puaHex by remember { mutableStateOf("E001") }
        var puaLabel by remember { mutableStateOf("") }
        GlassCard {
            SectionHeader("Emoji, Custom PUA & GIFs", "Offline Emoji + Private Use Area manager")
            Text(
                "GIF Search: Unavailable in this Offline Privacy Build (no INTERNET permission).",
                color = NeonColors.TextMuted,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Custom PUA Emoji Notice: Private Use Area (U+E000–U+F8FF) characters are not universal Unicode emoji. Recipients and apps require a compatible custom font to render them.",
                color = NeonColors.TextMuted,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = puaHex,
                    onValueChange = { puaHex = it },
                    label = { Text("Hex (E000–F8FF)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = puaLabel,
                    onValueChange = { puaLabel = it },
                    label = { Text("Label") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                NeonPrimaryButton(
                    text = "Add",
                    onClick = {
                        if (app.emojiRepository.addCustomPua(puaHex, puaLabel)) puaLabel = ""
                    }
                )
            }
            puaList.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${item.codePointHex} (${item.label})", color = NeonColors.TextSecondary)
                    TextButton(onClick = { app.emojiRepository.removeCustomPua(item.codePointHex) }) {
                        Text("Delete", color = NeonColors.Pink, fontSize = 12.sp)
                    }
                }
            }
        }

        // 10. Backup & Restore + About & Help
        var showBackupExport by remember { mutableStateOf(false) }
        var showBackupImport by remember { mutableStateOf(false) }
        var backupImportText by remember { mutableStateOf("") }
        GlassCard {
            SectionHeader("Backup & Restore", "Local settings export/import (no cloud)")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showBackupExport = true }, modifier = Modifier.weight(1f)) {
                    Text("Export Backup", color = NeonColors.Cyan)
                }
                OutlinedButton(onClick = { showBackupImport = true }, modifier = Modifier.weight(1f)) {
                    Text("Restore Backup", color = NeonColors.Cyan)
                }
            }
        }

        GlassCard {
            SectionHeader("About & Help", "Vaalisaran Keyboard v1.0.0 • 100% Offline")
            Text(
                "If the keyboard is disabled after a system update: Open Android Settings → System → Languages & input → On-screen keyboard → Manage on-screen keyboards → Enable Vaalisaran Keyboard.",
                color = NeonColors.TextSecondary,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { scope.launch { repo.resetAllSettings() } },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Reset All Keyboard Settings", color = NeonColors.Pink)
            }
        }

        if (showBackupExport) {
            AlertDialog(
                onDismissRequest = { showBackupExport = false },
                title = { Text("Settings Backup") },
                text = { OutlinedTextField(value = repo.exportBackup(), onValueChange = {}, readOnly = true, maxLines = 12) },
                confirmButton = { TextButton(onClick = { showBackupExport = false }) { Text("Close") } }
            )
        }
        if (showBackupImport) {
            AlertDialog(
                onDismissRequest = { showBackupImport = false },
                title = { Text("Restore Settings Backup") },
                text = { OutlinedTextField(value = backupImportText, onValueChange = { backupImportText = it }, label = { Text("Paste backup text") }, maxLines = 10) },
                confirmButton = {
                    TextButton(onClick = {
                        scope.launch { repo.importBackup(backupImportText) }
                        backupImportText = ""
                        showBackupImport = false
                    }) { Text("Restore") }
                },
                dismissButton = { TextButton(onClick = { showBackupImport = false }) { Text("Cancel") } }
            )
        }
    }

    if (showImportDictDialog) {
        AlertDialog(
            onDismissRequest = { showImportDictDialog = false },
            title = { Text("Import Words") },
            text = {
                OutlinedTextField(
                    value = importDictText,
                    onValueChange = { importDictText = it },
                    label = { Text("One word per line or comma-separated") },
                    maxLines = 8
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    dictRepo.importWords(importDictText)
                    importDictText = ""
                    showImportDictDialog = false
                }) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDictDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showExportDictDialog) {
        AlertDialog(
            onDismissRequest = { showExportDictDialog = false },
            title = { Text("Exported Personal Dictionary") },
            text = {
                OutlinedTextField(
                    value = dictRepo.exportWords().ifEmpty { "(Empty)" },
                    onValueChange = {},
                    readOnly = true,
                    maxLines = 10
                )
            },
            confirmButton = {
                TextButton(onClick = { showExportDictDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
fun PrivacyAndSecurityScreen(
    app: NeonGlassApp,
    settings: KeyboardSettings
) {
    val repo = app.settingsRepository
    val lockManager = app.settingsLockManager
    val scope = rememberCoroutineScope()

    var lockEnabled by remember { mutableStateOf(lockManager.isLockEnabled()) }
    var biometricEnabled by remember { mutableStateOf(lockManager.isBiometricEnabled()) }
    var newPin by remember { mutableStateOf("") }
    var currentPin by remember { mutableStateOf("") }
    var lockStatusMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Privacy & Security",
            color = NeonColors.TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        GlassCard(accentColor = NeonColors.Green) {
            SectionHeader("Security & Offline Audit", "Verified architecture guarantees")
            val guarantees = listOf(
                "• Network Access: OFFLINE (android.permission.INTERNET not requested)",
                "• Permissions: Only BIND_INPUT_METHOD, VIBRATE, USE_BIOMETRIC",
                "• Typing History: NONE (typed text is never logged or stored in a database)",
                "• Analytics / Ads / Trackers: ZERO",
                "• Password Fields: Always force restricted mode (no suggestions, no autocorrect, no clipboard)",
                "• Android Platform Limitation: Once text is committed into another app's text field, that receiving app can read what you entered into its own field."
            )
            guarantees.forEach {
                Text(it, color = NeonColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp))
            }
        }

        GlassCard(accentColor = NeonColors.Purple) {
            SectionHeader("Privacy Mode Controls")
            SettingsSwitchRow(
                title = "Privacy Mode",
                subtitle = "Immediately disables suggestions, autocorrect, next-word prediction, clipboard, and emoji recents",
                checked = settings.privacyModeEnabled,
                onCheckedChange = { v -> repo.updateAsync { it.copy(privacyModeEnabled = v) } }
            )
            SettingsSwitchRow(
                title = "Suggestions in Sensitive Fields",
                subtitle = "Recommended OFF (password fields always stay OFF)",
                checked = settings.suggestionsInSensitiveFields,
                onCheckedChange = { v -> repo.updateAsync { it.copy(suggestionsInSensitiveFields = v) } }
            )
            SettingsSwitchRow(
                title = "Autocorrect in Sensitive Fields",
                subtitle = "Recommended OFF (password fields always stay OFF)",
                checked = settings.autocorrectInSensitiveFields,
                onCheckedChange = { v -> repo.updateAsync { it.copy(autocorrectInSensitiveFields = v) } }
            )
            SettingsSwitchRow(
                title = "Personalized Dictionary Learning (Opt-in)",
                subtitle = "Default OFF. Even when ON, disabled in Privacy Mode & sensitive fields",
                checked = settings.personalizedLearningEnabled,
                onCheckedChange = { v -> repo.updateAsync { it.copy(personalizedLearningEnabled = v) } }
            )
            SettingsSwitchRow(
                title = "Disable Personal Dictionary in Privacy Mode",
                checked = settings.disablePersonalDictInPrivacyMode,
                onCheckedChange = { v -> repo.updateAsync { it.copy(disablePersonalDictInPrivacyMode = v) } }
            )
            SettingsSwitchRow(
                title = "Disable Emoji Recents in Privacy Mode",
                checked = settings.disableEmojiRecentsInPrivacyMode,
                onCheckedChange = { v -> repo.updateAsync { it.copy(disableEmojiRecentsInPrivacyMode = v) } }
            )
        }

        GlassCard {
            SectionHeader("Settings App Lock", "Protects settings UI with Keystore-encrypted PBKDF2 PIN hash")
            Text(
                text = if (lockEnabled) "Settings Lock: ENABLED ✓" else "Settings Lock: Disabled",
                color = if (lockEnabled) NeonColors.Green else NeonColors.TextSecondary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (!lockEnabled) {
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) newPin = it },
                    label = { Text("Set 4–8 digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                NeonPrimaryButton(
                    text = "Enable Settings PIN Lock",
                    onClick = {
                        if (lockManager.setPin(newPin)) {
                            lockEnabled = true
                            newPin = ""
                            lockStatusMsg = "PIN lock enabled."
                        } else {
                            lockStatusMsg = "PIN must be 4–8 digits."
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) currentPin = it },
                    label = { Text("Current PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) newPin = it },
                    label = { Text("New PIN (for change)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (lockManager.changePin(currentPin, newPin)) {
                                currentPin = ""
                                newPin = ""
                                lockStatusMsg = "PIN updated."
                            } else {
                                lockStatusMsg = "Invalid current PIN or new PIN format."
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Change PIN", color = NeonColors.Cyan) }

                    OutlinedButton(
                        onClick = {
                            if (lockManager.disableLock(currentPin)) {
                                lockEnabled = false
                                currentPin = ""
                                lockStatusMsg = "Settings Lock disabled."
                            } else {
                                lockStatusMsg = "Incorrect PIN."
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Disable Lock", color = NeonColors.Pink) }
                }
                if (lockManager.isBiometricAvailable()) {
                    SettingsSwitchRow("Biometric Unlock", "Use fingerprint/face to unlock settings", biometricEnabled) { v ->
                        lockManager.setBiometricEnabled(v)
                        biometricEnabled = v
                    }
                }
            }
            if (lockStatusMsg != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(lockStatusMsg!!, color = NeonColors.Cyan, fontSize = 13.sp)
            }
        }

        GlassCard {
            SectionHeader("Data Management")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { scope.launch { repo.resetPrivacySettings() } },
                    modifier = Modifier.weight(1f)
                ) { Text("Reset Privacy", color = NeonColors.Cyan) }

                OutlinedButton(
                    onClick = { scope.launch { app.clearAllLocalData() } },
                    modifier = Modifier.weight(1f)
                ) { Text("Clear All Data", color = NeonColors.Pink) }
            }
        }
    }
}

