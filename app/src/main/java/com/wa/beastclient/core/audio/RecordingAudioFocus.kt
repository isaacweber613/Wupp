package com.wa.beastclient.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager

/**
 * Pauses other apps' music while a voice message is being recorded, and hands the sound back when
 * it ends. Everything runs on [AudioServiceThread], so a slow audio service can't hold up the mic button.
 */
object RecordingAudioFocus {
    private var held: Pair<AudioManager, AudioFocusRequest>? = null

    fun request(context: Context) {
        val manager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        AudioServiceThread.post {
            if (held != null) return@post
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setOnAudioFocusChangeListener { }
                .build()
            val granted = runCatching { manager.requestAudioFocus(request) }.getOrNull()
            if (granted == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) held = manager to request
        }
    }

    fun release() {
        AudioServiceThread.post {
            held?.let { (manager, request) -> runCatching { manager.abandonAudioFocusRequest(request) } }
            held = null
        }
    }
}
