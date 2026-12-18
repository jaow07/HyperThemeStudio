package com.jaow.hyperthemestudio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.net.Uri
import android.os.Environment
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object MtzBuilder {

    fun prepareMtz(
        context: Context,
        sourceUri: Uri,
        sourceDisplayName: String,
        themeTitle: String,
        onLog: (String) -> Unit
    ): File {
        val workDir = File(context.cacheDir, "mtz_build").apply {
            if (exists()) deleteRecursively()
            mkdirs()
        }

        val inputCopy = File(workDir, "input_source")
        context.contentResolver.openInputStream(sourceUri)?.use { ins ->
            FileOutputStream(inputCopy).use { outs -> ins.copyTo(outs) }
        } ?: error("Não foi possível ler o arquivo selecionado")

        // If already an .mtz (contains description.xml), return it directly
        if (sourceDisplayName.lowercase().endsWith(".mtz") || hasDescriptionXml(inputCopy)) {
            onLog("Arquivo já é um .MTZ válido — usando diretamente.")
            return inputCopy
        }

        // Otherwise treat as a ZIP of PNG icons -> build a HyperOS MTZ
        onLog("Extraindo PNGs do ZIP...")
        val pngDir = File(workDir, "pngs").apply { mkdirs() }
        var pngCount = 0
        ZipInputStream(inputCopy.inputStream()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name.lowercase().endsWith(".png")) {
                    val base = entry.name.substringAfterLast('/')
                    if (base.isNotBlank() && !base.startsWith(".")) {
                        FileOutputStream(File(pngDir, base)).use { fos -> zis.copyTo(fos) }
                        pngCount++
                    }
                }
                entry = zis.nextEntry
            }
        }
        require(pngCount > 0) { "Nenhum arquivo .png encontrado dentro do ZIP!" }
        onLog("$pngCount ícones PNG encontrados. Empacotando arquivo 'icons'...")

        val pngFiles = pngDir.listFiles { f -> f.extension.equals("png", true) }?.sortedBy { it.name } ?: emptyList()

        // 1. Build inner 'icons' ZIP
        val iconsZip = File(workDir, "icons")
        ZipOutputStream(BufferedOutputStream(FileOutputStream(iconsZip))).use { zos ->
            for (p in pngFiles) {
                zos.putNextEntry(ZipEntry("res/drawable-xxhdpi/${p.name}"))
                zos.write(p.readBytes())
                zos.closeEntry()
            }
        }

        // 2. Build 4x6 preview JPEG
        val previewJpg = File(workDir, "en_US_icons_0.jpg")
        val bmp = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(22, 16, 18))
        for ((idx, f) in pngFiles.take(24).withIndex()) {
            val col = idx % 4
            val row = idx / 4
            val x = 60 + col * 250
            val y = 180 + row * 260
            val iconBmp = BitmapFactory.decodeFile(f.absolutePath)
            if (iconBmp != null) {
                canvas.drawBitmap(iconBmp, null, Rect(x, y, x + 200, y + 200), null)
                iconBmp.recycle()
            }
        }
        FileOutputStream(previewJpg).use { fos ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 90, fos)
        }
        bmp.recycle()

        // 3. Build description.xml matching HyperOS/MIUI 15 schema
        val safeTitle = themeTitle.ifBlank { "HyperIcons Custom" }.replace("]]>", "")
        val descXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="no"?>
            <theme>
            <version><![CDATA[1.0]]></version>
            <uiVersion>15</uiVersion>
            <author><![CDATA[HyperThemeStudio]]></author>
            <designer><![CDATA[HyperThemeStudio]]></designer>
            <title><![CDATA[$safeTitle]]></title>
            <description><![CDATA[Custom Icons Pack ($pngCount icons)]]></description>
            <authors>
            <author locale="en_US"><![CDATA[HyperThemeStudio]]></author>
            <author locale="zh_CN"><![CDATA[HyperThemeStudio]]></author>
            </authors>
            <designers>
            <designer locale="en_US"><![CDATA[HyperThemeStudio]]></designer>
            <designer locale="zh_CN"><![CDATA[HyperThemeStudio]]></designer>
            </designers>
            <titles>
            <title locale="en_US"><![CDATA[$safeTitle]]></title>
            <title locale="zh_CN"><![CDATA[$safeTitle]]></title>
            </titles>
            <descriptions>
            <description locale="en_US"><![CDATA[Custom Icons Pack ($pngCount icons)]]></description>
            <description locale="zh_CN"><![CDATA[Custom Icons Pack ($pngCount icons)]]></description>
            </descriptions>
            <miuiAdapterVersion>3.0</miuiAdapterVersion>
            </theme>
        """.trimIndent()
        val descFile = File(workDir, "description.xml").apply { writeText(descXml) }

        // 4. Package final .mtz into Download/
        val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val cleanName = safeTitle.replace(Regex("[^A-Za-z0-9._ -]"), "_").trim().ifBlank { "CustomIcons" }
        val mtzOut = File(downloads, "$cleanName.mtz")
        if (mtzOut.exists()) mtzOut.delete()

        ZipOutputStream(BufferedOutputStream(FileOutputStream(mtzOut))).use { zos ->
            fun add(entryName: String, file: File) {
                zos.putNextEntry(ZipEntry(entryName))
                zos.write(file.readBytes())
                zos.closeEntry()
            }
            add("description.xml", descFile)
            add("icons", iconsZip)
            add("preview/en_US_icons_0.jpg", previewJpg)
            add("preview/en_US_launcher_0.jpg", previewJpg)
        }

        onLog("MTZ salvo em: ${mtzOut.absolutePath} (${mtzOut.length() / 1024} KB)")
        return mtzOut
    }

    private fun hasDescriptionXml(file: File): Boolean {
        return try {
            ZipInputStream(file.inputStream()).use { zis ->
                var e = zis.nextEntry
                while (e != null) {
                    if (e.name == "description.xml") return true
                    e = zis.nextEntry
                }
            }
            false
        } catch (_: Throwable) {
            false
        }
    }
}
