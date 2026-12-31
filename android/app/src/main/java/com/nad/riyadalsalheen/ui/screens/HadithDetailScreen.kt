package com.nad.riyadalsalheen.ui.screens

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nad.riyadalsalheen.R
import com.nad.riyadalsalheen.model.AppTheme
import com.nad.riyadalsalheen.model.HadithPage
import com.nad.riyadalsalheen.model.IntroPage
import com.nad.riyadalsalheen.model.Page
import com.nad.riyadalsalheen.model.Section
import com.nad.riyadalsalheen.model.TextSize
import com.nad.riyadalsalheen.model.arabic
import com.nad.riyadalsalheen.ui.components.LoadingContent
import com.nad.riyadalsalheen.ui.components.MAX_TEXT_WIDTH
import com.nad.riyadalsalheen.ui.components.SectionLine
import com.nad.riyadalsalheen.ui.components.SwipeHint
import com.nad.riyadalsalheen.ui.components.AppearancePanel
import com.nad.riyadalsalheen.ui.components.benefitLines
import com.nad.riyadalsalheen.ui.components.headingText
import com.nad.riyadalsalheen.ui.components.introText
import com.nad.riyadalsalheen.ui.components.keepScreenOnWhileReading
import com.nad.riyadalsalheen.ui.components.matnText
import com.nad.riyadalsalheen.ui.components.meaningLines
import com.nad.riyadalsalheen.ui.components.narratorLines
import com.nad.riyadalsalheen.ui.theme.NotoNaskhFontFamily
import com.nad.riyadalsalheen.ui.viewmodel.MainViewModel
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

fun sharePage(context: Context, page: Page) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, page.title)
        putExtra(Intent.EXTRA_TEXT, page.shareText)
    }

    // Use the Android Sharesheet
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.common_share)))
}

data class HadithDetailUiState(
    val initPage: Int = 0,
    val pageCount: Int = 0,
    val fontSize: Float = TextSize.DEFAULT,
    val openSections: Set<Section> = emptySet(),
    val bookmarks: Set<String> = emptySet()
)

@Composable
fun HadithDetailScreen(
    initPage: Int,
    viewModel: MainViewModel,
    theme: AppTheme,
    onOpenDrawer: () -> Unit,
    onOpenChapters: () -> Unit,
    onNavigateToSearch: () -> Unit,
) {
    var showAppearancePanel by remember { mutableStateOf(false) }
    val uiState = HadithDetailUiState(
        initPage = initPage,
        pageCount = viewModel.pages.size,
        fontSize = viewModel.fontSize.floatValue,
        openSections = viewModel.openSections.value,
        bookmarks = viewModel.bookmarks.value.map { it.key }.toSet()
    )

    HadithDetailContent(
        uiState = uiState,
        getPage = { viewModel.cachedPages[it] },
        onOpenDrawer = onOpenDrawer,
        loadAndGetPage = { viewModel.loadAndGetPage(it) },
        onToggleBookmark = { viewModel.toggleBookmark(it) },
        onToggleSection = { viewModel.toggleSection(it) },
        needsSwipeHint = { !viewModel.hasChangedPage },
        onOpenAppearancePanel = { showAppearancePanel = true },
        onOpenChapters = onOpenChapters,
        onNavigateToSearch = onNavigateToSearch
    )

    if (showAppearancePanel) {
        AppearancePanel(
            fontSize = viewModel.fontSize.floatValue,
            theme = theme,
            onFontSize = { viewModel.updateFontSize(it) },
            onTheme = { viewModel.chooseTheme(it) },
            onDismiss = { showAppearancePanel = false }
        )
    }
}

