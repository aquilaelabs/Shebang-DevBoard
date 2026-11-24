package dev.shebang.devboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** THIRD_PARTY_NOTICES.md, which both apps ship, names the versions the build uses and carries the MIT texts. */
class NoticesTest {
    private val notices = File("../THIRD_PARTY_NOTICES.md").readText()
    private val catalog = File("../gradle/libs.versions.toml").readLines()
        .dropWhile { it.trim() != "[versions]" }.drop(1).takeWhile { !it.startsWith("[") }
        .mapNotNull { Regex("""^(\w+)\s*=\s*"([^"]+)"""").find(it.trim())?.destructured?.let { (k, v) -> k to v } }
        .toMap()

    /** The version column of the libraries table's row whose first column starts with [name]. */
    private fun listed(name: String): String {
        val row = notices.lines().firstOrNull { it.startsWith("| $name") } ?: error("no row for $name")
        return row.split('|').map { it.trim() }[2]
    }

    @Test
    fun theLibrariesTableNamesTheVersionsTheBuildUses() {
        // B55: the table said Core KTX 1.18.0, Activity 1.12.4, Lifecycle 2.10.0 and Compose BOM 2026.06.01
        // while the build used newer ones.
        assertEquals(catalog["coreKtx"], listed("AndroidX Core KTX"))
        assertEquals(catalog["activityCompose"], listed("AndroidX Activity Compose"))
        assertEquals(catalog["lifecycle"], listed("AndroidX Lifecycle Runtime Compose"))
        assertEquals(catalog["datastore"], listed("AndroidX DataStore Preferences"))
        assertEquals(catalog["autofill"], listed("AndroidX Autofill"))
        assertEquals(catalog["customview"], listed("AndroidX CustomView"))
        assertEquals(catalog["serialization"], listed("kotlinx.serialization JSON"))
        assertEquals("${catalog["kotlin"]} / ${catalog["coroutines"]}", listed("Kotlin standard library and coroutines"))
        assertEquals("${catalog["androidxTestRunner"]} / ${catalog["androidxTestJunit"]}", listed("AndroidX Test runner and JUnit extension"))
        assertEquals(catalog["junit"], listed("JUnit 4"))
        assertTrue("Compose BOM", notices.contains("Jetpack Compose (BOM ${catalog["composeBom"]})"))
    }

    @Test
    fun theMitTextsThatMustGoWithEveryCopyAreThere() {
        // The add-on ships whisper.cpp, ggml and Whisper's weights, whose MIT licence asks for its notice in
        // every copy; the file named the licence without its text.
        assertTrue(notices.contains("Copyright (c) 2023-2026 The ggml authors"))
        assertTrue(notices.contains("Copyright (c) 2022 OpenAI\n\nPermission is hereby granted, free of charge"))
        // Word for word the vendored licence, so an update of whisper.cpp updates this file too.
        val vendored = File("../voice/src/main/cpp/whisper.cpp/LICENSE").readText().trim()
        assertTrue("the vendored LICENSE, word for word", notices.contains(vendored))
    }
}
