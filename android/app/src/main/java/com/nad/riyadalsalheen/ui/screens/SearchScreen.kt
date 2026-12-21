package com.nad.riyadalsalheen.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nad.riyadalsalheen.R
import com.nad.riyadalsalheen.model.Hadith
import com.nad.riyadalsalheen.model.arabic
import com.nad.riyadalsalheen.data.simplify
import com.nad.riyadalsalheen.data.simplifyMapped
import com.nad.riyadalsalheen.data.isMark
import com.nad.riyadalsalheen.ui.viewmodel.MIN_SEARCH_LENGTH
import com.nad.riyadalsalheen.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay

private const val SNIPPET_LENGTH = 200

@Composable
fun SearchScreen(
    viewModel: MainViewModel,
    onHadithSelected: (Int) -> Unit,
    onBackPressed: () -> Unit
) {

    SearchScreenContent(
        searchQuery = viewModel.searchQuery.value,
        searchResults = viewModel.searchResults.value,
        isSearching = viewModel.isSearching.value,
        onSearch = { query ->
            viewModel.searchHadiths(query)
        },
        onHadithSelected = onHadithSelected,
        onBackPressed = onBackPressed,
    )
}

@Composable
fun SearchScreenContent(
    searchQuery: String,
    searchResults: List<Hadith> = emptyList(),
    isSearching: Boolean = false,
    onSearch: (String) -> Unit = {},
    onHadithSelected: (Int) -> Unit = {},
    onBackPressed: () -> Unit = {}
) {
    val focusRequester = remember { FocusRequester() }
    val textFieldValueState = remember {
        mutableStateOf(TextFieldValue(text = searchQuery, selection = TextRange(searchQuery.length)))
    }

    LaunchedEffect(Unit) {
        delay(100)
        focusRequester.requestFocus()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    OutlinedTextField(
                        value = textFieldValueState.value,
                        keyboardOptions = KeyboardOptions(hintLocales = LocaleList("ar")),
                        onValueChange = { newTextFieldValueState ->
                            textFieldValueState.value = newTextFieldValueState
                            if(newTextFieldValueState.text != searchQuery) {
                                onSearch(newTextFieldValueState.text)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_type_word_or_hadith_number),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.ic_search_24),
                                contentDescription = stringResource(R.string.common_search),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            when {
                                isSearching -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                                searchQuery.isNotEmpty() -> {
                                    IconButton(
                                        onClick = {
                                            onSearch("")
                                        }
                                    ) {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.ic_clear_24),
                                            contentDescription = stringResource(R.string.common_clear)
                                        )
                                    }
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        textStyle = MaterialTheme.typography.bodyLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_arrow_back_24),
                            contentDescription = stringResource(R.string.common_back)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column (
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (searchQuery.isNotEmpty() && searchLength(searchQuery) < MIN_SEARCH_LENGTH) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_info_24),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.search_type_at_least_n_letters, MIN_SEARCH_LENGTH.arabic()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            when {
                searchQuery.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.ic_search_24),
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.search_in_riyad),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.search_in_hadith_or_by_number),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                searchResults.isEmpty() && searchLength(searchQuery) >= MIN_SEARCH_LENGTH && !isSearching -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = ImageVector.vectorResource(id = R.drawable.ic_search_off_24),
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.common_no_results),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.search_try_other_words),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }

                else -> {
                    Column {
                        if (searchResults.isNotEmpty()) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.common_results_count, searchResults.size.arabic()),
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(searchResults) { hadith ->
                                SearchResultItem(
                                    hadith = hadith,
                                    searchQuery = searchQuery,
                                    onClick = { onHadithSelected(hadith.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchResultItem(
    hadith: Hadith,
    searchQuery: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.common_hadith_number, hadith.id.arabic()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (hadith.title.isNotBlank()) {
                    Text(
                        text = hadith.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val isSearchingById = searchQuery.trim().toIntOrNull() == hadith.id
            // the text as written; the query is found in it through simplify
            val fullText = hadith.text
            val needle = simplify(searchQuery)
            var matchStart = -1
            var matchEnd = -1
            if (!isSearchingById && needle.isNotEmpty()) {
                val (simplified, from) = simplifyMapped(fullText)
                val i = simplified.indexOf(needle)
                if (i != -1) {
                    matchStart = from[i]
                    matchEnd = from[i + needle.length - 1] + 1
                    while (matchEnd < fullText.length && isMark(fullText[matchEnd])) matchEnd++   // the last letter's marks
                }
            }
            var startIndex = if (matchStart == -1) 0 else (matchStart - SNIPPET_LENGTH / 2).coerceAtLeast(0)
            var endIndex = (startIndex + SNIPPET_LENGTH).coerceAtMost(fullText.length)
            // never part a letter from its marks
            while (startIndex > 0 && isMark(fullText[startIndex])) startIndex--
            while (endIndex < fullText.length && isMark(fullText[endIndex])) endIndex++
            val startEllipses = if (startIndex == 0) "" else "..."
            val endEllipses = if (endIndex == fullText.length) "" else "..."

            val annotatedText = buildAnnotatedString {
                append(startEllipses + fullText.substring(startIndex, endIndex) + endEllipses)
                if (matchStart != -1) {
                    addStyle(
                        style = SpanStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            background = MaterialTheme.colorScheme.primaryContainer,
                            fontWeight = FontWeight.Bold
                        ),
                        start = startEllipses.length + matchStart - startIndex,
                        end = startEllipses.length + matchEnd.coerceAtMost(endIndex) - startIndex
                    )
                }
            }

            Text(
                text = annotatedText,
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 22.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
/**
 * A number's digits, or else the letters search compares (tashkeel and marks don't count); a query
 * with no Arabic letter at all counts as typed, so it finds nothing rather than asking for more.
 */
private fun searchLength(query: String): Int {
    val trimmed = query.trim()
    val simplified = simplify(trimmed)
    return if (trimmed.toIntOrNull() != null || simplified.isEmpty()) trimmed.length else simplified.length
}
