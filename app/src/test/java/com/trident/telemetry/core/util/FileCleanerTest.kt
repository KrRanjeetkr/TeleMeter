package com.trident.telemetry.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Files

/**
 * Unit tests for [FileCleaner] — the cache/temp deletion logic that backs the "Clear Cache" button.
 * Pure JVM tests (no Android), runnable via `gradlew :app:testDebugUnitTest`.
 */
class FileCleanerTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun clearContents_deletesChildrenButKeepsRoot_andCountsBytes() {
        val cache = tmp.newFolder("cache")
        val a = java.io.File(cache, "a.bin").apply { writeBytes(ByteArray(100)) }
        val b = java.io.File(cache, "b.bin").apply { writeBytes(ByteArray(250)) }

        val freed = FileCleaner.clearContents(cache)

        assertEquals(350L, freed)
        assertTrue("cache dir itself must be preserved", cache.exists())
        assertFalse(a.exists())
        assertFalse(b.exists())
        assertEquals(0, cache.listFiles()?.size)
    }

    @Test
    fun clearContents_countsNestedTreeAndRemovesSubdirs() {
        val cache = tmp.newFolder("cache")
        val sub = java.io.File(cache, "images/thumbs").apply { mkdirs() }
        java.io.File(sub, "x.img").writeBytes(ByteArray(1000))
        java.io.File(cache, "y.tmp").writeBytes(ByteArray(24))

        val freed = FileCleaner.clearContents(cache)

        assertEquals(1024L, freed)
        assertTrue(cache.exists())
        assertFalse(java.io.File(cache, "images").exists())
    }

    @Test
    fun clearContents_onMissingOrNonDirectory_returnsZero() {
        val missing = java.io.File(tmp.root, "does-not-exist")
        val file = tmp.newFile("plain.txt").apply { writeBytes(ByteArray(10)) }

        assertEquals(0L, FileCleaner.clearContents(missing))
        assertEquals(0L, FileCleaner.clearContents(file))
        assertTrue("a non-directory arg must not be deleted", file.exists())
    }

    @Test
    fun deleteTree_onSingleFile_countsAndDeletes() {
        val f = tmp.newFile("one.bin").apply { writeBytes(ByteArray(512)) }

        val freed = FileCleaner.deleteTree(f)

        assertEquals(512L, freed)
        assertFalse(f.exists())
    }

    @Test
    fun deleteTree_doesNotFollowSymlink_andLeavesTargetIntact() {
        // Create a target tree outside the dir we clean.
        val target = tmp.newFolder("target")
        val precious = java.io.File(target, "precious.dat").apply { writeBytes(ByteArray(777)) }

        val cache = tmp.newFolder("cache")
        val link = java.io.File(cache, "link")
        val symlinkCreated = runCatching {
            Files.createSymbolicLink(link.toPath(), target.toPath())
        }.isSuccess
        org.junit.Assume.assumeTrue("Filesystem does not allow symlinks here", symlinkCreated)

        val freed = FileCleaner.clearContents(cache)

        // The link is removed, but its target and the file inside it must survive untouched.
        assertEquals("symlink target bytes must not be counted as freed", 0L, freed)
        assertFalse("the symlink itself should be gone", link.exists())
        assertTrue("target dir must survive", target.exists())
        assertTrue("file behind the symlink must survive", precious.exists())
        assertEquals(777L, precious.length())
    }
}
