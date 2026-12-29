package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "selah_prefs")

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class LibraryLayout {
    LIST,
    GRID,
}

enum class SortOrder {
    RECENT,
    OLDEST,
    ALPHABETICAL,
    ALPHABETICAL_DESC,
    TELUGU_FIRST,
    ENGLISH_FIRST,
    PHONETIC_AZ,
}

enum class LyricsAlignment {
    LEFT,
    CENTER,
}

enum class ReaderScriptMode {
    ORIGINAL,
    PHONETIC,
    BILINGUAL,
}

data class UserPrefs(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val amoledDark: Boolean = false,
    val readerFontSizeSp: Float = DEFAULT_READER_FONT_SIZE_SP,
    val lineSpacingMultiplier: Float = DEFAULT_LINE_SPACING,
    val lyricsAlignment: LyricsAlignment = LyricsAlignment.LEFT,
    val autoScrollSpeed: Float = DEFAULT_AUTO_SCROLL_SPEED,
    val libraryLayout: LibraryLayout = LibraryLayout.LIST,
    val sortOrder: SortOrder = SortOrder.RECENT,
    val readerScriptMode: ReaderScriptMode = ReaderScriptMode.ORIGINAL,
    val customPhoneticWords: Map<String, String> = emptyMap(),
    val keepScreenAwake: Boolean = false,
    val voiceSearchTelugu: Boolean = false,
    val ignoredDuplicatePairs: Set<String> = emptySet(),
) {
    companion object {
        const val MIN_READER_FONT_SIZE_SP = 14f
        const val DEFAULT_READER_FONT_SIZE_SP = 19f
        const val MAX_READER_FONT_SIZE_SP = 30f

        const val MIN_LINE_SPACING = 1.35f
        const val DEFAULT_LINE_SPACING = 1.62f
        const val MAX_LINE_SPACING = 2.05f

        const val MIN_AUTO_SCROLL_SPEED = 12f
        const val DEFAULT_AUTO_SCROLL_SPEED = 28f
        const val MAX_AUTO_SCROLL_SPEED = 80f
    }
}

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AMOLED_DARK = booleanPreferencesKey("amoled_dark")
        val READER_FONT_SIZE = floatPreferencesKey("reader_font_size_sp")
        val LINE_SPACING = floatPreferencesKey("line_spacing_multiplier")
        val LYRICS_ALIGNMENT = stringPreferencesKey("lyrics_alignment")
        val AUTO_SCROLL_SPEED = floatPreferencesKey("auto_scroll_speed")
        val LIBRARY_LAYOUT = stringPreferencesKey("library_layout")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val PREFER_PHONETIC_VIEW = booleanPreferencesKey("prefer_phonetic_view")
        val READER_SCRIPT_MODE = stringPreferencesKey("reader_script_mode")
        val CUSTOM_PHONETIC_WORDS = stringPreferencesKey("custom_phonetic_words")
        val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val VOICE_SEARCH_TELUGU = booleanPreferencesKey("voice_search_telugu")
        val IGNORED_DUPLICATE_PAIRS = stringSetPreferencesKey("ignored_duplicate_pairs")
    }

    val userPrefs: Flow<UserPrefs> = context.userPrefsDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let {
            runCatching { ThemeMode.valueOf(it) }.getOrNull()
        } ?: ThemeMode.SYSTEM

        val layout = prefs[Keys.LIBRARY_LAYOUT]?.let {
            runCatching { LibraryLayout.valueOf(it) }.getOrNull()
        } ?: LibraryLayout.LIST

        val sortOrder = prefs[Keys.SORT_ORDER]?.let {
            runCatching { SortOrder.valueOf(it) }.getOrNull()
        } ?: SortOrder.RECENT

        val alignment = prefs[Keys.LYRICS_ALIGNMENT]?.let {
            runCatching { LyricsAlignment.valueOf(it) }.getOrNull()
        } ?: LyricsAlignment.LEFT

        val fontSize = (prefs[Keys.READER_FONT_SIZE] ?: UserPrefs.DEFAULT_READER_FONT_SIZE_SP)
            .coerceIn(UserPrefs.MIN_READER_FONT_SIZE_SP, UserPrefs.MAX_READER_FONT_SIZE_SP)

        val lineSpacing = (prefs[Keys.LINE_SPACING] ?: UserPrefs.DEFAULT_LINE_SPACING)
            .coerceIn(UserPrefs.MIN_LINE_SPACING, UserPrefs.MAX_LINE_SPACING)

        val scrollSpeed = (prefs[Keys.AUTO_SCROLL_SPEED] ?: UserPrefs.DEFAULT_AUTO_SCROLL_SPEED)
            .coerceIn(UserPrefs.MIN_AUTO_SCROLL_SPEED, UserPrefs.MAX_AUTO_SCROLL_SPEED)

        val scriptMode = prefs[Keys.READER_SCRIPT_MODE]?.let {
            runCatching { ReaderScriptMode.valueOf(it) }.getOrNull()
        } ?: if (prefs[Keys.PREFER_PHONETIC_VIEW] == true) {
            ReaderScriptMode.PHONETIC
        } else {
            ReaderScriptMode.ORIGINAL
        }

        val customWords = decodeWordMap(prefs[Keys.CUSTOM_PHONETIC_WORDS])

        UserPrefs(
            themeMode = theme,
            amoledDark = prefs[Keys.AMOLED_DARK] ?: false,
            readerFontSizeSp = fontSize,
            lineSpacingMultiplier = lineSpacing,
            lyricsAlignment = alignment,
            autoScrollSpeed = scrollSpeed,
            libraryLayout = layout,
            sortOrder = sortOrder,
            readerScriptMode = scriptMode,
            customPhoneticWords = customWords,
            keepScreenAwake = prefs[Keys.KEEP_SCREEN_AWAKE] ?: false,
            voiceSearchTelugu = prefs[Keys.VOICE_SEARCH_TELUGU] ?: false,
            ignoredDuplicatePairs = prefs[Keys.IGNORED_DUPLICATE_PAIRS] ?: emptySet(),
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.userPrefsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAmoledDark(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.AMOLED_DARK] = enabled }
    }

    suspend fun setLibraryLayout(layout: LibraryLayout) {
        context.userPrefsDataStore.edit { it[Keys.LIBRARY_LAYOUT] = layout.name }
    }

    suspend fun setSortOrder(order: SortOrder) {
        context.userPrefsDataStore.edit { it[Keys.SORT_ORDER] = order.name }
    }

    suspend fun setReaderFontSizeSp(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(
            UserPrefs.MIN_READER_FONT_SIZE_SP,
            UserPrefs.MAX_READER_FONT_SIZE_SP,
        )
        context.userPrefsDataStore.edit { it[Keys.READER_FONT_SIZE] = clamped }
    }

    suspend fun setLineSpacingMultiplier(multiplier: Float) {
        val clamped = multiplier.coerceIn(
            UserPrefs.MIN_LINE_SPACING,
            UserPrefs.MAX_LINE_SPACING,
        )
        context.userPrefsDataStore.edit { it[Keys.LINE_SPACING] = clamped }
    }

    suspend fun setLyricsAlignment(alignment: LyricsAlignment) {
        context.userPrefsDataStore.edit { it[Keys.LYRICS_ALIGNMENT] = alignment.name }
    }

    suspend fun setAutoScrollSpeed(speed: Float) {
        val clamped = speed.coerceIn(
            UserPrefs.MIN_AUTO_SCROLL_SPEED,
            UserPrefs.MAX_AUTO_SCROLL_SPEED,
        )
        context.userPrefsDataStore.edit { it[Keys.AUTO_SCROLL_SPEED] = clamped }
    }

    suspend fun setReaderScriptMode(mode: ReaderScriptMode) {
        context.userPrefsDataStore.edit {
            it[Keys.READER_SCRIPT_MODE] = mode.name
            it[Keys.PREFER_PHONETIC_VIEW] = (mode == ReaderScriptMode.PHONETIC)
        }
    }

    suspend fun mergeCustomPhoneticWords(learned: Map<String, String>) {
        if (learned.isEmpty()) return
        context.userPrefsDataStore.edit { prefs ->
            val current = decodeWordMap(prefs[Keys.CUSTOM_PHONETIC_WORDS]).toMutableMap()
            current.putAll(learned)
            // Keep stored map bounded to latest 300 entries for fast startup.
            val trimmed = if (current.size > 300) {
                current.entries.toList().takeLast(300).associate { it.key to it.value }
            } else {
                current
            }
            prefs[Keys.CUSTOM_PHONETIC_WORDS] = encodeWordMap(trimmed)
        }
    }

    suspend fun upsertCustomPhoneticWord(teluguWord: String, phoneticWord: String) {
        val k = teluguWord.trim()
        val v = phoneticWord.trim().lowercase()
        if (k.isEmpty() || v.isEmpty()) return
        mergeCustomPhoneticWords(mapOf(k to v))
    }

    suspend fun removeCustomPhoneticWord(teluguWord: String) {
        context.userPrefsDataStore.edit { prefs ->
            val current = decodeWordMap(prefs[Keys.CUSTOM_PHONETIC_WORDS]).toMutableMap()
            if (current.remove(teluguWord) != null) {
                prefs[Keys.CUSTOM_PHONETIC_WORDS] = encodeWordMap(current)
            }
        }
    }

    suspend fun clearCustomPhoneticWords() {
        context.userPrefsDataStore.edit { prefs ->
            prefs.remove(Keys.CUSTOM_PHONETIC_WORDS)
        }
    }

    suspend fun setKeepScreenAwake(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.KEEP_SCREEN_AWAKE] = enabled }
    }

    suspend fun setVoiceSearchTelugu(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.VOICE_SEARCH_TELUGU] = enabled }
    }

    suspend fun ignoreDuplicatePair(pairKey: String) {
        if (pairKey.isBlank()) return
        context.userPrefsDataStore.edit { prefs ->
            val current = (prefs[Keys.IGNORED_DUPLICATE_PAIRS] ?: emptySet()).toMutableSet()
            current.add(pairKey)
            prefs[Keys.IGNORED_DUPLICATE_PAIRS] = current
        }
    }

    suspend fun clearIgnoredDuplicatePairs() {
        context.userPrefsDataStore.edit { it.remove(Keys.IGNORED_DUPLICATE_PAIRS) }
    }

    private fun decodeWordMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val json = org.json.JSONObject(raw)
            val result = LinkedHashMap<String, String>(json.length())
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = json.optString(key, "").trim()
                if (key.isNotBlank() && value.isNotBlank()) {
                    result[key] = value
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun encodeWordMap(map: Map<String, String>): String {
        val json = org.json.JSONObject()
        for ((k, v) in map) {
            json.put(k, v)
        }
        return json.toString()
    }
}
