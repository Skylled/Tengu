package dev.skylled.tengu.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Registry row for a cloned repository.
 *
 * The PAT is intentionally NOT a field here — it is stored separately in
 * [dev.skylled.tengu.data.secrets.PatStore] (EncryptedSharedPreferences) and
 * must never be written to this table or to logs.
 */
@Entity(tableName = "repos")
data class Repo(
    @PrimaryKey val id: String,        // UUID generated at clone time
    val displayName: String,
    val remoteUrl: String,             // https://github.com/user/repo.git
    val defaultBranch: String,         // resolved at clone time
    val username: String,              // for HTTPS basic auth
    val lastSyncAt: Long?,             // epoch ms, null until first sync
    val createdAt: Long,
)
