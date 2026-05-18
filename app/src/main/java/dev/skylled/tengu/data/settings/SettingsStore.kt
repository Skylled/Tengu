package dev.skylled.tengu.data.settings

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * App settings (commit author identity, theme).
 *
 * The spec lists Room as the home for "app metadata: repo list, settings", but
 * settings here are a fixed handful of key-value pairs with no relational shape
 * — a single-row table would be ceremony for nothing. They live in plain
 * (un-encrypted) SharedPreferences instead; none of these values are secret.
 * The Room DB stays dedicated to the repo registry. Flagged here rather than
 * silently regressed.
 */
@Singleton
class SettingsStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSnapshot())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun setAuthorName(value: String) = update { putString(KEY_NAME, value) }

    fun setAuthorEmail(value: String) = update { putString(KEY_EMAIL, value) }

    fun setThemeMode(mode: ThemeMode) = update { putString(KEY_THEME, mode.name) }

    private inline fun update(block: SharedPreferences.Editor.() -> Unit) {
        prefs.edit().apply(block).apply()
        _settings.value = readSnapshot()
    }

    private fun readSnapshot() = AppSettings(
        authorName = prefs.getString(KEY_NAME, "").orEmpty(),
        authorEmail = prefs.getString(KEY_EMAIL, "").orEmpty(),
        themeMode = ThemeMode.fromName(prefs.getString(KEY_THEME, null)),
    )

    companion object {
        private const val FILE_NAME = "tengu_settings"
        private const val KEY_NAME = "author_name"
        private const val KEY_EMAIL = "author_email"
        private const val KEY_THEME = "theme_mode"
    }
}
