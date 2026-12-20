package com.example.utils

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.PowerRescueRepository

object HapticsHelper {
    private const val CONFIRMATION_DURATION_MS = 25L

    fun triggerIfEnabled(context: Context) {
        if (!PowerRescueRepository.currentSettings(context).hapticFeedbackEnabled) return
        triggerConfirmation(context)
    }

    @Suppress("DEPRECATION")
    fun triggerConfirmation(context: Context) {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator?.hasVibrator() != true) return
        runCatching {
            val effect = VibrationEffect.createOneShot(
                CONFIRMATION_DURATION_MS,
                VibrationEffect.DEFAULT_AMPLITUDE,
            )
            vibrator.vibrate(effect)
        }
    }
}
