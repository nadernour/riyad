package com.nad.riyadalsalheen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nad.riyadalsalheen.model.AppTheme
import com.nad.riyadalsalheen.ui.components.LoadingContent
import com.nad.riyadalsalheen.ui.components.NavigationDrawer
import com.nad.riyadalsalheen.ui.components.drawBandBehindNavigationButtons
import com.nad.riyadalsalheen.ui.screens.AboutScreen
import com.nad.riyadalsalheen.ui.screens.BookmarksScreen
import com.nad.riyadalsalheen.ui.screens.HadithDetailScreen
import com.nad.riyadalsalheen.ui.screens.SearchScreen
import com.nad.riyadalsalheen.ui.screens.ChaptersScreen
import com.nad.riyadalsalheen.ui.theme.RiyadalsalheenTheme
import com.nad.riyadalsalheen.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.enableEdgeToEdge(window)
        setContent {
            val viewModel: MainViewModel = viewModel()

            val theme = viewModel.theme.value ?: if (isSystemInDarkTheme()) AppTheme.DARK else AppTheme.LIGHT
            RiyadalsalheenTheme(theme, activity = this) {
                if (!viewModel.isInitialDataLoaded.value) {
                    LoadingContent()
                } else {
                    MainActivityComposable(viewModel, theme)
                }
            }

        }
    }
}

@Composable
fun MainActivityComposable(viewModel: MainViewModel, theme: AppTheme) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    // Worked out once: a new start destination makes NavHost rebuild every screen
    val startDestination = rememberSaveable { "hadithDetail/${viewModel.keyAt(viewModel.currentPage)}" }

    // A search result or a bookmark opens on top, so back returns to its list, then to the page
    // before; the chapters move the reader to the page, so back then leaves the app.
    fun moveReaderTo(key: String) = navController.navigate("hadithDetail/$key") {
        popUpTo("hadithDetail/{pageKey}") { inclusive = true }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            NavigationDrawer(
                drawerState = drawerState,
                onOpenChapters = { navController.navigate("chapters") },
                // one bookmarks list at a time: opened again, it takes the place of the last and its page
                onOpenBookmarks = { navController.navigate("bookmarks") { popUpTo("bookmarks") { inclusive = true } } },
                onOpenAbout = { navController.navigate("about") },
                onClose = { coroutineScope.launch { drawerState.close() } }
            )
        }
    ) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.drawBandBehindNavigationButtons(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            // A swipe back fades, as the Back button does; the library would shrink the screen
            predictivePopEnterTransition = { fadeIn(tween(700)) },
            predictivePopExitTransition = { fadeOut(tween(700)) }
        ) {
            composable("hadithDetail/{pageKey}") { backStackEntry ->
                // a page's key (Page.kt): "87" for hadith 87, "c9" for chapter 9's introduction
                val pageIndex = backStackEntry.arguments?.getString("pageKey")
                    ?.let { viewModel.indexOf(it) } ?: 0

                HadithDetailScreen(
                    initPage = pageIndex,
                    viewModel = viewModel,
                    theme = theme,
                    onOpenDrawer = { coroutineScope.launch { drawerState.open() } },
                    onOpenChapters = { navController.navigate("chapters") },
                    // one search at a time: a new one takes the place of the last and its result
                    onNavigateToSearch = { navController.navigate("search") { popUpTo("search") { inclusive = true } } }
                )
            }
            composable("search") {
                SearchScreen(
                    viewModel = viewModel,
                    onHadithSelected = {
                        navController.navigate("hadithDetail/$it")
                    },
                    onBackPressed = {
                        navController.navigateUp()
                    }
                )
            }
            composable("bookmarks") {
                BookmarksScreen(
                    viewModel = viewModel,
                    onPageSelected = { navController.navigate("hadithDetail/$it") },
                    onBackPressed = {
                        navController.navigateUp()
                    }
                )
            }
            composable("about") {
                AboutScreen(
                    versionName = viewModel.packageInfo.versionName.orEmpty(),
                    onBackPressed = {
                        navController.navigateUp()
                    }
                )
            }
            composable("chapters") {
                ChaptersScreen(
                    books = viewModel.books,
                    chapters = viewModel.chapters,
                    currentPage = viewModel.getCurrentPage(),
                    onNavigateToChapter = { chapterId ->
                        coroutineScope.launch {
                            viewModel.firstPageOfChapter(chapterId)?.let { moveReaderTo(it) }
                        }
                    },
                    onBackPressed = {
                        navController.navigateUp()
                    }
                )
            }
        }
    }
}
