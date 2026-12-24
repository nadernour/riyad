package com.nad.riyadalsalheen.ui.screens

import android.content.res.Resources
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nad.riyadalsalheen.R
import com.nad.riyadalsalheen.data.simplify
import com.nad.riyadalsalheen.model.Book
import com.nad.riyadalsalheen.model.Chapter
import com.nad.riyadalsalheen.model.Page
import com.nad.riyadalsalheen.model.arabic
import com.nad.riyadalsalheen.ui.components.ListNote
import com.nad.riyadalsalheen.ui.components.fillAboveKeyboard
import com.nad.riyadalsalheen.ui.components.paddingClearOfNavigationBar
import com.nad.riyadalsalheen.ui.components.LoadingContent
import com.nad.riyadalsalheen.ui.components.MAX_TEXT_WIDTH
import com.nad.riyadalsalheen.ui.components.SearchField
import com.nad.riyadalsalheen.ui.components.TitleBar

/** The books, one of them open on its chapters: at first the reader's, with its chapter in view. */
@Composable
fun ChaptersScreen(
    books: List<Book>,
    chapters: List<Chapter>,
    currentPage: Page?,
    onNavigateToChapter: (Int) -> Unit,
    onBackPressed: () -> Unit,
) {
    if (currentPage == null) {
        return LoadingContent()
    }

    val chaptersOf = remember(chapters) { chapters.groupBy { it.bookId } }
    var openBook by rememberSaveable { mutableIntStateOf(currentPage.book.id) }
    var filter by rememberSaveable { mutableStateOf("") }
    val wanted = simplify(filter)
    val listState = rememberLazyListState(
        // its place among the rows, with two rows before it in view
        initialFirstVisibleItemIndex = (books.indexOf(currentPage.book) + 1 +
                chaptersOf[currentPage.book.id].orEmpty().indexOf(currentPage.chapter) - 2).coerceAtLeast(0)
    )

    @Composable
    fun chapterRow(chapter: Chapter) = ListRow(
        title = chapter.title,
        isCurrent = chapter.id == currentPage.chapter.id,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier
            .clickable { onNavigateToChapter(chapter.id) }
            .padding(start = 20.dp)
    )

    Scaffold(
        topBar = { TitleBar(stringResource(R.string.common_chapters), onBackPressed) }
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize().fillAboveKeyboard(paddingValues),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SearchField(
                text = filter,
                hint = stringResource(R.string.chapters_find),
                onChange = { filter = it },
                modifier = Modifier.widthIn(max = MAX_TEXT_WIDTH).padding(horizontal = 16.dp, vertical = 4.dp)
            )
            val padding = paddingClearOfNavigationBar(paddingValues)
            if (wanted.isEmpty()) {
                LazyColumn(Modifier.fillMaxSize(), listState, padding, horizontalAlignment = Alignment.CenterHorizontally) {
                    books.forEach { book ->
                        val isOpen = book.id == openBook
                        val inBook = chaptersOf[book.id].orEmpty()
                        item(key = "book ${book.id}") {
                            BookRow(book, inBook.size, isOpen, book.id == currentPage.book.id) {
                                openBook = if (isOpen) 0 else book.id
                            }
                        }
                        if (isOpen) items(inBook, key = { it.id }) { chapterRow(it) }
                    }
                }
            } else {
                val found = remember(wanted) { chapters.filter { wanted in simplify(it.title) } }
                LazyColumn(
                    Modifier.fillMaxSize(), remember(wanted) { LazyListState() }, padding,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item {
                        ListNote(if (found.isEmpty()) stringResource(R.string.common_no_results) else chapterCount(LocalResources.current, found.size))
                    }
                    items(found, key = { it.id }) { chapterRow(it) }
                }
            }
        }
    }
}

@Composable
private fun BookRow(book: Book, chapters: Int, isOpen: Boolean, isCurrent: Boolean, onClick: () -> Unit) {
    val state = stringResource(if (isOpen) R.string.common_open else R.string.common_closed)
    ListRow(
        title = book.title,
        isCurrent = isCurrent,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { stateDescription = state }
    ) {
        Text(
            text = chapterCount(LocalResources.current, chapters),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Icon(
            imageVector = ImageVector.vectorResource(
                if (isOpen) R.drawable.ic_expand_less_24 else R.drawable.ic_expand_more_24
            ),
            contentDescription = null,
            modifier = Modifier.padding(start = 8.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ListRow(
    title: String,
    isCurrent: Boolean,
    style: TextStyle,
    modifier: Modifier,
    end: @Composable () -> Unit = {}
) = Column(Modifier.widthIn(max = MAX_TEXT_WIDTH)) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(modifier)
            .semantics { if (isCurrent) selected = true }
            .heightIn(min = 52.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            style = style,
            fontWeight = if (isCurrent) FontWeight.Bold else null,
            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
        end()
    }
    HorizontalDivider()
}

/** Not a plurals resource: that counts by the rules of the phone's language, which may not be Arabic. */
fun chapterCount(resources: Resources, n: Int): String = when {
    n == 1 -> resources.getString(R.string.chapters_one)
    n == 2 -> resources.getString(R.string.chapters_two)
    n % 100 in 3..10 -> resources.getString(R.string.chapters_few, n.arabic())
    n % 100 > 10 -> resources.getString(R.string.chapters_many, n.arabic())
    else -> resources.getString(R.string.chapters_hundreds, n.arabic())
}
