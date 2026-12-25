package com.wa.beastclient.data.media

import android.app.ActivityManager
import android.content.Context
import java.io.File

/**
 * Posting a status holds the whole file in memory, together with its encrypted copy. A file that
 * doesn't fit would close the app, so it is refused before it is read.
 */
internal object StatusMemoryGuard {
    /** The file, its encrypted copy, and the copy that is on its way out. */
    private const val COPIES = 3

    fun fits(context: Context, file: File): Boolean {
        val memory = ActivityManager.MemoryInfo()
        context.getSystemService(ActivityManager::class.java)?.getMemoryInfo(memory) ?: return true
        return fits(file.length(), memory.availMem, memory.threshold)
    }

    /** [threshold] is where Android starts closing apps; stay above it. */
    internal fun fits(fileBytes: Long, freeBytes: Long, threshold: Long): Boolean =
        fileBytes <= (freeBytes - threshold).coerceAtLeast(0L) / COPIES
}
