package com.nad.riyadalsalheen.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nad.riyadalsalheen.R
import com.nad.riyadalsalheen.data.simplify
import com.nad.riyadalsalheen.model.arabic
import com.nad.riyadalsalheen.ui.components.BackBar
import com.nad.riyadalsalheen.ui.components.ListNote
import com.nad.riyadalsalheen.ui.components.fillAboveKeyboard
import com.nad.riyadalsalheen.ui.components.paddingClearOfNavigationBar
import com.nad.riyadalsalheen.ui.components.PageRow
import com.nad.riyadalsalheen.ui.components.SearchField
import com.nad.riyadalsalheen.ui.viewmodel.MIN_SEARCH_LENGTH
import com.nad.riyadalsalheen.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(
    viewModel: MainViewModel,
    onHadithSelected: (Int) -> Unit,
    onBackPressed: () -> Unit
) {
    val query = viewModel.searchQuery.value
    val results = viewModel.searchResults.value
    val focusRequester = remember { FocusRequester() }
    // The keyboard opens with the screen, not on coming back to its results
    var wasOpened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (wasOpened) return@LaunchedEffect
        delay(100)
        focusRequester.requestFocus()
        wasOpened = true
    }

    Scaffold(
        topBar = {
            BackBar(onBackPressed) {
                SearchField(
                    text = query,
                    hint = stringResource(R.string.search_type_word_or_hadith_number),
                    onChange = viewModel::searchHadiths,
                    modifier = Modifier.padding(end = 12.dp).focusRequester(focusRequester)
                )
            }
        }
    ) { paddingValues ->
        LazyColumn(
            // each search starts from its first result; coming back to one finds it where it was
            state = rememberSaveable(query, saver = LazyListState.Saver) { LazyListState() },
            modifier = Modifier.fillMaxSize().fillAboveKeyboard(paddingValues),
            contentPadding = paddingClearOfNavigationBar(paddingValues),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                ListNote(
                    when {
                        query.isBlank() -> stringResource(R.string.search_in_hadith_or_by_number)
                        isTooShort(query) -> stringResource(R.string.search_type_at_least_n_letters, MIN_SEARCH_LENGTH.arabic())
                        results.isNotEmpty() -> stringResource(R.string.common_results_count, results.size.arabic())
                        viewModel.isSearching.value -> ""
                        else -> stringResource(R.string.common_no_results)
                    }
                )
            }
            items(results, key = { it.id }) { hadith ->
                PageRow(
                    number = hadith.id,
                    title = hadith.title,
                    text = hadith.text.trim(),
                    onClick = { onHadithSelected(hadith.id) },
                    query = query
                )
            }
        }
    }
}

/**
 * Too few of the letters search compares (tashkeel and marks don't count). A number is never too
 * short, and a query with no Arabic letter finds nothing rather than asking for more.
 */
private fun isTooShort(query: String): Boolean {
    val trimmed = query.trim()
    if (trimmed.toIntOrNull() != null) return false
    return simplify(trimmed).ifEmpty { trimmed }.length < MIN_SEARCH_LENGTH
}
