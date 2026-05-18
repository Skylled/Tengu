package dev.skylled.tengu.data.registry

import dev.skylled.tengu.data.local.Repo
import dev.skylled.tengu.data.local.RepoDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Thin domain wrapper over [RepoDao]. Pure registry CRUD — no filesystem or
 * git side effects. Coordination of clone/remove across registry + PAT store +
 * filesystem lives in [dev.skylled.tengu.data.RepoRepository].
 */
@Singleton
class RepoRegistry @Inject constructor(
    private val dao: RepoDao,
) {
    fun observeAll(): Flow<List<Repo>> = dao.observeAll()

    fun observe(id: String): Flow<Repo?> = dao.observe(id)

    suspend fun find(id: String): Repo? = dao.findById(id)

    suspend fun add(repo: Repo) = dao.insert(repo)

    suspend fun update(repo: Repo) = dao.update(repo)

    suspend fun remove(repo: Repo) = dao.delete(repo)

    suspend fun markSynced(id: String, timestamp: Long) = dao.updateLastSync(id, timestamp)
}
