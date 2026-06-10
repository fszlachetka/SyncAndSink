package com.example.syncandsink.util

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.syncandsink.R

class SoundAndHapticManager(private val context: Context) {
    private val soundPool: SoundPool
    private var hitSoundId: Int = 0
    private var missSoundId: Int = 0
    private var stormSoundId: Int = 0

    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        vibratorManager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    init {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(5)
            .setAudioAttributes(audioAttributes)
            .build()

        // Załaduj dźwięki z raw
        hitSoundId = soundPool.load(context, R.raw.hit, 1)
        missSoundId = soundPool.load(context, R.raw.miss, 1)
        stormSoundId = soundPool.load(context, R.raw.storm, 1)
    }

    fun playHitSound() {
        soundPool.play(hitSoundId, 1f, 1f, 1, 0, 1f)
    }

    fun playMissSound() {
        soundPool.play(missSoundId, 1f, 1f, 1, 0, 1f)
    }

    fun playStormSound() {
        soundPool.play(stormSoundId, 1f, 1f, 1, 0, 1f)
    }

    fun vibrate(isHit: Boolean) {
        if (isHit) {
            // Mocna, dłuższa wibracja dla trafienia
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(300)
            }
        } else {
            // Krótki, delikatny impuls dla pudła
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(50, 100))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(50)
            }
        }
    }

    fun release() {
        soundPool.release()
    }
}
