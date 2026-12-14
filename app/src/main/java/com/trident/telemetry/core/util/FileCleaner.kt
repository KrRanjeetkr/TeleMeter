package com.trident.telemetry.core.util

import java.io.File
import java.nio.file.Files

/**
 * Pure, framework-free helpers for deleting cache/temp file trees and measuring the space freed.
 *
 * Kept free of any Android dependency so the deletion logic — the part with real risk (recursion,
 * byte accounting, symlink escape, partial-failure handling) — can be unit-tested on a plain JVM.
 *
 * Safety guarantees relied on by [com.trident.telemetry.data.repository.StorageCacheRepository]:
 *  • Symbolic links are deleted as links and never traversed, so a link planted in a cache dir can
 *    never cause deletion to escape the tree being cleared.
 *  • Only bytes of regular files that were actually removed are counted (a file that fails to
 *    delete contributes nothing), so the reported figure never overstates what was freed.
 *  • Missing paths, unreadable directories and I/O hiccups are treated as "nothing freed" rather
 *    than throwing, so a single bad entry can't abort the whole cleanup.
 */
internal object FileCleaner {

    /**
     * Deletes every entry inside [dir] while preserving [dir] itself, and returns the total bytes
     * of regular files successfully removed. Returns 0 if [dir] is absent or not a directory.
     */
    fun clearContents(dir: File): Long {
        if (!dir.isDirectory || isSymlink(dir)) return 0L
        val children = dir.listFiles() ?: return 0L
        var freed = 0L
        for (child in children) {
            freed += deleteTree(child)
        }
        return freed
    }

    /**
     * Recursively deletes [file] (a regular file, directory, or symlink) and returns the bytes of
     * the regular files actually removed. Symlinks are unlinked without being followed.
     */
    fun deleteTree(file: File): Long {
        // Never follow a symlink: remove the link itself and count nothing for its target.
        if (isSymlink(file)) {
            file.delete()
            return 0L
        }
        if (file.isDirectory) {
            var freed = 0L
            val children = file.listFiles()
            if (children != null) {
                for (child in children) {
                    freed += deleteTree(child)
                }
            }
            file.delete() // remove the now-empty directory; its children were already counted
            return freed
        }
        // Regular file: capture size first, count it only if the delete actually succeeds.
        val size = file.length()
        return if (file.delete()) size else 0L
    }

    /** True if [file] is a symbolic link. Any error resolving it is treated as "not a link". */
    private fun isSymlink(file: File): Boolean =
        runCatching { Files.isSymbolicLink(file.toPath()) }.getOrDefault(false)
}
