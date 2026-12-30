package com.tempadrsvp.eink.text

import android.content.Context
import android.graphics.Typeface
import java.io.File

/**
 * CJK fallback face. English and BM keep the caller's typeface.
 * System Noto CJK is preferred; the bundled OFL Noto Sans SC covers
 * devices, including 32-bit Go builds, that ship without a CJK font.
 */
object CjkFonts {
    private val systemPaths = listOf(
        "/system/fonts/NotoSansCJK-Regular.ttc",
        "/system/fonts/NotoSansSC-Regular.otf",
        "/system/fonts/NotoSansCJKsc-Regular.otf",
        "/system/fonts/NotoSansTC-Regular.otf",
        "/system/fonts/NotoSansCJKtc-Regular.otf",
        "/system/fonts/NotoSerifCJK-Regular.ttc",
        "/system/fonts/DroidSansFallback.ttf",
        "/system/fonts/DroidSansFallbackFull.ttf",
        "/usr/share/fonts/truetype/droid/DroidSansFallbackFull.ttf",
        "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc",
        "/usr/share/fonts/truetype/wqy/wqy-microhei.ttc"
    )

    @Volatile
    private var face: Typeface? = null

    @Volatile
    private var loaded = false

    @Volatile
    private var installed: File? = null

    fun install(context: Context) {
        val dest = File(context.filesDir, "fonts/NotoSansSC-Regular.otf")
        try {
            if (!dest.isFile || dest.length() < 10_000L) {
                dest.parentFile?.mkdirs()
                context.assets.open("fonts/NotoSansSC-Regular.otf").use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
            }
        } catch (_: Exception) {
            // Host tests may not expose assets; disk fallbacks still apply.
        }
        installed = dest
        loaded = false
        ensure()
    }

    fun typeface(): Typeface? {
        ensure()
        return face
    }

    fun ensure() {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            face = loadSystem() ?: loadFile(installed) ?: loadFile(bundledCandidates())
            loaded = true
        }
    }

    private fun loadSystem(): Typeface? {
        for (path in systemPaths) {
            val hit = loadFile(File(path))
            if (hit != null) return hit
        }
        return null
    }

    private fun bundledCandidates(): File? {
        val paths = listOf(
            File("/agent/repos/rsvptvatempad/app/src/main/assets/fonts/NotoSansSC-Regular.otf"),
            File("app/src/main/assets/fonts/NotoSansSC-Regular.otf"),
            File("src/main/assets/fonts/NotoSansSC-Regular.otf")
        )
        return paths.firstOrNull { it.isFile }
    }

    private fun loadFile(file: File?): Typeface? {
        if (file == null || !file.isFile) return null
        return try {
            Typeface.createFromFile(file)
        } catch (_: Exception) {
            null
        }
    }
}
