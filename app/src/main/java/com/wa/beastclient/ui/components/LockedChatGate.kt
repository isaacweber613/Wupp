package com.wa.beastclient.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wa.beastclient.R
import com.wa.beastclient.domain.security.AppLockManager
import com.wa.beastclient.ui.MainViewModel
import com.wa.beastclient.ui.theme.LocalWaColors

/**
 * With App Lock on, a locked chat asks for the fingerprint or PIN before anything of it is drawn,
 * wherever it was opened from. Nothing is marked as read until then.
 */
@Composable
internal fun LockedChatGate(chatJid: String, viewModel: MainViewModel, onBack: () -> Unit, content: @Composable () -> Unit) {
    val config by AppLockManager.config.collectAsStateWithLifecycle()
    val opened by AppLockManager.openedLockedChats.collectAsStateWithLifecycle()
    if (!AppLockManager.isLockActive(config) || chatJid in opened) {
        content()
        return
    }
    val known = viewModel.allChats.value.firstOrNull { it.jid == chatJid }?.isLocked
    val locked by produceState(known, chatJid) { viewModel.observeChat(chatJid).collect { value = it?.isLocked == true } }
    if (locked == false) {
        content()
        return
    }
    val colors = LocalWaColors.current
    Box(Modifier.fillMaxSize().background(colors.appSurface).statusBarsPadding().navigationBarsPadding().imePadding()) {
        IconButton(onClick = onBack, modifier = Modifier.padding(4.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.full_screen_status_viewer_back), tint = colors.textPrimary)
        }
        if (locked == true) Box(Modifier.align(Alignment.Center).padding(24.dp)) {
            PrivateLockGate(
                title = stringResource(R.string.locked_chat_title),
                promptTitle = stringResource(R.string.locked_chat_unlock),
                unlockLabel = stringResource(R.string.storage_lock_unlock),
                appLockConfig = config,
                onUnlocked = { AppLockManager.openLockedChat(chatJid) }
            )
        }
    }
}
