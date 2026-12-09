package io.github.luis123ok.linguacast.settings

import com.russhwolf.settings.Settings
import io.github.luis123ok.linguacast.ai.AnalysisLanguage
import io.github.luis123ok.linguacast.ai.GeminiEngine
import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.LanguagePair
import io.github.luis123ok.linguacast.model.ScheduledMeeting
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

data class UserPreferences(
    val apiKey: String,
    val model: String,
    val deviceName: String,
    val analysisLanguage: AnalysisLanguage,
    val languagePair: LanguagePair,
    val readAloud: Boolean,
    /** Language this person speaks and reads in meetings. */
    val myLanguage: Language,
    val scheduledMeetings: List<ScheduledMeeting>,
    /** Screens whose guided tour was already shown once. */
    val tutorialsSeen: Set<String> = emptySet(),
)

/**
 * Persistent preferences, backed by multiplatform-settings:
 * SharedPreferences on Android, java.util.prefs on Desktop and localStorage on Web.
 */
class AppSettings(private val settings: Settings, defaultDeviceName: String, defaultApiKey: String?) {
    private val _preferences = MutableStateFlow(
        UserPreferences(
            apiKey = settings.getString(KEY_API, "").ifBlank { defaultApiKey.orEmpty() },
            model = settings.getString(KEY_MODEL, GeminiEngine.DEFAULT_MODEL),
            deviceName = settings.getString(KEY_DEVICE, defaultDeviceName),
            analysisLanguage = AnalysisLanguage.entries.firstOrNull {
                it.name == settings.getString(KEY_ANALYSIS_LANGUAGE, AnalysisLanguage.ENGLISH.name)
            } ?: AnalysisLanguage.ENGLISH,
            languagePair = LanguagePair.decode(settings.getString(KEY_PAIR, "")) ?: LanguagePair.DEFAULT,
            readAloud = settings.getBoolean(KEY_READ_ALOUD, true),
            myLanguage = Language.fromCode(settings.getString(KEY_MY_LANGUAGE, "")) ?: LanguagePair.DEFAULT.first,
            scheduledMeetings = runCatching {
                json.decodeFromString(scheduledSerializer, settings.getString(KEY_SCHEDULED, "[]"))
            }.getOrDefault(emptyList()),
            tutorialsSeen = settings.getString(KEY_TUTORIALS, "").split(',').filter { it.isNotBlank() }.toSet(),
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
        settings.putString(KEY_PAIR, updated.languagePair.encode())
        settings.putBoolean(KEY_READ_ALOUD, updated.readAloud)
        settings.putString(KEY_MY_LANGUAGE, updated.myLanguage.code)
        settings.putString(KEY_TUTORIALS, updated.tutorialsSeen.joinToString(","))
        settings.putString(KEY_SCHEDULED, json.encodeToString(scheduledSerializer, updated.scheduledMeetings.sortedBy { it.startMillis }))
        _preferences.value = updated
    }

    private companion object {
        const val KEY_API = "gemini_api_key"
        const val KEY_MODEL = "gemini_model"
        const val KEY_DEVICE = "device_name"
        const val KEY_ANALYSIS_LANGUAGE = "analysis_language"
        const val KEY_PAIR = "language_pair"
        const val KEY_READ_ALOUD = "read_aloud"
        const val KEY_MY_LANGUAGE = "my_language"
        const val KEY_SCHEDULED = "scheduled_meetings"
        const val KEY_TUTORIALS = "tutorials_seen"
        val json = Json { ignoreUnknownKeys = true }
        val scheduledSerializer = ListSerializer(ScheduledMeeting.serializer())
    }
}
