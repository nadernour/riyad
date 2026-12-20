package com.nad.riyadalsalheen.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nad.riyadalsalheen.R
import com.nad.riyadalsalheen.model.HadithPage
import com.nad.riyadalsalheen.model.IntroPage
import com.nad.riyadalsalheen.model.Page
import com.nad.riyadalsalheen.ui.components.HideSystemBars
import com.nad.riyadalsalheen.ui.components.LoadingContent
import com.nad.riyadalsalheen.ui.components.commentaryText
import com.nad.riyadalsalheen.ui.components.introText
import com.nad.riyadalsalheen.ui.components.matnText
import com.nad.riyadalsalheen.ui.components.narratorsText
import com.nad.riyadalsalheen.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

fun sharePage(context: Context, page: Page) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, page.title)
        putExtra(Intent.EXTRA_TEXT, page.shareText)
    }

    // Use the Android Sharesheet
    context.startActivity(Intent.createChooser(intent, "Share"))
}

data class HadithDetailUiState(
    val initPage: Int = 0,
    val pageCount: Int = 0,
    val fontSize: Float = 18f,
    val bookmarks: Set<String> = emptySet()
)

@Composable
fun HadithDetailScreen(
    initPage: Int,
    viewModel: MainViewModel,
    onOpenDrawer: () -> Unit,
	onNavigateToSearch: () -> Unit,
) {
    val uiState = HadithDetailUiState(
        initPage = initPage,
        pageCount = viewModel.pages.size,
        fontSize = viewModel.fontSize.floatValue,
        bookmarks = viewModel.bookmarks.value.map { it.key }.toSet()
    )

    HadithDetailContent(
        uiState = uiState,
        getPage = { viewModel.cachedPages[it] },
        onOpenDrawer = onOpenDrawer,
        loadAndGetPage = { viewModel.loadAndGetPage(it) },
        onToggleBookmark = { viewModel.toggleBookmark(it) },
		onNavigateToSearch = onNavigateToSearch
    )
}

@Composable
fun HadithDetailContent(
    uiState : HadithDetailUiState,
    getPage: (Int) -> Page?,
    loadAndGetPage: (Int) -> Page?,
    onOpenDrawer: () -> Unit = {},
    onNavigateToSearch: () -> Unit = {},
    onToggleBookmark: (String) -> Unit = {}
) {
    // Pager state for swipe navigation
    val pagerState = rememberPagerState(
        initialPage = uiState.initPage,
        pageCount = { uiState.pageCount }
    )

    val currentPage = loadAndGetPage(pagerState.currentPage) ?: return LoadingContent()

    val context = LocalContext.current

    val isBookmarked = currentPage.key in uiState.bookmarks
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // FullScreen
    var isFullScreen by remember { mutableStateOf(false) }
    if (isFullScreen) {
        HideSystemBars()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AnimatedVisibility(
                visible = !isFullScreen,
                enter = slideInVertically(initialOffsetY = { -it }),
                exit = slideOutVertically(targetOffsetY = { -it })
            ) {
                TopAppBarContent(
                    currentPage = currentPage,
                    isBookmarked = isBookmarked,
                    onMenuClick = onOpenDrawer,
                    onSearchClick = onNavigateToSearch,
                    onBookmarkClick = {
                        onToggleBookmark(currentPage.key)
                        coroutineScope.launch {
                            val message =
                                if (isBookmarked) "تم إزالة ${currentPage.kind} من المفضلة" else "تم إضافة ${currentPage.kind} إلى المفضلة"
                            snackbarHostState.showSnackbar(message)
                        }
                    },
                    onShareClick = { sharePage(context, currentPage) }
                )
            }
        }
    ) { paddingValues ->
        val animatedPadding by animateDpAsState(
            targetValue = if (isFullScreen) 0.dp else paddingValues.calculateTopPadding(),
            label = "contentPaddingAnim"
        )

        val scrollStates = remember { mutableStateMapOf<Int, ScrollState>() }
        val flingBehavior = ScrollableDefaults.flingBehavior()

        Box(modifier = Modifier
            .fillMaxSize()
            .padding(
                top = animatedPadding,
                start = paddingValues.calculateStartPadding(LocalLayoutDirection.current),
                end = paddingValues.calculateEndPadding(LocalLayoutDirection.current),
                bottom = 0.dp
            )) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize(),
                beyondViewportPageCount = 1
            ) { page ->
                // Show current hadith content or placeholder while loading
                HadithPageContent(
                    currentPage = getPage(page),
                    fontSize = uiState.fontSize,
                    scrollState = scrollStates.getOrPut(page) { ScrollState(0) }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = null,
                        indication = null, // No ripple for the background tap
                        onClick = { isFullScreen = !isFullScreen }
                    )
                    .pointerInput(Unit) {
                        var velocity = Velocity.Zero
                        var initialPage = pagerState.currentPage
                        detectDragGestures(
                            onDragStart = {
                                velocity = Velocity.Zero
                                initialPage = pagerState.currentPage
                            },
                            onDrag = { change, dragAmount ->
                                change.consume() // We consume the touch
                                val deltaTime =
                                    (change.uptimeMillis - change.previousUptimeMillis).coerceAtLeast(
                                        1L
                                    )
                                val drag = dragAmount * 1000f / deltaTime.toFloat()
                                velocity = Velocity(drag.x, drag.y)
                                val (dx, dy) = dragAmount

                                // Determine intention (Locking logic)
                                val isHorizontalDrag = kotlin.math.abs(dx) > kotlin.math.abs(dy)

                                if (isHorizontalDrag) {
                                    pagerState.dispatchRawDelta(dx)
                                } else if(kotlin.math.abs(pagerState.currentPageOffsetFraction) < .1){
                                    scrollStates[pagerState.currentPage]?.dispatchRawDelta(-dy)
                                }
                            },
                            onDragEnd = {

                                // making sure we don't use offset fraction if the page already changed
                                val targetPage = when {
                                    pagerState.currentPageOffsetFraction > 0.3f &&
                                            initialPage == pagerState.currentPage -> pagerState.currentPage + 1
                                    pagerState.currentPageOffsetFraction < -0.3f &&
                                            initialPage == pagerState.currentPage-> pagerState.currentPage - 1
                                    velocity.x > 2000 && pagerState.currentPageOffsetFraction > 0.1f -> pagerState.currentPage + 1  // Fast swipe right
                                    velocity.x < -2000 && pagerState.currentPageOffsetFraction < -0.1f -> pagerState.currentPage - 1 // Fast swipe left
                                    else -> pagerState.currentPage
                                }

                                // make sure we fling only with a higher velocity in vertical axis
                                // and a page is mostly visible
                                if (kotlin.math.abs(velocity.y) > kotlin.math.abs(velocity.x) &&
                                    kotlin.math.abs(pagerState.currentPageOffsetFraction) < .1) {
                                    
                                    val currentPage = pagerState.currentPage
                                    coroutineScope.launch {
                                        scrollStates[currentPage]?.scroll {
                                            with(flingBehavior) {
                                                performFling(-velocity.y)
                                            }
                                        }
                                    }
                                }

                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(
                                        targetPage.coerceIn(
                                            0,
                                            pagerState.pageCount - 1
                                        )
                                    )
                                }
                            },
                            onDragCancel = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage)
                                }
                            }
                        )
                    }
            )
        }
    }
}

