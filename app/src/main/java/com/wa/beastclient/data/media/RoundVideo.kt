package com.wa.beastclient.data.media

import com.wa.beastclient.data.db.MessageEntity

/**
 * Round video messages. They are ordinary videos in a field of their own, so a message keeps the
 * type VIDEO (downloads, storage and forwarding work as for any video) and its card data says round.
 */
object RoundVideo {
    /** WhatsApp's own limit. */
    const val MAX_MS = 60_000L

    /** Shorter than this is a slip of the finger, as for a voice message. */
    const val MIN_MS = 1_000L

    /** Width and height of what is sent. Every app cuts the circle itself. */
    const val SIDE_PX = 480
    const val BITRATE = 1_200_000

    /** The quality word the engine side reads as "send this as a round video". */
    const val WIRE_MODE = "ptv"
    const val CARD_JSON = """{"ptv":true}"""

    fun isRound(msg: MessageEntity): Boolean =
        msg.msgType == "VIDEO" && !msg.isViewOnce && msg.interactiveJson.startsWith("{\"ptv\":true")
}
