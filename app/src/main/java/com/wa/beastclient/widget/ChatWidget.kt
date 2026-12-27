package com.wa.beastclient.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import com.wa.beastclient.TealoActivity
import com.wa.beastclient.R
import com.wa.beastclient.core.i18n.appString
import com.wa.beastclient.core.shortcuts.AppShortcutManager
import com.wa.beastclient.data.db.ChatEntity
import com.wa.beastclient.data.db.WaUiDatabase
import com.wa.beastclient.domain.accounts.AccountManager
import com.wa.beastclient.domain.chat.PrivateLabels
import com.wa.beastclient.domain.security.AppLockManager
import com.wa.beastclient.domain.security.AppLockMode
import com.wa.beastclient.domain.stealth.GlobalStealthConfig
import com.wa.beastclient.domain.stealth.StealthMatrixManager
import com.wa.beastclient.ui.screens.chatListTitle
import com.wa.beastclient.ui.screens.resolveChatSubtitlePreview
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import java.text.DateFormat

/** One line of the widget, with everything private already taken out. */
internal data class WidgetRow(val jid: String, val name: String, val preview: String, val time: Long, val unread: Int, val photo: String?)

/** What the widget shows: rows, or one sentence instead of them. */
internal data class WidgetContent(val account: String, val rows: List<WidgetRow>, val appLocked: Boolean)

/**
 * The newest chats on the home screen. Anyone holding the phone can read it, so locked and archived
 * chats never show, and with App Lock on it shows no chats at all.
 */
class ChatWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = refresh(context)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = refresh(context)

    /** Draws now, and keeps the process awake until that is done. */
    private fun refresh(context: Context) {
        val app = context.applicationContext
        val done = goAsync()
        scope.launch {
            try {
                draw(app, content(app).first())
            } catch (e: Exception) {
                Log.w(TAG, "Widget update failed: ${e.message}")
            } finally {
                done.finish()
            }
        }
        watch(app)
    }

    companion object {
        private const val TAG = "ChatWidget"
        private const val MAX_ROWS = 8
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        private var watching: Job? = null

        private fun ids(context: Context): IntArray =
            AppWidgetManager.getInstance(context)?.getAppWidgetIds(ComponentName(context, ChatWidget::class.java)) ?: IntArray(0)

        /** Follows the chat list while the app runs. Costs nothing when there is no widget. */
        @Synchronized
        fun watch(context: Context) {
            val app = context.applicationContext
            if (watching?.isActive == true || runCatching { ids(app).isEmpty() }.getOrDefault(true)) return
            watching = scope.launch {
                content(app).collectLatest {
                    runCatching { draw(app, it) }.onFailure { e -> Log.w(TAG, "Widget update failed: ${e.message}") }
                    // A burst of messages is drawn once more at its end, not for each message.
                    delay(1_000)
                }
            }
        }

        @OptIn(ExperimentalCoroutinesApi::class)
        private fun content(app: Context) = AccountManager.accountGeneration.flatMapLatest {
            PrivateLabels.init(app)
            combine(
                WaUiDatabase.getInstance(app).waDao().observeChats(false),
                StealthMatrixManager.config, AppLockManager.config, PrivateLabels.data
            ) { chats, privacy, lock, _ ->
                contentFor(AccountManager.activeAccountId.value, chats, privacy, lock.mode != AppLockMode.OFF)
            }
        }.distinctUntilChanged().flowOn(Dispatchers.IO)

        internal fun contentFor(account: String, chats: List<ChatEntity>, privacy: GlobalStealthConfig, appLock: Boolean): WidgetContent {
            if (appLock) return WidgetContent(account, emptyList(), true)
            val rows = chats.filter { AppShortcutManager.isEligibleForDynamicShortcut(it) && it.lastMessageTimestamp > 0 }
                .sortedByDescending { it.lastMessageTimestamp }
                .take(MAX_ROWS)
                .map { chat ->
                    val hideName = privacy.hidesNamesIn(chat.jid)
                    WidgetRow(
                        jid = chat.jid,
                        name = StealthMatrixManager.maskChatTitleIfHidden(chatListTitle(chat), chat.isGroup, isChannel = false, hideNames = hideName),
                        // The preview of a group names its sender, so it goes together with the names.
                        preview = if (privacy.notifyShowPreview && !hideName) resolveChatSubtitlePreview(chat.copy(chatPresence = "")) else "",
                        time = chat.lastMessageTimestamp,
                        unread = chat.unreadCount,
                        photo = (PrivateLabels.photo(chat.jid) ?: chat.avatarPath).takeUnless { privacy.hidesDpsIn(chat.jid) }
                    )
                }
            return WidgetContent(account, rows, false)
        }

        private fun draw(app: Context, content: WidgetContent) {
            val manager = AppWidgetManager.getInstance(app)
            val icons = content.rows.associate { it.jid to AppShortcutManager.widgetPhoto(it.name, it.jid, it.photo) }
            ids(app).forEach { id ->
                // The launcher gives the height it has in portrait here.
                val height = manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: 200
                val views = RemoteViews(app.packageName, R.layout.widget_chats)
                views.setOnClickPendingIntent(android.R.id.background, open(app, null, content.account))
                val room = ((height - 52) / 60).coerceIn(1, MAX_ROWS)
                val rows = content.rows.take(room)
                // The rows share the whole height, so no strip stays empty below them.
                views.setFloat(R.id.widget_rows, "setWeightSum", room.toFloat())
                views.setViewVisibility(R.id.widget_message, if (rows.isEmpty()) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.widget_rows, if (rows.isEmpty()) View.GONE else View.VISIBLE)
                views.setTextViewText(R.id.widget_message, appString(if (content.appLocked) R.string.chat_widget_locked else R.string.chat_widget_empty))
                views.removeAllViews(R.id.widget_rows)
                rows.forEach { row ->
                    val line = RemoteViews(app.packageName, R.layout.widget_chat_row)
                    line.setTextViewText(R.id.widget_name, row.name)
                    line.setTextViewText(R.id.widget_preview, row.preview)
                    line.setTextViewText(R.id.widget_time, time(row.time))
                    line.setTextViewText(R.id.widget_unread, if (row.unread > 99) "99+" else row.unread.toString())
                    line.setViewVisibility(R.id.widget_unread, if (row.unread > 0) View.VISIBLE else View.GONE)
                    line.setImageViewBitmap(R.id.widget_photo, icons[row.jid])
                    line.setOnClickPendingIntent(R.id.widget_row, open(app, row.jid, content.account))
                    views.addView(R.id.widget_rows, line)
                }
                manager.updateAppWidget(id, views)
            }
        }

        /** The time today, the date before that. */
        private fun time(at: Long): CharSequence = android.text.format.DateUtils.formatSameDayTime(
            at, System.currentTimeMillis(), DateFormat.SHORT, DateFormat.SHORT
        )

        private fun open(app: Context, jid: String?, account: String): PendingIntent {
            val intent = Intent(app, TealoActivity::class.java).apply {
                action = if (jid == null) Intent.ACTION_MAIN else AppShortcutManager.ACTION_SHORTCUT_OPEN_CHAT
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                if (jid != null) {
                    putExtra("open_chat_jid", jid)
                    putExtra(AppShortcutManager.EXTRA_SHORTCUT_ACCOUNT_ID, account)
                }
            }
            return PendingIntent.getActivity(
                app, ("widget_" + jid.orEmpty()).hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
