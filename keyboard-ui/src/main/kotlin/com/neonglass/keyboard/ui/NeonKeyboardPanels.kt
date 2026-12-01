package com.neonglass.keyboard.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.neonglass.keyboard.emoji.EmojiCatalog
import com.neonglass.keyboard.emoji.EmojiCategory
import com.neonglass.keyboard.emoji.EmojiRepository
import com.neonglass.keyboard.emoji.KaomojiCatalog
import com.neonglass.keyboard.emoji.SkinTone
import com.neonglass.keyboard.engine.ClipboardController
import com.neonglass.keyboard.engine.ClipboardEntry
import com.neonglass.keyboard.privacy.EffectivePrivacyState
import com.neonglass.keyboard.settings.KeyboardSettings
import com.neonglass.keyboard.settings.ToolbarItemType
import com.neonglass.keyboard.suggestion.SuggestionItem
import com.neonglass.keyboard.themes.KeyboardTheme

class SuggestionToolbarView(context: Context) : LinearLayout(context) {

    var onSuggestionClick: ((SuggestionItem) -> Unit)? = null
    var onDismissSuggestions: (() -> Unit)? = null
    var onTogglePrivacyMode: (() -> Unit)? = null
    var onOpenEmoji: (() -> Unit)? = null
    var onOpenClipboard: (() -> Unit)? = null
    var onOpenCursorControl: (() -> Unit)? = null
    var onVoiceInput: (() -> Unit)? = null
    var onCycleTheme: (() -> Unit)? = null
    var onSwitchLanguage: (() -> Unit)? = null
    var onOpenSettings: (() -> Unit)? = null

