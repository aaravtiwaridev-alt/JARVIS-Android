package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "jarvis_settings")

class JarvisPreferences(private val context: Context) {
    companion object {
        val USER_NAME = stringPreferencesKey("user_name")
        val ASSISTANT_NAME = stringPreferencesKey("assistant_name")
        val LANGUAGE = stringPreferencesKey("language")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val SPEECH_ENABLED = booleanPreferencesKey("speech_enabled")
        val NOTIFICATIONS_ANNOUNCEMENT = booleanPreferencesKey("notifications_announcement")
        val BACKGROUND_SERVICE_ENABLED = booleanPreferencesKey("background_service_enabled")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val AI_API_KEY = stringPreferencesKey("ai_api_key")
        val AI_MODEL = stringPreferencesKey("ai_model")
        val AI_BASE_URL = stringPreferencesKey("ai_base_url")
    }

    val userNameFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[USER_NAME] ?: "Aarav"
    }

    val assistantNameFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[ASSISTANT_NAME] ?: "JARVIS"
    }

    val languageFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[LANGUAGE] ?: "en" // en, hi, hinglish
    }

    val voiceSpeedFlow: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[VOICE_SPEED] ?: 1.0f
    }

    val voicePitchFlow: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[VOICE_PITCH] ?: 1.0f
    }

    val speechEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[SPEECH_ENABLED] ?: true
    }

    val notificationsAnnouncementFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[NOTIFICATIONS_ANNOUNCEMENT] ?: false
    }

    val backgroundServiceEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[BACKGROUND_SERVICE_ENABLED] ?: false
    }

    // AI provider config — user can pick Gemini, OpenAI, Claude, or any custom
    // OpenAI-compatible endpoint (OpenRouter, Groq, local Ollama, etc.), not
    // hardcoded to a single BuildConfig Gemini key anymore.
    val aiProviderFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[AI_PROVIDER] ?: "gemini"
    }

    val aiApiKeyFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[AI_API_KEY] ?: ""
    }

    val aiModelFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[AI_MODEL] ?: ""
    }

    val aiBaseUrlFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[AI_BASE_URL] ?: ""
    }

    suspend fun saveAiProvider(provider: String) {
        context.dataStore.edit { prefs -> prefs[AI_PROVIDER] = provider }
    }

    suspend fun saveAiApiKey(key: String) {
        context.dataStore.edit { prefs -> prefs[AI_API_KEY] = key }
    }

    suspend fun saveAiModel(model: String) {
        context.dataStore.edit { prefs -> prefs[AI_MODEL] = model }
    }

    suspend fun saveAiBaseUrl(url: String) {
        context.dataStore.edit { prefs -> prefs[AI_BASE_URL] = url }
    }

    suspend fun deleteAiApiKey() {
        context.dataStore.edit { prefs -> prefs[AI_API_KEY] = "" }
    }

    suspend fun saveUserName(name: String) {
        context.dataStore.edit { prefs -> prefs[USER_NAME] = name }
    }

    suspend fun saveAssistantName(name: String) {
        context.dataStore.edit { prefs -> prefs[ASSISTANT_NAME] = name }
    }

    suspend fun saveLanguage(lang: String) {
        context.dataStore.edit { prefs -> prefs[LANGUAGE] = lang }
    }

    suspend fun saveVoiceSpeed(speed: Float) {
        context.dataStore.edit { prefs -> prefs[VOICE_SPEED] = speed }
    }

    suspend fun saveVoicePitch(pitch: Float) {
        context.dataStore.edit { prefs -> prefs[VOICE_PITCH] = pitch }
    }

    suspend fun saveSpeechEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[SPEECH_ENABLED] = enabled }
    }

    suspend fun saveNotificationsAnnouncement(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[NOTIFICATIONS_ANNOUNCEMENT] = enabled }
    }

    suspend fun saveBackgroundServiceEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[BACKGROUND_SERVICE_ENABLED] = enabled }
    }
}
