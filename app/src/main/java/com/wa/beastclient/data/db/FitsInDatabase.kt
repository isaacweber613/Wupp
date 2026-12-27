package com.wa.beastclient.data.db

/**
 * Android can't read back a database row over 2 MB: opening the chat it is in would crash every
 * time. WhatsApp's own apps stop at this many characters, so only a broken or hostile message is
 * ever longer, and only its start is kept.
 */
internal const val MAX_MESSAGE_CHARS = 65_536

/** Enough for the line in the chat list and the reply bar, which show a few lines at most. */
internal const val MAX_PREVIEW_CHARS = 1_000

/** The start of the text, never cut inside an emoji. */
internal fun String.startOf(max: Int): String = when {
    length <= max -> this
    Character.isHighSurrogate(this[max - 1]) -> substring(0, max - 1)
    else -> substring(0, max)
}

/** Cut data can't be read, so what is too long to be real is left out whole. */
private fun String.orNothingOver(max: Int): String = if (length <= max) this else ""

internal fun MessageEntity.fitForDatabase(): MessageEntity {
    val fits = maxOf(body.length, quotedBody?.length ?: 0, audioTranscript?.length ?: 0) <= MAX_PREVIEW_CHARS &&
        interactiveJson.length + waveformCsv.length + mentionsCsv.length + linkUrl.length + linkTitle.length +
        linkDescription.length + reactionSummary.length + senderName.length <= MAX_MESSAGE_CHARS
    if (fits) return this
    return copy(
        body = body.startOf(MAX_MESSAGE_CHARS),
        senderName = senderName.startOf(MAX_PREVIEW_CHARS),
        quotedBody = quotedBody?.startOf(MAX_PREVIEW_CHARS),
        audioTranscript = audioTranscript?.startOf(MAX_MESSAGE_CHARS),
        linkTitle = linkTitle.startOf(MAX_PREVIEW_CHARS),
        linkDescription = linkDescription.startOf(MAX_PREVIEW_CHARS),
        linkUrl = linkUrl.orNothingOver(MAX_MESSAGE_CHARS),
        mentionsCsv = mentionsCsv.orNothingOver(MAX_MESSAGE_CHARS),
        waveformCsv = waveformCsv.orNothingOver(MAX_MESSAGE_CHARS),
        reactionSummary = reactionSummary.orNothingOver(MAX_MESSAGE_CHARS),
        interactiveJson = interactiveJson.orNothingOver(4 * MAX_MESSAGE_CHARS)
    )
}

internal fun StatusEntity.fitForDatabase(): StatusEntity =
    if (caption.length <= MAX_MESSAGE_CHARS) this else copy(caption = caption.startOf(MAX_MESSAGE_CHARS))
