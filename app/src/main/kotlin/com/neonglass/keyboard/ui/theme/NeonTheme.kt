package com.neonglass.keyboard.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neonglass.keyboard.themes.NeonPalette

object NeonColors {
    val DeepNavy = Color(0xFF121315L)
    val DarkBlue = Color(0xFF16171AL)
    val SecondarySurface = Color(0xFF242529L)
    val DarkGlass = Color(0xFF1C1D21L)

    val Blue = Color(0xFFE3E3E3L)
    val Cyan = Color(0xFFDADCE0L)
    val Purple = Color(0xFFC4C7C5L)
    val Violet = Color(0xFFDADCE0L)
    val Pink = Color(0xFFE09F9FL)
    val Green = Color(0xFFA8DAB5L)

    val TextPrimary = Color(0xFFE8E8EAL)
    val TextSecondary = Color(0xFFBDC1C6L)
    val TextMuted = Color(0xFF9AA0A6L)
}

private val NeonColorScheme = darkColorScheme(
    primary = NeonColors.Blue,
    secondary = NeonColors.Purple,
    tertiary = NeonColors.Cyan,
    background = NeonColors.DeepNavy,
    surface = NeonColors.DarkGlass,
    surfaceVariant = NeonColors.SecondarySurface,
    onPrimary = NeonColors.TextPrimary,
    onSecondary = NeonColors.TextPrimary,
    onBackground = NeonColors.TextPrimary,
    onSurface = NeonColors.TextPrimary,
    onSurfaceVariant = NeonColors.TextSecondary
)

private val NeonLightColorScheme = lightColorScheme(
    primary = NeonColors.Blue,
    secondary = NeonColors.Purple,
    tertiary = NeonColors.Cyan,
    background = Color(0xFFF1F5FD),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE2E8F5),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A),
    onSurfaceVariant = Color(0xFF334155)
)

@Composable
fun NeonGlassAppTheme(
    isLightMode: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (isLightMode) NeonLightColorScheme else NeonColorScheme,
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = NeonColors.Blue,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        NeonColors.DarkGlass.copy(alpha = 0.88f),
                        NeonColors.SecondarySurface.copy(alpha = 0.72f)
                    )
                )
            )
            .border(
                BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        listOf(
                            accentColor.copy(alpha = 0.55f),
                            NeonColors.Purple.copy(alpha = 0.35f)
                        )
                    )
                ),
                shape = shape
            )
            .padding(16.dp)
    ) {
        Column(content = content)
    }
}

@Composable
fun NeonPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = NeonColors.Blue
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = Color(0xFF141416L)
        )
    ) {
        Text(text = text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text(
            text = title,
            color = NeonColors.Cyan,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                color = NeonColors.TextMuted,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                color = if (enabled) NeonColors.TextPrimary else NeonColors.TextMuted,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = NeonColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF141416L),
                checkedTrackColor = NeonColors.Blue,
                uncheckedThumbColor = NeonColors.TextMuted,
                uncheckedTrackColor = NeonColors.DeepNavy
            )
        )
    }
}

@Composable
fun SettingsSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = title, color = NeonColors.TextPrimary, fontSize = 14.sp)
            Text(text = valueLabel, color = NeonColors.Cyan, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = NeonColors.Cyan,
                activeTrackColor = NeonColors.Blue,
                inactiveTrackColor = NeonColors.SecondarySurface
            )
        )
    }
}

