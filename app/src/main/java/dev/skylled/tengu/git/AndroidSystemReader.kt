package dev.skylled.tengu.git

import org.eclipse.jgit.lib.Config
import org.eclipse.jgit.storage.file.FileBasedConfig
import org.eclipse.jgit.util.FS
import org.eclipse.jgit.util.SystemReader
import java.io.File

/**
 * JGit's stock [SystemReader] probes `/etc/gitconfig`, `~/.gitconfig` and shells
 * out to locate a `git` binary. None of that exists inside an Android sandbox,
 * and the probing has historically crashed `clone` on first use. This reader
 * serves empty system/user/jgit configs from app-private storage and otherwise
 * delegates. Installed once in [dev.skylled.tengu.TenguApplication.onCreate].
 */
class AndroidSystemReader(
    private val delegate: SystemReader,
    private val configDir: File,
) : SystemReader() {

    override fun getHostname(): String = "android"

    override fun getenv(variable: String?): String? = delegate.getenv(variable)

    override fun getProperty(key: String?): String? = delegate.getProperty(key)

    override fun getCurrentTime(): Long = System.currentTimeMillis()

    override fun getTimezone(whenTime: Long): Int = delegate.getTimezone(whenTime)

    override fun openUserConfig(parent: Config?, fs: FS): FileBasedConfig =
        emptyConfig(parent, fs, "user.gitconfig")

    override fun openSystemConfig(parent: Config?, fs: FS): FileBasedConfig =
        emptyConfig(parent, fs, "system.gitconfig")

    override fun openJGitConfig(parent: Config?, fs: FS): FileBasedConfig =
        emptyConfig(parent, fs, "jgit.config")

    // The backing file need not exist — FileBasedConfig.load() treats a missing
    // file as an empty config.
    private fun emptyConfig(parent: Config?, fs: FS, name: String): FileBasedConfig =
        FileBasedConfig(parent, File(configDir, name), fs)

    companion object {
        /** Idempotent; safe to call once at app startup. */
        fun install(configDir: File) {
            configDir.mkdirs()
            SystemReader.setInstance(
                AndroidSystemReader(SystemReader.getInstance(), configDir),
            )
        }
    }
}
