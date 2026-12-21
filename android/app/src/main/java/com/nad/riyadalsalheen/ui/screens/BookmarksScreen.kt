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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nad.riyadalsalheen.R
import com.nad.riyadalsalheen.model.PageSummary
import com.nad.riyadalsalheen.model.arabic
import com.nad.riyadalsalheen.ui.viewmodel.MainViewModel

@Composable
fun BookmarksScreen(
    viewModel: MainViewModel,
    onPageSelected: (String) -> Unit,
    onBackPressed: () -> Unit
)
{
    BookmarksScreenContent(
        bookmarks = viewModel.bookmarks.value,
        onPageSelected = onPageSelected,
        onRemoveBookmark = { key ->
            viewModel.toggleBookmark(key)
        },
        onClearAll = viewModel::clearBookmarks,
        onBackPressed = onBackPressed
    )
}

@Composable
fun BookmarksScreenContent(
    bookmarks: List<PageSummary>,
    onPageSelected: (String) -> Unit = {},
    onRemoveBookmark: (String) -> Unit = {},
    onClearAll: () -> Unit = {},
    onBackPressed: () -> Unit = {}
)
{
    Scaffold(
        topBar = {
            TopAppBar(
                expandedHeight = 80.dp,
                title = {
                    Text(
                        text = stringResource(R.string.common_bookmarks),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            imageVector = ImageVector.vectorResource(id = R.drawable.ic_arrow_back_24),
                            contentDescription = stringResource(R.string.common_back)
                        )
                    }
                },
                actions = {
                    if (bookmarks.isNotEmpty()) {
                        var showClearDialog by remember { mutableStateOf(false) }

                        IconButton(onClick = { showClearDialog = true }) {
                            Icon(
                                imageVector = ImageVector.vectorResource(id = R.drawable.ic_delete_sweep_24),
                                contentDescription = stringResource(R.string.common_clear_all)
                            )
                        }

                        if (showClearDialog) {
                            AlertDialog(
                                onDismissRequest = { showClearDialog = false },
                                title = { Text(stringResource(R.string.common_clear_all_bookmarks), style = MaterialTheme.typography.titleLarge) },
                                text = { Text(stringResource(R.string.bookmarks_clear_all_are_you_sure), style = MaterialTheme.typography.bodyMedium) },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            onClearAll()
                                            showClearDialog = false
                                        }
                                    ) {
                                        Text(stringResource(R.string.common_clear), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showClearDialog = false }) {
                                        Text(stringResource(R.string.common_cancel), style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            )
                        }
                    }
                }
            )
        }
    )
    { paddingValues ->
        if (bookmarks.isEmpty()) {
            // Empty state
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(32.dp)
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(id = R.drawable.ic_bookmark_24),
                        contentDescription = null,
                        modifier = Modifier.size(80.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.bookmarks_no_bookmarked_hadiths),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.bookmarks_tap_icon_to_add_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = bookmarks,
                    key = { it.key }
                ) { page ->
                    BookmarkItem(
                        page = page,
                        onItemClick = { onPageSelected(page.key) },
                        onRemoveBookmark = { onRemoveBookmark(page.key) }
                    )
                }
            }
        }
    }
}

@Composable
fun BookmarkItem(
    page: PageSummary,
    onItemClick: () -> Unit,
    onRemoveBookmark: () -> Unit
) {
    var showRemoveDialog by remember { mutableStateOf(false) }

    Card(
        onClick = onItemClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = page.hadithId?.let { stringResource(R.string.common_hadith_number, it.arabic()) } ?: stringResource(R.string.common_chapter_intro),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = page.text,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 22.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = { showRemoveDialog = true },
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(id = R.drawable.ic_bookmark_remove_24),
                    contentDescription = stringResource(R.string.common_remove_from_bookmarks),
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                )
            }
        }
    }

    if (showRemoveDialog) {
        AlertDialog(
            onDismissRequest = { showRemoveDialog = false },
            title = { Text(stringResource(R.string.common_remove_from_bookmarks), style = MaterialTheme.typography.titleLarge) },
            text = { Text(stringResource(R.string.bookmarks_remove_this_hadith_question), style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveBookmark()
                        showRemoveDialog = false
                    }
                ) {
                    Text(stringResource(R.string.common_remove), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveDialog = false }) {
                    Text(stringResource(R.string.common_cancel), style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }
}