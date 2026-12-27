package com.wa.beastclient.domain.chat

import com.wa.beastclient.data.db.MessageEditEntity
import com.wa.beastclient.data.db.MessageEntity

/** One wording of an edited message. [previousText] is null for the wording it was sent with. */
data class MessageVersion(val text: String, val writtenAt: Long, val previousText: String?)

/**
 * Every wording of [message], newest first, each with the time it was written. An edit row holds the
 * text that was replaced and when that happened, so a wording's own time is on the row before it,
 * and the first wording has the time the message was sent.
 */
fun messageVersions(message: MessageEntity, edits: List<MessageEditEntity>): List<MessageVersion> {
    val newestFirst = edits.sortedByDescending { it.editedAt }
    val current = MessageVersion(
        text = message.body,
        writtenAt = message.editedAt.takeIf { it > 0L } ?: newestFirst.firstOrNull()?.editedAt ?: message.timestamp,
        previousText = newestFirst.firstOrNull()?.oldText
    )
    return listOf(current) + newestFirst.mapIndexed { i, edit ->
        val before = newestFirst.getOrNull(i + 1)
        MessageVersion(edit.oldText, before?.editedAt ?: message.timestamp, before?.oldText)
    }
}

enum class DiffKind { SAME, ADDED, REMOVED }

data class DiffPiece(val kind: DiffKind, val text: String)

/** Cells in the comparison table (4 bytes each). Longer rewrites show as one removed and one added block. */
private const val MAX_DIFF_CELLS = 1_000_000

/** What changed between two wordings, word by word. */
fun wordDiff(old: String, new: String): List<DiffPiece> {
    val a = WORDS.findAll(old).map { it.value }.toList()
    val b = WORDS.findAll(new).map { it.value }.toList()
    var head = 0
    while (head < a.size && head < b.size && a[head] == b[head]) head++
    var tail = 0
    while (tail < a.size - head && tail < b.size - head && a[a.size - 1 - tail] == b[b.size - 1 - tail]) tail++
    val x = a.subList(head, a.size - tail)
    val y = b.subList(head, b.size - tail)

    val pieces = mutableListOf<DiffPiece>()
    fun put(kind: DiffKind, text: String) {
        if (text.isEmpty()) return
        val last = pieces.lastOrNull()
        if (last?.kind == kind) pieces[pieces.lastIndex] = DiffPiece(kind, last.text + text) else pieces += DiffPiece(kind, text)
    }
    put(DiffKind.SAME, a.subList(0, head).joinToString(""))
    if ((x.size + 1L) * (y.size + 1L) > MAX_DIFF_CELLS) {
        put(DiffKind.REMOVED, x.joinToString(""))
        put(DiffKind.ADDED, y.joinToString(""))
    } else {
        // common[i][j]: words shared by what is left of x from i and of y from j.
        val common = Array(x.size + 1) { IntArray(y.size + 1) }
        for (i in x.indices.reversed()) for (j in y.indices.reversed()) {
            common[i][j] = if (x[i] == y[j]) common[i + 1][j + 1] + 1 else maxOf(common[i + 1][j], common[i][j + 1])
        }
        var i = 0
        var j = 0
        while (i < x.size || j < y.size) {
            when {
                i < x.size && j < y.size && x[i] == y[j] -> { put(DiffKind.SAME, x[i]); i++; j++ }
                j == y.size || (i < x.size && common[i + 1][j] >= common[i][j + 1]) -> put(DiffKind.REMOVED, x[i++])
                else -> put(DiffKind.ADDED, y[j++])
            }
        }
    }
    put(DiffKind.SAME, a.subList(a.size - tail, a.size).joinToString(""))
    return pieces
}

private val WORDS = Regex("\\s+|\\S+")
