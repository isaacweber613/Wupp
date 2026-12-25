package com.wa.beastclient.data.media

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.wa.beastclient.core.service.WaRealtimeService
import com.wa.beastclient.data.db.MessageEntity
import com.wa.beastclient.data.db.WaUiDatabase
import com.wa.beastclient.ui.components.buildDocumentExportFileName
import com.wa.beastclient.ui.components.resolveDocumentMimeType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Saves or shares many photos, videos, voice notes and files at once. */
object BulkMedia {
    private val TYPES = setOf("IMAGE", "VIDEO", "PTT", "AUDIO", "DOCUMENT")

    class ReadyFile(val message: MessageEntity, val file: File, val name: String, val mime: String)

    /** View-once media is left out: it has its own rules. */
    fun canTake(m: MessageEntity): Boolean = !m.isViewOnce && !m.isDeletedBySender && m.msgType.uppercase() in TYPES

    private fun localFile(m: MessageEntity): File? =
        m.localMediaPath?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.isFile && it.length() > 0L }

    /**
     * Finds each file, downloading the missing ones one after another. Files WhatsApp no longer has
     * are left out of the result.
     */
    suspend fun ready(context: Context, messages: List<MessageEntity>): List<ReadyFile> = withContext(Dispatchers.IO) {
        val dao = WaUiDatabase.getInstance(context).waDao()
        val used = HashSet<String>()
        messages.filter(::canTake).sortedBy { it.timestamp }.mapNotNull { asked ->
            var m = dao.getMessage(asked.id) ?: asked
            if (localFile(m) == null) {
                WaRealtimeService.requestMediaDownload(context, m, userInitiated = true)
                // The id leaves this set when the download is done, refused or given up.
                WaRealtimeService.downloadingMediaIds.first { asked.id !in it }
                m = dao.getMessage(asked.id) ?: m
            }
            val file = localFile(m) ?: return@mapNotNull null
            val mime = mimeOf(m, file)
            ReadyFile(m, file, uniqueName(nameOf(m, file), used), mime)
        }
    }

    internal fun mimeOf(m: MessageEntity, file: File): String = when (m.msgType.uppercase()) {
        "DOCUMENT" -> resolveDocumentMimeType(m, file)
        "IMAGE" -> m.mimeType.substringBefore(';').trim().takeIf { it.startsWith("image/") } ?: "image/jpeg"
        "VIDEO" -> m.mimeType.substringBefore(';').trim().takeIf { it.startsWith("video/") } ?: "video/mp4"
        else -> m.mimeType.substringBefore(';').trim().takeIf { it.startsWith("audio/") } ?: "audio/ogg"
    }

    /** Names a person can read and sort, such as "Voice 2026-12-25 14.20.05.ogg". */
    internal fun nameOf(m: MessageEntity, file: File): String {
        if (m.msgType.equals("DOCUMENT", ignoreCase = true)) return buildDocumentExportFileName(m, file)
        val kind = when (m.msgType.uppercase()) {
            "IMAGE" -> "Photo"
            "VIDEO" -> "Video"
            "PTT" -> "Voice"
            else -> "Audio"
        }
        val time = SimpleDateFormat("yyyy-MM-dd HH.mm.ss", Locale.US).format(Date(m.timestamp))
        val ext = file.extension.ifBlank { if (kind == "Photo") "jpg" else if (kind == "Video") "mp4" else "ogg" }
        return "$kind $time.$ext"
    }

    internal fun uniqueName(name: String, used: MutableSet<String>): String {
        if (used.add(name.lowercase())) return name
        val base = name.substringBeforeLast('.', name)
        val ext = name.substringAfterLast('.', "").let { if (it.isEmpty()) "" else ".$it" }
        var n = 2
        while (!used.add("$base ($n)$ext".lowercase())) n++
        return "$base ($n)$ext"
    }

    /** One type for all when they match, else the widest that still fits. */
    internal fun commonMime(mimes: List<String>): String {
        if (mimes.distinct().size == 1) return mimes.first()
        val families = mimes.map { it.substringBefore('/') }.distinct()
        return if (families.size == 1) "${families.first()}/*" else "*/*"
    }

    /** The share sheet for [files]. Small copies carry the readable names. */
    suspend fun shareIntent(context: Context, files: List<ReadyFile>): Intent = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "bulk_share").apply { deleteRecursively(); mkdirs() }
        val uris = ArrayList<Uri>(files.size)
        for (f in files) {
            // Photos and videos go out as they are: they can be large, and nobody reads their names.
            val visual = f.mime.startsWith("image/") || f.mime.startsWith("video/")
            val out = if (visual) f.file else f.file.copyTo(File(dir, f.name.replace('/', '_')), overwrite = true)
            uris += FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", out)
        }
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris.first())
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        }
        intent.type = commonMime(files.map { it.mime })
        intent.clipData = ClipData.newRawUri(null, uris.first()).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        Intent.createChooser(intent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
