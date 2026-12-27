package com.wa.beastclient.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import com.wa.beastclient.domain.chat.DiffKind
import com.wa.beastclient.domain.chat.MessageVersion
import com.wa.beastclient.domain.chat.wordDiff
import com.wa.beastclient.ui.theme.LocalWaColors

/** A wording with what the edit added in green and what it removed crossed out in red. */
@Composable
fun editDiffText(version: MessageVersion): AnnotatedString {
    val colors = LocalWaColors.current
    return remember(version, colors.accentGreen, colors.antiDeleteRed) {
        val before = version.previousText ?: return@remember AnnotatedString(version.text)
        buildAnnotatedString {
            wordDiff(before, version.text).forEach { piece ->
                when (piece.kind) {
                    DiffKind.SAME -> append(piece.text)
                    DiffKind.ADDED -> withStyle(SpanStyle(color = colors.accentGreen)) { append(piece.text) }
                    DiffKind.REMOVED -> withStyle(
                        SpanStyle(color = colors.antiDeleteRed, textDecoration = TextDecoration.LineThrough)
                    ) { append(piece.text) }
                }
            }
        }
    }
}
