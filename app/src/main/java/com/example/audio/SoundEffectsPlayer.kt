package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.R
import java.util.concurrent.ConcurrentHashMap

class SoundEffectsPlayer(context: Context) {
    private val loadedSounds = ConcurrentHashMap.newKeySet<Int>()

    @Volatile
    private var isMuted: Boolean = false

    @Volatile
    private var isReleased: Boolean = false

    private val soundPool: SoundPool?
    private val placeSoundId: Int
    private val clearSoundId: Int
    private val quizCorrectSoundId: Int
    private val gameOverSoundId: Int

    init {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val pool = runCatching {
            SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(attributes)
                .build()
        }.getOrNull()

        soundPool = pool
        if (pool != null) {
            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    loadedSounds.add(sampleId)
                }
            }
            placeSoundId = pool.load(context, R.raw.sfx_place, 1)
            clearSoundId = pool.load(context, R.raw.sfx_clear, 1)
            quizCorrectSoundId = pool.load(context, R.raw.sfx_quiz_correct, 1)
            gameOverSoundId = pool.load(context, R.raw.sfx_game_over, 1)
        } else {
            placeSoundId = 0
            clearSoundId = 0
            quizCorrectSoundId = 0
            gameOverSoundId = 0
        }
    }

    fun setMuted(muted: Boolean) {
        isMuted = muted
    }

    fun playPlace() {
        playSound(soundId = placeSoundId, volume = 0.85f, rate = 1.0f)
    }

    fun playLineClear(linesCount: Int) {
        val rate = when {
            linesCount >= 3 -> 1.14f
            linesCount == 2 -> 1.07f
            else -> 1.0f
        }
        playSound(soundId = clearSoundId, volume = 0.95f, rate = rate)
    }

    fun playQuizCorrect() {
        playSound(soundId = quizCorrectSoundId, volume = 0.85f, rate = 1.0f)
    }

    fun playGameOver() {
        playSound(soundId = gameOverSoundId, volume = 0.8f, rate = 1.0f)
    }

    private fun playSound(soundId: Int, volume: Float, rate: Float) {
        if (isMuted || isReleased || soundId == 0) return
        if (soundId !in loadedSounds) return
        soundPool?.play(soundId, volume, volume, 1, 0, rate)
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        loadedSounds.clear()
        soundPool?.release()
    }
}
