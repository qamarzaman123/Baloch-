package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CommandLogEntity
import com.example.data.PreferencesManager
import com.example.data.VoiceBossDatabase
import com.example.engine.ActionExecutor
import com.example.engine.AutomationCoordinator
import com.example.engine.VoiceCommandParser
import com.example.model.ListeningState
import com.example.model.PermissionSnapshot
import com.example.model.RecognitionLanguage
import com.example.service.VoiceListeningService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class VoiceBossUiState(
    val listeningState: ListeningState = ListeningState.IDLE,
    val rmsLevel: Float = 0f,
    val lastTranscript: String = "",
    val lastActionText: String = "",
    val lastActionSuccess: Boolean? = null,
    val alwaysListeningEnabled: Boolean = false,
    val selectedLanguage: RecognitionLanguage = RecognitionLanguage.ROMAN_URDU_EN,
    val ttsEnabled: Boolean = true,
    val permissions: PermissionSnapshot = PermissionSnapshot(),
    val history: List<CommandLogEntity> = emptyList()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesManager(application)
    private val dao = VoiceBossDatabase.getInstance(application).commandLogDao()

    private val _alwaysListening = MutableStateFlow(prefs.alwaysListeningEnabled)
    private val _selectedLanguage = MutableStateFlow(prefs.selectedLanguage)
    private val _ttsEnabled = MutableStateFlow(prefs.ttsEnabled)
    private val _permissions = MutableStateFlow(ActionExecutor.readPermissionSnapshot(application))

    private val settingsFlow = combine(
        _alwaysListening,
        _selectedLanguage,
        _ttsEnabled,
        _permissions
    ) { always, lang, tts, perms ->
        Quad(always, lang, tts, perms)
    }

    private val liveEngineFlow = combine(
        AutomationCoordinator.listeningState,
        AutomationCoordinator.rmsLevel,
        AutomationCoordinator.lastTranscript,
        AutomationCoordinator.lastActionText,
        AutomationCoordinator.lastActionSuccess
    ) { state, rms, transcript, actionText, actionSuccess ->
        Quint(state, rms, transcript, actionText, actionSuccess)
    }

    val uiState: StateFlow<VoiceBossUiState> = combine(
        liveEngineFlow,
        settingsFlow,
        dao.observeRecent()
    ) { live, settings, history ->
        VoiceBossUiState(
            listeningState = live.a,
            rmsLevel = live.b,
            lastTranscript = live.c,
            lastActionText = live.d,
            lastActionSuccess = live.e,
            alwaysListeningEnabled = settings.a,
            selectedLanguage = settings.b,
            ttsEnabled = settings.c,
            permissions = settings.d,
            history = history
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = VoiceBossUiState(
            alwaysListeningEnabled = prefs.alwaysListeningEnabled,
            selectedLanguage = prefs.selectedLanguage,
            ttsEnabled = prefs.ttsEnabled,
            permissions = ActionExecutor.readPermissionSnapshot(application)
        )
    )

    init {
        viewModelScope.launch {
            AutomationCoordinator.commandEvents.collect { event ->
                dao.insert(
                    CommandLogEntity(
                        spokenText = event.spokenText,
                        actionText = event.actionText,
                        category = event.category,
                        success = event.success,
                        timestampMs = event.timestampMs
                    )
                )
            }
        }
    }

    fun refreshPermissions() {
        val ctx = getApplication<Application>()
        _permissions.value = ActionExecutor.readPermissionSnapshot(ctx)
    }

    fun toggleAlwaysListening(enabled: Boolean) {
        val ctx = getApplication<Application>()
        prefs.alwaysListeningEnabled = enabled
        _alwaysListening.value = enabled
        if (enabled) {
            if (_permissions.value.recordAudio) {
                VoiceListeningService.startStandby(ctx)
            }
        } else {
            VoiceListeningService.stop(ctx)
        }
    }

    fun onMicPressed() {
        val ctx = getApplication<Application>()
        refreshPermissions()
        if (!_permissions.value.recordAudio) {
            AutomationCoordinator.recordActionResult(
                spokenText = "",
                actionText = "Pehle Microphone permission allow karein",
                category = "Permission",
                success = false
            )
            return
        }
        val current = AutomationCoordinator.listeningState.value
        if (current == ListeningState.ACTIVE_COMMAND) {
            if (_alwaysListening.value) {
                VoiceListeningService.startStandby(ctx)
            } else {
                VoiceListeningService.stop(ctx)
            }
        } else {
            VoiceListeningService.triggerActiveListening(ctx)
        }
    }

    fun selectLanguage(language: RecognitionLanguage) {
        val ctx = getApplication<Application>()
        prefs.selectedLanguage = language
        _selectedLanguage.value = language
        if (AutomationCoordinator.listeningState.value != ListeningState.IDLE) {
            VoiceListeningService.notifyLanguageChanged(ctx)
        }
    }

    fun toggleTts(enabled: Boolean) {
        prefs.ttsEnabled = enabled
        _ttsEnabled.value = enabled
    }

    fun runTextCommand(rawText: String) {
        val ctx = getApplication<Application>()
        val command = VoiceCommandParser.parse(rawText, stripWakePrefix = true)
        val result = ActionExecutor.execute(ctx, command)
        AutomationCoordinator.recordActionResult(
            spokenText = rawText,
            actionText = result.summary,
            category = result.category,
            success = result.success
        )
    }

    fun clearHistory() {
        viewModelScope.launch {
            dao.clearAll()
        }
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
    private data class Quint<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
}
