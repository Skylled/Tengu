package dev.skylled.tengu.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * App metadata DB. Holds only the repo registry — repo *contents* live on the
 * filesystem under filesDir/repos/, and PATs live in EncryptedSharedPreferences.
 */
@Database(entities = [Repo::class], version = 1, exportSchema = false)
abstract class TenguDatabase : RoomDatabase() {
    abstract fun repoDao(): RepoDao

    companion object {
        const val NAME = "registry.db"
    }
}
