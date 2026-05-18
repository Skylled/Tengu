package dev.skylled.tengu.git

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Exercises the [GitService] contract through [FakeGitService]. The real
 * [JGitService] is verified against a live GitHub repo on-device (see README).
 */
class GitServiceContractTest {

    private val tempDest: File
        get() = File(System.getProperty("java.io.tmpdir"), "tengu-clone-${System.nanoTime()}")

    @Test
    fun `clone reports progress and returns the default branch`() = runTest {
        val fake = FakeGitService().apply { cloneResult = SyncResult.Success("trunk") }
        val ticks = mutableListOf<CloneProgress>()

        val result = fake.clone("https://x/y.git", "user", "tok", tempDest) { ticks += it }

        assertEquals(SyncResult.Success("trunk"), result)
        assertTrue("progress should be emitted", ticks.isNotEmpty())
        assertEquals(1f, ticks.last().fraction)
    }

    @Test
    fun `auth failure is surfaced as a typed result`() = runTest {
        val fake = FakeGitService().apply { pullResult = SyncResult.AuthFailed }
        assertEquals(SyncResult.AuthFailed, fake.pull(tempDest, "user", "tok"))
    }

    @Test
    fun `map transforms success and preserves failures`() {
        assertEquals(
            SyncResult.Success(4),
            SyncResult.Success(2).map { it * 2 },
        )
        assertEquals(
            SyncResult.MergeConflict,
            (SyncResult.MergeConflict as SyncResult<Int>).map { it * 2 },
        )
    }
}
