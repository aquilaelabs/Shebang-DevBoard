package dev.shebang.devboard.voice

import org.junit.Assert.assertEquals
import org.junit.Test

/** The transcript comes from the engine as UTF-8 bytes, which whisper's byte-level tokens can cut mid-character. */
class TranscriptTextTest {
    @Test
    fun accentsAndCurlyQuotesComeThrough() {
        assertEquals(" Café “ok” ♪", transcriptText(" Café “ok” ♪".toByteArray(Charsets.UTF_8)))
    }

    @Test
    fun aCharacterCutInTwoIsDropped() {
        val e = "é".toByteArray(Charsets.UTF_8)
        // "caf" and the first byte of é, then " ok": the cut character goes, the rest stays.
        val bytes = "caf".toByteArray() + e[0] + " ok".toByteArray()
        assertEquals("caf ok", transcriptText(bytes))
    }

    @Test
    fun aCutAtTheEndIsDropped() {
        val note = "♪".toByteArray(Charsets.UTF_8)
        assertEquals("la ", transcriptText("la ".toByteArray() + note.copyOfRange(0, 2)))
    }
}
