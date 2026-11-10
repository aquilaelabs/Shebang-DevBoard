package dev.shebang.devboard.scratchpad

import java.io.File

/**
 * What was typed in the scratchpad and not yet copied or shared, kept so that closing the box by mistake (a tap
 * outside it, back) loses nothing. Copying or sharing it, or Clear, empties it. A plain file in the app's own
 * storage, which is not backed up and never part of a diagnostics export.
 */
class ScratchpadDraft(private val file: File) {
    fun read(): String = runCatching { if (file.exists()) file.readText() else "" }.getOrDefault("")

    fun write(text: String) {
        runCatching {
            if (text.isEmpty()) file.delete() else file.writeText(text)
        }
    }

    fun clear() = write("")

    companion object {
        const val FILE = "scratchpad.txt"
    }
}
