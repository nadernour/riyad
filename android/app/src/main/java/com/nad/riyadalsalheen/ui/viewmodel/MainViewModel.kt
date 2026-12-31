package com.nad.riyadalsalheen.ui.viewmodel

import android.app.Application
import android.content.res.Configuration
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.pm.PackageInfoCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nad.riyadalsalheen.data.AppPreferences
import com.nad.riyadalsalheen.data.repository.BookRepository
import com.nad.riyadalsalheen.data.simplify
import com.nad.riyadalsalheen.model.AppTheme
import com.nad.riyadalsalheen.model.Book
import com.nad.riyadalsalheen.model.Chapter
import com.nad.riyadalsalheen.model.Hadith
import com.nad.riyadalsalheen.model.Page
import com.nad.riyadalsalheen.model.PageRef
import com.nad.riyadalsalheen.model.PageSummary
import com.nad.riyadalsalheen.model.Section
import com.nad.riyadalsalheen.model.TextSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val MIN_SEARCH_LENGTH = 3

/** How many pages either side of the current one are kept loaded. */
private const val CACHED_AROUND = 3

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = BookRepository(application)
    private val preferences = AppPreferences(application)
    val packageInfo = application.packageManager.getPackageInfo(application.packageName, 0)

    val books: List<Book> get() = repository.books
    val chapters: List<Chapter> get() = repository.chapters

    /** The reading order, and each page's place in it by its key. */
    var pages = emptyList<PageRef>()
    private var pageIndex = emptyMap<String, Int>()

    val cachedPages: MutableMap<Int, Page> = mutableMapOf()

    /** The page shown, as its place in [pages]. */
    var currentPage = 0

    /** Whether the reader has ever left the book's first page. If not, they get the swipe hint. */
    var hasChangedPage = false

    val searchResults = mutableStateOf(emptyList<Hadith>())
    val searchQuery = mutableStateOf("")
    /** Null until the reader chooses one: the app follows the phone. */
    val theme = mutableStateOf<AppTheme?>(null)
    val fontSize = mutableFloatStateOf(TextSize.DEFAULT)
    val openSections = mutableStateOf(emptySet<Section>())
    val bookmarks = mutableStateOf(emptyList<PageSummary>())

    val isInitialDataLoaded = mutableStateOf(false)
    val isSearching = mutableStateOf(false)
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            val systemIsDark = application.resources.configuration.uiMode and
                    Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
            preferences.initialize(
                PackageInfoCompat.getLongVersionCode(packageInfo), systemIsDark, repository::hadithV1ToV2
            )
            theme.value = preferences.theme.first()
            pages = repository.pages()
            pageIndex = pages.withIndex().associate { (i, page) -> page.key to i }

            fontSize.floatValue = preferences.fontSize.first()
            openSections.value = preferences.openSections.first()
            updateBookmarks()

            val savedPage = preferences.readingProgress.first()
            currentPage = savedPage?.let { pageIndex[it] } ?: 0
            hasChangedPage = savedPage != null   // a page is saved only once the reader changes page
            updateCachedPages()

            isInitialDataLoaded.value = true
        }
    }

    /** The place in [pages] of the page saved as [key], or null if no page has that key. */
    fun indexOf(key: String): Int? = pageIndex[key]

    fun keyAt(index: Int): String = pages[index].key

    private fun loadPage(index: Int): Page? {
        cachedPages[index]?.let { return it }
        val ref = pages.getOrNull(index) ?: return null
        val page = ref.hadithId?.let { repository.hadithPage(it) } ?: repository.introPage(ref.chapterId)
        page?.let { cachedPages[index] = it }
        return page
    }

    private fun updateCachedPages() {
        val current = currentPage
        cachedPages.keys.removeIf { kotlin.math.abs(it - current) > CACHED_AROUND }
        val range = (current - CACHED_AROUND).coerceAtLeast(0)..(current + CACHED_AROUND).coerceAtMost(pages.lastIndex)
        range.forEach { loadPage(it) }
    }

    fun getCurrentPage(): Page? = cachedPages[currentPage]

    fun loadAndGetPage(index: Int): Page? {
        if (currentPage != index) {
            currentPage = index
            hasChangedPage = true
            updateCachedPages()
            val key = keyAt(index)
            viewModelScope.launch {
                preferences.saveReadingProgress(key)
            }
        }
        return cachedPages[index]
    }

    /** The key of the chapter's first page: its introduction, or else its first hadith. */
    fun firstPageOfChapter(chapterId: Int): String? = pages.firstOrNull { it.chapterId == chapterId }?.key

    fun searchHadiths(query: String) {
        if (searchQuery.value == query) {
            return
        }

        searchQuery.value = query
        searchJob?.cancel()
        isSearching.value = false
        if (query.isBlank()) {
            searchResults.value = emptyList()
            return
        }

        searchJob = viewModelScope.launch {
            isSearching.value = true
            val trimmedQuery = query.trim()
            val hadithId = trimmedQuery.toIntOrNull()
            val simplified = simplify(trimmedQuery)

            searchResults.value = if (hadithId != null) {
                listOfNotNull(repository.getHadith(hadithId))
            } else if (simplified.length >= MIN_SEARCH_LENGTH) {
                withContext(Dispatchers.IO) { repository.searchHadiths(simplified) }
            } else {
                emptyList()
            }
            isSearching.value = false
        }
    }

    private suspend fun updateBookmarks() {
        bookmarks.value = repository.summaries(preferences.bookmarks.first())
    }

    fun toggleBookmark(key: String) {
        viewModelScope.launch {
            preferences.toggleBookmark(key)
            updateBookmarks()
        }
    }

    /** Put back a bookmark just removed, at its [place] in the list. */
    fun restoreBookmark(key: String, place: Int) {
        viewModelScope.launch {
            preferences.restoreBookmark(key, place)
            updateBookmarks()
        }
    }

    fun clearBookmarks() {
        viewModelScope.launch {
            preferences.clearBookmarks()
            updateBookmarks()
        }
    }

    fun chooseTheme(chosen: AppTheme) {
        theme.value = chosen
        viewModelScope.launch { preferences.saveTheme(chosen) }
    }

    fun toggleSection(section: Section) {
        val open = section !in openSections.value
        openSections.value = if (open) openSections.value + section else openSections.value - section
        viewModelScope.launch { preferences.saveSectionOpen(section, open) }
    }

    fun updateFontSize(size: Float) {
        viewModelScope.launch {
            fontSize.floatValue = size.coerceIn(TextSize.MIN, TextSize.MAX)
            preferences.saveFontSize(fontSize.floatValue)
        }
    }

    override fun onCleared() {
        super.onCleared()
        repository.close()
    }
}
