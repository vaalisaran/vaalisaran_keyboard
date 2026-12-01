package com.neonglass.keyboard.emoji

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class EmojiCategory(val title: String, val icon: String) {
    RECENTS("Recents", "🕒"),
    FAVORITES("Favorites", "★"),
    SMILEYS("Smileys", "😀"),
    GESTURES("Gestures", "👋"),
    HEARTS("Hearts", "❤️"),
    ANIMALS("Nature", "🌿"),
    FOOD("Food", "☕"),
    TRAVEL("Travel", "🚀"),
    ACTIVITIES("Activity", "🎮"),
    OBJECTS("Objects", "💡"),
    SYMBOLS("Symbols", "✨"),
    FLAGS("Flags", "🏁"),
    KAOMOJI("Kaomoji", "(^‿^)"),
    CUSTOM_PUA("Custom PUA", "◈")
}

data class CustomPuaEmoji(
    val codePointHex: String,
    val label: String,
    val categoryName: String = "Custom"
) {
    fun toUnicodeString(): String {
        val cp = codePointHex.removePrefix("U+").removePrefix("u+").toIntOrNull(16) ?: return ""
        return if (cp in 0xE000..0xF8FF) String(Character.toChars(cp)) else ""
    }
}

object KaomojiCatalog {
    val items: List<String> = listOf(
        "(^‿^)", "(✿◠‿◠)", "¯\\_(ツ)_/¯", "(╯°□°）╯︵ ┻━┻",
        "┬─┬ ノ( ゜-゜ノ)", "(づ｡◕‿‿◕｡)づ", "(•̀ᴗ•́)و", "(ง •̀_•́)ง",
        "(｡♥‿♥｡)", "(ಥ﹏ಥ)", "(¬_¬)", "(☞ﾟヮﾟ)☞",
        "☜(ﾟヮﾟ☜)", "(⊙_⊙)", "(^_−)☆", "ʕ•ᴥ•ʔ"
    )
}

enum class SkinTone(val label: String, val modifier: String) {
    DEFAULT("Default", ""),
    LIGHT("Light", "🏻"),
    MEDIUM_LIGHT("Medium-Light", "🏼"),
    MEDIUM("Medium", "🏽"),
    MEDIUM_DARK("Medium-Dark", "🏾"),
    DARK("Dark", "🏿")
}

data class EmojiItem(
    val unicode: String,
    val name: String,
    val category: EmojiCategory,
    val keywords: String = "",
    val supportsSkinTone: Boolean = false
) {
    fun withSkinTone(tone: SkinTone): String {
        if (!supportsSkinTone || tone == SkinTone.DEFAULT) return unicode
        return unicode + tone.modifier
    }
}

