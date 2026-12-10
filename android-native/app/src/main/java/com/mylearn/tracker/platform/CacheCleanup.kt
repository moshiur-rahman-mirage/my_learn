package com.mylearn.tracker.platform

import android.content.Context
import com.mylearn.tracker.domain.TempFiles
import java.io.File

/**
 * Deletes old snapshot and phone-backup copies that sharing left in the cache (each can be as big as the whole
 * library), plus the temporary files a restore leaves when it is cut short (mobile/src/platform/cacheCleanup.ts).
 * Returns the bytes freed. Never throws: a leftover file is not worth an error.
 */
object CacheCleanup {
    fun cleanShareLeftovers(context: Context): Long = cleanIn(listOf(File(context.cacheDir, "share"), context.cacheDir))

    fun cleanIn(dirs: List<File>, now: java.time.LocalDateTime = java.time.LocalDateTime.now()): Long {
        var freed = 0L
        for (dir in dirs) {
            val files = runCatching { dir.listFiles()?.filter { it.isFile } }.getOrNull().orEmpty()
            for (name in TempFiles.staleShareFiles(files.map { it.name }, now)) {
                val f = files.first { it.name == name }
                val size = f.length()
                if (runCatching { f.delete() }.getOrDefault(false)) freed += size
            }
        }
        return freed
    }
}
