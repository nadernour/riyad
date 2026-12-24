package com.nad.riyadalsalheen.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import com.nad.riyadalsalheen.R

/** The top bar of every screen but the hadith page: a Back button and the screen's title. */
@Composable
fun TitleBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) = BackBar(onBack, actions) {
    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
}

/** A Back button, with anything in the title's place. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackBar(onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}, title: @Composable () -> Unit) = TopAppBar(
    title = title,
    navigationIcon = {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_arrow_back_24),
                contentDescription = stringResource(R.string.common_back)
            )
        }
    },
    actions = actions
)
