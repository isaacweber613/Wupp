package com.wa.beastclient.domain.status

import android.content.Context
import com.wa.beastclient.core.service.LocallySeenStatuses
import com.wa.beastclient.data.db.StatusEntity
import com.wa.beastclient.domain.accounts.AccountManager
import java.io.File

/**
 * Posting someone's status again as your own. It opens in the add-status screen first and goes out
 * as an ordinary status of yours: the engine can't mark a post as reshared or name who made it.
 */
object StatusRepost {
    private const val PREFS_BASE = "wupp_private_statuses"
    private const val KEY_IDS = "ids"

    private fun prefs(context: Context) = AccountManager.getScopedPreferences(context.applicationContext, PREFS_BASE)

    /** Remembers a status its owner shared with a few people only (or as view once). */
    @Synchronized
    fun markPrivate(context: Context, statusId: String) {
        val known = LocallySeenStatuses.decode(prefs(context).getString(KEY_IDS, null).orEmpty())
        if (statusId.isBlank() || statusId in known) return
        val ids = LocallySeenStatuses.withAdded(known, statusId)
        prefs(context).edit().putString(KEY_IDS, LocallySeenStatuses.encode(ids)).apply()
    }

    fun isPrivate(context: Context, statusId: String): Boolean =
        statusId in LocallySeenStatuses.decode(prefs(context).getString(KEY_IDS, null).orEmpty())

    /** Text, or a photo or video that is on the phone; not one its owner deleted. Voice has no repost. */
    fun canRepost(status: StatusEntity, isPrivate: Boolean, fileReady: Boolean): Boolean {
        if (isPrivate || status.isRevoked) return false
        val mime = status.mimeType.lowercase()
        return when (status.msgType.uppercase()) {
            "TEXT" -> status.caption.isNotBlank()
            "IMAGE" -> fileReady && (mime.isBlank() || mime.startsWith("image/"))
            "VIDEO" -> fileReady && (mime.isBlank() || mime.startsWith("video/"))
            else -> false
        }
    }

    fun fileOf(status: StatusEntity): File? =
        status.localMediaPath?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.length() > 0L }
}
