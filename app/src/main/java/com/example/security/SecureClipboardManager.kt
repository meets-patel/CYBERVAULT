package com.example.security

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ClipboardCountdownState(
    val active: Boolean = false,
    val label: String = "",
    val remainingSeconds: Int = 0
)

/**
 * Copies sensitive secrets with Android's EXTRA_IS_SENSITIVE flag and auto-wipes
 * the clipboard after the configured timeout.
 */
class SecureClipboardManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    private var clearJob: Job? = null

    private val _state = MutableStateFlow(ClipboardCountdownState())
    val state: StateFlow<ClipboardCountdownState> = _state.asStateFlow()

    fun copySensitive(label: String, secret: String, autoClearSeconds: Int) {
        val clip = ClipData.newPlainText(label, secret)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        clipboard.setPrimaryClip(clip)

        clearJob?.cancel()
        if (autoClearSeconds <= 0) {
            _state.value = ClipboardCountdownState(active = false)
            return
        }

        clearJob = scope.launch {
            for (sec in autoClearSeconds downTo 1) {
                _state.value = ClipboardCountdownState(
                    active = true,
                    label = label,
                    remainingSeconds = sec
                )
                delay(1000L)
            }
            clearNow()
        }
    }

    fun clearNow() {
        clearJob?.cancel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { clipboard.clearPrimaryClip() }
        } else {
            clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
        }
        _state.value = ClipboardCountdownState(active = false)
    }
}
