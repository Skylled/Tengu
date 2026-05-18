package dev.skylled.tengu.data.settings

/** Snapshot of all user-configurable app settings. */
data class AppSettings(
    val authorName: String,
    val authorEmail: String,
    val themeMode: ThemeMode,
) {
    companion object {
        val DEFAULT = AppSettings(
            authorName = "",
            authorEmail = "",
            themeMode = ThemeMode.SYSTEM,
        )
    }
}
