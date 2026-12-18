package com.jaow.hyperthemestudio

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Environment
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object IconExtractor {

    enum class Filter { ALL, USER, SYSTEM }

    data class ExtractResult(
        val extractedCount: Int,
        val totalFound: Int,
        val outputDir: File,
        val outputZip: File
    )

    private val DENSITIES = intArrayOf(640, 480, 320, 240, 160)

    private fun loadBestDrawable(pm: PackageManager, ai: ApplicationInfo, activityIcon: Int): Drawable? {
        try {
            val res = pm.getResourcesForApplication(ai)
            val ids = listOf(activityIcon, ai.icon).filter { it != 0 }.distinct()
            for (id in ids) {
                for (d in DENSITIES) {
                    try {
                        val dr = res.getDrawableForDensity(id, d, null)
                        if (dr != null) return dr
                    } catch (_: Throwable) {
                    }
                }
                try {
                    val dr = res.getDrawable(id, null)
                    if (dr != null) return dr
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
        }
        return try {
            pm.getApplicationIcon(ai)
        } catch (_: Throwable) {
            null
        }
    }

    fun extract(
        context: Context,
        filter: Filter,
        onProgress: (done: Int, total: Int, pkg: String) -> Unit
    ): ExtractResult {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)

        // Collect all launcher apps (deduplicated by packageName), plus any system apps with icons if ALL/SYSTEM
        val byPkg = LinkedHashMap<String, Pair<ApplicationInfo, Int>>()
        for (ri in resolved) {
            val ai = ri.activityInfo?.applicationInfo ?: continue
            val isSys = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val keep = when (filter) {
                Filter.ALL -> true
                Filter.USER -> !isSys
                Filter.SYSTEM -> isSys
            }
            if (keep && !byPkg.containsKey(ai.packageName)) {
                byPkg[ai.packageName] = Pair(ai, ri.activityInfo.icon)
            }
        }

        val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val suffix = when (filter) {
            Filter.ALL -> "all"
            Filter.USER -> "user"
            Filter.SYSTEM -> "system"
        }
        val outDir = File(downloads, "HyperIcons/$suffix")
        if (outDir.exists()) outDir.deleteRecursively()
        outDir.mkdirs()

        val zipFile = File(downloads, "HyperIcons_$suffix.zip")
        if (zipFile.exists()) zipFile.delete()

        val total = byPkg.size
        var done = 0
        var ok = 0

        ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
            for ((pkg, pair) in byPkg) {
                done++
                onProgress(done, total, pkg)
                val drawable = loadBestDrawable(pm, pair.first, pair.second) ?: continue
                try {
                    val bmp = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    drawable.setBounds(0, 0, 256, 256)
                    drawable.draw(canvas)

                    val pngFile = File(outDir, "$pkg.png")
                    FileOutputStream(pngFile).use { fos ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
                    }
                    bmp.recycle()

                    val bytes = pngFile.readBytes()
                    zos.putNextEntry(ZipEntry("icons/$pkg.png"))
                    zos.write(bytes)
                    zos.closeEntry()
                    ok++
                } catch (_: Throwable) {
                }
            }
        }

        return ExtractResult(ok, total, outDir, zipFile)
    }
}
