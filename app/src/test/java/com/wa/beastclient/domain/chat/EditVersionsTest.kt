package com.wa.beastclient.domain.chat

import com.wa.beastclient.data.db.MessageEditEntity
import com.wa.beastclient.data.db.MessageEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class EditVersionsTest {
    private val message = MessageEntity(
        id = "M", chatJid = "a@s.whatsapp.net", senderJid = "a@s.whatsapp.net",
        timestamp = 100L, body = "third", isEdited = true, editedAt = 300L
    )

    @Test
    fun everyWordingHasTheTimeItWasWritten() {
        val edits = listOf(
            MessageEditEntity(messageId = "M", oldText = "first", editedAt = 200L),
            MessageEditEntity(messageId = "M", oldText = "second", editedAt = 300L)
        )
        assertEquals(
            listOf(
                MessageVersion("third", 300L, "second"),
                MessageVersion("second", 200L, "first"),
                MessageVersion("first", 100L, null)
            ),
            messageVersions(message, edits)
        )
    }

    @Test
    fun withoutSavedEditsThereIsOnlyTheCurrentWording() {
        assertEquals(listOf(MessageVersion("third", 300L, null)), messageVersions(message, emptyList()))
    }

    @Test
    fun changedWordsAreMarked() {
        assertEquals(
            listOf(
                DiffPiece(DiffKind.SAME, "Meet at "),
                DiffPiece(DiffKind.REMOVED, "8"),
                DiffPiece(DiffKind.ADDED, "9"),
                DiffPiece(DiffKind.SAME, " tonight")
            ),
            wordDiff("Meet at 8 tonight", "Meet at 9 tonight")
        )
        assertEquals(listOf(DiffPiece(DiffKind.SAME, "same")), wordDiff("same", "same"))
        assertEquals(listOf(DiffPiece(DiffKind.ADDED, "new")), wordDiff("", "new"))
    }

    @Test
    fun bothWordingsCanBeReadBackAlsoFromAVeryLongRewrite() {
        val short = "a b c d e f" to "b x d y f a"
        val long = List(3_000) { "old$it" }.joinToString(" ") to List(3_000) { "new$it" }.joinToString(" ")
        listOf(short, long).forEach { (old, new) ->
            val diff = wordDiff(old, new)
            assertEquals(old, diff.filter { it.kind != DiffKind.ADDED }.joinToString("") { it.text })
            assertEquals(new, diff.filter { it.kind != DiffKind.REMOVED }.joinToString("") { it.text })
        }
    }
}
