package com.example.data

import android.content.Context
import com.example.model.RecognitionLanguage

class PreferencesManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    var alwaysListeningEnabled: Boolean
        get() = prefs.getBoolean(KEY_ALWAYS_LISTENING, false)
        set(value) = prefs.edit().putBoolean(KEY_ALWAYS_LISTENING, value).apply()

    var selectedLanguage: RecognitionLanguage
        get() = RecognitionLanguage.fromCode(prefs.getString(KEY_LANGUAGE_CODE, null))
        set(value) = prefs.edit().putString(KEY_LANGUAGE_CODE, value.code).apply()

    var ttsEnabled: Boolean
        get() = prefs.getBoolean(KEY_TTS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_TTS_ENABLED, value).apply()

    companion object {
        private const val PREFS_NAME = "voice_boss_prefs"
        private const val KEY_ALWAYS_LISTENING = "always_listening_enabled"
        private const val KEY_LANGUAGE_CODE = "language_code"
        private const val KEY_TTS_ENABLED = "tts_enabled"
    }
}
