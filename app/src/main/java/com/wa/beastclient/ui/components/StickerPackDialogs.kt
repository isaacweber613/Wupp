package com.wa.beastclient.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wa.beastclient.R
import com.wa.beastclient.data.media.CustomStickerStore
import com.wa.beastclient.ui.theme.WaColors
import com.wa.beastclient.ui.theme.WuppTextSize

/** Pick one of your packs, or type the name of a new one. */
@Composable
internal fun PickStickerPackDialog(packs: List<String>, colors: WaColors, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = { Text(stringResource(R.string.sticker_pack_add), color = colors.textPrimary, fontSize = WuppTextSize.TitleLarge) },
        text = {
            Column {
                if (packs.isNotEmpty()) {
                    Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                        packs.forEach { pack ->
                            Text(
                                pack.ifEmpty { CustomStickerStore.PACK_NAME },
                                color = colors.textPrimary,
                                fontSize = WuppTextSize.BodyLarge,
                                modifier = Modifier.fillMaxWidth().clickable { onPick(pack) }.padding(vertical = 12.dp)
                            )
                        }
                    }
                }
                PackNameField(name, colors, stringResource(R.string.sticker_pack_new)) { name = it }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onPick(name.trim()) }) {
                Text(stringResource(R.string.ui_media_vault_create), color = if (name.isNotBlank()) colors.accentGreen else colors.textSecondary)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel), color = colors.textSecondary) } }
    )
}

/** Rename a pack or delete it with its stickers. */
@Composable
internal fun EditStickerPackDialog(pack: String, colors: WaColors, onRename: (String) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    var name by remember(pack) { mutableStateOf(pack) }
    var asking by remember(pack) { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = {
            Text(
                if (asking) stringResource(R.string.sticker_pack_delete_ask, pack) else stringResource(R.string.sticker_pack_edit),
                color = colors.textPrimary, fontSize = WuppTextSize.TitleLarge
            )
        },
        text = {
            if (asking) Text(stringResource(R.string.sticker_pack_delete_body), color = colors.textSecondary)
            else PackNameField(name, colors, stringResource(R.string.sticker_pack_name)) { name = it }
        },
        confirmButton = {
            if (asking) TextButton(onClick = onDelete) { Text(stringResource(R.string.sticker_pack_delete), color = colors.antiDeleteRed) }
            else TextButton(enabled = name.isNotBlank(), onClick = { onRename(name.trim()) }) {
                Text(stringResource(R.string.common_save), color = colors.accentGreen)
            }
        },
        dismissButton = {
            if (asking) TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel), color = colors.textSecondary) }
            else TextButton(onClick = { asking = true }) { Text(stringResource(R.string.sticker_pack_delete), color = colors.antiDeleteRed) }
        }
    )
}

@Composable
private fun PackNameField(value: String, colors: WaColors, label: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.take(CustomStickerStore.MAX_PACK_NAME)) },
        label = { Text(label) },
        singleLine = true,
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary,
            focusedBorderColor = colors.accentGreen, focusedLabelColor = colors.accentGreen, cursorColor = colors.accentGreen
        ),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
    )
}
