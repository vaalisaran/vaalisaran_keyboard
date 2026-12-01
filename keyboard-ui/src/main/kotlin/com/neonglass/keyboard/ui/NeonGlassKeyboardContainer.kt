package com.neonglass.keyboard.ui

import android.content.Context
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.neonglass.keyboard.emoji.EmojiRepository
import com.neonglass.keyboard.engine.ClipboardController
import com.neonglass.keyboard.engine.ShiftState
import com.neonglass.keyboard.layouts.KeyboardLayout
import com.neonglass.keyboard.privacy.EffectivePrivacyState
import com.neonglass.keyboard.settings.KeyboardSettings
import com.neonglass.keyboard.suggestion.SuggestionItem
import com.neonglass.keyboard.themes.KeyboardTheme

enum class ActivePanel {
    KEYBOARD,
    EMOJI,
    CLIPBOARD,
    CURSOR_CONTROL
}

/**
 * Root IME ViewGroup combining Suggestion/Toolbar strip and switchable panels
 * (Main Neon Keyboard Canvas, Emoji Panel, Manual Clipboard Panel, Cursor Control).
 */
class NeonGlassKeyboardContainer(
    context: Context,
    emojiRepo: EmojiRepository,
    clipboardController: ClipboardController
) : LinearLayout(context) {

    val toolbar = SuggestionToolbarView(context)
    val keyCanvas = NeonKeyCanvasView(context)
    val emojiPanel = EmojiPanelView(context, emojiRepo)
    val clipboardPanel = ClipboardPanelView(context, clipboardController)
    val cursorPanel = CursorControlPanelView(context)

    private val panelHost = FrameLayout(context)
    private var activePanel = ActivePanel.KEYBOARD

    init {
        orientation = VERTICAL
        clipChildren = false
        clipToPadding = false
        panelHost.clipChildren = false
        panelHost.clipToPadding = false

        ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
            val navBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, navBottom)
            insets
        }

        addView(toolbar, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        panelHost.addView(keyCanvas, FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        panelHost.addView(emojiPanel, FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        panelHost.addView(clipboardPanel, FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        panelHost.addView(cursorPanel, FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        addView(panelHost, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        showPanel(ActivePanel.KEYBOARD)
    }

    fun showPanel(panel: ActivePanel) {
        activePanel = panel
        keyCanvas.visibility = if (panel == ActivePanel.KEYBOARD) VISIBLE else GONE
        emojiPanel.visibility = if (panel == ActivePanel.EMOJI) VISIBLE else GONE
        clipboardPanel.visibility = if (panel == ActivePanel.CLIPBOARD) VISIBLE else GONE
        cursorPanel.visibility = if (panel == ActivePanel.CURSOR_CONTROL) VISIBLE else GONE
    }

    fun currentPanel(): ActivePanel = activePanel

    fun render(
        layout: KeyboardLayout,
        theme: KeyboardTheme,
        settings: KeyboardSettings,
        privacy: EffectivePrivacyState,
        shiftState: ShiftState,
        suggestions: List<SuggestionItem>,
        enterActionLabel: String
    ) {
        toolbar.update(theme, settings, privacy, suggestions)
        keyCanvas.updateState(layout, theme, settings, shiftState, enterActionLabel)
        emojiPanel.update(theme, privacy.emojiRecentsAllowed)
        clipboardPanel.update(theme, settings, privacy)
        cursorPanel.updateTheme(theme)
    }
}

