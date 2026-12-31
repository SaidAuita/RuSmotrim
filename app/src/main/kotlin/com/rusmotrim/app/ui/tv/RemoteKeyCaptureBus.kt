package com.rusmotrim.app.ui.tv

import android.view.KeyEvent
import com.rusmotrim.app.data.model.CustomRemoteColorBindings
import com.rusmotrim.app.data.model.RemoteColorKey
import com.rusmotrim.app.data.model.RemoteKeyBinding
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared key-learning & resolution bus for Dune HD / Android TV remote colored buttons (RED / GREEN / YELLOW / BLUE).
 * Allows users in Settings to bind ANY physical remote key (by keyCode / scanCode) to each color slot.
 */
object RemoteKeyCaptureBus {
    private val _listeningSlot = MutableStateFlow<RemoteColorKey?>(null)
    val listeningSlot: StateFlow<RemoteColorKey?> = _listeningSlot.asStateFlow()

    private val _capturedBindings = MutableSharedFlow<Pair<RemoteColorKey, RemoteKeyBinding>>(extraBufferCapacity = 2)
    val capturedBindings: SharedFlow<Pair<RemoteColorKey, RemoteKeyBinding>> = _capturedBindings.asSharedFlow()

    fun startListening(slot: RemoteColorKey) {
        _listeningSlot.value = slot
    }

    fun cancelListening() {
        _listeningSlot.value = null
    }

    fun isProtectedNavigationKey(keyCode: Int): Boolean =
        keyCode == KeyEvent.KEYCODE_DPAD_UP ||
            keyCode == KeyEvent.KEYCODE_DPAD_DOWN ||
            keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
            keyCode == KeyEvent.KEYCODE_DPAD_RIGHT ||
            keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
            keyCode == KeyEvent.KEYCODE_ENTER ||
            keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
            keyCode == KeyEvent.KEYCODE_BACK ||
            keyCode == KeyEvent.KEYCODE_ESCAPE ||
            keyCode == KeyEvent.KEYCODE_HOME ||
            keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
            keyCode == KeyEvent.KEYCODE_VOLUME_MUTE

    /**
     * Called from `MainActivity.dispatchKeyEvent`: if key learning is active, intercepts the pressed remote key
     * (except Back which cancels learning, and D-Pad/OK which stay reserved for navigation).
     */
    fun interceptIfListening(keyCode: Int, scanCode: Int, action: Int, repeatCount: Int, keyLabel: String): Boolean {
        val slot = _listeningSlot.value ?: return false
        if (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_ESCAPE) {
            if (action == KeyEvent.ACTION_UP) {
                _listeningSlot.value = null
            }
            return true
        }
        if (isProtectedNavigationKey(keyCode)) {
            return false
        }
        if (action == KeyEvent.ACTION_DOWN && repeatCount == 0 && (keyCode > 0 || scanCode > 0)) {
            val cleanLabel = keyLabel.removePrefix("KEYCODE_").ifBlank { "KEY_$keyCode" }
            _listeningSlot.value = null
            _capturedBindings.tryEmit(
                slot to RemoteKeyBinding(
                    keyCode = keyCode,
                    scanCode = scanCode,
                    keyLabel = cleanLabel,
                ),
            )
        }
        return true
    }

    fun resolveColorKey(
        keyCode: Int,
        scanCode: Int,
        customBindings: CustomRemoteColorBindings,
    ): RemoteColorKey? {
        // 1. User's custom binding overrides take top priority
        customBindings.matchCustomKey(keyCode, scanCode)?.let { return it }

        // 2. Built-in Dune R3 / Android TV / Desktop F9-F12 defaults (for slots not overridden to something else)
        return when {
            !customBindings.red.isConfigured && (
                keyCode == KeyEvent.KEYCODE_PROG_RED ||
                    keyCode == KeyEvent.KEYCODE_MENU ||
                    keyCode == KeyEvent.KEYCODE_F9 ||
                    scanCode == 398
                ) -> RemoteColorKey.RED

            !customBindings.green.isConfigured && (
                keyCode == KeyEvent.KEYCODE_PROG_GREEN ||
                    keyCode == KeyEvent.KEYCODE_F10 ||
                    scanCode == 399
                ) -> RemoteColorKey.GREEN

            !customBindings.yellow.isConfigured && (
                keyCode == KeyEvent.KEYCODE_PROG_YELLOW ||
                    keyCode == KeyEvent.KEYCODE_F11 ||
                    scanCode == 400
                ) -> RemoteColorKey.YELLOW

            !customBindings.blue.isConfigured && (
                keyCode == KeyEvent.KEYCODE_PROG_BLUE ||
                    keyCode == KeyEvent.KEYCODE_F12 ||
                    scanCode == 401
                ) -> RemoteColorKey.BLUE

            else -> null
        }
    }
}
