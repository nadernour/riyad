package com.nad.riyadalsalheen

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nad.riyadalsalheen.ui.components.FontSizeDialog
import com.nad.riyadalsalheen.ui.components.LoadingContent
import com.nad.riyadalsalheen.ui.components.NavigationDrawer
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
        enableEdgeToEdge(
            SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: MainViewModel = viewModel()

            val isDarkMode = if(viewModel.systemTheme.value) isSystemInDarkTheme() else !isSystemInDarkTheme()
            RiyadalsalheenTheme (isDarkMode, activity = this) {
                if (!viewModel.isInitialDataLoaded.value) {
                    LoadingContent()
                } else {
                    MainActivityComposable(viewModel)
                }
            }

        }
    }
}

@Composable
fun MainActivityComposable(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var showFontSizeDialog by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // Bookmarks, the menu and the chapters move the reader to the page, so back then leaves the
    // app; a search result opens on top, so back returns to the results, then to the page before.
    fun moveReaderTo(key: String) = navController.navigate("hadithDetail/$key") {
        popUpTo("hadithDetail/{pageKey}") { inclusive = true }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            NavigationDrawer(
                drawerState = drawerState,
                bookmarks = viewModel.bookmarks.value,
                hadithCount = viewModel.hadithCount,
                versionName = viewModel.packageInfo.versionName ?: "1.0.0",
                onNavigateToAbout = { navController.navigate("about") },
                onNavigateToBookmarks = { navController.navigate("bookmarks") },
                onOpenChapters = { navController.navigate("chapters") },
                onNavigateToPage = { moveReaderTo(it) },
                onFontSizeChange = { showFontSizeDialog = true },
                onClose = { coroutineScope.launch { drawerState.close() } },
                onToggleDarkMode = { viewModel.toggleSystemTheme() }
            )
        }
    ) {
        NavHost(
            navController = navController,
            startDestination = "hadithDetail/${viewModel.keyAt(viewModel.currentPage)}"
        ) {
            composable("hadithDetail/{pageKey}") { backStackEntry ->
                // a page's key (Page.kt): "87" for hadith 87, "c9" for chapter 9's introduction
                val pageIndex = backStackEntry.arguments?.getString("pageKey")
                    ?.let { viewModel.indexOf(it) } ?: 0

                HadithDetailScreen(
                    initPage = pageIndex,
                    viewModel = viewModel,
                    onOpenDrawer = { coroutineScope.launch { drawerState.open() } },
                    onNavigateToSearch = { navController.navigate("search") }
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
                    onPageSelected = { moveReaderTo(it) },
                    onBackPressed = {
                        navController.navigateUp()
                    }
                )
            }
            composable("about") {
                AboutScreen(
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

    // Font Size Dialog
    if (showFontSizeDialog) {
        FontSizeDialog(
            fontSize = viewModel.fontSize.floatValue,
            onUpdateFontSize = {viewModel.updateFontSize(it)},
            onDismiss = { showFontSizeDialog = false }
        )
    }
}
