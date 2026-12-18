package com.jaow.hyperthemestudio

import android.content.Context
import com.google.gson.GsonBuilder
import rikka.shizuku.Shizuku
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipInputStream

object ThemeInstaller {

    private const val THEME_DATA_DIR = "/sdcard/Android/data/com.android.thememanager/files/MIUI/theme/.data"
    private const val APPLIER_HASH = "b85235ec89d4db9c1a61d941d40fe5f5b4755a33"

    private val PREVIEW_ORDER = listOf(
        "cover", "lockscreen", "launcher", "miwallpaper", "",
        "statusbar", "contact", "mms", "icons",
        "clock_1x2", "clock_2x2", "clock_2x4",
        "photo_frame_2x2", "photo_frame_2x4", "photo_frame_4x4",
        "animation", "fonts", "alarmscreen", "aod"
    )

    private val APPLIER_FILES = linkedMapOf(
        "com.miui.gallery" to ("f2d9fded0326cfaeee9e9679549a3dd07db826e4" to 265L),
        "com.miui.touchassistant" to ("ad3ac1f84d79b075c45ffbd69741939eabb83030" to 271L),
        "framework-miui-res" to ("2c137834c8c5a2f99bcfbaf73839c28b21523f9e" to 2250L),
        "icons" to ("d286f1ee1856af0302ff856ecabd74f7517cffe8" to 886876L),
        "launcher" to ("de188f4d2d72f038b912312fdf78b2165e4bb313" to 19838L),
        "lockscreen" to ("fe12ae789533ddbbf37c62f11c9600b06ac74826" to 703405L),
        "wallpaper" to ("0dadcba6a6163c891e0482757d25bce7e93a0b15" to 572564L)
    )

    private const val APPLIER_MRA =
        "<o-ex:rights xmlns:o-ex=\"http://odrl.net/1.1/ODRL-EX\" xmlns:o-dd=\"http://odrl.net/1.1/ODRL-DD\" xmlns:oma-dd=\"http://www.openmobilealliance.com/oma-dd\" xmlns:ds=\"http://www.w3.org/2000/09/xmldsig#\" xmlns:xenc=\"http://www.w3.org/2001/04/xmlenc#\" o-ex:id=\"559d08fd2ada38bc8cf6c964c322648218529ea37e52ad3c466c07e3e06ecb81a27cff92615cd2c5428784ed44336bf4f51e3352f498eccfae91fac5581ef7a47254ba37a27d316a3a3a801ea3b7e703d23890e07b4ef153852e35a6708d027354a68b7f2f5b39b0fdb3ec3b3ef4ed2934b8b212f56dfe341458dee5b958e5aa\"><o-ex:context><o-dd:version>2.1</o-dd:version><o-dd:uid>1511337415000</o-dd:uid></o-ex:context><o-ex:agreement><o-ex:asset><o-ex:context><o-dd:uid>b85235ec89d4db9c1a61d941d40fe5f5b4755a33:ad3ac1f84d79b075c45ffbd69741939eabb83030,de188f4d2d72f038b912312fdf78b2165e4bb313,0dadcba6a6163c891e0482757d25bce7e93a0b15,d286f1ee1856af0302ff856ecabd74f7517cffe8,2c137834c8c5a2f99bcfbaf73839c28b21523f9e,f2d9fded0326cfaeee9e9679549a3dd07db826e4,fe12ae789533ddbbf37c62f11c9600b06ac74826</o-dd:uid></o-ex:context><o-ex:digest><ds:DigestMethod Algorithm=\"nop\" /><ds:DigestValue /></o-ex:digest><ds:KeyInfo><xenc:EncryptedKey><xenc:EncryptionMethod Algorithm=\"nop\" /><ds:KeyInfo><ds:RetrievalMethod URI=\"nop\" /></ds:KeyInfo><xenc:CipherData><xenc:CipherValue /></xenc:CipherData></xenc:EncryptedKey></ds:KeyInfo></o-ex:asset><o-ex:permission><o-dd:display><o-ex:constraint><o-dd:count>0</o-dd:count></o-ex:constraint></o-dd:display><o-dd:execute><o-ex:constraint><oma-dd:individual><o-ex:context><o-dd:uid>m-1</o-dd:uid><o-dd:uid>d-1</o-dd:uid></o-ex:context></oma-dd:individual></o-ex:constraint></o-dd:execute><o-dd:export /></o-ex:permission></o-ex:agreement></o-ex:rights>"

