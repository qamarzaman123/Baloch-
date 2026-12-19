package com.example.engine

import com.example.model.CommandEvent
import com.example.model.ListeningState
import com.example.model.PendingAutomation
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared coordinator bridging the UI, background SpeechRecognizer service,
 * and Accessibility Service without tight coupling or memory leaks.
 */
object AutomationCoordinator {
    private const val DEFAULT_TIMEOUT_MS = 25_000L

    private val _listeningState = MutableStateFlow(ListeningState.IDLE)
    val listeningState: StateFlow<ListeningState> = _listeningState.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _lastTranscript = MutableStateFlow("")
    val lastTranscript: StateFlow<String> = _lastTranscript.asStateFlow()

    private val _lastActionText = MutableStateFlow("")
    val lastActionText: StateFlow<String> = _lastActionText.asStateFlow()

    private val _lastActionSuccess = MutableStateFlow<Boolean?>(null)
    val lastActionSuccess: StateFlow<Boolean?> = _lastActionSuccess.asStateFlow()

    private val _accessibilityConnected = MutableStateFlow(false)
    val accessibilityConnected: StateFlow<Boolean> = _accessibilityConnected.asStateFlow()

    private val _pendingAutomation = MutableStateFlow<PendingAutomation?>(null)
    val pendingAutomation: StateFlow<PendingAutomation?> = _pendingAutomation.asStateFlow()

    private val _commandEvents = MutableSharedFlow<CommandEvent>(extraBufferCapacity = 16)
    val commandEvents: SharedFlow<CommandEvent> = _commandEvents.asSharedFlow()

    fun updateListeningState(state: ListeningState) {
        _listeningState.value = state
        if (state == ListeningState.IDLE || state == ListeningState.PROCESSING) {
            _rmsLevel.value = 0f
        }
    }

    fun updateRmsLevel(normalizedLevel: Float) {
        _rmsLevel.value = normalizedLevel.coerceIn(0f, 1f)
    }

    fun updateTranscript(text: String) {
        _lastTranscript.value = text
    }

    fun recordActionResult(spokenText: String, actionText: String, category: String, success: Boolean) {
        if (spokenText.isNotBlank()) {
            _lastTranscript.value = spokenText
        }
        _lastActionText.value = actionText
        _lastActionSuccess.value = success
        _commandEvents.tryEmit(
            CommandEvent(
                spokenText = spokenText.ifBlank { "Voice Command" },
                actionText = actionText,
                category = category,
                success = success
            )
        )
    }

    fun setAccessibilityConnected(connected: Boolean) {
        _accessibilityConnected.value = connected
    }

    fun queueWhatsAppSend(contactName: String, message: String, timeoutMs: Long = DEFAULT_TIMEOUT_MS) {
        _pendingAutomation.value = PendingAutomation.SendWhatsAppMessage(
            contactName = contactName,
            message = message,
            expiresAtMs = System.currentTimeMillis() + timeoutMs
        )
    }

    fun queueWhatsAppCall(contactName: String, isVideo: Boolean, timeoutMs: Long = DEFAULT_TIMEOUT_MS) {
        _pendingAutomation.value = PendingAutomation.ClickWhatsAppCall(
            contactName = contactName,
            isVideo = isVideo,
            expiresAtMs = System.currentTimeMillis() + timeoutMs
        )
    }

    fun activePendingAutomation(nowMs: Long = System.currentTimeMillis()): PendingAutomation? {
        val current = _pendingAutomation.value ?: return null
        if (current.isExpired(nowMs)) {
            _pendingAutomation.value = null
            return null
        }
        return current
    }

    fun consumePendingAutomation(): PendingAutomation? {
        val current = activePendingAutomation()
        _pendingAutomation.value = null
        return current
    }

    fun clearPendingAutomation() {
        _pendingAutomation.value = null
    }
}
