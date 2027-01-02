package com.uom.vvdmc.dr.ui

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

enum class HapticIntensity(
    val key: String,
    val label: String,
    val subtitle: String,
    val durationMs: Long,
    val amplitude: Int,
    val predefinedEffect: Int
) {
    OFF("OFF", "Off", "Vibration disabled", 0L, 0, -1),
    LIGHT("LIGHT", "Light", "Subtle gentle tap", 12L, 65, VibrationEffect.EFFECT_TICK),
    MEDIUM("MEDIUM", "Medium", "Balanced button tap", 20L, 145, VibrationEffect.EFFECT_CLICK),
    STRONG("STRONG", "Strong", "Crisp strong tap", 34L, 240, VibrationEffect.EFFECT_HEAVY_CLICK);

    companion object {
        fun fromKey(key: String?): HapticIntensity {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: MEDIUM
        }
    }
}

object AppHaptics {
    private const val PREFS_NAME = "pdf_bills_prefs"
    private const val KEY_HAPTIC_INTENSITY = "haptic_intensity"

    @Volatile
    private var initialized = false

    private val _intensityFlow = MutableStateFlow(HapticIntensity.MEDIUM)
    val intensityFlow: StateFlow<HapticIntensity> = _intensityFlow.asStateFlow()

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            _intensityFlow.value = HapticIntensity.fromKey(prefs.getString(KEY_HAPTIC_INTENSITY, HapticIntensity.MEDIUM.key))
            initialized = true
        }
    }

    fun getIntensity(context: Context): HapticIntensity {
        init(context)
        return _intensityFlow.value
    }

    fun setIntensity(context: Context, intensity: HapticIntensity) {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_HAPTIC_INTENSITY, intensity.key) }
        _intensityFlow.value = intensity
        initialized = true
        if (intensity != HapticIntensity.OFF) {
            performVibration(appCtx, intensity)
        }
    }

    fun trigger(context: Context) {
        init(context)
        val intensity = _intensityFlow.value
        if (intensity == HapticIntensity.OFF) return
        performVibration(context.applicationContext, intensity)
    }

    private fun performVibration(context: Context, intensity: HapticIntensity) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            val effect = if (vibrator.hasAmplitudeControl()) {
                VibrationEffect.createOneShot(intensity.durationMs, intensity.amplitude)
            } else {
                VibrationEffect.createPredefined(intensity.predefinedEffect)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_TOUCH)
                    .build()
                vibrator.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(effect)
            }
        } catch (_: Exception) {
        }
    }

    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}

class AppComposeHapticFeedback(private val context: Context) : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        AppHaptics.trigger(context)
    }
}

/**
 * Triggers haptic feedback when the user physically swipes a [PagerState] to a different page.
 * Ignores initial composition and programmatic [PagerState.animateScrollToPage] / [PagerState.scrollToPage] calls
 * so tab/button taps that already invoke [AppHaptics.trigger] do not double-vibrate.
 */
@Composable
fun PagerSwipeHaptics(pagerState: PagerState) {
    val context = LocalContext.current
    var sawUserDrag by remember(pagerState) { mutableStateOf(false) }

    LaunchedEffect(pagerState) {
        launch {
            pagerState.interactionSource.interactions.collect { interaction ->
                if (interaction is DragInteraction.Start) {
                    sawUserDrag = true
                }
            }
        }
        launch {
            snapshotFlow { pagerState.currentPage }
                .distinctUntilChanged()
                .drop(1)
                .collect {
                    if (sawUserDrag) {
                        AppHaptics.trigger(context)
                    }
                }
        }
        launch {
            snapshotFlow { pagerState.isScrollInProgress }
                .distinctUntilChanged()
                .collect { isScrolling ->
                    if (!isScrolling) {
                        sawUserDrag = false
                    }
                }
        }
    }
}