    private fun buildPolyglotMra(uids: String): String {
        return "<?KIDDING <o-ex:rights xmlns:o-ex=\"http://odrl.net/1.1/ODRL-EX\" xmlns:o-dd=\"http://odrl.net/1.1/ODRL-DD\" xmlns:oma-dd=\"http://www.openmobilealliance.com/oma-dd\" xmlns:ds=\"http://www.w3.org/2000/09/xmldsig#\" xmlns:xenc=\"http://www.w3.org/2001/04/xmlenc#\" o-ex:id=\"540180671866f5de38c61886bdc4cde83efeee720195636c7c18b204525443fd694d98b688f6a3611e6dc365ebec63689c4037bb064bd4ba2aadbaf5697ecde177a8f54b29c164a0b2dd6289873463e37ffb89a7d86c6a088588dd07bef602d95036e3fa61188493a98e683b26fe006aeb05942c70933cc0687693d2bd9a1910\"><o-ex:context><o-dd:version>2.1</o-dd:version><o-dd:uid>1482197195000</o-dd:uid></o-ex:context><o-ex:agreement><o-ex:asset><o-ex:context><o-dd:uid>a1b10f79828212e3565052c26af487f92c03fcbb:081c07c9eddeefa74cb5acde9dbc7715bd04401c,e9195710e65cb3fdf364a885f7f5bd3760622e92,5a85776374872e6ed4c009b6f567536b4f99c16b,925e6d97421d60f44903f6e14bf51ea6b72d6759,46c48d70b7f21ae696305d3a6dbca4aaf73f9be0,0dfa7b78f453f4d96a583bb386d54f3e81e7e697,83bb0b1583d61c06a6e436492255cac8e93a735d,1444df81a6271e0e9aa781b659dc59db72c660a5,4330fa564ef32bfda3b11e8c6e245bb90c5e8d39,da39a3ee5e6b4b0d3255bfef95601890afd80709,43598b7a7b7d2add00094be471af795204fd2917,30fcfc141f29840257f58497584b7ebeeb2082ef,a5c856d85b91885dfaa059df42f1f38eb856c903,b9f449b46b62bd4cad7cc4168c41e30c101b4259,f733f2010c8fce2b6811ce7d60045979aa69695b,8c1b6677fd44d388fca27bcb0709b2a90738e29b</o-dd:uid></o-ex:context><o-ex:digest><ds:DigestMethod Algorithm=\"nop\" /><ds:DigestValue /></o-ex:digest><o-ex:KeyInfo><xenc:EncryptedKey><xenc:EncryptionMethod Algorithm=\"nop\" /><ds:KeyInfo><ds:RetrievalMethod URI=\"nop\" /></ds:KeyInfo><xenc:CipherData><xenc:CipherValue /></xenc:CipherData></xenc:EncryptedKey></ds:KeyInfo></o-ex:asset><o-ex:permission><o-dd:execute><o-ex:constraint><oma-dd:individual><o-ex:context><o-dd:uid>m-1</o-dd:uid><o-dd:uid>d-1</o-dd:uid></o-ex:context></oma-dd:individual></o-ex:constraint></o-dd:execute><o-dd:export /></o-ex:permission></o-ex:agreement></o-ex:rights> ?><o-ex:rights xmlns:o-ex=\"http://odrl.net/1.1/ODRL-EX\" xmlns:o-dd=\"http://odrl.net/1.1/ODRL-DD\" xmlns:oma-dd=\"http://www.openmobilealliance.com/oma-dd\" xmlns:ds=\"http://www.w3.org/2000/09/xmldsig#\" xmlns:xenc=\"http://www.w3.org/2001/04/xmlenc#\" o-ex:id=\"\"><o-ex:context><o-dd:version>2.1</o-dd:version><o-dd:uid>1495659830000</o-dd:uid></o-ex:context><o-ex:agreement><o-ex:asset><o-ex:context><o-dd:uid>$uids</o-dd:uid></o-ex:context><o-ex:digest><ds:DigestMethod Algorithm=\"nop\" /><ds:DigestValue /></o-ex:digest><o-ex:KeyInfo><xenc:EncryptedKey><xenc:EncryptionMethod Algorithm=\"nop\" /><ds:KeyInfo><ds:RetrievalMethod URI=\"nop\" /></ds:KeyInfo><xenc:CipherData><xenc:CipherValue /></xenc:CipherData></xenc:EncryptedKey></ds:KeyInfo></o-ex:asset><o-ex:permission><o-dd:execute><o-ex:constraint><oma-dd:individual><o-ex:context><o-dd:uid>m-1</o-dd:uid><o-dd:uid>d-1</o-dd:uid></o-ex:context></oma-dd:individual></o-ex:constraint></o-dd:execute><o-dd:export /></o-ex:permission></o-ex:agreement></o-ex:rights >"
    }