object EmojiCatalog {
    val items: List<EmojiItem> = listOf(
        // Smileys
        EmojiItem("😀", "grinning face", EmojiCategory.SMILEYS, "happy smile"),
        EmojiItem("😃", "smiling eyes", EmojiCategory.SMILEYS, "happy joy"),
        EmojiItem("😄", "grin", EmojiCategory.SMILEYS, "laugh happy"),
        EmojiItem("😁", "beaming", EmojiCategory.SMILEYS, "smile teeth"),
        EmojiItem("😆", "laughing", EmojiCategory.SMILEYS, "haha lol"),
        EmojiItem("😅", "sweat smile", EmojiCategory.SMILEYS, "phew nervous"),
        EmojiItem("😂", "joy", EmojiCategory.SMILEYS, "lol tears laugh"),
        EmojiItem("🤣", "rofl", EmojiCategory.SMILEYS, "laugh floor"),
        EmojiItem("😊", "blush", EmojiCategory.SMILEYS, "warm smile"),
        EmojiItem("😇", "angel", EmojiCategory.SMILEYS, "innocent halo"),
        EmojiItem("🙂", "slight smile", EmojiCategory.SMILEYS, "ok nice"),
        EmojiItem("😉", "wink", EmojiCategory.SMILEYS, "flirt"),
        EmojiItem("😍", "heart eyes", EmojiCategory.SMILEYS, "love adore"),
        EmojiItem("🥰", "smiling hearts", EmojiCategory.SMILEYS, "love"),
        EmojiItem("😘", "kiss", EmojiCategory.SMILEYS, "love"),
        EmojiItem("😎", "cool", EmojiCategory.SMILEYS, "sunglasses"),
        EmojiItem("🤩", "star struck", EmojiCategory.SMILEYS, "wow amazing"),
        EmojiItem("🥳", "party", EmojiCategory.SMILEYS, "celebrate birthday"),
        EmojiItem("🤔", "thinking", EmojiCategory.SMILEYS, "hmm"),
        EmojiItem("😴", "sleeping", EmojiCategory.SMILEYS, "tired zzz"),
        EmojiItem("😢", "crying", EmojiCategory.SMILEYS, "sad tear"),
        EmojiItem("😭", "sobbing", EmojiCategory.SMILEYS, "sad cry"),
        EmojiItem("😡", "angry", EmojiCategory.SMILEYS, "mad"),
        EmojiItem("🤯", "mind blown", EmojiCategory.SMILEYS, "shocked"),
        EmojiItem("🥹", "holding back tears", EmojiCategory.SMILEYS, "touched emotional"),
        EmojiItem("😌", "relieved", EmojiCategory.SMILEYS, "calm peaceful"),
        EmojiItem("😋", "yum", EmojiCategory.SMILEYS, "delicious food"),
        EmojiItem("😜", "winking tongue", EmojiCategory.SMILEYS, "playful"),
        EmojiItem("🤪", "zany", EmojiCategory.SMILEYS, "crazy silly"),
        EmojiItem("🤨", "raised eyebrow", EmojiCategory.SMILEYS, "skeptical"),
        EmojiItem("🧐", "monocle", EmojiCategory.SMILEYS, "inspect"),
        EmojiItem("😏", "smirk", EmojiCategory.SMILEYS, "sly"),
        EmojiItem("😒", "unamused", EmojiCategory.SMILEYS, "meh"),
        EmojiItem("🙄", "eye roll", EmojiCategory.SMILEYS, "whatever"),
        EmojiItem("😬", "grimace", EmojiCategory.SMILEYS, "awkward"),
        EmojiItem("😮‍💨", "exhaling", EmojiCategory.SMILEYS, "sigh relief"),
        EmojiItem("🤗", "hugging", EmojiCategory.SMILEYS, "hug"),
        EmojiItem("🤭", "hand over mouth", EmojiCategory.SMILEYS, "oops giggle"),
        EmojiItem("🤫", "shushing", EmojiCategory.SMILEYS, "quiet secret"),
        EmojiItem("🫡", "salute", EmojiCategory.SMILEYS, "respect yes"),
        EmojiItem("🫠", "melting", EmojiCategory.SMILEYS, "hot awkward"),
        EmojiItem("🫥", "dotted line", EmojiCategory.SMILEYS, "invisible"),
        EmojiItem("🥺", "pleading", EmojiCategory.SMILEYS, "puppy eyes"),
        EmojiItem("😱", "scream", EmojiCategory.SMILEYS, "scared shocked"),
        EmojiItem("😤", "triumph", EmojiCategory.SMILEYS, "huff"),
        EmojiItem("🤬", "cursing", EmojiCategory.SMILEYS, "angry"),
        EmojiItem("😈", "smiling imp", EmojiCategory.SMILEYS, "devil"),
        EmojiItem("💀", "skull", EmojiCategory.SMILEYS, "dead funny"),
        EmojiItem("🤡", "clown", EmojiCategory.SMILEYS, "funny"),
        EmojiItem("👻", "ghost", EmojiCategory.SMILEYS, "spooky"),
        EmojiItem("🤖", "robot", EmojiCategory.SMILEYS, "ai bot"),
        EmojiItem("👽", "alien", EmojiCategory.SMILEYS, "space"),

        // Gestures
        EmojiItem("👍", "thumbs up", EmojiCategory.GESTURES, "yes good ok", true),
        EmojiItem("👎", "thumbs down", EmojiCategory.GESTURES, "no bad", true),
        EmojiItem("👋", "wave", EmojiCategory.GESTURES, "hi hello bye", true),
        EmojiItem("👏", "clap", EmojiCategory.GESTURES, "applause", true),
        EmojiItem("🙏", "folded hands", EmojiCategory.GESTURES, "please thanks pray namaste", true),
        EmojiItem("🤝", "handshake", EmojiCategory.GESTURES, "deal agree", false),
        EmojiItem("✌️", "victory", EmojiCategory.GESTURES, "peace", true),
        EmojiItem("🤞", "crossed fingers", EmojiCategory.GESTURES, "luck", true),
        EmojiItem("👌", "ok hand", EmojiCategory.GESTURES, "perfect", true),
        EmojiItem("💪", "flexed biceps", EmojiCategory.GESTURES, "strong gym", true),
        EmojiItem("✍️", "writing hand", EmojiCategory.GESTURES, "note", true),
        EmojiItem("🙌", "raising hands", EmojiCategory.GESTURES, "celebrate", true),
        EmojiItem("🫶", "heart hands", EmojiCategory.GESTURES, "love", true),
        EmojiItem("🤙", "call me", EmojiCategory.GESTURES, "shaka", true),
        EmojiItem("🤟", "love you", EmojiCategory.GESTURES, "rock", true),
        EmojiItem("🤘", "rock on", EmojiCategory.GESTURES, "metal", true),
        EmojiItem("🤌", "pinched fingers", EmojiCategory.GESTURES, "chef kiss", true),
        EmojiItem("👆", "point up", EmojiCategory.GESTURES, "up", true),
        EmojiItem("👇", "point down", EmojiCategory.GESTURES, "down", true),
        EmojiItem("👈", "point left", EmojiCategory.GESTURES, "left", true),
        EmojiItem("👉", "point right", EmojiCategory.GESTURES, "right", true),
        EmojiItem("☝️", "index up", EmojiCategory.GESTURES, "one", true),
        EmojiItem("👊", "fist bump", EmojiCategory.GESTURES, "punch", true),
        EmojiItem("✊", "raised fist", EmojiCategory.GESTURES, "power", true),
        EmojiItem("👀", "eyes", EmojiCategory.GESTURES, "look see"),
        EmojiItem("🧠", "brain", EmojiCategory.GESTURES, "smart think"),

        // Hearts
        EmojiItem("❤️", "red heart", EmojiCategory.HEARTS, "love"),
        EmojiItem("🧡", "orange heart", EmojiCategory.HEARTS, "love"),
        EmojiItem("💛", "yellow heart", EmojiCategory.HEARTS, "love"),
        EmojiItem("💚", "green heart", EmojiCategory.HEARTS, "love"),
        EmojiItem("💙", "blue heart", EmojiCategory.HEARTS, "love neon"),
        EmojiItem("💜", "purple heart", EmojiCategory.HEARTS, "love neon"),
        EmojiItem("🩵", "light blue heart", EmojiCategory.HEARTS, "cyan love"),
        EmojiItem("🩷", "pink heart", EmojiCategory.HEARTS, "love"),
        EmojiItem("🤍", "white heart", EmojiCategory.HEARTS, "love"),
        EmojiItem("🖤", "black heart", EmojiCategory.HEARTS, "dark"),
        EmojiItem("💔", "broken heart", EmojiCategory.HEARTS, "sad"),
        EmojiItem("💖", "sparkling heart", EmojiCategory.HEARTS, "love"),
        EmojiItem("💘", "heart arrow", EmojiCategory.HEARTS, "love"),
        EmojiItem("💝", "heart ribbon", EmojiCategory.HEARTS, "gift love"),
        EmojiItem("🔥", "fire", EmojiCategory.HEARTS, "lit hot"),
        EmojiItem("💯", "hundred", EmojiCategory.HEARTS, "perfect 100"),
        EmojiItem("🎉", "tada", EmojiCategory.HEARTS, "party celebrate"),
        EmojiItem("🎊", "confetti", EmojiCategory.HEARTS, "party"),
        EmojiItem("💥", "boom", EmojiCategory.HEARTS, "explosion"),
        EmojiItem("💫", "dizzy star", EmojiCategory.HEARTS, "sparkle"),

        // Animals & Nature
        EmojiItem("🐶", "dog", EmojiCategory.ANIMALS, "puppy pet"),
        EmojiItem("🐱", "cat", EmojiCategory.ANIMALS, "kitty pet"),
        EmojiItem("🦁", "lion", EmojiCategory.ANIMALS, "king"),
        EmojiItem("🐯", "tiger", EmojiCategory.ANIMALS, "wild"),
        EmojiItem("🐼", "panda", EmojiCategory.ANIMALS, "bear"),
        EmojiItem("🦊", "fox", EmojiCategory.ANIMALS, "clever"),
        EmojiItem("🦋", "butterfly", EmojiCategory.ANIMALS, "nature"),
        EmojiItem("🐝", "bee", EmojiCategory.ANIMALS, "honey"),
        EmojiItem("🦅", "eagle", EmojiCategory.ANIMALS, "bird"),
        EmojiItem("🐢", "turtle", EmojiCategory.ANIMALS, "slow"),
        EmojiItem("🌿", "herb", EmojiCategory.ANIMALS, "leaf plant"),
        EmojiItem("🌸", "cherry blossom", EmojiCategory.ANIMALS, "flower"),
        EmojiItem("🌹", "rose", EmojiCategory.ANIMALS, "flower love"),
        EmojiItem("🌻", "sunflower", EmojiCategory.ANIMALS, "flower"),
        EmojiItem("🌙", "crescent moon", EmojiCategory.ANIMALS, "night"),
        EmojiItem("☀️", "sun", EmojiCategory.ANIMALS, "day bright"),
        EmojiItem("⚡", "lightning", EmojiCategory.ANIMALS, "fast electric neon"),
        EmojiItem("🌈", "rainbow", EmojiCategory.ANIMALS, "color"),
        EmojiItem("🌧️", "rain", EmojiCategory.ANIMALS, "weather"),
        EmojiItem("❄️", "snowflake", EmojiCategory.ANIMALS, "cold winter"),

        // Food
        EmojiItem("☕", "coffee", EmojiCategory.FOOD, "tea morning"),
        EmojiItem("🍵", "tea", EmojiCategory.FOOD, "chai"),
        EmojiItem("🍕", "pizza", EmojiCategory.FOOD, "food"),
        EmojiItem("🍔", "burger", EmojiCategory.FOOD, "food"),
        EmojiItem("🍟", "fries", EmojiCategory.FOOD, "food"),
        EmojiItem("🌮", "taco", EmojiCategory.FOOD, "food"),
        EmojiItem("🍜", "noodles", EmojiCategory.FOOD, "ramen"),
        EmojiItem("🍛", "curry rice", EmojiCategory.FOOD, "indian food"),
        EmojiItem("🥗", "salad", EmojiCategory.FOOD, "healthy"),
        EmojiItem("🍎", "apple", EmojiCategory.FOOD, "fruit"),
        EmojiItem("🥭", "mango", EmojiCategory.FOOD, "fruit"),
        EmojiItem("🍌", "banana", EmojiCategory.FOOD, "fruit"),
        EmojiItem("🍇", "grapes", EmojiCategory.FOOD, "fruit"),
        EmojiItem("🍰", "cake", EmojiCategory.FOOD, "sweet birthday"),
        EmojiItem("🎂", "birthday cake", EmojiCategory.FOOD, "party"),
        EmojiItem("🍫", "chocolate", EmojiCategory.FOOD, "sweet"),
        EmojiItem("🍦", "ice cream", EmojiCategory.FOOD, "dessert"),
        EmojiItem("🍩", "donut", EmojiCategory.FOOD, "sweet"),

        // Travel
        EmojiItem("🚀", "rocket", EmojiCategory.TRAVEL, "launch space fast"),
        EmojiItem("✈️", "airplane", EmojiCategory.TRAVEL, "flight travel"),
        EmojiItem("🚗", "car", EmojiCategory.TRAVEL, "drive"),
        EmojiItem("🚕", "taxi", EmojiCategory.TRAVEL, "cab"),
        EmojiItem("🚌", "bus", EmojiCategory.TRAVEL, "transit"),
        EmojiItem("🚆", "train", EmojiCategory.TRAVEL, "rail"),
        EmojiItem("🏍️", "motorcycle", EmojiCategory.TRAVEL, "bike"),
        EmojiItem("🏠", "house", EmojiCategory.TRAVEL, "home"),
        EmojiItem("🏢", "office", EmojiCategory.TRAVEL, "work building"),
        EmojiItem("🌍", "earth", EmojiCategory.TRAVEL, "world globe"),
        EmojiItem("🗺️", "map", EmojiCategory.TRAVEL, "travel"),
        EmojiItem("📍", "pin", EmojiCategory.TRAVEL, "location"),

        // Activities
        EmojiItem("🎮", "video game", EmojiCategory.ACTIVITIES, "gaming controller"),
        EmojiItem("🎵", "musical note", EmojiCategory.ACTIVITIES, "music song"),
        EmojiItem("🎶", "notes", EmojiCategory.ACTIVITIES, "music"),
        EmojiItem("🎧", "headphones", EmojiCategory.ACTIVITIES, "music audio"),
        EmojiItem("🎤", "microphone", EmojiCategory.ACTIVITIES, "sing"),
        EmojiItem("🎬", "clapper", EmojiCategory.ACTIVITIES, "movie"),
        EmojiItem("⚽", "soccer", EmojiCategory.ACTIVITIES, "sport football"),
        EmojiItem("🏏", "cricket", EmojiCategory.ACTIVITIES, "sport"),
        EmojiItem("🏀", "basketball", EmojiCategory.ACTIVITIES, "sport"),
        EmojiItem("🏆", "trophy", EmojiCategory.ACTIVITIES, "win prize"),
        EmojiItem("🥇", "gold medal", EmojiCategory.ACTIVITIES, "first win"),
        EmojiItem("🎯", "bullseye", EmojiCategory.ACTIVITIES, "target goal"),

        // Objects
        EmojiItem("💡", "light bulb", EmojiCategory.OBJECTS, "idea"),
        EmojiItem("📱", "mobile phone", EmojiCategory.OBJECTS, "android device"),
        EmojiItem("💻", "laptop", EmojiCategory.OBJECTS, "computer code"),
        EmojiItem("⌨️", "keyboard", EmojiCategory.OBJECTS, "type"),
        EmojiItem("📷", "camera", EmojiCategory.OBJECTS, "photo"),
        EmojiItem("🔋", "battery", EmojiCategory.OBJECTS, "power"),
        EmojiItem("🔒", "locked", EmojiCategory.OBJECTS, "privacy security"),
        EmojiItem("🔓", "unlocked", EmojiCategory.OBJECTS, "open"),
        EmojiItem("🛡️", "shield", EmojiCategory.OBJECTS, "security protect"),
        EmojiItem("🔑", "key", EmojiCategory.OBJECTS, "password"),
        EmojiItem("📌", "pushpin", EmojiCategory.OBJECTS, "pin"),
        EmojiItem("📝", "memo", EmojiCategory.OBJECTS, "note write"),
        EmojiItem("📅", "calendar", EmojiCategory.OBJECTS, "date"),
        EmojiItem("⏰", "alarm", EmojiCategory.OBJECTS, "time clock"),
        EmojiItem("💰", "money bag", EmojiCategory.OBJECTS, "cash"),
        EmojiItem("🎁", "gift", EmojiCategory.OBJECTS, "present"),

        // Symbols
        EmojiItem("✨", "sparkles", EmojiCategory.SYMBOLS, "neon glow shine"),
        EmojiItem("⭐", "star", EmojiCategory.SYMBOLS, "favorite"),
        EmojiItem("🌟", "glowing star", EmojiCategory.SYMBOLS, "shine"),
        EmojiItem("✅", "check mark", EmojiCategory.SYMBOLS, "done yes"),
        EmojiItem("❌", "cross mark", EmojiCategory.SYMBOLS, "no cancel"),
        EmojiItem("⚠️", "warning", EmojiCategory.SYMBOLS, "alert"),
        EmojiItem("❗", "exclamation", EmojiCategory.SYMBOLS, "important"),
        EmojiItem("❓", "question", EmojiCategory.SYMBOLS, "ask"),
        EmojiItem("♾️", "infinity", EmojiCategory.SYMBOLS, "forever"),
        EmojiItem("➡️", "right arrow", EmojiCategory.SYMBOLS, "next"),
        EmojiItem("⬅️", "left arrow", EmojiCategory.SYMBOLS, "back"),
        EmojiItem("⬆️", "up arrow", EmojiCategory.SYMBOLS, "up"),
        EmojiItem("⬇️", "down arrow", EmojiCategory.SYMBOLS, "down"),
        EmojiItem("🔄", "refresh", EmojiCategory.SYMBOLS, "reload")
    )

