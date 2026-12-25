package com.wa.beastclient.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wa.beastclient.R
import com.wa.beastclient.core.service.BridgeStatus
import com.wa.beastclient.ui.theme.LocalWaColors

/** One line above the chats: whether Tealo is connected, and how many chats are unread. */
@Composable
internal fun HomeStatusStrip(bridge: BridgeStatus, offline: Boolean, unreadChats: Int) {
    val colors = LocalWaColors.current
    val connected = !offline && bridge.connectionState == "CONNECTED"
    val label = when {
        offline -> R.string.strip_offline
        connected && bridge.isSyncing -> R.string.home_syncing
        connected -> R.string.strip_connected
        else -> R.string.strip_connecting
    }
    Row(
        Modifier.fillMaxWidth().padding(bottom = 6.dp).background(colors.elevatedBar).padding(horizontal = 20.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(8.dp).background(if (connected) colors.brightGreen else colors.warningAmber, CircleShape))
        Text(stringResource(label), color = colors.textSecondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(stringResource(R.string.strip_unread, unreadChats), color = colors.textSecondary, fontSize = 13.sp)
    }
}
