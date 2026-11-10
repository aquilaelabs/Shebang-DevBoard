package dev.shebang.devboard.scratchpad

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** The scratchpad's draft: kept when the box closes, gone once copied, shared or cleared. */
class ScratchpadDraftTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test
    fun aDraftIsKeptUntilCleared() {
        val file = File(tmp.root, ScratchpadDraft.FILE)
        val draft = ScratchpadDraft(file)
        assertEquals("", draft.read())
        draft.write("ssh into the box, then\nrun the backup")
        assertEquals("ssh into the box, then\nrun the backup", ScratchpadDraft(file).read())
        draft.clear()
        assertEquals("", draft.read())
        assertFalse("nothing is left on disk", file.exists())
    }

    @Test
    fun anUnreadableDraftReadsAsEmpty() {
        val dir = File(tmp.root, ScratchpadDraft.FILE).apply { mkdirs() }
        assertEquals("", ScratchpadDraft(dir).read())
    }
}
