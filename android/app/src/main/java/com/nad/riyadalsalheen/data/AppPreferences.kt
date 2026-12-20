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
import com.nad.riyadalsalheen.model.PageKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

const val DEFAULT_FONT_SIZE = 24f

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class AppPreferences(private val context: Context) {
    companion object {
        val SYSTEM_THEME = booleanPreferencesKey("SYSTEM_THEME")
        val FONT_SIZE = floatPreferencesKey("font_size")
        val BOOKMARKS = stringPreferencesKey("bookmarks")
        val READING_PROGRESS = stringPreferencesKey("reading_progress")
        val APP_VERSION = longPreferencesKey("app_version")
    }

    // Save dark theme preference
    // Save theme mode preference
    suspend fun saveSystemTheme(systemTheme: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[SYSTEM_THEME] = systemTheme
        }
    }

    // Get theme mode preference
    val systemTheme: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[SYSTEM_THEME] ?: true
        }

    // Save font size
    suspend fun saveFontSize(size: Float) {
        context.dataStore.edit { preferences ->
            preferences[FONT_SIZE] = size
        }
    }

    // Get font size
    val fontSize: Flow<Float> = context.dataStore.data
        .map { preferences ->
            preferences[FONT_SIZE] ?: DEFAULT_FONT_SIZE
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
    suspend fun initialize(appVersion: Long, hadithV1ToV2: (Int) -> Int?) {
        context.dataStore.edit { preferences ->
            val from = preferences[APP_VERSION] ?: 0
            if (from < 20000) fromV1(preferences, hadithV1ToV2)
            preferences[APP_VERSION] = appVersion
        }
    }

    /**
     * v1 saved hadith by its own ids, the last one read as a number. Maps them to the book's
     * numbers with [hadithV1ToV2] (null: no such hadith, dropped) and saves the last one as its page key.
     */
    private fun fromV1(preferences: MutablePreferences, hadithV1ToV2: (Int) -> Int?) {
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