@Composable
fun HadithDetailContent(
    uiState : HadithDetailUiState,
    getPage: (Int) -> Page?,
    loadAndGetPage: (Int) -> Page?,
    onOpenDrawer: () -> Unit = {},
    onOpenChapters: () -> Unit = {},
    onNavigateToSearch: () -> Unit = {},
    onOpenAppearancePanel: () -> Unit = {},
    onToggleBookmark: (String) -> Unit = {},
    onToggleSection: (Section) -> Unit = {},
    needsSwipeHint: () -> Boolean = { false }
) {
    // Pager state for swipe navigation
    val pagerState = rememberPagerState(
        initialPage = uiState.initPage,
        pageCount = { uiState.pageCount }
    )

    val currentPage = loadAndGetPage(pagerState.currentPage) ?: return LoadingContent()

    val context = LocalContext.current

    val isBookmarked = currentPage.key in uiState.bookmarks
    val bookmarkMessage = stringResource(
        if (isBookmarked) R.string.common_removed_from_bookmarks else R.string.common_added_to_bookmarks,
        stringResource(if (currentPage is HadithPage) R.string.common_the_hadith else R.string.common_chapter_intro)
    )
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val scrollStates = remember { mutableStateMapOf<Int, ScrollState>() }

    // How far the top bar has moved up, 0 or less: it follows the finger as the text does.
    var barOffset by remember { mutableFloatStateOf(0f) }
    suspend fun showBar() = animate(barOffset, 0f) { value, _ -> barOffset = value }
    LaunchedEffect(pagerState.currentPage) {
        showBar()
        // The page leaves room for the bar at its top: empty if a page made shorter, as by closing
        // a section, is scrolled less than the bar has moved.
        snapshotFlow { (scrollStates[pagerState.currentPage]?.value ?: 0) + 1 < -barOffset }
            .collect { hasGap -> if (hasGap) showBar() }
    }

    var showChapterPanel by remember { mutableStateOf(false) }
    BackHandler(showChapterPanel) { showChapterPanel = false }

    Scaffold(
        modifier = Modifier.keepScreenOnWhileReading(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBarContent(
                currentPage = currentPage,
                isBookmarked = isBookmarked,
                isChapterPanelShown = showChapterPanel,
                verticalOffset = { barOffset },
                onMenuClick = onOpenDrawer,
                onChapterClick = {
                    coroutineScope.launch { showBar() }   // the panel hangs from it
                    showChapterPanel = !showChapterPanel
                },
                onTextClick = {
                    showChapterPanel = false
                    onOpenAppearancePanel()
                },
                onSearchClick = onNavigateToSearch,
                onBookmarkClick = {
                    onToggleBookmark(currentPage.key)
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(bookmarkMessage)
                    }
                }
            )
        }
    ) { paddingValues ->
        val statusBarHeight = TopAppBarDefaults.windowInsets.asPaddingValues().calculateTopPadding()
        val topBarHeight = paddingValues.calculateTopPadding() - statusBarHeight
        val topBarHeightPx by rememberUpdatedState(with(LocalDensity.current) { topBarHeight.toPx() })
        // Scrolls a page, and moves the bar as far as the page really went. Returns that distance.
        fun scrollPage(page: Int, pixels: Float): Float {
            val scrolled = scrollStates[page]?.dispatchRawDelta(pixels) ?: 0f
            if (page == pagerState.currentPage) {   // not a page left while it still glides
                barOffset = (barOffset - scrolled).coerceIn(-topBarHeightPx, 0f)
            }
            return scrolled
        }
        val isBarHidden by remember { derivedStateOf { barOffset < -topBarHeightPx / 2 } }
        BackHandler(isBarHidden) { coroutineScope.launch { showBar() } }

        KeepPlace(scrollStates.getOrPut(pagerState.currentPage) { ScrollState(0) }, uiState.fontSize)
        val flingBehavior = ScrollableDefaults.flingBehavior()

        fun endDrag(initialPage: Int, velocity: Velocity) {
            // making sure we don't use offset fraction if the page already changed
            val targetPage = when {
                pagerState.currentPageOffsetFraction > 0.3f &&
                        initialPage == pagerState.currentPage -> pagerState.currentPage + 1
                pagerState.currentPageOffsetFraction < -0.3f &&
                        initialPage == pagerState.currentPage -> pagerState.currentPage - 1
                velocity.x > 2000 && pagerState.currentPageOffsetFraction > 0.1f -> pagerState.currentPage + 1  // Fast swipe right
                velocity.x < -2000 && pagerState.currentPageOffsetFraction < -0.1f -> pagerState.currentPage - 1 // Fast swipe left
                else -> pagerState.currentPage
            }

            // make sure we fling only with a higher velocity in vertical axis
            // and a page is mostly visible
            if (abs(velocity.y) > abs(velocity.x) && abs(pagerState.currentPageOffsetFraction) < .1) {
                val currentPage = pagerState.currentPage
                coroutineScope.launch {
                    // Inside the page's own scroll { }, so that a new touch stops the glide
                    scrollStates[currentPage]?.scroll {
                        val glide = object : ScrollScope {
                            override fun scrollBy(pixels: Float) = scrollPage(currentPage, pixels)
                        }
                        with(flingBehavior) {
                            glide.performFling(-velocity.y)
                        }
                    }
                }
            }

            coroutineScope.launch {
                pagerState.animateScrollToPage(targetPage.coerceIn(0, pagerState.pageCount - 1))
            }
        }

        Box(modifier = Modifier
            .fillMaxSize()
            .padding(
                top = statusBarHeight,
                start = paddingValues.calculateStartPadding(LocalLayoutDirection.current),
                end = paddingValues.calculateEndPadding(LocalLayoutDirection.current),
                bottom = 0.dp
            )
            .pointerInput(Unit) {
                // Initial pass: sees the finger before the pager and the scroll, so neither takes the drag.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val initialPage = pagerState.currentPage
                    var velocity = Velocity.Zero
                    var dragging = false
                    var moved = Offset.Zero
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes
                            .firstOrNull { it.id == down.id }
                        // Compose sends a cancel as a lift already consumed.
                        if (change == null || (!change.pressed && change.isConsumed)) {
                            if (dragging) coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage) }
                            break
                        }
                        if (!change.pressed) {
                            if (dragging) {
                                change.consume()
                                endDrag(initialPage, velocity)
                            }
                            break
                        }
                        val dragAmount = change.positionChange()
                        if (!dragging) {
                            moved += dragAmount
                            if (moved.getDistance() <= viewConfiguration.touchSlop) continue
                            dragging = true
                        }
                        change.consume()
                        val deltaTime = (change.uptimeMillis - change.previousUptimeMillis).coerceAtLeast(1L)
                        val speed = dragAmount * 1000f / deltaTime.toFloat()
                        velocity = Velocity(speed.x, speed.y)
                        val (dx, dy) = dragAmount
                        if (abs(dx) > abs(dy)) {
                            pagerState.dispatchRawDelta(dx)
                        } else if (abs(pagerState.currentPageOffsetFraction) < .1) {
                            scrollPage(pagerState.currentPage, -dy)
                        }
                    }
                }
            }) {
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
                    openSections = uiState.openSections,
                    scrollState = scrollStates.getOrPut(page) { ScrollState(0) },
                    topPadding = topBarHeight,
                    onToggleSection = onToggleSection,
                    onShare = { sharePage(context, it) }
                )
            }
        }

        SwipeHint(pagerState.currentPage, isNeeded = needsSwipeHint)

        ChapterPanel(
            visible = showChapterPanel,
            page = currentPage,
            onOpenChapters = {
                showChapterPanel = false
                onOpenChapters()
            },
            onDismiss = { showChapterPanel = false },
            modifier = Modifier.padding(top = paddingValues.calculateTopPadding())
        )
    }
}

