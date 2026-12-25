package com.wa.beastclient.domain.backup

import android.content.Context
import android.net.Uri
import android.system.ErrnoException
import android.system.OsConstants
import com.wa.beastclient.core.logging.AppLogManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ChatBackupState {
    data object Idle : ChatBackupState
    data class Working(val done: Int = 0, val total: Int = 0) : ChatBackupState
    data class BackedUp(val files: Int) : ChatBackupState
    data class RestoredChats(val messages: Int, val files: Int) : ChatBackupState

    /** [kind] is null for anything without words of its own. */
    data class Failed(val kind: BackupException.Kind?) : ChatBackupState
}

/** Runs a backup or restore outside any screen, so leaving the page doesn't cut it off. One at a time. */
object ChatBackupRunner {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<ChatBackupState>(ChatBackupState.Idle)
    val state: StateFlow<ChatBackupState> = _state.asStateFlow()

    fun backUp(context: Context, target: Uri, password: CharArray, withMedia: Boolean, ownJid: String) = run(password) {
        ChatBackupState.BackedUp(
            ChatBackup.write(context.applicationContext, target, password, withMedia, ownJid, ::progress).files
        )
    }

    fun restore(context: Context, source: Uri, password: CharArray, ownJid: String) = run(password) {
        val result = ChatBackup.restore(context.applicationContext, source, password, ownJid, ::progress)
        ChatBackupState.RestoredChats(result.messages, result.files)
    }

    /** Forgets the last result once it has been seen. */
    fun clear() {
        if (_state.value !is ChatBackupState.Working) _state.value = ChatBackupState.Idle
    }

    private fun progress(done: Int, total: Int) {
        _state.value = ChatBackupState.Working(done, total)
    }

    private fun run(password: CharArray, work: () -> ChatBackupState) {
        synchronized(this) {
            if (_state.value is ChatBackupState.Working) return
            _state.value = ChatBackupState.Working()
        }
        scope.launch {
            _state.value = try {
                work()
            } catch (e: Exception) {
                AppLogManager.log("WARN", "ChatBackup", "failed: ${e.javaClass.simpleName} ${(e as? BackupException)?.kind ?: ""}", e)
                ChatBackupState.Failed(kindOf(e))
            } finally {
                password.fill('\u0000')
            }
        }
    }

    internal fun kindOf(e: Exception): BackupException.Kind? = when {
        e is BackupException -> e.kind
        generateSequence<Throwable>(e) { it.cause }.any { it is ErrnoException && it.errno == OsConstants.ENOSPC } ->
            BackupException.Kind.NO_SPACE
        e is SecurityException || e is java.io.FileNotFoundException -> BackupException.Kind.NO_ACCESS
        e is java.util.zip.ZipException || e is org.json.JSONException -> BackupException.Kind.DAMAGED
        else -> null
    }
}
