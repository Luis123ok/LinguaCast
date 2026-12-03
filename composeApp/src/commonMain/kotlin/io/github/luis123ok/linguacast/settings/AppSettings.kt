package io.github.luis123ok.linguacast.settings

import com.russhwolf.settings.Settings
import io.github.luis123ok.linguacast.ai.AnalysisLanguage
import io.github.luis123ok.linguacast.ai.GeminiEngine
import io.github.luis123ok.linguacast.model.LanguagePair
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserPreferences(
    val apiKey: String,
    val model: String,
    val deviceName: String,
    val analysisLanguage: AnalysisLanguage,
    val lastHostAddress: String,
    val languagePair: LanguagePair,
)

/**
 * Persistent preferences, backed by multiplatform-settings:
 * SharedPreferences on Android, java.util.prefs on Desktop and localStorage on Web.
 */
class AppSettings(private val settings: Settings, defaultDeviceName: String, defaultApiKey: String?, defaultHostAddress: String) {
    private val _preferences = MutableStateFlow(
        UserPreferences(
            apiKey = settings.getString(KEY_API, "").ifBlank { defaultApiKey.orEmpty() },
            model = settings.getString(KEY_MODEL, GeminiEngine.DEFAULT_MODEL),
            deviceName = settings.getString(KEY_DEVICE, defaultDeviceName),
            analysisLanguage = AnalysisLanguage.entries.firstOrNull {
                it.name == settings.getString(KEY_ANALYSIS_LANGUAGE, AnalysisLanguage.ENGLISH.name)
            } ?: AnalysisLanguage.ENGLISH,
            lastHostAddress = settings.getString(KEY_HOST, defaultHostAddress),
            languagePair = LanguagePair.decode(settings.getString(KEY_PAIR, "")) ?: LanguagePair.DEFAULT,
        ),
    )
    val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    init {
        // Keep the generated device name stable across launches.
        if (!settings.hasKey(KEY_DEVICE)) settings.putString(KEY_DEVICE, _preferences.value.deviceName)
    }

    val current: UserPreferences get() = _preferences.value

    fun update(transform: (UserPreferences) -> UserPreferences) {
        val updated = transform(_preferences.value)
        settings.putString(KEY_API, updated.apiKey.trim())
        settings.putString(KEY_MODEL, updated.model.trim().ifBlank { GeminiEngine.DEFAULT_MODEL })
        settings.putString(KEY_DEVICE, updated.deviceName.trim())
        settings.putString(KEY_ANALYSIS_LANGUAGE, updated.analysisLanguage.name)
        settings.putString(KEY_HOST, updated.lastHostAddress.trim())
        settings.putString(KEY_PAIR, updated.languagePair.encode())
        _preferences.value = updated
    }

    private companion object {
        const val KEY_API = "gemini_api_key"
        const val KEY_MODEL = "gemini_model"
        const val KEY_DEVICE = "device_name"
        const val KEY_ANALYSIS_LANGUAGE = "analysis_language"
        const val KEY_HOST = "last_host_address"
        const val KEY_PAIR = "language_pair"
    }
}