    private fun sha1(file: File): String {
        val md = MessageDigest.getInstance("SHA-1")
        file.inputStream().use { ins ->
            val buf = ByteArray(8192)
            var n: Int
            while (ins.read(buf).also { n = it } != -1) {
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun mapResourceCode(relPath: String): String {
        return when (relPath) {
            "com.miui.home", "com.android.launcher" -> "launcher"
            "com.android.systemui" -> "statusbar"
            "com.android.contacts" -> "contact"
            "com.android.mms" -> "mms"
            "framework-res" -> "framework"
            "lockscreen" -> "lockstyle"
            "wallpaper/default_wallpaper.jpg", "wallpaper/default_wallpaper.png" -> "wallpaper"
            "wallpaper/default_lock_wallpaper.jpg", "wallpaper/default_lock_wallpaper.png" -> "lockscreen"
            else -> relPath
        }
    }

    private fun localizedMap(value: String): Map<String, String> = linkedMapOf(
        "en_US" to value,
        "zh_CN" to value,
        "fallback" to value
    )

    private fun runShizukuShell(cmd: String): Pair<Int, String> {
        val m = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        )
        m.isAccessible = true
        val proc = m.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process
        val out = proc.inputStream.bufferedReader().readText()
        val err = proc.errorStream.bufferedReader().readText()
        val code = proc.waitFor()
        return code to (out + err).trim()
    }

    fun installMtzViaShizuku(
        context: Context,
        mtzFile: File,
        themeTitle: String,
        onLog: (String) -> Unit
    ) {
        val gson = GsonBuilder().serializeNulls().create()
        val stage = File(context.externalCacheDir ?: context.cacheDir, "theme_stage").apply {
            if (exists()) deleteRecursively()
            mkdirs()
        }
        val unzipDir = File(stage, "unzip").apply { mkdirs() }
        val dbDir = File(stage, "db").apply { mkdirs() }

        onLog("Descompactando MTZ...")
        ZipInputStream(mtzFile.inputStream()).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                if (!e.isDirectory && !e.name.contains("..")) {
                    val out = File(unzipDir, e.name)
                    out.parentFile?.mkdirs()
                    FileOutputStream(out).use { fos -> zis.copyTo(fos) }
                }
                e = zis.nextEntry
            }
        }

        val mtzHash = sha1(mtzFile)
        val mtzSize = mtzFile.length()
        val nowMs = System.currentTimeMillis()
        val mainId = UUID.randomUUID().toString()
        val applyId = UUID.randomUUID().toString()
        val title = themeTitle.ifBlank { "HyperIcons Custom" }
        val applyTitle = "(Apply me) $title"

        var themePlatform = 18
        var adapterVersion = 4
        val descFile = File(unzipDir, "description.xml")
        if (descFile.isFile) {
            val descText = descFile.readText()
            Regex("<(?:platform|uiVersion)>(\\d+)</(?:platform|uiVersion)>").find(descText)?.groupValues?.get(1)?.toIntOrNull()?.let {
                if (it >= 15) themePlatform = it
            }
            Regex("<miuiAdapterVersion>(\\d+)(?:\\.\\d+)?</miuiAdapterVersion>").find(descText)?.groupValues?.get(1)?.toIntOrNull()?.let {
                if (it >= 3) adapterVersion = it
            }
        }

        val mainSubResources = mutableListOf<Map<String, Any?>>()
        val componentHashes = mutableListOf<String>()

        // Collect top-level component files + wallpaper/ subdir files
        val contentFiles = mutableListOf<Pair<String, File>>()
        unzipDir.listFiles()?.forEach { f ->
            if (f.isFile && !f.name.endsWith(".xml", true) && !f.name.equals("theme", true)) {
                contentFiles.add(f.name to f)
            } else if (f.isDirectory && f.name.equals("wallpaper", true)) {
                f.listFiles()?.filter { it.isFile }?.forEach { wf ->
                    contentFiles.add("wallpaper/${wf.name}" to wf)
                }
            }
        }

        for ((relPath, f) in contentFiles) {
            val code = mapResourceCode(relPath)
            val compId = UUID.randomUUID().toString()
            val compHash = sha1(f)
            componentHashes.add(compHash)

            val contentOut = File(dbDir, "content/$code/$compId.mrc").apply { parentFile?.mkdirs() }
            f.copyTo(contentOut, overwrite = true)

            val compMrm = linkedMapOf<String, Any?>(
                "localId" to compId,
                "onlineId" to null, "assemblyId" to null, "productId" to null,
                "hash" to compHash,
                "platform" to themePlatform, "miuiAdapterVersion" to adapterVersion,
                "size" to f.length(), "updatedTime" to nowMs,
                "version" to "1.0",
                "authors" to localizedMap("HyperThemeStudio"),
                "designers" to localizedMap("HyperThemeStudio"),
                "titles" to localizedMap(title),
                "descriptions" to localizedMap("Custom Icons Pack"),
                "builtInThumbnails" to emptyMap<String, Any>(),
                "builtInPreviews" to emptyMap<String, Any>(),
                "thumbnails" to emptyList<Any>(),
                "previews" to emptyList<Any>(),
                "parentResources" to listOf(
                    linkedMapOf<String, Any?>(
                        "localId" to mainId,
                        "resourceCode" to "theme",
                        "extraMeta" to mapOf("installedBy" to "com.jaow.hyperthemestudio"),
                        "metaPath" to null, "contentPath" to null
                    )
                ),
                "subResources" to emptyList<Any>(),
                "extraMeta" to emptyMap<String, Any>(),
                "metaPath" to null, "contentPath" to null, "rightsPath" to null
            )
            File(dbDir, "meta/$code/$compId.mrm").apply {
                parentFile?.mkdirs()
                writeText(gson.toJson(compMrm))
            }

            mainSubResources.add(
                linkedMapOf<String, Any?>(
                    "localId" to compId,
                    "resourceCode" to code,
                    "extraMeta" to emptyMap<String, Any>(),
                    "metaPath" to null, "contentPath" to null
                )
            )
            onLog("Componente: $code (${f.length() / 1024} KB)")
        }

        // Copy preview images in MIUI Theme Editor canonical order
        val previewNames = mutableListOf<String>()
        val prevSrcDir = File(unzipDir, "preview")
        if (prevSrcDir.isDirectory) {
            val prevOutMain = File(dbDir, "preview/theme/$mainId").apply { mkdirs() }
            val prevOutApply = File(dbDir, "preview/theme/$applyId").apply { mkdirs() }
            val allPrev = prevSrcDir.listFiles()?.filter { it.isFile }?.sortedBy { it.name } ?: emptyList()
            val ordered = mutableListOf<File>()
            for (tag in PREVIEW_ORDER) {
                if (tag.isEmpty()) continue
                allPrev.filter { it.name.contains("_${tag}_") && it !in ordered }.forEach { ordered.add(it) }
            }
            allPrev.filter { it !in ordered }.forEach { ordered.add(it) }
            for (pf in ordered) {
                pf.copyTo(File(prevOutMain, pf.name), overwrite = true)
                pf.copyTo(File(prevOutApply, pf.name), overwrite = true)
                previewNames.add(pf.name)
            }
        }
        val prevMap = if (previewNames.isNotEmpty()) mapOf("en_US" to previewNames) else emptyMap()

        // Build "(Apply me)" helper theme from bundled assets/applier/*
        onLog("Gerando tema auxiliar '$applyTitle'...")
        val applySubResources = mutableListOf<Map<String, Any?>>()
        for ((assetName, meta) in APPLIER_FILES) {
            val (assetHash, assetSize) = meta
            val subId = UUID.randomUUID().toString()
            val outMrc = File(dbDir, "content/$assetName/$subId.mrc").apply { parentFile?.mkdirs() }
            context.assets.open("applier/$assetName").use { ins ->
                FileOutputStream(outMrc).use { fos -> ins.copyTo(fos) }
            }
            val subMrm = linkedMapOf<String, Any?>(
                "localId" to subId,
                "onlineId" to null, "assemblyId" to null, "productId" to null,
                "hash" to assetHash,
                "platform" to themePlatform, "miuiAdapterVersion" to adapterVersion,
                "size" to assetSize, "updatedTime" to 0L,
                "version" to "1.0",
                "authors" to localizedMap("HyperThemeStudio"),
                "designers" to localizedMap("HyperThemeStudio"),
                "titles" to localizedMap(applyTitle),
                "descriptions" to localizedMap("Custom Icons Pack"),
                "builtInThumbnails" to emptyMap<String, Any>(),
                "builtInPreviews" to emptyMap<String, Any>(),
                "thumbnails" to emptyList<Any>(),
                "previews" to emptyList<Any>(),
                "parentResources" to listOf(
                    linkedMapOf<String, Any?>(
                        "localId" to applyId,
                        "resourceCode" to "theme",
                        "extraMeta" to mapOf("installedBy" to "com.jaow.hyperthemestudio"),
                        "metaPath" to null, "contentPath" to null
                    )
                ),
                "subResources" to emptyList<Any>(),
                "extraMeta" to emptyMap<String, Any>(),
                "metaPath" to null, "contentPath" to null, "rightsPath" to null
            )
            File(dbDir, "meta/$assetName/$subId.mrm").apply {
                parentFile?.mkdirs()
                writeText(gson.toJson(subMrm))
            }
            applySubResources.add(
                linkedMapOf<String, Any?>(
                    "localId" to subId,
                    "resourceCode" to assetName,
                    "extraMeta" to emptyMap<String, Any>(),
                    "metaPath" to null, "contentPath" to null
                )
            )
        }

        // Link: mainTheme's parentResources[0] -> applyId so ThemeManager's e.R() / e.S()
        // falls back to (Apply me)'s valid Xiaomi-signed .mra during DrmService check!
        val applyThemeMrm = linkedMapOf<String, Any?>(
            "localId" to applyId,
            "onlineId" to null, "assemblyId" to null, "productId" to null,
            "hash" to APPLIER_HASH,
            "platform" to themePlatform, "miuiAdapterVersion" to adapterVersion,
            "size" to mtzSize, "updatedTime" to 0L,
            "version" to "1.0",
            "authors" to localizedMap("HyperThemeStudio"),
            "designers" to localizedMap("HyperThemeStudio"),
            "titles" to localizedMap(applyTitle),
            "descriptions" to localizedMap("Custom Icons Pack"),
            "builtInThumbnails" to prevMap,
            "builtInPreviews" to prevMap,
            "thumbnails" to emptyList<Any>(),
            "previews" to emptyList<Any>(),
            "parentResources" to listOf(
                linkedMapOf<String, Any?>(
                    "localId" to mainId,
                    "resourceCode" to "theme",
                    "extraMeta" to mapOf("installedBy" to "com.jaow.hyperthemestudio"),
                    "metaPath" to null, "contentPath" to null
                )
            ),
            "subResources" to applySubResources,
            "extraMeta" to mapOf("installedBy" to "com.jaow.hyperthemestudio"),
            "metaPath" to null, "contentPath" to null, "rightsPath" to null
        )

        val mainThemeMrm = linkedMapOf<String, Any?>(
            "localId" to mainId,
            "onlineId" to null, "assemblyId" to null, "productId" to null,
            "hash" to mtzHash,
            "platform" to themePlatform, "miuiAdapterVersion" to adapterVersion,
            "size" to mtzSize, "updatedTime" to nowMs,
            "version" to "1.0",
            "authors" to localizedMap("HyperThemeStudio"),
            "designers" to localizedMap("HyperThemeStudio"),
            "titles" to localizedMap(title),
            "descriptions" to localizedMap("Custom Icons Pack"),
            "builtInThumbnails" to prevMap,
            "builtInPreviews" to prevMap,
            "thumbnails" to emptyList<Any>(),
            "previews" to emptyList<Any>(),
            "parentResources" to listOf(
                linkedMapOf<String, Any?>(
                    "localId" to applyId,
                    "resourceCode" to "theme",
                    "extraMeta" to mapOf("installedBy" to "com.jaow.hyperthemestudio"),
                    "metaPath" to null, "contentPath" to null
                )
            ),
            "subResources" to mainSubResources,
            "extraMeta" to mapOf("installedBy" to "com.jaow.hyperthemestudio"),
            "metaPath" to null, "contentPath" to null, "rightsPath" to null
        )

        File(dbDir, "content/theme/$applyId.mrc").apply { parentFile?.mkdirs(); writeBytes(ByteArray(0)) }
        File(dbDir, "meta/theme/$applyId.mrm").apply { parentFile?.mkdirs(); writeText(gson.toJson(applyThemeMrm)) }
        File(dbDir, "rights/theme/$APPLIER_HASH.mra").apply { parentFile?.mkdirs(); writeText(APPLIER_MRA) }

        File(dbDir, "content/theme/$mainId.mrc").apply { parentFile?.mkdirs(); writeBytes(ByteArray(0)) }
        File(dbDir, "meta/theme/$mainId.mrm").apply { parentFile?.mkdirs(); writeText(gson.toJson(mainThemeMrm)) }

        val uids = if (componentHashes.isEmpty()) mtzHash else "$mtzHash:${componentHashes.joinToString(",")}"
        File(dbDir, "rights/theme/$mtzHash.mra").apply { parentFile?.mkdirs(); writeText(buildPolyglotMra(uids)) }

        onLog("Copiando para o app Temas via Shizuku...")
        val src = dbDir.absolutePath
        val cmd = "mkdir -p '$THEME_DATA_DIR' && cp -rf '$src'/* '$THEME_DATA_DIR'/ && am force-stop com.android.thememanager"
        val (code, out) = runShizukuShell(cmd)
        if (code != 0) {
            error("Erro Shizuku (code $code): $out")
        }
        onLog("Instalado! No app Temas, aplique '$applyTitle'.")
    }
}
