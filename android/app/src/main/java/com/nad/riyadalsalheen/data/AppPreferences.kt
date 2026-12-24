package com.nad.riyadalsalheen.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nad.riyadalsalheen.model.AppTheme
import com.nad.riyadalsalheen.model.PageKey
import com.nad.riyadalsalheen.model.Section
import com.nad.riyadalsalheen.model.TextSize
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class AppPreferences(private val context: Context) {
    companion object {
        val THEME = stringPreferencesKey("theme")
        val FONT_SIZE = floatPreferencesKey("font_size")
        val BOOKMARKS = stringPreferencesKey("bookmarks")
        val READING_PROGRESS = stringPreferencesKey("reading_progress")
        val APP_VERSION = longPreferencesKey("app_version")
    }

    suspend fun saveTheme(theme: AppTheme) {
        context.dataStore.edit { it[THEME] = theme.name }
    }

    /** The theme the reader chose; null until they do, when the app follows the phone. */
    val theme: Flow<AppTheme?> = context.dataStore.data
        .map { preferences -> AppTheme.entries.find { it.name == preferences[THEME] } }

    /** The sections open on every hadith. */
    val openSections: Flow<Set<Section>> = context.dataStore.data
        .map { preferences ->
            Section.entries.filter { preferences[sectionKey(it)] ?: it.startsOpen }.toSet()
        }

    suspend fun saveSectionOpen(section: Section, open: Boolean) {
        context.dataStore.edit { it[sectionKey(section)] = open }
    }

    private fun sectionKey(section: Section) = booleanPreferencesKey("section_open_${section.name}")

    // Save font size
    suspend fun saveFontSize(size: Float) {
        context.dataStore.edit { preferences ->
            preferences[FONT_SIZE] = size
        }
    }

    // Get font size
    val fontSize: Flow<Float> = context.dataStore.data
        .map { preferences ->
            (preferences[FONT_SIZE] ?: TextSize.DEFAULT).coerceIn(TextSize.MIN, TextSize.MAX)
        }

    /** A page's key (Page.kt): "87" for hadith 87, "c9" for chapter 9's introduction. */
    suspend fun toggleBookmark(key: String) {
        context.dataStore.edit { preferences ->
            // Get as comma-separated string and convert to list
            val bookmarksString = preferences[BOOKMARKS] ?: ""
            val currentBookmarks = if (bookmarksString.isEmpty()) {
                emptyList()
            } else {
                bookmarksString.split(",")
            }

            if(currentBookmarks.contains(key)) {
                // Remove the bookmark
                val updated = currentBookmarks - key
                preferences[BOOKMARKS] = updated.joinToString(",")
            } else {
                // Add at the start (most recent first)
                val updated = listOf(key) + currentBookmarks
                preferences[BOOKMARKS] = updated.joinToString(",")
            }
        }
    }

    suspend fun restoreBookmark(key: String, place: Int) {
        context.dataStore.edit { preferences ->
            val saved = preferences[BOOKMARKS].orEmpty().split(",").filter { it.isNotEmpty() && it != key }
            val at = place.coerceAtMost(saved.size)
            preferences[BOOKMARKS] = (saved.take(at) + key + saved.drop(at)).joinToString(",")
        }
    }

    suspend fun clearBookmarks() {
        context.dataStore.edit { it.remove(BOOKMARKS) }
    }

    // Get bookmarks
    val bookmarks: Flow<List<String>> = context.dataStore.data
        .map { preferences ->
            val bookmarksString = preferences[BOOKMARKS] ?: ""
            if (bookmarksString.isEmpty()) {
                emptyList()
            } else {
                bookmarksString.split(",")
            }
        }

    // Save the last page read, by its key
    suspend fun saveReadingProgress(key: String) {
        context.dataStore.edit { preferences ->
            preferences[READING_PROGRESS] = key
        }
    }

    // The last page read, by its key; null on a fresh install
    val readingProgress: Flow<String?> = context.dataStore.data
        .map { preferences -> preferences[READING_PROGRESS] }

    /**
     * Before anything reads the settings: brings settings saved by an older version of the app
     * ([APP_VERSION] missing: v1, or a fresh install) up to [appVersion], one step at a time.
     */
    suspend fun initialize(appVersion: Long, systemIsDark: Boolean, hadithV1ToV2: (Int) -> Int?) {
        context.dataStore.edit { preferences ->
            val from = preferences[APP_VERSION] ?: 0
            if (from < 20000) fromV1(preferences, systemIsDark, hadithV1ToV2)
            preferences[APP_VERSION] = appVersion
        }
    }

    /**
     * v1 saved hadith by its own ids, the last one read as a number. Maps them to the book's
     * numbers with [hadithV1ToV2] (null: no such hadith, dropped) and saves the last one as its page key.
     * Its theme was the phone's or the opposite of it: the opposite becomes the theme that shows now.
     */
    private fun fromV1(preferences: MutablePreferences, systemIsDark: Boolean, hadithV1ToV2: (Int) -> Int?) {
        val followsPhone = booleanPreferencesKey("SYSTEM_THEME")
        if (preferences[followsPhone] == false) {
            preferences[THEME] = (if (systemIsDark) AppTheme.LIGHT else AppTheme.DARK).name
        }
        preferences -= followsPhone
        // v1's number is under the same name: asMap reads it without casting it to text
        val lastRead = preferences.asMap()[READING_PROGRESS] as? Int
        if (lastRead != null) {
            preferences.remove(READING_PROGRESS)
            hadithV1ToV2(lastRead)?.let { preferences[READING_PROGRESS] = PageKey.hadith(it) }
        }
        preferences[BOOKMARKS]?.let { saved ->
            preferences[BOOKMARKS] = saved.split(",")
                .mapNotNull { it.trim().toIntOrNull()?.let(hadithV1ToV2) }
                .distinct()
                .joinToString(",") { PageKey.hadith(it) }
        }
    }

    // Clear all preferences
    suspend fun clearAll() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}
