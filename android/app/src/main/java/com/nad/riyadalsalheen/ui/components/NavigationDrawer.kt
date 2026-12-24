package com.nad.riyadalsalheen.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.nad.riyadalsalheen.R

@Composable
fun NavigationDrawer(
    drawerState: DrawerState,
    onOpenChapters: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenAbout: () -> Unit,
    onClose: () -> Unit
) {
    @Composable
    fun row(icon: Int, label: Int, open: () -> Unit) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) {
                    open()
                    onClose()
                }
                .heightIn(min = 58.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(ImageVector.vectorResource(icon), contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
        }
        HorizontalDivider()
    }

    ModalDrawerSheet(
        drawerState = drawerState,
        modifier = Modifier
            .width(min(360.dp, LocalWindowInfo.current.containerDpSize.width * 0.85f))
            .drawBandBehindNavigationButtons(WindowInsetsSides.Start + WindowInsetsSides.Bottom, bandColorOverPanel()),
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.calligraphy),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.align(Alignment.CenterHorizontally).size(150.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            row(R.drawable.ic_menu_book_24, R.string.common_chapters, onOpenChapters)
            row(R.drawable.ic_bookmark_24, R.string.common_bookmarks, onOpenBookmarks)
            row(R.drawable.ic_info_24, R.string.common_about_app, onOpenAbout)
        }
    }
}
