package com.wa.beastclient.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wa.beastclient.R
import com.wa.beastclient.domain.backup.BackupException
import com.wa.beastclient.domain.backup.ChatBackup
import com.wa.beastclient.domain.backup.ChatBackupRunner
import com.wa.beastclient.domain.backup.ChatBackupState
import com.wa.beastclient.ui.theme.LocalWaColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Back up chats to one locked file, or put them back. Closing it leaves the work running. */
@Composable
fun ChatBackupDialog(restore: Boolean, ownJid: String, onDismiss: () -> Unit) {
    val state by ChatBackupRunner.state.collectAsStateWithLifecycle()
    ChatBackupDialogContent(
        restore = restore,
        state = state,
        ownJid = ownJid,
        onDismiss = {
            ChatBackupRunner.clear()
            onDismiss()
        }
    )
}

@Composable
internal fun ChatBackupDialogContent(restore: Boolean, state: ChatBackupState, ownJid: String, onDismiss: () -> Unit) {
    val colors = LocalWaColors.current
    val context = LocalContext.current
    var password by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var withMedia by remember { mutableStateOf(true) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) ChatBackupRunner.backUp(context, uri, password.toCharArray(), withMedia, ownJid)
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) ChatBackupRunner.restore(context, uri, password.toCharArray(), ownJid)
    }
    val working = state is ChatBackupState.Working
    val finished = state is ChatBackupState.BackedUp || state is ChatBackupState.RestoredChats
    val ready = password.length >= ChatBackup.MIN_PASSWORD && (restore || password == again)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = {
            Text(
                stringResource(if (restore) R.string.chat_restore_title else R.string.chat_backup_title),
                color = colors.textPrimary,
                fontSize = 20.sp
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (state) {
                    is ChatBackupState.Working -> {
                        Text(
                            if (state.total > 0) stringResource(R.string.chat_backup_progress, state.done, state.total)
                            else stringResource(R.string.chat_backup_working),
                            color = colors.textPrimary
                        )
                        if (state.total > 0) {
                            LinearProgressIndicator(
                                progress = { state.done.toFloat() / state.total },
                                color = colors.brightGreen,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            LinearProgressIndicator(color = colors.brightGreen, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    is ChatBackupState.BackedUp -> Text(stringResource(R.string.chat_backup_done), color = colors.textPrimary)
                    is ChatBackupState.RestoredChats -> Text(
                        if (state.messages == 0) stringResource(R.string.chat_restore_nothing)
                        else pluralStringResource(R.plurals.chat_restore_done, state.messages, state.messages),
                        color = colors.textPrimary
                    )
                    else -> {
                        Text(
                            stringResource(if (restore) R.string.chat_restore_text else R.string.chat_backup_text),
                            color = colors.textSecondary,
                            fontSize = 14.sp
                        )
                        PasswordField(password, R.string.chat_backup_password) { password = it }
                        if (!restore) {
                            PasswordField(again, R.string.chat_backup_password_again) { again = it }
                            Row(
                                Modifier.fillMaxWidth().clickable { withMedia = !withMedia },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.chat_backup_media), Modifier.weight(1f), color = colors.textPrimary, fontSize = 16.sp)
                                Switch(checked = withMedia, onCheckedChange = { withMedia = it })
                            }
                        }
                        if (state is ChatBackupState.Failed) {
                            Text(stringResource(problemText(state.kind)), color = colors.antiDeleteRed, fontSize = 14.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (finished || working) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(if (working) R.string.chat_backup_hide else R.string.chat_backup_ok), color = colors.brightGreen)
                }
            } else {
                TextButton(
                    enabled = ready,
                    onClick = {
                        if (restore) {
                            open.launch(arrayOf("*/*"))
                        } else {
                            save.launch(ChatBackup.fileName(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())))
                        }
                    }
                ) {
                    Text(
                        stringResource(if (restore) R.string.chat_restore_pick else R.string.chat_backup_save),
                        color = if (ready) colors.brightGreen else colors.textSecondary
                    )
                }
            }
        },
        dismissButton = {
            if (!finished && !working) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.chat_backup_cancel), color = colors.textSecondary) }
            }
        }
    )
}

@Composable
private fun PasswordField(value: String, label: Int, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth()
    )
}

private fun problemText(kind: BackupException.Kind?): Int = when (kind) {
    BackupException.Kind.NOT_A_BACKUP -> R.string.chat_backup_error_not_backup
    BackupException.Kind.WRONG_PASSWORD -> R.string.chat_backup_error_password
    BackupException.Kind.DAMAGED -> R.string.chat_backup_error_damaged
    BackupException.Kind.TOO_NEW -> R.string.chat_backup_error_too_new
    BackupException.Kind.OTHER_ACCOUNT -> R.string.chat_backup_error_account
    BackupException.Kind.NO_ACCESS -> R.string.chat_backup_error_access
    BackupException.Kind.NO_SPACE -> R.string.chat_backup_error_space
    null -> R.string.chat_backup_error_other
}