@Composable
fun TopAppBarContent(
    currentPage: Page,
    isBookmarked: Boolean,
    onMenuClick: () -> Unit,
    onSearchClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onShareClick: () -> Unit
) {
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = onMenuClick) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_menu_24),
                    contentDescription = "القائمة",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        title = {
            Text(
                text = currentPage.book.title,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1
            )
        },
        actions = {
            IconButton(onClick = onBookmarkClick) {
                Icon(
                    imageVector = ImageVector.vectorResource(
                        if (isBookmarked) R.drawable.ic_bookmark_filled_24
                        else R.drawable.ic_bookmark_24
                    ),
                    contentDescription = "المفضلة",
                    tint = if (isBookmarked)
                        MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onShareClick) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_share_24),
                    contentDescription = "Share",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            IconButton(onClick = onSearchClick) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_search_24),
                    contentDescription = "Search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
        )
    )
}

@Composable
fun HadithPageContent(
    currentPage: Page?,
    fontSize: Float,
    scrollState: ScrollState
) {
    if(currentPage == null) {
        return LoadingContent()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(scrollState)
    ) {
        // Page header: the chapter and the hadith's number, then its title
        Column(
            modifier = Modifier
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween, // Pushes items to edges
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = currentPage.subtitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )

                Text(
                    text = currentPage.numberLine,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = currentPage.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )

        }

        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceBright),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // The book's own text in 1.8 line height, the commentary in 1.6 (AppTest.hadithTextIn)
                Text(
                    text = when (currentPage) {
                        is HadithPage -> matnText(currentPage.matn)
                        is IntroPage -> introText(currentPage.pieces)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = fontSize.sp,
                    lineHeight = (fontSize * 1.8f).sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyLarge
                )

                if (currentPage is HadithPage) {
                    val commentary = commentaryText(currentPage)
                    if (commentary.isNotEmpty()) {
                        CommentarySection(commentary, fontSize)
                    }
                    if (currentPage.narrators.isNotEmpty()) {
                        CommentarySection(narratorsText(currentPage), fontSize)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun CommentarySection(text: AnnotatedString, fontSize: Float) {
    Spacer(modifier = Modifier.height(16.dp))
    HorizontalDivider()
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        fontSize = fontSize.sp,
        lineHeight = (fontSize * 1.6f).sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium
    )
}
