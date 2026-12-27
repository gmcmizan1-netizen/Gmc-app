package com.example.service

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

data class FeuServiceEvent(
    val userInput: String,
    val replyBn: String,
    val source: String = "OFFLINE",
    val actionLabel: String = ""
)

object FeuEventBus {
    private val _overlayRunning = MutableStateFlow(false)
    val overlayRunning: StateFlow<Boolean> = _overlayRunning.asStateFlow()

    private val _voiceServiceRunning = MutableStateFlow(false)
    val voiceServiceRunning: StateFlow<Boolean> = _voiceServiceRunning.asStateFlow()

    private val _events = MutableSharedFlow<FeuServiceEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<FeuServiceEvent> = _events.asSharedFlow()

    fun setOverlayRunning(running: Boolean) {
        _overlayRunning.value = running
    }

    fun setVoiceServiceRunning(running: Boolean) {
        _voiceServiceRunning.value = running
    }

    fun emitCommandEvent(event: FeuServiceEvent) {
        _events.tryEmit(event)
    }
}
