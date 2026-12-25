package com.wa.beastclient.data.media

/** Cuts a long video into pieces a status accepts. */
object StatusVideoSplitter {
    /** WhatsApp's limit for one status video (faq.whatsapp.com/823886715479103, checked 2026-12-25). */
    const val MAX_PART_MS = 90_000L

    /**
     * Start and end of each part. Parts are equally long, so the last one isn't a one second
     * leftover. A video that fits stays whole.
     */
    fun parts(durationMs: Long, maxPartMs: Long = MAX_PART_MS): List<LongRange> {
        if (durationMs <= 0L) return emptyList()
        // WhatsApp counts whole seconds, so a file a few frames over the limit still fits.
        val count = ((durationMs - 500L).coerceAtLeast(1L) + maxPartMs - 1) / maxPartMs
        return (0 until count).map { i -> (durationMs * i / count)..(durationMs * (i + 1) / count) }
    }
}
