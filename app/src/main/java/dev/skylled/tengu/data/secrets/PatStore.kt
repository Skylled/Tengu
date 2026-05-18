package dev.skylled.tengu.data.secrets

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Stores per-repo personal access tokens in EncryptedSharedPreferences.
 *
 * Tokens are keyed `pat_<repo-id>`. They are read on demand for each git
 * operation and never cached elsewhere — see
 * [dev.skylled.tengu.git.JGitService]. The PAT must never be written to the
 * Room DB or to logs.
 */
@Singleton
class PatStore @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext context: Context,
) {
    // EncryptedSharedPreferences is deprecated as of security-crypto 1.1.0-alpha
    // but remains the supported Jetpack option until its replacement ships. The
    // crypto guarantees still hold; revisit when a stable successor lands.
    @Suppress("DEPRECATION")
    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    fun put(repoId: String, token: String) {
        prefs.edit().putString(key(repoId), token).apply()
    }

    /** Returns the decrypted token, or null if none is stored. */
    fun get(repoId: String): String? = prefs.getString(key(repoId), null)

    fun remove(repoId: String) {
        prefs.edit().remove(key(repoId)).apply()
    }

    private fun key(repoId: String) = "pat_$repoId"

    companion object {
        private const val FILE_NAME = "tengu_secrets"
    }
}
