package dev.skylled.tengu.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RepoDao {

    @Query("SELECT * FROM repos ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Repo>>

    @Query("SELECT * FROM repos WHERE id = :id")
    fun observe(id: String): Flow<Repo?>

    @Query("SELECT * FROM repos WHERE id = :id")
    suspend fun findById(id: String): Repo?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(repo: Repo)

    @Update
    suspend fun update(repo: Repo)

    @Delete
    suspend fun delete(repo: Repo)

    @Query("UPDATE repos SET lastSyncAt = :timestamp WHERE id = :id")
    suspend fun updateLastSync(id: String, timestamp: Long)
}