    private val suggestionsContainer = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val actionsContainer = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val privacyPill = TextView(context).apply {
        setPadding(dp(8), dp(4), dp(8), dp(4))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        setOnClickListener { onTogglePrivacyMode?.invoke() }
        contentDescription = "Toggle Privacy Mode"
    }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(6), dp(4), dp(6), dp(4))

        addView(privacyPill, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            marginEnd = dp(4)
        })
        addView(suggestionsContainer, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        addView(actionsContainer, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
    }

    fun update(
        theme: KeyboardTheme,
        settings: KeyboardSettings,
        privacy: EffectivePrivacyState,
        suggestions: List<SuggestionItem>
    ) {
        setBackgroundColor(withAlpha(theme.suggestionBarBackgroundColor.toInt(), 240))

        val label = privacy.indicatorLabel
        if (label != null) {
            privacyPill.visibility = View.VISIBLE
            privacyPill.text = "🛡 $label"
            privacyPill.setTextColor(theme.suggestionTextColor.toInt())
            privacyPill.background = pillDrawable(withAlpha(theme.accentColor.toInt(), 90), theme.accentColor.toInt())
        } else if (ToolbarItemType.PRIVACY !in settings.hiddenToolbarItems) {
            privacyPill.visibility = View.VISIBLE
            privacyPill.text = "🛡"
            privacyPill.setTextColor(theme.keyMutedTextColor.toInt())
            privacyPill.background = pillDrawable(Color.TRANSPARENT, withAlpha(theme.keyBorderColor.toInt(), 70))
        } else {
            privacyPill.visibility = View.GONE
        }

        val hasSuggestions = settings.showSuggestionStrip && privacy.suggestionsAllowed && suggestions.isNotEmpty()
        val showRestrictedNotice = !hasSuggestions && (privacy.privacyModeActive || privacy.isPasswordField)

        val visibleItems = settings.visibleToolbarItems().filter { item ->
            when (item) {
                ToolbarItemType.PRIVACY -> false
                ToolbarItemType.CLIPBOARD -> settings.clipboardEnabled && !privacy.isPasswordField
                ToolbarItemType.EMOJI -> !privacy.isPasswordField
                ToolbarItemType.VOICE -> settings.showVoiceKey && !privacy.isPasswordField
                else -> true
            }
        }

        // Collapse entire toolbar if suggestion strip is off, no icons are visible, and no privacy badge
        val hideWholeToolbar = !settings.showSuggestionStrip && visibleItems.isEmpty() && label == null
        visibility = if (hideWholeToolbar) View.GONE else View.VISIBLE
        if (hideWholeToolbar) return

        // If all toolbar items are hidden, keep suggestion bar full-width and clean
        suggestionsContainer.visibility = if (hasSuggestions || showRestrictedNotice || visibleItems.isEmpty()) View.VISIBLE else View.GONE
        actionsContainer.visibility = if (visibleItems.isEmpty()) View.GONE else View.VISIBLE
        actionsContainer.layoutParams = if (hasSuggestions || showRestrictedNotice) {
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
        } else {
            LayoutParams(LayoutParams.MATCH_PARENT, dp(42))
        }

        // Dynamic customizable toolbar
        actionsContainer.removeAllViews()
        visibleItems.forEach { item ->
            val btn = makeToolbarButton(item.icon, item.displayName) {
                when (item) {
                    ToolbarItemType.EMOJI -> onOpenEmoji?.invoke()
                    ToolbarItemType.CLIPBOARD -> onOpenClipboard?.invoke()
                    ToolbarItemType.CURSOR_TOOLS -> onOpenCursorControl?.invoke()
                    ToolbarItemType.VOICE -> onVoiceInput?.invoke()
                    ToolbarItemType.THEME -> onCycleTheme?.invoke()
                    ToolbarItemType.LANGUAGE -> onSwitchLanguage?.invoke()
                    ToolbarItemType.SETTINGS -> onOpenSettings?.invoke()
                    ToolbarItemType.PRIVACY -> onTogglePrivacyMode?.invoke()
                }
            }
            btn.setTextColor(theme.keySecondaryTextColor.toInt())
            val lp = if (hasSuggestions || showRestrictedNotice) {
                LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
            } else {
                LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
            }
            actionsContainer.addView(btn, lp)
        }

        suggestionsContainer.removeAllViews()
        if (!settings.showSuggestionStrip || !privacy.suggestionsAllowed) {
            if (privacy.privacyModeActive || privacy.isPasswordField) {
                val info = TextView(context).apply {
                    text = if (privacy.isPasswordField) "Secure field — suggestions off" else "Privacy Mode active"
                    setTextColor(theme.keyMutedTextColor.toInt())
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    gravity = Gravity.CENTER
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                }
                suggestionsContainer.addView(info, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
            }
            return
        }

        suggestions.take(3).forEachIndexed { idx, item ->
            val chip = TextView(context).apply {
                text = item.text
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                setTextColor(
                    if (item.isAutocorrectCandidate) theme.accentColor.toInt() else theme.suggestionTextColor.toInt()
                )
                setPadding(dp(8), dp(5), dp(8), dp(5))
                if (item.isAutocorrectCandidate) {
                    background = pillDrawable(withAlpha(theme.accentColor.toInt(), 35), withAlpha(theme.accentColor.toInt(), 120))
                }
                setOnClickListener { onSuggestionClick?.invoke(item) }
                setOnLongClickListener {
                    onDismissSuggestions?.invoke()
                    true
                }
            }
            suggestionsContainer.addView(
                chip,
                LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx > 0) marginStart = dp(4)
                }
            )
        }
    }

    private fun makeToolbarButton(symbol: String, desc: String, onClick: () -> Unit): TextView {
        return TextView(context).apply {
            text = symbol
            contentDescription = desc
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            gravity = Gravity.CENTER
            minWidth = dp(36)
            minHeight = dp(36)
            setPadding(dp(6), dp(4), dp(6), dp(4))
            setOnClickListener { onClick() }
        }
    }

    private fun pillDrawable(fill: Int, stroke: Int): GradientDrawable = GradientDrawable().apply {
        cornerRadius = dp(10).toFloat()
        setColor(fill)
        setStroke(dp(1), stroke)
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        (color and 0x00FFFFFF) or ((alpha.coerceIn(0, 255)) shl 24)

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}

