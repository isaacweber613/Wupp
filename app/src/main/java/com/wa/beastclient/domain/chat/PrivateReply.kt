package com.wa.beastclient.domain.chat

import com.wa.beastclient.data.db.MessageEntity

/**
 * "Reply privately": answers a group message in the private chat with its sender. Holds the
 * message from the tap in the group until that private chat opens and quotes it.
 */
object PrivateReply {
    private var waiting: Pair<String, MessageEntity>? = null

    fun start(directChatJid: String, message: MessageEntity) {
        waiting = directChatJid to message
    }

    /** The message to quote when [chatJid] opens. Given out once; opening another chat drops it. */
    fun take(chatJid: String): MessageEntity? {
        val (jid, message) = waiting ?: return null
        waiting = null
        return message.takeIf { jid == chatJid }
    }

    fun isAvailable(message: MessageEntity): Boolean =
        message.chatJid.endsWith("@g.us") &&
            !message.isFromMe &&
            message.senderJid.contains("@") &&
            !message.senderJid.endsWith("@g.us") &&
            message.msgType.uppercase() !in setOf("CALL", "SYSTEM")

    /**
     * Who wrote [quoted], the way the bridge wants it. A quote from a group in another chat also
     * names the group ("sender|group"), so the other phone can show and open it.
     */
    fun quoteSource(quoted: MessageEntity?, chatJid: String): String {
        val sender = quoted?.senderJid.orEmpty()
        val from = quoted?.chatJid.orEmpty()
        return if (sender.isNotBlank() && from.endsWith("@g.us") && from != chatJid) "$sender|$from" else sender
    }
}
