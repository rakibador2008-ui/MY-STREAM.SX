package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "my_stream_settings")

enum class ThemeMode {
  DARK,
  LIGHT,
  SYSTEM,
}

enum class AccentPreset(val label: String, val hex: Long) {
  CRIMSON("Crimson", 0xFFE50914),
  ELECTRIC_BLUE("Electric Blue", 0xFF2979FF),
  EMERALD("Emerald", 0xFF00C853),
  AMBER("Amber", 0xFFFFAB00),
}

data class UserSettings(
  val themeMode: ThemeMode = ThemeMode.DARK,
  val accentPreset: AccentPreset = AccentPreset.CRIMSON,
  val autoplayNextEpisode: Boolean = true,
  val preferredQuality: String = "Auto",
  val selectedHomeProviderId: String? = null,
)

class SettingsStore(private val context: Context) {

  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val ACCENT_PRESET = stringPreferencesKey("accent_preset")
    val AUTOPLAY_NEXT = booleanPreferencesKey("autoplay_next")
    val PREFERRED_QUALITY = stringPreferencesKey("preferred_quality")
    val SELECTED_HOME_PROVIDER = stringPreferencesKey("selected_home_provider")
  }

  val settingsFlow: Flow<UserSettings> = context.settingsDataStore.data.map { prefs ->
    val themeMode = runCatching {
      ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
    }.getOrDefault(ThemeMode.DARK)

    val accent = runCatching {
      AccentPreset.valueOf(prefs[Keys.ACCENT_PRESET] ?: AccentPreset.CRIMSON.name)
    }.getOrDefault(AccentPreset.CRIMSON)

    UserSettings(
      themeMode = themeMode,
      accentPreset = accent,
      autoplayNextEpisode = prefs[Keys.AUTOPLAY_NEXT] ?: true,
      preferredQuality = prefs[Keys.PREFERRED_QUALITY] ?: "Auto",
      selectedHomeProviderId = prefs[Keys.SELECTED_HOME_PROVIDER],
    )
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setAccentPreset(preset: AccentPreset) {
    context.settingsDataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
  }

  suspend fun setAutoplayNextEpisode(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.AUTOPLAY_NEXT] = enabled }
  }

  suspend fun setPreferredQuality(quality: String) {
    context.settingsDataStore.edit { it[Keys.PREFERRED_QUALITY] = quality }
  }

  suspend fun setSelectedHomeProviderId(providerId: String?) {
    context.settingsDataStore.edit {
      if (providerId == null) it.remove(Keys.SELECTED_HOME_PROVIDER)
      else it[Keys.SELECTED_HOME_PROVIDER] = providerId
    }
  }
}