class EmojiPanelView(
    context: Context,
    private val emojiRepo: EmojiRepository
) : LinearLayout(context) {

    var onEmojiSelected: ((String) -> Unit)? = null
    var onBackspace: (() -> Unit)? = null
    var onClose: (() -> Unit)? = null

    private var selectedCategory = EmojiCategory.SMILEYS
    private var searchQuery = ""
    private var currentTheme: KeyboardTheme = com.neonglass.keyboard.themes.BuiltInThemes.blueNeon
    private var allowRecents: Boolean = true

    private val categoryRow = LinearLayout(context).apply { orientation = HORIZONTAL }
    private val searchBarRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val searchStatusLabel = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
    }
    private val skinToneBtn = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        setPadding(dp(8), dp(4), dp(8), dp(4))
        setOnClickListener {
            val tones = SkinTone.entries
            val next = tones[(tones.indexOf(emojiRepo.skinTone.value) + 1) % tones.size]
            emojiRepo.setSkinTone(next)
            renderGrid()
        }
    }
    private val glyphPaint = Paint()
    private val categoryGlyphCache = mutableMapOf<EmojiCategory, List<String>>()
    private var displayedEmojis: List<String> = emptyList()

    private val emojiAdapter = object : BaseAdapter() {
        override fun getCount(): Int = displayedEmojis.size
        override fun getItem(position: Int): String = displayedEmojis[position]
        override fun getItemId(position: Int): Long = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val tv = (convertView as? TextView) ?: TextView(context).apply {
                gravity = Gravity.CENTER
                setPadding(dp(2), dp(8), dp(2), dp(8))
            }
            val emoji = displayedEmojis[position]
            tv.text = emoji
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, if (selectedCategory == EmojiCategory.KAOMOJI) 13f else 24f)
            tv.setTextColor(currentTheme.keyTextColor.toInt())
            tv.setOnClickListener {
                emojiRepo.recordUsage(emoji, allowRecents)
                onEmojiSelected?.invoke(emoji)
            }
            tv.setOnLongClickListener {
                emojiRepo.toggleFavorite(emoji)
                true
            }
            return tv
        }
    }

    private val emojiGridView = GridView(context).apply {
        numColumns = 7
        stretchMode = GridView.STRETCH_COLUMN_WIDTH
        isVerticalScrollBarEnabled = true
        adapter = emojiAdapter
    }

    init {
        orientation = VERTICAL
        setPadding(dp(6), dp(4), dp(6), dp(6))

        val categoryScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(categoryRow)
        }
        addView(categoryScroll, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        // Quick search filter tags + skin tone button
        val quickFilters = listOf("All", "love", "happy", "neon", "food", "work")
        val filterScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            val row = LinearLayout(context).apply { orientation = HORIZONTAL }
            quickFilters.forEach { tag ->
                val chip = TextView(context).apply {
                    text = if (tag == "All") "All" else "#$tag"
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                    setPadding(dp(8), dp(4), dp(8), dp(4))
                    setOnClickListener {
                        searchQuery = if (tag == "All") "" else tag
                        renderGrid()
                    }
                }
                row.addView(chip)
            }
            addView(row)
        }
        searchBarRow.addView(filterScroll, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        searchBarRow.addView(skinToneBtn)
        addView(searchBarRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(searchStatusLabel, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        addView(emojiGridView, LayoutParams(LayoutParams.MATCH_PARENT, dp(225)))

        val footer = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val abcBtn = TextView(context).apply {
                text = "ABC"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setPadding(dp(14), dp(8), dp(14), dp(8))
                setOnClickListener { onClose?.invoke() }
            }
            val spacer = View(context)
            val delBtn = TextView(context).apply {
                text = "⌫"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                setPadding(dp(14), dp(8), dp(14), dp(8))
                setOnClickListener { onBackspace?.invoke() }
            }
            addView(abcBtn)
            addView(spacer, LayoutParams(0, 1, 1f))
            addView(delBtn)
        }
        addView(footer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    fun update(theme: KeyboardTheme, allowRecents: Boolean) {
        this.currentTheme = theme
        this.allowRecents = allowRecents
        setBackgroundColor(theme.backgroundStartColor.toInt())
        renderCategories()
        renderGrid()
    }

    private fun renderCategories() {
        categoryRow.removeAllViews()
        EmojiCategory.entries.forEach { cat ->
            val btn = TextView(context).apply {
                text = cat.icon
                contentDescription = cat.title
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                setPadding(dp(9), dp(6), dp(9), dp(6))
                if (cat == selectedCategory && searchQuery.isEmpty()) {
                    setBackgroundColor(withAlpha(currentTheme.accentColor.toInt(), 65))
                }
                setOnClickListener {
                    searchQuery = ""
                    selectedCategory = cat
                    renderCategories()
                    renderGrid()
                }
            }
            categoryRow.addView(btn)
        }
    }

    private fun renderGrid() {
        val tone = emojiRepo.skinTone.value
        skinToneBtn.text = "👍${tone.modifier}"
        skinToneBtn.setTextColor(currentTheme.keySecondaryTextColor.toInt())

        val displayList: List<String> = when {
            searchQuery.isNotBlank() -> {
                searchStatusLabel.text = "Filter: #$searchQuery"
                EmojiCatalog.search(searchQuery).map { it.withSkinTone(tone) }
            }
            selectedCategory == EmojiCategory.RECENTS -> {
                searchStatusLabel.text = if (allowRecents) "Recently Used" else "Recents disabled in Privacy Mode"
                if (allowRecents) emojiRepo.recents.value else emptyList()
            }
            selectedCategory == EmojiCategory.FAVORITES -> {
                searchStatusLabel.text = "Favorites (long-press any emoji to star)"
                emojiRepo.favorites.value
            }
            selectedCategory == EmojiCategory.KAOMOJI -> {
                searchStatusLabel.text = "Kaomoji & Text Emoticons"
                KaomojiCatalog.items
            }
            selectedCategory == EmojiCategory.CUSTOM_PUA -> {
                searchStatusLabel.text = "Custom PUA Emoji (requires compatible font on recipient)"
                emojiRepo.customPua.value.mapNotNull { it.toUnicodeString().takeIf(String::isNotEmpty) }
            }
            else -> {
                val allInCat = categoryGlyphCache.getOrPut(selectedCategory) {
                    EmojiCatalog.getAllUnicodeForCategory(selectedCategory).filter { glyphPaint.hasGlyph(it) }
                }
                searchStatusLabel.text = "${selectedCategory.title} (${allInCat.size})"
                allInCat
            }
        }
        searchStatusLabel.setTextColor(currentTheme.keyMutedTextColor.toInt())

        val cols = if (selectedCategory == EmojiCategory.KAOMOJI) 3 else 7
        if (emojiGridView.numColumns != cols) {
            emojiGridView.numColumns = cols
        }
        displayedEmojis = displayList
        emojiAdapter.notifyDataSetChanged()
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        (color and 0x00FFFFFF) or ((alpha.coerceIn(0, 255)) shl 24)

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}

class ClipboardPanelView(
    context: Context,
    private val clipboardController: ClipboardController
) : LinearLayout(context) {

    var onInsertText: ((String) -> Unit)? = null
    var onGrantConsent: (() -> Unit)? = null
    var onClose: (() -> Unit)? = null

    private val listContainer = LinearLayout(context).apply { orientation = VERTICAL }
    private val headerInfo = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        setPadding(dp(8), dp(6), dp(8), dp(6))
    }
    private val actionRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val readNowBtn = Button(context).apply { text = "Paste Current Clipboard" }
    private val clearAllBtn = Button(context).apply { text = "Clear All" }
    private val backBtn = Button(context).apply { text = "ABC" }

    private var currentTheme: KeyboardTheme = com.neonglass.keyboard.themes.BuiltInThemes.blueNeon
    private var currentSettings: KeyboardSettings = KeyboardSettings()
    private var currentPrivacy: EffectivePrivacyState? = null

    init {
        orientation = VERTICAL
        setPadding(dp(8), dp(6), dp(8), dp(8))
        addView(headerInfo)
        actionRow.addView(readNowBtn, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        actionRow.addView(clearAllBtn)
        actionRow.addView(backBtn)
        addView(actionRow)

        val scroll = ScrollView(context).apply { addView(listContainer) }
        addView(scroll, LayoutParams(LayoutParams.MATCH_PARENT, dp(165)))

        backBtn.setOnClickListener { onClose?.invoke() }
        clearAllBtn.setOnClickListener {
            clipboardController.clearAll()
            clipboardController.clearSystemClipboard()
            renderEntries()
        }
    }

    fun update(theme: KeyboardTheme, settings: KeyboardSettings, privacy: EffectivePrivacyState) {
        currentTheme = theme
        currentSettings = settings
        currentPrivacy = privacy
        setBackgroundColor(theme.backgroundStartColor.toInt())
        headerInfo.setTextColor(theme.keySecondaryTextColor.toInt())

        if (!privacy.clipboardAllowed) {
            headerInfo.text = "Clipboard is disabled in Privacy Mode or Secure Fields."
            readNowBtn.isEnabled = false
            listContainer.removeAllViews()
            return
        }

        if (!settings.clipboardConsentGiven) {
            headerInfo.text = "Manual Clipboard Consent: NeonGlass only reads clipboard when you tap Paste. Tap below to consent."
            readNowBtn.text = "Enable Manual Clipboard"
            readNowBtn.isEnabled = true
            readNowBtn.setOnClickListener { onGrantConsent?.invoke() }
            listContainer.removeAllViews()
            return
        }

        headerInfo.text = "Single-Item Privacy Clipboard (Zero history stored)"
        readNowBtn.text = "Read & Paste Now"
        readNowBtn.isEnabled = true
        readNowBtn.setOnClickListener {
            val clip = clipboardController.readCurrentClipboardManually(
                privacyState = privacy,
                saveToHistory = settings.clipboardHistoryEnabled,
                maxEntries = settings.clipboardMaxEntries,
                expirationMinutes = settings.clipboardExpirationMinutes
            )
            if (!clip.isNullOrEmpty()) {
                onInsertText?.invoke(clip)
            }
            renderEntries()
        }
        clipboardController.pruneExpired(settings.clipboardExpirationMinutes)
        renderEntries()
    }

    private fun renderEntries() {
        listContainer.removeAllViews()
        val entries: List<ClipboardEntry> = clipboardController.entries.value
        if (entries.isEmpty()) {
            val empty = TextView(context).apply {
                text = "No local clipboard history entries."
                setTextColor(currentTheme.keyMutedTextColor.toInt())
                setPadding(dp(8), dp(12), dp(8), dp(12))
            }
            listContainer.addView(empty)
            return
        }

        entries.forEach { entry ->
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), dp(6), dp(8), dp(6))
            }
            val textView = TextView(context).apply {
                text = entry.text
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(currentTheme.keyTextColor.toInt())
                setOnClickListener { onInsertText?.invoke(entry.text) }
            }
            val pinBtn = TextView(context).apply {
                text = if (entry.pinned) "📌" else "📍"
                setPadding(dp(8), dp(4), dp(8), dp(4))
                setOnClickListener {
                    clipboardController.togglePin(entry.id)
                    renderEntries()
                }
            }
            val delBtn = TextView(context).apply {
                text = "✕"
                setTextColor(currentTheme.keyMutedTextColor.toInt())
                setPadding(dp(8), dp(4), dp(8), dp(4))
                setOnClickListener {
                    clipboardController.deleteEntry(entry.id)
                    renderEntries()
                }
            }
            row.addView(textView, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
            row.addView(pinBtn)
            row.addView(delBtn)
            listContainer.addView(row)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}

class CursorControlPanelView(context: Context) : LinearLayout(context) {

    var onMoveCursor: ((Int) -> Unit)? = null
    var onSendKeyCode: ((Int) -> Unit)? = null
    var onTextAction: ((Int) -> Unit)? = null
    var onClose: (() -> Unit)? = null

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(10), dp(10), dp(10), dp(10))

        val row1 = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            addView(makeBtn("◀") { onMoveCursor?.invoke(-1) })
            addView(makeBtn("▲") { onSendKeyCode?.invoke(android.view.KeyEvent.KEYCODE_DPAD_UP) })
            addView(makeBtn("▼") { onSendKeyCode?.invoke(android.view.KeyEvent.KEYCODE_DPAD_DOWN) })
            addView(makeBtn("▶") { onMoveCursor?.invoke(1) })
            addView(makeBtn("Home") { onSendKeyCode?.invoke(android.view.KeyEvent.KEYCODE_MOVE_HOME) })
            addView(makeBtn("End") { onSendKeyCode?.invoke(android.view.KeyEvent.KEYCODE_MOVE_END) })
        }
        val row2 = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            addView(makeBtn("Select All") { onTextAction?.invoke(android.R.id.selectAll) })
            addView(makeBtn("Copy") { onTextAction?.invoke(android.R.id.copy) })
            addView(makeBtn("Cut") { onTextAction?.invoke(android.R.id.cut) })
            addView(makeBtn("Paste") { onTextAction?.invoke(android.R.id.paste) })
        }
        val row3 = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            addView(makeBtn("Undo") { onTextAction?.invoke(android.R.id.undo) })
            addView(makeBtn("Redo") { onTextAction?.invoke(android.R.id.redo) })
            addView(makeBtn("⌫ Del") { onSendKeyCode?.invoke(android.view.KeyEvent.KEYCODE_DEL) })
            addView(makeBtn("ABC") { onClose?.invoke() })
        }
        addView(row1)
        addView(row2)
        addView(row3)
    }

    fun updateTheme(theme: KeyboardTheme) {
        setBackgroundColor(theme.backgroundStartColor.toInt())
    }

    private fun makeBtn(label: String, onClick: () -> Unit): Button {
        return Button(context).apply {
            text = label
            setOnClickListener { onClick() }
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}

