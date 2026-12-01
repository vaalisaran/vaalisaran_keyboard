package com.neonglass.keyboard

import android.app.Application
import com.neonglass.keyboard.dictionary.PersonalDictionaryRepository
import com.neonglass.keyboard.dictionary.TextShortcutRepository
import com.neonglass.keyboard.emoji.EmojiRepository
import com.neonglass.keyboard.engine.ClipboardController
import com.neonglass.keyboard.security.SettingsLockManager
import com.neonglass.keyboard.settings.SettingsRepository

class NeonGlassApp : Application() {

    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var personalDictionaryRepository: PersonalDictionaryRepository
        private set
    lateinit var textShortcutRepository: TextShortcutRepository
        private set
    lateinit var emojiRepository: EmojiRepository
        private set
    lateinit var clipboardController: ClipboardController
        private set
    lateinit var settingsLockManager: SettingsLockManager
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
        personalDictionaryRepository = PersonalDictionaryRepository(this)
        textShortcutRepository = TextShortcutRepository(this)
        emojiRepository = EmojiRepository(this)
        clipboardController = ClipboardController(this)
        settingsLockManager = SettingsLockManager(this)
    }

    suspend fun clearAllLocalData() {
        personalDictionaryRepository.clearAll()
        textShortcutRepository.clearAll()
        emojiRepository.clearRecents()
        clipboardController.clearAll()
        settingsRepository.clearCustomThemes()
        settingsRepository.resetAllSettings()
    }
}

