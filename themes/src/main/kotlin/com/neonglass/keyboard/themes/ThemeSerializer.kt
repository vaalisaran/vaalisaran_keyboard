package com.neonglass.keyboard.themes

/**
 * Pure-Kotlin safe JSON serializer for local theme export/import.
 * Avoids reflection or unsafe deserialization.
 */
object ThemeSerializer {

    fun exportToJson(theme: KeyboardTheme): String {
        return buildString {
            appendLine("{")
            appendLine("""  "id": "${escape(theme.id)}",""")
            appendLine("""  "name": "${escape(theme.name)}",""")
            appendLine("""  "backgroundStartColor": ${theme.backgroundStartColor},""")
            appendLine("""  "backgroundEndColor": ${theme.backgroundEndColor},""")
            appendLine("""  "surfaceColor": ${theme.surfaceColor},""")
            appendLine("""  "keyBackgroundColor": ${theme.keyBackgroundColor},""")
            appendLine("""  "specialKeyBackgroundColor": ${theme.specialKeyBackgroundColor},""")
            appendLine("""  "shiftKeyBackgroundColor": ${theme.shiftKeyBackgroundColor},""")
            appendLine("""  "enterKeyBackgroundColor": ${theme.enterKeyBackgroundColor},""")
            appendLine("""  "backspaceKeyBackgroundColor": ${theme.backspaceKeyBackgroundColor},""")
            appendLine("""  "spacebarBackgroundColor": ${theme.spacebarBackgroundColor},""")
            appendLine("""  "keyPressedColor": ${theme.keyPressedColor},""")
            appendLine("""  "keyTextColor": ${theme.keyTextColor},""")
            appendLine("""  "numberKeyTextColor": ${theme.numberKeyTextColor},""")
            appendLine("""  "symbolKeyTextColor": ${theme.symbolKeyTextColor},""")
            appendLine("""  "keySecondaryTextColor": ${theme.keySecondaryTextColor},""")
            appendLine("""  "keyMutedTextColor": ${theme.keyMutedTextColor},""")
            appendLine("""  "suggestionBarBackgroundColor": ${theme.suggestionBarBackgroundColor},""")
            appendLine("""  "suggestionTextColor": ${theme.suggestionTextColor},""")
            appendLine("""  "popupBackgroundColor": ${theme.popupBackgroundColor},""")
            appendLine("""  "keyBorderColor": ${theme.keyBorderColor},""")
            appendLine("""  "accentColor": ${theme.accentColor},""")
            appendLine("""  "secondaryAccentColor": ${theme.secondaryAccentColor},""")
            appendLine("""  "shadowColor": ${theme.shadowColor},""")
            appendLine("""  "keyGradientStartColor": ${theme.keyGradientStartColor},""")
            appendLine("""  "keyGradientEndColor": ${theme.keyGradientEndColor},""")
            appendLine("""  "keyTransparency": ${theme.keyTransparency},""")
            appendLine("""  "keyboardTransparency": ${theme.keyboardTransparency},""")
            appendLine("""  "glowIntensity": ${theme.glowIntensity},""")
            appendLine("""  "borderIntensity": ${theme.borderIntensity},""")
            appendLine("""  "keyBorderThicknessDp": ${theme.keyBorderThicknessDp},""")
            appendLine("""  "keyShadowIntensity": ${theme.keyShadowIntensity},""")
            appendLine("""  "blurIntensity": ${theme.blurIntensity},""")
            appendLine("""  "cornerRadiusDp": ${theme.cornerRadiusDp},""")
            appendLine("""  "keyAppearanceStyle": "${theme.keyAppearanceStyle.name}",""")
            appendLine("""  "backgroundType": "${theme.backgroundType.name}"""")
            append("}")
        }
    }

    fun importFromJson(json: String): KeyboardTheme? {
        return try {
            val map = mutableMapOf<String, String>()
            json.lineSequence()
                .map { it.trim().trimEnd(',') }
                .filter { it.contains(":") }
                .forEach { line ->
                    val idx = line.indexOf(":")
                    if (idx > 0) {
                        val key = line.substring(0, idx).trim().trim('"')
                        val rawVal = line.substring(idx + 1).trim().trim('"')
                        map[key] = rawVal
                    }
                }
            val name = map["name"]?.takeIf { it.isNotBlank() } ?: "Imported Theme"
            val id = "custom_${System.currentTimeMillis()}"
            KeyboardTheme(
                id = id,
                name = name,
                isBuiltIn = false,
                backgroundStartColor = map["backgroundStartColor"]?.toLongOrNull() ?: NeonPalette.DEEP_NAVY,
                backgroundEndColor = map["backgroundEndColor"]?.toLongOrNull() ?: NeonPalette.DARK_BLUE,
                surfaceColor = map["surfaceColor"]?.toLongOrNull() ?: NeonPalette.DARK_GLASS,
                keyBackgroundColor = map["keyBackgroundColor"]?.toLongOrNull() ?: NeonPalette.SECONDARY_SURFACE,
                specialKeyBackgroundColor = map["specialKeyBackgroundColor"]?.toLongOrNull() ?: 0xFF131D4FL,
                shiftKeyBackgroundColor = map["shiftKeyBackgroundColor"]?.toLongOrNull() ?: 0xFF131D4FL,
                enterKeyBackgroundColor = map["enterKeyBackgroundColor"]?.toLongOrNull() ?: NeonPalette.NEON_BLUE,
                backspaceKeyBackgroundColor = map["backspaceKeyBackgroundColor"]?.toLongOrNull() ?: 0xFF131D4FL,
                spacebarBackgroundColor = map["spacebarBackgroundColor"]?.toLongOrNull() ?: NeonPalette.DARK_GLASS,
                keyPressedColor = map["keyPressedColor"]?.toLongOrNull() ?: 0xFF1E3270L,
                keyTextColor = map["keyTextColor"]?.toLongOrNull() ?: NeonPalette.TEXT_PRIMARY,
                numberKeyTextColor = map["numberKeyTextColor"]?.toLongOrNull() ?: NeonPalette.TEXT_PRIMARY,
                symbolKeyTextColor = map["symbolKeyTextColor"]?.toLongOrNull() ?: NeonPalette.TEXT_SECONDARY,
                keySecondaryTextColor = map["keySecondaryTextColor"]?.toLongOrNull() ?: NeonPalette.TEXT_SECONDARY,
                keyMutedTextColor = map["keyMutedTextColor"]?.toLongOrNull() ?: NeonPalette.TEXT_MUTED,
                suggestionBarBackgroundColor = map["suggestionBarBackgroundColor"]?.toLongOrNull() ?: NeonPalette.DEEP_NAVY,
                suggestionTextColor = map["suggestionTextColor"]?.toLongOrNull() ?: NeonPalette.TEXT_PRIMARY,
                popupBackgroundColor = map["popupBackgroundColor"]?.toLongOrNull() ?: 0xFF131D4FL,
                keyBorderColor = map["keyBorderColor"]?.toLongOrNull() ?: NeonPalette.NEON_BLUE,
                accentColor = map["accentColor"]?.toLongOrNull() ?: NeonPalette.NEON_BLUE,
                secondaryAccentColor = map["secondaryAccentColor"]?.toLongOrNull() ?: NeonPalette.NEON_PURPLE,
                shadowColor = map["shadowColor"]?.toLongOrNull() ?: NeonPalette.NEON_CYAN,
                keyGradientStartColor = map["keyGradientStartColor"]?.toLongOrNull() ?: 0xFF131D4FL,
                keyGradientEndColor = map["keyGradientEndColor"]?.toLongOrNull() ?: 0xFF0B1635L,
                keyTransparency = map["keyTransparency"]?.toFloatOrNull()?.coerceIn(0.2f, 1f) ?: 0.78f,
                keyboardTransparency = map["keyboardTransparency"]?.toFloatOrNull()?.coerceIn(0.3f, 1f) ?: 0.92f,
                glowIntensity = map["glowIntensity"]?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.45f,
                borderIntensity = map["borderIntensity"]?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.65f,
                keyBorderThicknessDp = map["keyBorderThicknessDp"]?.toFloatOrNull()?.coerceIn(0.5f, 4f) ?: 1f,
                keyShadowIntensity = map["keyShadowIntensity"]?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.35f,
                blurIntensity = map["blurIntensity"]?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.5f,
                cornerRadiusDp = map["cornerRadiusDp"]?.toFloatOrNull()?.coerceIn(0f, 24f) ?: 11f,
                keyAppearanceStyle = map["keyAppearanceStyle"]?.let {
                    runCatching { KeyAppearanceStyle.valueOf(it) }.getOrNull()
                } ?: KeyAppearanceStyle.GLASS,
                backgroundType = map["backgroundType"]?.let {
                    runCatching { BackgroundType.valueOf(it) }.getOrNull()
                } ?: BackgroundType.GRADIENT
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun escape(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"")
}
