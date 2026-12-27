package com.wa.beastclient.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wa.beastclient.R
import com.wa.beastclient.domain.storage.FileTotal
import com.wa.beastclient.domain.storage.VAULT_AGE_DAYS
import com.wa.beastclient.domain.storage.VaultEntry
import com.wa.beastclient.domain.storage.VaultSort
import com.wa.beastclient.domain.storage.pickedInFolder
import com.wa.beastclient.domain.storage.vaultOlderThan
import com.wa.beastclient.ui.icons.Icon
import com.wa.beastclient.ui.theme.LocalWaColors
import com.wa.beastclient.ui.theme.WuppTextSize

private fun VaultSort.label(): Int = when (this) {
    VaultSort.NEWEST -> R.string.vault_sort_newest
    VaultSort.OLDEST -> R.string.vault_sort_oldest
    VaultSort.LARGEST -> R.string.vault_sort_largest
}

internal fun totalOf(items: List<VaultEntry>) = FileTotal(items.size, items.sumOf { it.bytes })

/**
 * Sorting, picking and bulk delete for the open vault folder. It only ever acts on [items], what
 * that folder shows. [picked] is null while nothing is being picked.
 */
@Composable
internal fun VaultManageBar(
    items: List<VaultEntry>,
    sort: VaultSort,
    onSort: (VaultSort) -> Unit,
    picked: Set<String>?,
    onPicked: (Set<String>?) -> Unit,
    onDelete: (List<VaultEntry>) -> Unit
) {
    val colors = LocalWaColors.current
    var sortMenu by remember { mutableStateOf(false) }
    var moreMenu by remember { mutableStateOf(false) }
    var askAge by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (picked != null) {
            val chosen = pickedInFolder(items, picked)
            IconButton(onClick = { onPicked(null) }) {
                Icon(Icons.Rounded.Close, stringResource(R.string.common_cancel), tint = colors.textPrimary)
            }
            Text(
                pluralStringResource(R.plurals.storage_files_and_size, chosen.size, chosen.size, formatBytesCompact(chosen.sumOf { it.bytes })),
                color = colors.textPrimary, fontSize = WuppTextSize.Body, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { onPicked(items.mapTo(HashSet()) { it.path }) }) {
                Icon(Icons.Rounded.SelectAll, stringResource(R.string.ui_home_select_all), tint = colors.textPrimary)
            }
            IconButton(onClick = { onDelete(chosen) }, enabled = chosen.isNotEmpty()) {
                Icon(
                    Icons.Rounded.DeleteOutline, stringResource(R.string.chat_peek_delete),
                    tint = if (chosen.isEmpty()) colors.textSecondary else colors.antiDeleteRed
                )
            }
        } else {
            Box(Modifier.weight(1f)) {
                TextButton(onClick = { sortMenu = true }) {
                    Text(stringResource(sort.label()), color = colors.textSecondary, fontSize = WuppTextSize.BodySmall)
                }
                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }, containerColor = colors.elevatedBar) {
                    VaultSort.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(stringResource(option.label()), color = if (option == sort) colors.accentGreen else colors.textPrimary) },
                            onClick = { sortMenu = false; onSort(option) }
                        )
                    }
                }
            }
            TextButton(onClick = { onPicked(emptySet()) }) {
                Text(stringResource(R.string.vault_select), color = colors.accentGreen, fontSize = WuppTextSize.BodySmall)
            }
            Box {
                IconButton(onClick = { moreMenu = true }) {
                    Icon(Icons.Rounded.MoreVert, stringResource(R.string.full_screen_status_viewer_more), tint = colors.textSecondary)
                }
                DropdownMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }, containerColor = colors.elevatedBar) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.vault_delete_older), color = colors.textPrimary) },
                        onClick = { moreMenu = false; askAge = true }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.vault_delete_all), color = colors.antiDeleteRed) },
                        onClick = { moreMenu = false; onDelete(items) }
                    )
                }
            }
        }
    }
    if (askAge) {
        val now = remember { System.currentTimeMillis() }
        AlertDialog(
            onDismissRequest = { askAge = false },
            containerColor = colors.elevatedBar,
            title = { Text(stringResource(R.string.vault_delete_older), color = colors.textPrimary) },
            text = {
                Column {
                    VAULT_AGE_DAYS.forEach { days ->
                        val old = vaultOlderThan(items, days, now)
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable(enabled = old.isNotEmpty()) { askAge = false; onDelete(old) }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                pluralStringResource(R.plurals.settings_status_keep_days, days, days),
                                color = if (old.isEmpty()) colors.textSecondary else colors.textPrimary,
                                fontSize = WuppTextSize.BodyLarge, modifier = Modifier.weight(1f)
                            )
                            Text(fileTotalText(totalOf(old)), color = colors.textSecondary, fontSize = WuppTextSize.Label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { askAge = false }) { Text(stringResource(R.string.common_cancel), color = colors.textSecondary) }
            }
        )
    }
}

/** Every delete in the vault asks first and says how much goes. */
@Composable
internal fun VaultDeleteDialog(items: List<VaultEntry>, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = LocalWaColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedBar,
        title = { Text(stringResource(R.string.vault_delete_title), color = colors.textPrimary) },
        text = {
            Text(stringResource(R.string.vault_delete_text, fileTotalText(totalOf(items))), color = colors.textSecondary, fontSize = WuppTextSize.Body)
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.chat_peek_delete), color = colors.antiDeleteRed) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel), color = colors.textSecondary) }
        }
    )
}
