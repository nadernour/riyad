package com.nad.riyadalsalheen.ui.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import com.nad.riyadalsalheen.R
import com.nad.riyadalsalheen.model.PageSummary
import com.nad.riyadalsalheen.ui.components.ListNote
import com.nad.riyadalsalheen.ui.components.PageRow
import com.nad.riyadalsalheen.ui.components.TitleBar
import com.nad.riyadalsalheen.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@Composable
fun BookmarksScreen(
    viewModel: MainViewModel,
    onPageSelected: (String) -> Unit,
    onBackPressed: () -> Unit
) {
    val bookmarks = viewModel.bookmarks.value
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var askToClear by remember { mutableStateOf(false) }
    val undo = stringResource(R.string.common_undo)
    val removedHadith = stringResource(R.string.common_removed_from_bookmarks, stringResource(R.string.common_the_hadith))
    val removedIntro = stringResource(R.string.common_removed_from_bookmarks, stringResource(R.string.common_chapter_intro))

    fun remove(page: PageSummary, place: Int) {
        viewModel.toggleBookmark(page.key)
        snackbar.currentSnackbarData?.dismiss()
        scope.launch {
            val answer = snackbar.showSnackbar(
                if (page.hadithId != null) removedHadith else removedIntro, undo, duration = SnackbarDuration.Long
            )
            if (answer == SnackbarResult.ActionPerformed) viewModel.restoreBookmark(page.key, place)
        }
    }

    Scaffold(
        topBar = {
            TitleBar(stringResource(R.string.common_bookmarks), onBackPressed) {
                if (bookmarks.isNotEmpty()) {
                    IconButton(onClick = { askToClear = true }) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_delete_sweep_24),
                            contentDescription = stringResource(R.string.common_clear_all)
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(paddingValues),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (bookmarks.isEmpty()) {
                item { ListNote(stringResource(R.string.bookmarks_none_yet)) }
            }
            itemsIndexed(bookmarks, key = { _, page -> page.key }) { place, page ->
                PageRow(
                    number = page.hadithId,
                    title = page.title,
                    text = page.text,
                    onClick = { onPageSelected(page.key) },
                    modifier = Modifier.animateItem()
                ) {
                    IconButton(onClick = { remove(page, place) }) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_clear_24),
                            contentDescription = stringResource(R.string.common_remove_from_bookmarks),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (askToClear) {
        AlertDialog(
            onDismissRequest = { askToClear = false },
            title = { Text(stringResource(R.string.common_clear_all_bookmarks), style = MaterialTheme.typography.titleLarge) },
            text = { Text(stringResource(R.string.bookmarks_clear_all_are_you_sure), style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = {
                    askToClear = false
                    snackbar.currentSnackbarData?.dismiss()
                    viewModel.clearBookmarks()
                }) { Text(stringResource(R.string.common_clear)) }
            },
            dismissButton = {
                TextButton(onClick = { askToClear = false }) { Text(stringResource(R.string.common_cancel)) }
            }
        )
    }
}
