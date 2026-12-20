package com.example.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.localization.AppLanguage
import com.example.core.model.ExamTrack
import com.example.core.model.FontScaleOption
import com.example.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.navinPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "navin_app_preferences"
)

data class StoredPreferences(
    val language: AppLanguage = AppLanguage.GU,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val fontScale: FontScaleOption = FontScaleOption.STANDARD,
    val examTrack: ExamTrack = ExamTrack.GPSC_1_2
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FONT_SCALE = stringPreferencesKey("font_scale")
        val EXAM_TRACK = stringPreferencesKey("exam_track")
    }

    val preferencesFlow: Flow<StoredPreferences> = context.navinPreferencesDataStore.data.map { prefs ->
        StoredPreferences(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            fontScale = FontScaleOption.fromKey(prefs[Keys.FONT_SCALE]),
            examTrack = ExamTrack.fromId(prefs[Keys.EXAM_TRACK])
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.navinPreferencesDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.navinPreferencesDataStore.edit { it[Keys.THEME_MODE] = themeMode.storageKey }
    }

    suspend fun setFontScale(fontScale: FontScaleOption) {
        context.navinPreferencesDataStore.edit { it[Keys.FONT_SCALE] = fontScale.storageKey }
    }

    suspend fun setExamTrack(examTrack: ExamTrack) {
        context.navinPreferencesDataStore.edit { it[Keys.EXAM_TRACK] = examTrack.id }
    }
}
