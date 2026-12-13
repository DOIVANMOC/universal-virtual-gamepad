package com.uvg.gamepad.overlay

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Trạng thái của nút nổi/gamepad để màn hình chính hiển thị. */
object OverlayStatus {
    data class S(
        val serviceRunning: Boolean = false,
        val gamepadEnabled: Boolean = false,
        val controlsVisible: Boolean = true,
        val editing: Boolean = false,
    )

    private val _state = MutableStateFlow(S())
    val state: StateFlow<S> = _state.asStateFlow()
    fun set(s: S) { _state.value = s }
}