/**
 * Keeps the reader's place in the page that [scroll] scrolls, when the screen is made again, as
 * turning the phone does, and when [fontSize] changes. The place is how much of the page is above
 * the screen, 0 to 1. Not pixels: turned, or in another size, the page has another height.
 */
@Composable
private fun KeepPlace(scroll: ScrollState, fontSize: Float) {
    var place by rememberSaveable(scroll) { mutableFloatStateOf(0f) }
    val navigationBar = WindowInsets.navigationBars
    val density = LocalDensity.current

    LaunchedEffect(scroll, fontSize) {
        withFrameNanos {}   // past the layout in the last size
        // 1. Wait until the page is laid out: only then is its height known
        snapshotFlow { scroll.maxValue }.first { it != Int.MAX_VALUE }
        // without the space for the navigation bar, which comes late
        fun height() = (scroll.maxValue + scroll.viewportSize - navigationBar.getBottom(density)).coerceAtLeast(1)

        // 2. Go to the place
        if (place > 0f) scroll.scrollTo((place * height()).roundToInt())

        // 3. Follow the reader from there
        snapshotFlow { scroll.value / height().toFloat() }.collect { place = it }
    }
}

@Composable
fun TopAppBarContent(
    currentPage: Page,
    isBookmarked: Boolean,
    isChapterPanelShown: Boolean,
    verticalOffset: () -> Float,
    onMenuClick: () -> Unit,
    onChapterClick: () -> Unit,
    onTextClick: () -> Unit,
    onSearchClick: () -> Unit,
    onBookmarkClick: () -> Unit
) {
    // Not a TopAppBar: its fixed height cuts the two lines when the phone's font is large
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(TopAppBarDefaults.windowInsets)
            .clipToBounds()   // moved up, the bar doesn't show behind the status bar
            .graphicsLayer { translationY = verticalOffset() }
            .pointerInput(Unit) {}   // a tap beside a button doesn't reach the text under the bar
            .background(MaterialTheme.colorScheme.surface)
            .heightIn(min = 64.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BarButton(R.drawable.ic_menu_24, stringResource(R.string.common_menu), onMenuClick)

        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(
                    onClickLabel = stringResource(R.string.hadith_show_full_chapter_name),
                    role = Role.Button,
                    onClick = onChapterClick
                )
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = currentPage.book.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = currentPage.chapter.title,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1
                )
                Icon(
                    imageVector = ImageVector.vectorResource(
                        if (isChapterPanelShown) R.drawable.ic_expand_less_24 else R.drawable.ic_expand_more_24
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        BarButton(
            if (isBookmarked) R.drawable.ic_bookmark_filled_24 else R.drawable.ic_bookmark_24,
            stringResource(if (isBookmarked) R.string.common_remove_from_bookmarks else R.string.common_add_to_bookmarks),
            onBookmarkClick,
            if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        val textLabel = stringResource(R.string.common_text_and_theme)
        IconButton(
            onClick = onTextClick,
            modifier = Modifier.semantics { contentDescription = textLabel }
        ) {
            Text(
                text = "Aa",
                modifier = Modifier.clearAndSetSemantics {},
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        BarButton(R.drawable.ic_search_24, stringResource(R.string.common_search), onSearchClick)
    }
}

@Composable
private fun BarButton(
    icon: Int,
    label: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) = IconButton(onClick = onClick) {
    Icon(ImageVector.vectorResource(icon), contentDescription = label, tint = tint)
}

/** The chapter's full name, which the top bar cuts short, dropped down over the page. */
@Composable
private fun ChapterPanel(
    visible: Boolean,
    page: Page,
    onOpenChapters: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier
) = Box(modifier.fillMaxSize()) {
    AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.4f))
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClickLabel = stringResource(R.string.common_close),
                    onClick = onDismiss
                )
        )
    }
    AnimatedVisibility(visible, enter = expandVertically(), exit = shrinkVertically()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp)
            ) {
                Text(
                    text = page.book.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = page.chapter.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 30.sp
                )
                WideButton(
                    R.drawable.ic_menu_book_24,
                    stringResource(R.string.hadith_show_all_chapters),
                    onOpenChapters,
                    Modifier.padding(top = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun WideButton(icon: Int, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) = OutlinedButton(
    onClick = onClick,
    modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
) {
    Icon(ImageVector.vectorResource(icon), contentDescription = null)
    Spacer(Modifier.width(10.dp))
    Text(label, style = MaterialTheme.typography.bodyLarge)
}

private const val HEADING_SCALE = 0.92f
private const val COMMENTARY_SCALE = 0.82f
private const val LINE_HEIGHT = 1.95f

/** The book's own words. */
@Composable
private fun BookText(
    text: AnnotatedString,
    size: Float,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight? = null
) = Text(
    text = text,
    modifier = modifier.fillMaxWidth(),
    fontFamily = NotoNaskhFontFamily,
    fontSize = size.sp,
    lineHeight = (size * LINE_HEIGHT).sp,
    fontWeight = fontWeight
)

@Composable
fun HadithPageContent(
    currentPage: Page?,
    fontSize: Float,
    openSections: Set<Section>,
    scrollState: ScrollState,
    topPadding: Dp,
    onToggleSection: (Section) -> Unit,
    onShare: (Page) -> Unit
) {
    if(currentPage == null) {
        return LoadingContent()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = MAX_TEXT_WIDTH)
                .navigationBarsPadding()
                .padding(start = 20.dp, top = topPadding, end = 20.dp)
        ) {
            if (currentPage is IntroPage) {
                Text(
                    text = stringResource(R.string.common_chapter_number, currentPage.chapter.id.arabic()),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            BookText(headingText(currentPage), fontSize * HEADING_SCALE, fontWeight = FontWeight.Bold)
            HorizontalDivider(Modifier.padding(vertical = 12.dp))

            BookText(
                when (currentPage) {
                    is HadithPage -> matnText(currentPage.matn)
                    is IntroPage -> introText(currentPage.pieces)
                },
                fontSize
            )

            if (currentPage is HadithPage) {
                if (currentPage.hadith.id == 577) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.hadith_577),
                        contentDescription = stringResource(R.string.hadith_577_drawing),
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Commentary(currentPage, fontSize * COMMENTARY_SCALE, openSections, onToggleSection)
            }

            WideButton(
                R.drawable.ic_share_24,
                stringResource(
                    R.string.hadith_share,
                    stringResource(if (currentPage is HadithPage) R.string.common_the_hadith else R.string.common_chapter_intro)
                ),
                { onShare(currentPage) },
                Modifier.padding(vertical = 24.dp)
            )
        }
    }
}

/** Nuzhat al-Muttaqin's commentary: the sections the hadith has, and a cross-reference. */
@Composable
private fun Commentary(page: HadithPage, size: Float, open: Set<Section>, onToggle: (Section) -> Unit) {
    @Composable
    fun section(section: Section, heading: Int, lines: List<SectionLine>, closedNote: String = "") =
        CommentarySection(stringResource(heading), closedNote, lines, size, section in open) { onToggle(section) }

    section(Section.MEANINGS, R.string.hadith_word_meanings_heading, meaningLines(page))
    section(
        Section.BENEFITS,
        when {
            page.benefits.isEmpty() -> R.string.hadith_shared_benefits_heading
            page.benefitsShared -> R.string.hadith_benefits_with_other_hadiths_heading
            else -> R.string.hadith_benefits_heading
        },
        benefitLines(page, stringResource(R.string.hadith_shared_benefits_heading))
    )
    page.crossRef?.let {
        HorizontalDivider(Modifier.padding(vertical = 14.dp))
        BookText(AnnotatedString(it), size)
    }
    section(
        Section.NARRATORS,
        if (page.narrators.size == 1) R.string.hadith_narrator_biography_heading
        else R.string.hadith_narrators_biographies_heading,
        narratorLines(page),
        page.narrators.joinToString("، ") { it.name }
    )
}

@Composable
private fun CommentarySection(
    heading: String,
    closedNote: String,
    lines: List<SectionLine>,
    size: Float,
    isOpen: Boolean,
    onToggle: () -> Unit
) {
    if (lines.isEmpty()) return
    val state = stringResource(if (isOpen) R.string.common_open else R.string.common_closed)
    HorizontalDivider(Modifier.padding(top = 14.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { stateDescription = state }
            .heightIn(min = 52.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = heading,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            if (!isOpen && closedNote.isNotEmpty()) {
                Text(
                    text = closedNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            imageVector = ImageVector.vectorResource(
                if (isOpen) R.drawable.ic_expand_less_24 else R.drawable.ic_expand_more_24
            ),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
    }
    if (isOpen) {
        lines.forEach {
            Row(Modifier.padding(bottom = 8.dp)) {
                if (it.hasDot) Dot(size, Modifier.alignBy { dot -> dot.measuredHeight })
                BookText(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(it.bold) }
                        append(it.text)
                    },
                    size,
                    Modifier.weight(1f).alignByBaseline()
                )
            }
        }
    }
}

/** Drawn, since the Naskh font has no bullet. */
@Composable
private fun Dot(textSize: Float, modifier: Modifier) {
    val em = with(LocalDensity.current) { textSize.sp.toDp() }
    Box(
        modifier
            .padding(end = em * 0.6f)
            .size(em * 0.36f)
            .background(MaterialTheme.colorScheme.primary, CircleShape)
    )
}
