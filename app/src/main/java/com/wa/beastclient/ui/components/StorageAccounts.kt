package com.wa.beastclient.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.wa.beastclient.R
import com.wa.beastclient.domain.storage.AccountStorage
import com.wa.beastclient.domain.storage.AppStorage
import com.wa.beastclient.domain.storage.FileTotal
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.WuppTextSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** "12 files, 40 MB". */
@Composable
internal fun fileTotalText(total: FileTotal): String =
    pluralStringResource(R.plurals.storage_files_and_size, total.count, total.count, formatBytesCompact(total.bytes))

/** Each account's space. The open account's media is cleared further up; the others have their own button. */
@Composable
internal fun StorageAccountRows(accounts: List<AccountStorage>, onCleared: suspend () -> Unit) {
    val colors = LocalWaColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var asking by remember { mutableStateOf<AccountStorage?>(null) }
    Column {
        Text(stringResource(R.string.storage_accounts), color = colors.textSecondary, fontSize = WuppTextSize.Label, fontWeight = FontWeight.SemiBold)
        accounts.forEach { account ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(account.label, color = colors.textPrimary, fontSize = WuppTextSize.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(formatBytesCompact(account.bytes), color = colors.textSecondary, fontSize = WuppTextSize.Label)
                }
                if (!account.isActive && account.downloaded.count > 0) {
                    TextButton(onClick = { asking = account }) {
                        Text(stringResource(R.string.storage_clear_media), color = colors.antiDeleteRed)
                    }
                }
            }
        }
    }
    asking?.let { account ->
        DeleteDownloadedMediaConfirmDialog(
            sizeText = fileTotalText(account.downloaded),
            allChats = true,
            accountLabel = account.label,
            onConfirm = {
                asking = null
                scope.launch {
                    val freed = withContext(Dispatchers.IO) {
                        runCatching { AppStorage.deleteDownloaded(context.applicationContext, account.id) }.getOrDefault(0L)
                    }
                    onCleared()
                    Toast.makeText(context, context.getString(R.string.storage_downloaded_media_deleted, formatBytesCompact(freed)), Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { asking = null }
        )
    }
}
