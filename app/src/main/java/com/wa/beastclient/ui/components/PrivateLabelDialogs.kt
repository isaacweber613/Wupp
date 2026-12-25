package com.wa.beastclient.ui.components

import android.app.NotificationManager
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wa.beastclient.R
import com.wa.beastclient.core.service.ChatSoundChannels
import com.wa.beastclient.domain.accounts.AccountManager
import com.wa.beastclient.domain.chat.PrivateLabels
import com.wa.beastclient.domain.security.AppLockManager
import com.wa.beastclient.ui.theme.LocalWaColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Opens the phone's own sound list for one chat. "Default" goes back to the sound of all chats. */
@Composable
internal fun rememberChatSoundPicker(chatJid: String): () -> Unit {
    val context = LocalContext.current
    val normal = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode != android.app.Activity.RESULT_OK || data == null) return@rememberLauncherForActivityResult
        val picked = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
        } else {
            @Suppress("DEPRECATION") data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        }
        PrivateLabels.setSound(chatJid, if (picked == normal) null else picked?.toString().orEmpty())
        ChatSoundChannels.dropOld(
            context.getSystemService(NotificationManager::class.java), AccountManager.activeAccountId.value, chatJid
        )
    }
    return {
        val now = PrivateLabels.sound(chatJid)
        AppLockManager.suspendNextBackgroundLock()
        picker.launch(
            Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, normal)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, if (now == null) normal else now.takeIf { it.isNotEmpty() }?.let(Uri::parse))
        )
    }
}

@Composable
internal fun rememberChatSoundName(chatJid: String): String {
    val context = LocalContext.current
    val labels by PrivateLabels.data.collectAsStateWithLifecycle()
    val sound = labels.sounds[chatJid]
    val name by produceState<String?>(null, sound) {
        value = if (sound.isNullOrEmpty()) null else withContext(Dispatchers.IO) { ChatSoundChannels.nameOf(context, sound) }
    }
    return when {
        sound == null -> stringResource(R.string.own_sound_default)
        sound.isEmpty() -> stringResource(R.string.own_sound_none)
        else -> name.orEmpty()
    }
}

@Composable
internal fun OwnPhotoDialog(onChange: () -> Unit, onRemove: () -> Unit, onDismiss: () -> Unit) {
    val colors = LocalWaColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = { Text(stringResource(R.string.own_photo_title), color = colors.textPrimary) },
        text = { Text(stringResource(R.string.own_photo_sub), color = colors.textSecondary, fontSize = 15.sp) },
        confirmButton = { TextButton(onClick = onChange) { Text(stringResource(R.string.own_photo_change), color = colors.brightGreen) } },
        dismissButton = { TextButton(onClick = onRemove) { Text(stringResource(R.string.own_photo_remove), color = colors.antiDeleteRed) } }
    )
}

@Composable
internal fun NicknameDialog(current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    val colors = LocalWaColors.current
    var name by rememberSaveable { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = { Text(stringResource(R.string.own_nickname_title), color = colors.textPrimary) },
        text = {
            OutlinedTextField(
                value = name, onValueChange = { name = it.replace("\n", "") }, singleLine = true,
                supportingText = { Text(stringResource(R.string.own_photo_sub)) }
            )
        },
        confirmButton = { TextButton(onClick = { onSave(name) }) { Text(stringResource(R.string.common_save), color = colors.brightGreen) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel), color = colors.textSecondary) } }
    )
}
