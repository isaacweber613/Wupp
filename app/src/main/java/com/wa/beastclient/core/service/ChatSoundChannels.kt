package com.wa.beastclient.core.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import com.wa.beastclient.domain.accounts.AccountManager
import com.wa.beastclient.domain.chat.PrivateLabels

/**
 * Android ties a notification's sound to its channel and never lets an app change it afterwards.
 * So a chat with its own sound gets its own channel, and a new one whenever the sound changes.
 */
internal object ChatSoundChannels {
    private const val PREFIX = "chat_sound_"

    private fun chatPrefix(accountId: String, chatJid: String) = PREFIX + Integer.toHexString("$accountId|$chatJid".hashCode()) + "_"

    fun idFor(accountId: String, chatJid: String, sound: String): String =
        chatPrefix(accountId, chatJid) + Integer.toHexString(sound.hashCode())

    /** The channel for [chatJid], or [normal] when it has no sound of its own. */
    fun channelFor(manager: NotificationManager, chatJid: String, title: String, normal: String): String {
        val sound = PrivateLabels.sound(chatJid) ?: return normal
        val account = AccountManager.activeAccountId.value
        val id = idFor(account, chatJid, sound)
        if (manager.getNotificationChannel(id) == null) {
            dropOld(manager, account, chatJid)
            manager.createNotificationChannel(
                NotificationChannel(id, title, NotificationManager.IMPORTANCE_HIGH).apply {
                    enableVibration(true)
                    setShowBadge(true)
                    setSound(
                        sound.takeIf { it.isNotEmpty() }?.let(Uri::parse),
                        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build()
                    )
                }
            )
        }
        return id
    }

    /** Removes the channels of a chat's earlier sounds. */
    fun dropOld(manager: NotificationManager, accountId: String, chatJid: String) {
        val prefix = chatPrefix(accountId, chatJid)
        manager.notificationChannels.filter { it.id.startsWith(prefix) }.forEach { manager.deleteNotificationChannel(it.id) }
    }

    fun nameOf(context: Context, sound: String): String? =
        runCatching { RingtoneManager.getRingtone(context, Uri.parse(sound))?.getTitle(context) }.getOrNull()
}
