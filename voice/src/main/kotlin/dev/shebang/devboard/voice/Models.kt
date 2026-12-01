package dev.shebang.devboard.voice

import android.content.Context
import java.io.File

/**
 * The speech model shipped in the add-on's assets. It is stored uncompressed (voice/build.gradle.kts), so
 * whisper.cpp reads it in place inside the APK: no copy in the add-on's files, which kept the 57 MB twice (R44).
 */
object Models {
    const val ASSET = "models/ggml-base.en-q5_1.bin"

    /** [length] bytes of the file at [path] from [offset]; -1 for the rest of the file. */
    class Source(val path: String, val offset: Long, val length: Long)

    /** Where the model lies inside the installed APK. The copy earlier versions made is deleted. */
    fun source(context: Context): Source {
        File(context.filesDir, ASSET.substringAfterLast('/')).delete()
        File(context.filesDir, ASSET.substringAfterLast('/') + ".tmp").delete()
        return context.assets.openFd(ASSET).use { Source(context.applicationInfo.sourceDir, it.startOffset, it.length) }
    }
}
