package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.R

class NationalMusicPlayer(context: Context) {
    private val appContext = context.applicationContext
    private var mediaPlayer: MediaPlayer? = null

    private var isMuted: Boolean = false
    private var isActive: Boolean = false
    private var isDucked: Boolean = false
    private var isReleased: Boolean = false

    private fun ensurePlayer(): MediaPlayer? {
        if (isReleased) return null
        mediaPlayer?.let { return it }
        val player = runCatching {
            MediaPlayer.create(appContext, R.raw.bgm_kebangsaan)?.apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                isLooping = true
            }
        }.getOrNull()
        mediaPlayer = player
        applyVolume()
        return player
    }

    fun setActive(active: Boolean) {
        if (isReleased) return
        isActive = active
        syncPlayback()
    }

    fun setMuted(muted: Boolean) {
        if (isReleased) return
        isMuted = muted
        syncPlayback()
    }

    fun setDucked(ducked: Boolean) {
        if (isReleased || isDucked == ducked) return
        isDucked = ducked
        applyVolume()
    }

    private fun syncPlayback() {
        if (isReleased) return
        if (isActive && !isMuted) {
            val player = ensurePlayer() ?: return
            applyVolume()
            runCatching {
                if (!player.isPlaying) {
                    player.start()
                }
            }
        } else {
            val player = mediaPlayer ?: return
            runCatching {
                if (player.isPlaying) {
                    player.pause()
                }
            }
        }
    }

    private fun applyVolume() {
        val vol = when {
            isMuted -> 0f
            isDucked -> DUCKED_VOLUME
            else -> NORMAL_VOLUME
        }
        runCatching {
            mediaPlayer?.setVolume(vol, vol)
        }
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        isActive = false
        runCatching {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
        }
        mediaPlayer = null
    }

    private companion object {
        const val NORMAL_VOLUME = 0.28f
        const val DUCKED_VOLUME = 0.13f
    }
}
