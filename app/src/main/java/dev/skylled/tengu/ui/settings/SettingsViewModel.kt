package dev.skylled.tengu.ui.settings

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.skylled.tengu.data.settings.AppSettings
import dev.skylled.tengu.data.settings.SettingsStore
import dev.skylled.tengu.data.settings.ThemeMode
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsStore: SettingsStore,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsStore.settings

    fun setAuthorName(value: String) = settingsStore.setAuthorName(value)

    fun setAuthorEmail(value: String) = settingsStore.setAuthorEmail(value)

    fun setThemeMode(mode: ThemeMode) = settingsStore.setThemeMode(mode)
}
