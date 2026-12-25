package com.wa.beastclient.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wa.beastclient.R
import com.wa.beastclient.ui.theme.LocalWaColors

/**
 * Home's top bar in the Standard layout: one flat row with the app name (or the tab name),
 * the camera, and a three-dot menu, the same places the stock app has them.
 */
@Composable
internal fun StandardHomeHeader(
    tab: Int,
    accent: Color,
    background: Color,
    offline: Boolean,
    showCamera: Boolean,
    onCamera: () -> Unit,
    /** Shows a search button when set. */
    onSearch: (() -> Unit)? = null,
    menu: List<Pair<Int, () -> Unit>>
) {
    val colors = LocalWaColors.current
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .statusBarsPadding()
            .height(60.dp)
            .padding(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (tab == 0) stringResource(R.string.app_name) else stringResource(homeTabTitle(tab)),
            color = if (tab == 0 && !colors.isDark) accent else colors.textPrimary,
            fontSize = if (tab == 0) 24.sp else 22.sp,
            fontWeight = if (tab == 0) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (offline) {
            Spacer(Modifier.width(10.dp))
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = stringResource(R.string.home_offline_mode),
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.weight(1f))
        if (showCamera && (tab == 0 || tab == 4)) {
            IconButton(onClick = onCamera) {
                Icon(
                    imageVector = Icons.Outlined.PhotoCamera,
                    contentDescription = stringResource(R.string.chat_camera),
                    tint = colors.textPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        if (onSearch != null) {
            IconButton(onClick = onSearch) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.ui_home_appearance_search),
                    tint = colors.textPrimary,
                    modifier = Modifier.size(25.dp)
                )
            }
        }
        // The Row in a Box-free IconButton anchors the menu to the dots, on the trailing side.
        androidx.compose.foundation.layout.Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.home_menu),
                    tint = colors.textPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                menu.forEach { (label, action) ->
                    DropdownMenuItem(
                        text = { Text(stringResource(label), fontSize = 16.sp) },
                        onClick = {
                            menuOpen = false
                            action()
                        }
                    )
                }
            }
        }
    }
}

@StringRes
private fun homeTabTitle(tab: Int): Int = when (tab) {
    4 -> R.string.nav_groups
    1 -> R.string.nav_updates
    6 -> R.string.nav_channels
    2 -> R.string.nav_communities
    3 -> R.string.nav_settings
    5 -> R.string.nav_calls
    else -> R.string.nav_chats
}