    fun search(query: String): List<EmojiItem> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return items
        return items.filter {
            it.name.contains(q) || it.keywords.contains(q) || it.unicode == q
        }
    }

    /**
     * Generates the full set of Unicode emoji codepoints for each category,
     * including all standard Unicode blocks and ISO 3166-1 country flags.
     */
    fun getAllUnicodeForCategory(category: EmojiCategory): List<String> {
        val curated = items.filter { it.category == category }.map { it.unicode }
        val generated = when (category) {
            EmojiCategory.SMILEYS -> rangeStrings(0x1F600..0x1F64F) +
                rangeStrings(0x1F910..0x1F92F) +
                rangeStrings(0x1F970..0x1F97A) +
                rangeStrings(0x1FAE0..0x1FAE8)
            EmojiCategory.GESTURES -> rangeStrings(0x1F446..0x1F450) +
                rangeStrings(0x1F645..0x1F64F) +
                rangeStrings(0x1F90C..0x1F90F) +
                rangeStrings(0x1F918..0x1F91F) +
                rangeStrings(0x1FAF0..0x1FAF8)
            EmojiCategory.HEARTS -> rangeStrings(0x1F48B..0x1F49F) +
                rangeStrings(0x1F5A4..0x1F5A4) +
                rangeStrings(0x1FA75..0x1FA77)
            EmojiCategory.ANIMALS -> rangeStrings(0x1F400..0x1F43F) +
                rangeStrings(0x1F330..0x1F344) +
                rangeStrings(0x1F980..0x1F9AE) +
                rangeStrings(0x1FAB0..0x1FABE)
            EmojiCategory.FOOD -> rangeStrings(0x1F345..0x1F37F) +
                rangeStrings(0x1F950..0x1F96F) +
                rangeStrings(0x1FAD0..0x1FAD9)
            EmojiCategory.TRAVEL -> rangeStrings(0x1F680..0x1F6C5) +
                rangeStrings(0x1F3D4..0x1F3DF) +
                rangeStrings(0x1F300..0x1F32C)
            EmojiCategory.ACTIVITIES -> rangeStrings(0x1F3A0..0x1F3CA) +
                rangeStrings(0x1F93A..0x1F94F) +
                rangeStrings(0x1FA80..0x1FA88)
            EmojiCategory.OBJECTS -> rangeStrings(0x1F4A0..0x1F4FF) +
                rangeStrings(0x1F500..0x1F53D) +
                rangeStrings(0x1FA90..0x1FAAC)
            EmojiCategory.SYMBOLS -> rangeStrings(0x2600..0x26FF) +
                rangeStrings(0x2700..0x27BF) +
                rangeStrings(0x1F550..0x1F567)
            EmojiCategory.FLAGS -> countryFlagStrings()
            else -> emptyList()
        }
        return (curated + generated).distinct()
    }

    private fun rangeStrings(range: IntRange): List<String> =
        range.map { cp -> String(Character.toChars(cp)) }

    private fun countryFlagStrings(): List<String> {
        val codes = listOf(
            "IN", "US", "GB", "CA", "AU", "DE", "FR", "JP", "KR", "SG", "MY", "LK", "AE", "SA",
            "IT", "ES", "PT", "NL", "BE", "CH", "AT", "SE", "NO", "DK", "FI", "IE", "NZ", "ZA",
            "BR", "AR", "MX", "CL", "CO", "PE", "EG", "NG", "KE", "MA", "TR", "IL", "GR", "PL",
            "UA", "RU", "CN", "TW", "HK", "TH", "VN", "ID", "PH", "BD", "PK", "NP", "AF", "IQ"
        )
        return codes.map { iso ->
            val first = 0x1F1E6 + (iso[0] - 'A')
            val second = 0x1F1E6 + (iso[1] - 'A')
            String(Character.toChars(first)) + String(Character.toChars(second))
        }
    }
}

class EmojiRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "neonglass_emoji_prefs",
        Context.MODE_PRIVATE
    )

    private val _recents = MutableStateFlow<List<String>>(loadList(KEY_RECENTS))
    val recents: StateFlow<List<String>> = _recents.asStateFlow()

    private val _favorites = MutableStateFlow<List<String>>(loadList(KEY_FAVORITES))
    val favorites: StateFlow<List<String>> = _favorites.asStateFlow()

    private val _skinTone = MutableStateFlow(
        runCatching { SkinTone.valueOf(prefs.getString(KEY_SKIN_TONE, SkinTone.DEFAULT.name)!!) }
            .getOrDefault(SkinTone.DEFAULT)
    )
    val skinTone: StateFlow<SkinTone> = _skinTone.asStateFlow()

    private val _customPua = MutableStateFlow<List<CustomPuaEmoji>>(loadCustomPua())
    val customPua: StateFlow<List<CustomPuaEmoji>> = _customPua.asStateFlow()

    fun addCustomPua(codePointHex: String, label: String, categoryName: String = "Custom"): Boolean {
        val cleanHex = codePointHex.trim().uppercase().removePrefix("U+")
        val cp = cleanHex.toIntOrNull(16) ?: return false
        if (cp !in 0xE000..0xF8FF || label.isBlank()) return false
        val entry = CustomPuaEmoji("U+$cleanHex", label.trim(), categoryName.trim().ifEmpty { "Custom" })
        val updated = _customPua.value.filterNot { it.codePointHex == entry.codePointHex } + entry
        _customPua.value = updated
        saveCustomPua(updated)
        return true
    }

    fun removeCustomPua(codePointHex: String) {
        val updated = _customPua.value.filterNot { it.codePointHex == codePointHex }
        _customPua.value = updated
        saveCustomPua(updated)
    }

    private fun loadCustomPua(): List<CustomPuaEmoji> {
        val raw = prefs.getString(KEY_CUSTOM_PUA, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split("\n").mapNotNull { line ->
            val parts = line.split("|", limit = 3)
            if (parts.size == 3) CustomPuaEmoji(parts[0], parts[1], parts[2]) else null
        }
    }

    private fun saveCustomPua(list: List<CustomPuaEmoji>) {
        val serialized = list.joinToString("\n") { "${it.codePointHex}|${it.label}|${it.categoryName}" }
        prefs.edit().putString(KEY_CUSTOM_PUA, serialized).apply()
    }

    fun recordUsage(emoji: String, allowRecents: Boolean) {
        if (!allowRecents) return
        val updated = (listOf(emoji) + _recents.value.filterNot { it == emoji }).take(24)
        _recents.value = updated
        saveList(KEY_RECENTS, updated)
    }

    fun toggleFavorite(emoji: String) {
        val current = _favorites.value.toMutableList()
        if (current.contains(emoji)) current.remove(emoji) else current.add(0, emoji)
        val trimmed = current.take(24)
        _favorites.value = trimmed
        saveList(KEY_FAVORITES, trimmed)
    }

    fun setSkinTone(tone: SkinTone) {
        _skinTone.value = tone
        prefs.edit().putString(KEY_SKIN_TONE, tone.name).apply()
    }

    fun clearRecents() {
        _recents.value = emptyList()
        prefs.edit().remove(KEY_RECENTS).apply()
    }

    private fun loadList(key: String): List<String> {
        val raw = prefs.getString(key, "") ?: ""
        return if (raw.isBlank()) emptyList() else raw.split("|").filter { it.isNotBlank() }
    }

    private fun saveList(key: String, list: List<String>) {
        prefs.edit().putString(key, list.joinToString("|")).apply()
    }

    companion object {
        private const val KEY_RECENTS = "recent_emojis"
        private const val KEY_FAVORITES = "favorite_emojis"
        private const val KEY_SKIN_TONE = "skin_tone"
        private const val KEY_CUSTOM_PUA = "custom_pua_emojis"
    }
}

