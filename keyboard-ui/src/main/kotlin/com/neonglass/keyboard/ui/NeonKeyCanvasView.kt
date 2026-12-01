package com.neonglass.keyboard.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import com.neonglass.keyboard.engine.GlideDecoder
import com.neonglass.keyboard.engine.GlidePoint
import com.neonglass.keyboard.engine.KeyBounds
import com.neonglass.keyboard.engine.ShiftState
import com.neonglass.keyboard.layouts.KeySpec
import com.neonglass.keyboard.layouts.KeyType
import com.neonglass.keyboard.layouts.KeyboardLayout
import com.neonglass.keyboard.settings.KeyboardPosition
import com.neonglass.keyboard.settings.KeyboardSettings
import com.neonglass.keyboard.themes.BackgroundType
import com.neonglass.keyboard.themes.KeyAppearanceStyle
import com.neonglass.keyboard.themes.KeyFontStyle
import com.neonglass.keyboard.themes.KeyboardTheme
import kotlin.math.abs

interface KeyboardUiListener {
    fun onKeyTap(key: KeySpec)
    fun onAlternateSelected(text: String)
    fun onBackspaceRepeat()
    fun onSpacebarCursorMove(deltaSteps: Int)
    fun onGlideWordDecoded(word: String)
    fun onKeyFeedback(keyType: KeyType, isRelease: Boolean = false, isLongPress: Boolean = false)
    fun onLongPressSpaceOrLanguage() {}
    fun onLongPressCommaSettings() {}
}

/**
 * High-performance Canvas-based Neon Glassmorphism keyboard renderer.
 * Supports low-latency typing, long-press alternates, backspace repeat,
 * spacebar cursor swipe, and offline geometric glide typing.
 */
class NeonKeyCanvasView(context: Context) : View(context) {

    var listener: KeyboardUiListener? = null

    private var layout: KeyboardLayout? = null
    private var theme: KeyboardTheme = com.neonglass.keyboard.themes.BuiltInThemes.blueNeon
    private var settings: KeyboardSettings = KeyboardSettings()
    private var shiftState: ShiftState = ShiftState.OFF
    private var enterActionLabel: String = "↵"

    private data class RenderedKey(
        val spec: KeySpec,
        val rect: RectF,
        val rowIndex: Int
    )

    private val renderedKeys = mutableListOf<RenderedKey>()
    private var activeKey: RenderedKey? = null
    private var activePointerId: Int = -1
    private val pendingPointers = android.util.SparseArray<RenderedKey>()
    private var alternatePopupKey: RenderedKey? = null
    private var selectedAlternateIndex: Int = 0
    private val alternateRects = mutableListOf<RectF>()

    private var customBgBitmap: Bitmap? = null
    private var lastLoadedUri: String? = null

    // Touch / gesture tracking
    private val handler = Handler(Looper.getMainLooper())
    private var downX = 0f
    private var downY = 0f
    private var spaceSwipeAccumX = 0f
    private var isSpaceSwiping = false
    private var isGliding = false
    private val glidePoints = mutableListOf<GlidePoint>()
    private val glideDecoder = GlideDecoder()
    private var isBackspaceRepeating = false

    private var longPressActionConsumed = false

    private val longPressRunnable = Runnable {
        val key = activeKey ?: return@Runnable
        if (key.spec.type == KeyType.BACKSPACE && settings.keyRepeatEnabled) {
            isBackspaceRepeating = true
            handler.post(backspaceRepeatRunnable)
        } else if (key.spec.type == KeyType.SPACE || key.spec.type == KeyType.LANGUAGE) {
            longPressActionConsumed = true
            listener?.onKeyFeedback(key.spec.type, isLongPress = true)
            listener?.onLongPressSpaceOrLanguage()
        } else if (key.spec.alternates.isNotEmpty()) {
            alternatePopupKey = key
            selectedAlternateIndex = 0
            listener?.onKeyFeedback(key.spec.type, isLongPress = true)
            invalidate()
        }
    }

    private val backspaceRepeatRunnable = object : Runnable {
        override fun run() {
            if (!isBackspaceRepeating) return
            listener?.onBackspaceRepeat()
            listener?.onKeyFeedback(KeyType.BACKSPACE, isLongPress = true)
            handler.postDelayed(this, settings.backspaceRepeatSpeedMs.toLong().coerceIn(25L, 150L))
        }
    }

    // Reusable Paints (zero allocations in onDraw)
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val keyGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.RIGHT }
    private val popupPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val wavePath = Path()
    private val trailPath = Path()

    // Hardware-accelerated rendering by default for 60/120fps low-latency typing

    private var lastGeometryKey: String = ""

    fun updateState(
        layout: KeyboardLayout,
        theme: KeyboardTheme,
        settings: KeyboardSettings,
        shiftState: ShiftState,
        enterActionLabel: String
    ) {
        val geometryKey = "${layout.mode}:${layout.rows.size}:${layout.rows.firstOrNull()?.keys?.size}:" +
            "${settings.keyboardHeightPercent}:${settings.keyboardWidthPercent}:" +
            "${settings.keySpacingDp}:${settings.rowSpacingDp}:${settings.topPaddingDp}:${settings.bottomPaddingDp}:" +
            "${settings.keyboardPosition}:${settings.showNumberRow}:${settings.showEmojiKey}:${settings.showLanguageKey}"
        val layoutChanged = geometryKey != lastGeometryKey || this.layout != layout
        lastGeometryKey = geometryKey

        this.layout = layout
        this.theme = theme
        this.settings = settings
        this.shiftState = shiftState
        this.enterActionLabel = enterActionLabel
        loadCustomBackgroundIfNeeded(theme.customBackgroundUri)
        if (layoutChanged) {
            recomputeKeyRects(width, height)
            requestLayout()
        }
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val density = resources.displayMetrics.density
        val rowCount = (layout?.rows?.size ?: 4).coerceAtLeast(4)
        val baseRowHeightDp = 48f * (settings.keyboardHeightPercent / 100f)
        val totalHeight = (
            rowCount * baseRowHeightDp +
                (rowCount - 1) * settings.rowSpacingDp +
                settings.topPaddingDp +
                settings.bottomPaddingDp
            ) * density
        setMeasuredDimension(w, totalHeight.toInt().coerceAtLeast((180 * density).toInt()))
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        recomputeKeyRects(w, h)
    }

    private fun recomputeKeyRects(w: Int, h: Int) {
        renderedKeys.clear()
        val currentLayout = layout ?: return
        if (w <= 0 || h <= 0) return

        val density = resources.displayMetrics.density
        val widthPct = if (settings.keyboardPosition == KeyboardPosition.FLOATING) {
            settings.keyboardWidthPercent.coerceAtMost(88)
        } else {
            settings.keyboardWidthPercent
        }
        val usableWidth = w * (widthPct / 100f)
        val horizontalOffset = when (settings.keyboardPosition) {
            KeyboardPosition.CENTER, KeyboardPosition.FLOATING, KeyboardPosition.SPLIT -> (w - usableWidth) / 2f
            KeyboardPosition.LEFT -> 0f
            KeyboardPosition.RIGHT -> w - usableWidth
        }

        val topPad = settings.topPaddingDp * density
        val bottomPad = settings.bottomPaddingDp * density
        val keyGap = settings.keySpacingDp * density
        val rowGap = settings.rowSpacingDp * density
        val splitGap = if (settings.keyboardPosition == KeyboardPosition.SPLIT) 48f * density else 0f

        val rows = currentLayout.rows
        val rowCount = rows.size.coerceAtLeast(1)
        val availH = (h - topPad - bottomPad - rowGap * (rowCount - 1)).coerceAtLeast(40f)
        val rowH = availH / rowCount

        rows.forEachIndexed { rIdx, row ->
            // Gboard-style 0.5-key side indent on 9-key middle alphabet row (A..L)
            val isStaggeredMiddleRow = row.keys.size == 9 && row.keys.all { it.type == KeyType.CHARACTER }
            val sideIndentWeight = if (isStaggeredMiddleRow && splitGap == 0f) 0.5f else 0f
            val totalWeight = (row.keys.sumOf { it.widthWeight.toDouble() }.toFloat() + sideIndentWeight * 2f).coerceAtLeast(1f)
            val totalGap = keyGap * (row.keys.size + 1) + splitGap
            val unitWidth = (usableWidth - totalGap) / totalWeight

            var cursorX = horizontalOffset + keyGap + (unitWidth * sideIndentWeight)
            val top = topPad + rIdx * (rowH + rowGap)
            val bottom = top + rowH
            val splitAfterIdx = (row.keys.size / 2) - 1

            row.keys.forEachIndexed { kIdx, key ->
                val kw = unitWidth * key.widthWeight
                renderedKeys.add(
                    RenderedKey(
                        spec = key,
                        rect = RectF(cursorX, top, cursorX + kw, bottom),
                        rowIndex = rIdx
                    )
                )
                cursorX += kw + keyGap
                if (splitGap > 0f && kIdx == splitAfterIdx) {
                    cursorX += splitGap
                }
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val density = resources.displayMetrics.density
        drawBackground(canvas, density)

        val cornerRadius = theme.cornerRadiusDp * density
        val typeface = resolveTypeface(settings.keyFontStyle)
        labelPaint.typeface = typeface

        renderedKeys.forEach { rk ->
            drawKey(canvas, rk, cornerRadius, density)
        }

        if (isGliding && glidePoints.size >= 2) {
            drawGlideTrail(canvas, density)
        }

        val active = activeKey
        if (alternatePopupKey != null) {
            drawAlternatesPopup(canvas, alternatePopupKey!!, density)
        } else if (active != null && active.spec.type == KeyType.CHARACTER && !settings.reducedMotion) {
            drawKeyPreviewBubble(canvas, active, density)
        }
    }

    private fun drawBackground(canvas: Canvas, density: Float) {
        val w = width.toFloat()
        val h = height.toFloat()
        val alpha = (theme.keyboardTransparency * 255).toInt().coerceIn(80, 255)

        if (theme.backgroundType == BackgroundType.CUSTOM_IMAGE && customBgBitmap != null) {
            val bmp = customBgBitmap!!
            val dest = RectF(0f, 0f, w, h)
            bgPaint.shader = null
            bgPaint.alpha = alpha
            canvas.drawBitmap(bmp, null, dest, bgPaint)
            // Dark scrim for legibility
            bgPaint.color = withAlpha(theme.backgroundStartColor.toInt(), 145)
            canvas.drawRect(0f, 0f, w, h, bgPaint)
            return
        }

        if (theme.backgroundType == BackgroundType.SOLID) {
            bgPaint.shader = null
            bgPaint.color = withAlpha(theme.backgroundStartColor.toInt(), alpha)
            canvas.drawRect(0f, 0f, w, h, bgPaint)
        } else {
            bgPaint.shader = LinearGradient(
                0f, 0f, w, h,
                withAlpha(theme.backgroundStartColor.toInt(), alpha),
                withAlpha(theme.backgroundEndColor.toInt(), alpha),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, bgPaint)
        }

        if (theme.backgroundType == BackgroundType.ABSTRACT_NEON_WAVE) {
            wavePath.reset()
            wavePath.moveTo(0f, h * 0.65f)
            wavePath.cubicTo(w * 0.3f, h * 0.2f, w * 0.7f, h * 0.95f, w, h * 0.4f)
            keyGlowPaint.shader = null
            keyGlowPaint.color = withAlpha(theme.accentColor.toInt(), 55)
            keyGlowPaint.strokeWidth = 3f * density
            keyGlowPaint.maskFilter = BlurMaskFilter(14f * density, BlurMaskFilter.Blur.NORMAL)
            canvas.drawPath(wavePath, keyGlowPaint)
            keyGlowPaint.maskFilter = null
        } else if (theme.backgroundType == BackgroundType.ABSTRACT_CYBER_GRID) {
            keyBorderPaint.shader = null
            keyBorderPaint.color = withAlpha(theme.accentColor.toInt(), 28)
            keyBorderPaint.strokeWidth = 1f * density
            val step = 28f * density
            var x = 0f
            while (x < w) {
                canvas.drawLine(x, 0f, x, h, keyBorderPaint)
                x += step
            }
            var y = 0f
            while (y < h) {
                canvas.drawLine(0f, y, w, y, keyBorderPaint)
                y += step
            }
        }

        // Top divider edge (subtle dark hairline for flat themes, neon gradient for glow themes)
        if (theme.glowIntensity > 0.05f) {
            keyBorderPaint.shader = LinearGradient(
                0f, 0f, w, 0f,
                theme.accentColor.toInt(),
                theme.secondaryAccentColor.toInt(),
                Shader.TileMode.CLAMP
            )
            keyBorderPaint.strokeWidth = 1.5f * density
            canvas.drawLine(0f, 1f, w, 1f, keyBorderPaint)
            keyBorderPaint.shader = null
        } else {
            keyBorderPaint.shader = null
            keyBorderPaint.color = withAlpha(theme.keyBorderColor.toInt(), 90)
            keyBorderPaint.strokeWidth = 0.75f * density
            canvas.drawLine(0f, 1f, w, 1f, keyBorderPaint)
        }
    }

    private fun drawKey(canvas: Canvas, rk: RenderedKey, cornerRadius: Float, density: Float) {
        val rect = rk.rect
        val spec = rk.spec
        val isPressed = activeKey == rk
        val isSpecial = spec.isSpecialKey
        val radius = when {
            spec.type == KeyType.ENTER ||
                spec.type == KeyType.MODE_NUMBER_SYMBOLS ||
                spec.type == KeyType.MODE_ALPHABET -> rect.height() / 2f
            theme.keyAppearanceStyle == KeyAppearanceStyle.SQUARE -> 4f * density
            else -> cornerRadius
        }
        val keyAlpha = (theme.keyTransparency * 255).toInt().coerceIn(50, 255)

        val baseColor = when {
            isPressed -> theme.keyPressedColor.toInt()
            spec.type == KeyType.ENTER -> withAlpha(theme.enterKeyBackgroundColor.toInt(), 235)
            spec.type == KeyType.SHIFT -> theme.shiftKeyBackgroundColor.toInt()
            spec.type == KeyType.BACKSPACE -> theme.backspaceKeyBackgroundColor.toInt()
            spec.type == KeyType.SPACE -> theme.spacebarBackgroundColor.toInt()
            isSpecial -> theme.specialKeyBackgroundColor.toInt()
            else -> theme.keyBackgroundColor.toInt()
        }

        // Key fill
        when (theme.keyAppearanceStyle) {
            KeyAppearanceStyle.OUTLINED -> {
                keyFillPaint.shader = null
                keyFillPaint.color = withAlpha(baseColor, if (isPressed) 180 else 45)
                canvas.drawRoundRect(rect, radius, radius, keyFillPaint)
            }
            KeyAppearanceStyle.GRADIENT -> {
                keyFillPaint.shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    withAlpha(if (isPressed) theme.keyPressedColor.toInt() else theme.keyGradientStartColor.toInt(), keyAlpha),
                    withAlpha(if (isSpecial) theme.specialKeyBackgroundColor.toInt() else theme.keyGradientEndColor.toInt(), keyAlpha),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(rect, radius, radius, keyFillPaint)
                keyFillPaint.shader = null
            }
            else -> {
                keyFillPaint.shader = null
                keyFillPaint.color = withAlpha(baseColor, keyAlpha)
                canvas.drawRoundRect(rect, radius, radius, keyFillPaint)
            }
        }

        // Neon glow halo
        val glowStrength = if (isPressed) 1f else theme.glowIntensity
        if (glowStrength > 0.05f && theme.keyAppearanceStyle != KeyAppearanceStyle.FLAT_MINIMAL) {
            val glowAlpha = ((if (isPressed || spec.type == KeyType.ENTER) 160 else 75) * glowStrength).toInt().coerceIn(0, 220)
            keyGlowPaint.color = withAlpha(theme.keyBorderColor.toInt(), glowAlpha)
            keyGlowPaint.strokeWidth = (if (isPressed) 2.5f else 1.5f) * density
            keyGlowPaint.maskFilter = BlurMaskFilter((6f * glowStrength) * density, BlurMaskFilter.Blur.OUTER)
            canvas.drawRoundRect(rect, radius, radius, keyGlowPaint)
            keyGlowPaint.maskFilter = null
        }

        // Key border
        val borderAlpha = if (settings.highContrastKeys) 235 else (theme.borderIntensity * 200).toInt().coerceIn(25, 235)
        if (theme.keyAppearanceStyle != KeyAppearanceStyle.SOLID && theme.keyAppearanceStyle != KeyAppearanceStyle.FLAT_MINIMAL) {
            keyBorderPaint.color = withAlpha(
                if (isPressed) theme.accentColor.toInt() else theme.keyBorderColor.toInt(),
                borderAlpha
            )
            keyBorderPaint.strokeWidth = (if (settings.highContrastKeys) 1.6f else theme.keyBorderThicknessDp) * density
            canvas.drawRoundRect(rect, radius, radius, keyBorderPaint)
        }

        // Key label (or crisp vector Shift / Enter icons like Google Keyboard)
        if (spec.type == KeyType.SHIFT) {
            drawShiftArrow(canvas, rect, shiftState, density)
            return
        }
        if (spec.type == KeyType.ENTER) {
            val iconColor = if (theme.enterKeyBackgroundColor == 0xFFA8C7FAL || theme.enterKeyBackgroundColor == 0xFFE3E3E3L) {
                0xFF141416.toInt()
            } else {
                theme.keyTextColor.toInt()
            }
            drawEnterActionIcon(canvas, rect, enterActionLabel, iconColor, density)
            return
        }

        val shifted = shiftState != ShiftState.OFF
        val displayLabel = when (spec.type) {
            KeyType.ENTER -> enterActionLabel
            else -> spec.resolvedLabel(shifted)
        }

        val spScale = resources.displayMetrics.scaledDensity
        labelPaint.textSize = when {
            spec.type == KeyType.SPACE -> 12f * spScale
            isSpecial -> (settings.keyLabelSizeSp * 0.78f) * spScale
            else -> settings.keyLabelSizeSp * spScale
        }
        labelPaint.color = when {
            spec.type == KeyType.ENTER && (theme.enterKeyBackgroundColor == 0xFFA8C7FAL || theme.enterKeyBackgroundColor == 0xFFE3E3E3L) -> 0xFF141416.toInt()
            spec.type == KeyType.SPACE -> theme.keySecondaryTextColor.toInt()
            isSpecial -> theme.keySecondaryTextColor.toInt()
            displayLabel.length == 1 && displayLabel[0].isDigit() -> theme.numberKeyTextColor.toInt()
            displayLabel.length == 1 && !displayLabel[0].isLetter() -> theme.symbolKeyTextColor.toInt()
            else -> theme.keyTextColor.toInt()
        }

        val textY = rect.centerY() - (labelPaint.descent() + labelPaint.ascent()) / 2f
        canvas.drawText(displayLabel, rect.centerX(), textY, labelPaint)

        // Subtle top-right hint (only when number row is hidden or Tamil phonetic hint)
        val hint = spec.hintLabel
        if (!hint.isNullOrEmpty() && !(settings.showNumberRow && hint.length == 1 && hint[0].isDigit())) {
            hintPaint.textSize = 9.5f * spScale
            hintPaint.color = theme.keyMutedTextColor.toInt()
            canvas.drawText(hint, rect.right - 4f * density, rect.top + 11f * density, hintPaint)
        }
    }

    private val shiftArrowPath = Path()
    private val shiftArrowPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun drawShiftArrow(canvas: Canvas, rect: RectF, state: ShiftState, density: Float) {
        val cx = rect.centerX()
        val cy = rect.centerY() - if (state == ShiftState.CAPS_LOCK) 1.5f * density else 0f
        val halfHeadW = 8.5f * density
        val headH = 8.5f * density
        val stemHalfW = 3.8f * density
        val stemH = 6.5f * density

        shiftArrowPath.reset()
        shiftArrowPath.moveTo(cx, cy - headH) // top tip
        shiftArrowPath.lineTo(cx + halfHeadW, cy + 1f * density)
        shiftArrowPath.lineTo(cx + stemHalfW, cy + 1f * density)
        shiftArrowPath.lineTo(cx + stemHalfW, cy + stemH)
        shiftArrowPath.lineTo(cx - stemHalfW, cy + stemH)
        shiftArrowPath.lineTo(cx - stemHalfW, cy + 1f * density)
        shiftArrowPath.lineTo(cx - halfHeadW, cy + 1f * density)
        shiftArrowPath.close()

        if (state == ShiftState.OFF) {
            shiftArrowPaint.style = Paint.Style.STROKE
            shiftArrowPaint.strokeWidth = 1.8f * density
            shiftArrowPaint.strokeJoin = Paint.Join.ROUND
            shiftArrowPaint.color = theme.keySecondaryTextColor.toInt()
            canvas.drawPath(shiftArrowPath, shiftArrowPaint)
        } else {
            shiftArrowPaint.style = Paint.Style.FILL
            shiftArrowPaint.color = 0xFFFFFFFF.toInt()
            canvas.drawPath(shiftArrowPath, shiftArrowPaint)

            if (state == ShiftState.CAPS_LOCK) {
                val barTop = cy + stemH + 2.5f * density
                canvas.drawRoundRect(
                    RectF(cx - stemHalfW - 2f * density, barTop, cx + stemHalfW + 2f * density, barTop + 2f * density),
                    1f * density,
                    1f * density,
                    shiftArrowPaint
                )
            }
        }
    }

    private val enterIconPath = Path()
    private val enterIconPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun drawEnterActionIcon(
        canvas: Canvas,
        rect: RectF,
        action: String,
        color: Int,
        density: Float
    ) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        enterIconPaint.color = color
        enterIconPaint.style = Paint.Style.STROKE
        enterIconPaint.strokeWidth = 2.1f * density
        enterIconPaint.strokeCap = Paint.Cap.ROUND
        enterIconPaint.strokeJoin = Paint.Join.ROUND
        enterIconPath.reset()

        when (action) {
            "SEARCH" -> {
                val r = 5.5f * density
                canvas.drawCircle(cx - 1.5f * density, cy - 1.5f * density, r, enterIconPaint)
                canvas.drawLine(
                    cx + 2.5f * density,
                    cy + 2.5f * density,
                    cx + 7.5f * density,
                    cy + 7.5f * density,
                    enterIconPaint
                )
            }
            "SEND" -> {
                enterIconPaint.style = Paint.Style.FILL
                enterIconPath.moveTo(cx - 8f * density, cy - 7f * density)
                enterIconPath.lineTo(cx + 9f * density, cy)
                enterIconPath.lineTo(cx - 8f * density, cy + 7f * density)
                enterIconPath.lineTo(cx - 4.5f * density, cy)
                enterIconPath.close()
                canvas.drawPath(enterIconPath, enterIconPaint)
            }
            "DONE" -> {
                enterIconPath.moveTo(cx - 7f * density, cy + 0.5f * density)
                enterIconPath.lineTo(cx - 2f * density, cy + 5.5f * density)
                enterIconPath.lineTo(cx + 7.5f * density, cy - 5f * density)
                canvas.drawPath(enterIconPath, enterIconPaint)
            }
            "GO", "NEXT" -> {
                // Crisp right arrow
                enterIconPath.moveTo(cx - 7f * density, cy)
                enterIconPath.lineTo(cx + 6f * density, cy)
                enterIconPath.moveTo(cx + 1f * density, cy - 5f * density)
                enterIconPath.lineTo(cx + 6.5f * density, cy)
                enterIconPath.lineTo(cx + 1f * density, cy + 5f * density)
                if (action == "NEXT") {
                    enterIconPath.moveTo(cx + 8.5f * density, cy - 5f * density)
                    enterIconPath.lineTo(cx + 8.5f * density, cy + 5f * density)
                }
                canvas.drawPath(enterIconPath, enterIconPaint)
            }
            else -> {
                // Classic bent return / newline arrow (↵)
                enterIconPath.moveTo(cx + 7f * density, cy - 5f * density)
                enterIconPath.lineTo(cx + 7f * density, cy + 2f * density)
                enterIconPath.lineTo(cx - 6.5f * density, cy + 2f * density)
                enterIconPath.moveTo(cx - 2f * density, cy - 2.5f * density)
                enterIconPath.lineTo(cx - 7f * density, cy + 2f * density)
                enterIconPath.lineTo(cx - 2f * density, cy + 6.5f * density)
                canvas.drawPath(enterIconPath, enterIconPaint)
            }
        }
    }

    private fun drawKeyPreviewBubble(canvas: Canvas, rk: RenderedKey, density: Float) {
        val rect = rk.rect
        val bubbleW = rect.width() * 1.25f
        val bubbleH = rect.height() * 1.15f
        val left = (rect.centerX() - bubbleW / 2f).coerceIn(4f, width - bubbleW - 4f)
        val top = (rect.top - bubbleH - 4f * density).coerceAtLeast(2f)
        val bubbleRect = RectF(left, top, left + bubbleW, top + bubbleH)

        popupPaint.color = theme.popupBackgroundColor.toInt()
        canvas.drawRoundRect(bubbleRect, 10f * density, 10f * density, popupPaint)
        keyBorderPaint.color = theme.accentColor.toInt()
        keyBorderPaint.strokeWidth = 1.5f * density
        canvas.drawRoundRect(bubbleRect, 10f * density, 10f * density, keyBorderPaint)

        val label = rk.spec.resolvedLabel(shiftState != ShiftState.OFF)
        labelPaint.textSize = (settings.keyLabelSizeSp * 1.2f) * resources.displayMetrics.scaledDensity
        labelPaint.color = theme.keyTextColor.toInt()
        val textY = bubbleRect.centerY() - (labelPaint.descent() + labelPaint.ascent()) / 2f
        canvas.drawText(label, bubbleRect.centerX(), textY, labelPaint)
    }

    private fun drawAlternatesPopup(canvas: Canvas, rk: RenderedKey, density: Float) {
        val alternates = rk.spec.alternates
        if (alternates.isEmpty()) return
        alternateRects.clear()

        val cellW = 36f * density
        val cellH = 42f * density
        val totalW = alternates.size * cellW + 8f * density
        val startX = (rk.rect.centerX() - totalW / 2f).coerceIn(4f * density, width - totalW - 4f * density)
        val top = (rk.rect.top - cellH - 8f * density).coerceAtLeast(4f)
        val container = RectF(startX, top, startX + totalW, top + cellH)

        popupPaint.color = theme.backgroundEndColor.toInt()
        canvas.drawRoundRect(container, 12f * density, 12f * density, popupPaint)
        keyBorderPaint.color = theme.accentColor.toInt()
        keyBorderPaint.strokeWidth = 1.5f * density
        canvas.drawRoundRect(container, 12f * density, 12f * density, keyBorderPaint)

        alternates.forEachIndexed { idx, alt ->
            val cLeft = startX + 4f * density + idx * cellW
            val cellRect = RectF(cLeft, top + 3f * density, cLeft + cellW, top + cellH - 3f * density)
            alternateRects.add(cellRect)

            if (idx == selectedAlternateIndex) {
                popupPaint.color = theme.accentColor.toInt()
                canvas.drawRoundRect(cellRect, 8f * density, 8f * density, popupPaint)
            }
            if (alt == "⚙") {
                drawVectorGearIcon(canvas, cellRect.centerX(), cellRect.centerY(), 8.5f * density, theme.keyTextColor.toInt())
            } else {
                labelPaint.textSize = 16f * resources.displayMetrics.scaledDensity
                labelPaint.color = theme.keyTextColor.toInt()
                val textY = cellRect.centerY() - (labelPaint.descent() + labelPaint.ascent()) / 2f
                canvas.drawText(alt, cellRect.centerX(), textY, labelPaint)
            }
        }
    }

    private fun drawVectorGearIcon(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
        val gearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = radius * 0.24f
            strokeCap = Paint.Cap.ROUND
        }
        // Outer gear ring
        canvas.drawCircle(cx, cy, radius * 0.56f, gearPaint)
        // 8 crisp gear teeth
        for (i in 0 until 8) {
            val angle = Math.toRadians(i * 45.0)
            val cos = kotlin.math.cos(angle).toFloat()
            val sin = kotlin.math.sin(angle).toFloat()
            canvas.drawLine(
                cx + cos * radius * 0.62f,
                cy + sin * radius * 0.62f,
                cx + cos * radius * 0.96f,
                cy + sin * radius * 0.96f,
                gearPaint
            )
        }
    }

    private fun drawGlideTrail(canvas: Canvas, density: Float) {
        trailPath.reset()
        glidePoints.forEachIndexed { idx, pt ->
            if (idx == 0) trailPath.moveTo(pt.x, pt.y) else trailPath.lineTo(pt.x, pt.y)
        }
        trailPaint.color = withAlpha(theme.accentColor.toInt(), 185)
        trailPaint.strokeWidth = 4.5f * density
        trailPaint.maskFilter = BlurMaskFilter(6f * density, BlurMaskFilter.Blur.NORMAL)
        canvas.drawPath(trailPath, trailPaint)
        trailPaint.maskFilter = null
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val density = resources.displayMetrics.density
        val actionIndex = event.actionIndex
        val pointerId = event.getPointerId(actionIndex)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                spaceSwipeAccumX = 0f
                isSpaceSwiping = false
                isGliding = false
                isBackspaceRepeating = false
                longPressActionConsumed = false
                alternatePopupKey = null
                glidePoints.clear()
                pendingPointers.clear()

                val hit = findKeyAt(event.x, event.y)
                activeKey = hit
                activePointerId = pointerId
                if (hit != null) {
                    pendingPointers.put(pointerId, hit)
                    listener?.onKeyFeedback(hit.spec.type)
                    glidePoints.add(GlidePoint(event.x, event.y))
                    handler.postDelayed(longPressRunnable, settings.longPressDelayMs.toLong().coerceIn(180L, 800L))
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                // Fast multi-thumb typing: commit any pending character key from previous finger
                // immediately in press order so rapid overlapping taps never drop characters!
                handler.removeCallbacks(longPressRunnable)
                isGliding = false
                glidePoints.clear()

                val prevKey = pendingPointers.get(activePointerId)
                if (prevKey != null && prevKey.spec.type == KeyType.CHARACTER && !longPressActionConsumed) {
                    listener?.onKeyTap(prevKey.spec)
                    pendingPointers.remove(activePointerId)
                }

                val px = event.getX(actionIndex)
                val py = event.getY(actionIndex)
                downX = px
                downY = py
                val hit = findKeyAt(px, py)
                activeKey = hit
                activePointerId = pointerId
                if (hit != null) {
                    pendingPointers.put(pointerId, hit)
                    listener?.onKeyFeedback(hit.spec.type)
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val popup = alternatePopupKey
                if (popup != null && alternateRects.isNotEmpty()) {
                    val idx = alternateRects.indexOfFirst { event.x in it.left..it.right }
                    if (idx >= 0 && idx != selectedAlternateIndex) {
                        selectedAlternateIndex = idx
                        invalidate()
                    }
                    return true
                }

                val current = activeKey
                if (current?.spec?.type == KeyType.SPACE && settings.spacebarCursorControlEnabled) {
                    val dx = event.x - downX
                    if (abs(dx) > 12f * density) {
                        isSpaceSwiping = true
                        handler.removeCallbacks(longPressRunnable)
                        val stepThreshold = 14f * density
                        spaceSwipeAccumX += (event.x - downX)
                        downX = event.x
                        val steps = (spaceSwipeAccumX / stepThreshold).toInt()
                        if (steps != 0) {
                            spaceSwipeAccumX -= steps * stepThreshold
                            listener?.onSpacebarCursorMove(steps)
                        }
                    }
                    return true
                }

                if (settings.gestureTypingEnabled &&
                    pendingPointers.size() <= 1 &&
                    current?.spec?.type == KeyType.CHARACTER &&
                    hypotDistance(event.x - downX, event.y - downY) > 48f * density
                ) {
                    isGliding = true
                    handler.removeCallbacks(longPressRunnable)
                    glidePoints.add(GlidePoint(event.x, event.y))
                    invalidate()
                    return true
                }

                if (!isGliding && !isSpaceSwiping && !isBackspaceRepeating && pendingPointers.size() <= 1) {
                    val movedKey = findKeyAt(event.x, event.y)
                    if (movedKey != null && movedKey != activeKey) {
                        handler.removeCallbacks(longPressRunnable)
                        activeKey = movedKey
                        pendingPointers.put(activePointerId, movedKey)
                        invalidate()
                    }
                }
                return true
            }

            MotionEvent.ACTION_POINTER_UP -> {
                val key = pendingPointers.get(pointerId)
                pendingPointers.remove(pointerId)
                if (key != null && !longPressActionConsumed && !isSpaceSwiping && !isBackspaceRepeating) {
                    listener?.onKeyTap(key.spec)
                    listener?.onKeyFeedback(key.spec.type, isRelease = true)
                }
                if (pointerId == activePointerId) {
                    activeKey = null
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                handler.removeCallbacks(backspaceRepeatRunnable)

                val popup = alternatePopupKey
                val pendingKey = pendingPointers.get(pointerId)
                pendingPointers.clear()

                if (popup != null && event.actionMasked == MotionEvent.ACTION_UP) {
                    val chosen = popup.spec.alternates.getOrNull(selectedAlternateIndex)
                    if (chosen != null) listener?.onAlternateSelected(chosen)
                } else if (isGliding && event.actionMasked == MotionEvent.ACTION_UP) {
                    val bounds = renderedKeys
                        .filter { it.spec.type == KeyType.CHARACTER }
                        .map { KeyBounds(it.spec.label, it.rect.centerX(), it.rect.centerY()) }
                    val decoded = glideDecoder.decodePath(glidePoints, bounds, maxResults = 1).firstOrNull()
                    if (decoded != null) {
                        listener?.onGlideWordDecoded(decoded)
                    } else if (pendingKey != null) {
                        listener?.onKeyTap(pendingKey.spec)
                    }
                } else if (!longPressActionConsumed && !isSpaceSwiping && !isBackspaceRepeating && event.actionMasked == MotionEvent.ACTION_UP) {
                    if (pendingKey != null) {
                        listener?.onKeyTap(pendingKey.spec)
                        listener?.onKeyFeedback(pendingKey.spec.type, isRelease = true)
                    }
                }

                activeKey = null
                activePointerId = -1
                alternatePopupKey = null
                isSpaceSwiping = false
                isGliding = false
                isBackspaceRepeating = false
                longPressActionConsumed = false
                glidePoints.clear()
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun findKeyAt(x: Float, y: Float): RenderedKey? {
        return renderedKeys.firstOrNull { it.rect.contains(x, y) }
            ?: renderedKeys.minByOrNull {
                val cx = it.rect.centerX()
                val cy = it.rect.centerY()
                (cx - x) * (cx - x) + (cy - y) * (cy - y)
            }
    }

    private fun hypotDistance(dx: Float, dy: Float): Float =
        kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()

    private fun withAlpha(color: Int, alpha: Int): Int =
        (color and 0x00FFFFFF) or ((alpha.coerceIn(0, 255)) shl 24)

    private fun resolveTypeface(style: KeyFontStyle): Typeface = when (style) {
        KeyFontStyle.MODERN_SANS -> Typeface.SANS_SERIF
        KeyFontStyle.ROUNDED -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
        KeyFontStyle.MONO_TECH -> Typeface.MONOSPACE
        KeyFontStyle.BOLD_DISPLAY -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    private fun loadCustomBackgroundIfNeeded(uriStr: String?) {
        if (uriStr == lastLoadedUri) return
        lastLoadedUri = uriStr
        customBgBitmap = null
        if (uriStr.isNullOrBlank()) return
        runCatching {
            val uri = Uri.parse(uriStr)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                customBgBitmap = BitmapFactory.decodeStream(stream, null, opts)
            }
        }
    }
}

