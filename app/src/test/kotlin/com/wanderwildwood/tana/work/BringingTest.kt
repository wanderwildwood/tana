package com.wanderwildwood.tana.work

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BringingTest {

    @Test fun theOwnersNameIsUsed() {
        assertEquals("Ada's notes.txt", Bringing.cleanName("Ada's notes.txt", "document-7"))
    }

    @Test fun withoutAnameTheLastStepOfTheAddressIsUsed() {
        assertEquals("report-2026.zip", Bringing.cleanName(null, "report-2026.zip"))
        assertEquals("report-2026.zip", Bringing.cleanName("  ", "report-2026.zip"))
        assertEquals("tape.mp3", Bringing.cleanName(null, "primary:Music/tape.mp3"))
    }

    @Test fun aNameNeverCarriesAPath() {
        assertEquals("passwd", Bringing.cleanName("../../etc/passwd", null))
        assertEquals("b.txt", Bringing.cleanName("a\\b.txt", null))
        assertEquals("ab.txt", Bringing.cleanName("a\u0000b.txt", null))
    }

    @Test fun blankAndDotNamesFallBack() {
        assertEquals(Bringing.FALLBACK, Bringing.cleanName(null, null))
        assertEquals(Bringing.FALLBACK, Bringing.cleanName("", ""))
        assertEquals(Bringing.FALLBACK, Bringing.cleanName("..", null))
        assertEquals(Bringing.FALLBACK, Bringing.cleanName("folder/", null))
    }

    @Test fun aLongNameIsCutButKeepsItsExtension() {
        val name = Bringing.cleanName("x".repeat(300) + ".pdf", null)
        assertEquals(Bringing.MAX_NAME, name.length)
        assertTrue(name.endsWith(".pdf"))
    }

    @Test fun twoFilesOfOneNameAreNumbered() {
        assertEquals(
            listOf("log.txt", "log (1).txt", "Log (2).txt", "other.txt"),
            Bringing.eachUnique(listOf("log.txt", "log.txt", "Log.txt", "other.txt")),
        )
    }

    @Test fun aNameAlreadyInTheFolderKeepsBothFilesNumbered() {
        val there = setOf("log.txt", "log (1).txt")
        assertEquals("log (2).txt", Names.unique("log.txt") { it in there })
    }

    @Test fun howItWentFromTheCounts() {
        assertEquals(Bringing.Verdict.ALL, Bringing.verdict(3, 0))
        assertEquals(Bringing.Verdict.SOME, Bringing.verdict(2, 1))
        assertEquals(Bringing.Verdict.NONE, Bringing.verdict(0, 2))
    }

    @Test fun theOwnPickerIsNotTheOneOpened() {
        val self = "com.example.cabinet"
        val found = listOf(self to "Pick", "com.example.other" to "Open", "com.android.documentsui" to "Main")
        assertEquals("com.android.documentsui" to "Main", Bringing.pickerTarget(found, self))
        assertEquals("com.example.other" to "Open", Bringing.pickerTarget(found.take(2), self))
        assertNull(Bringing.pickerTarget(listOf(self to "Pick"), self))
        assertNull(Bringing.pickerTarget(emptyList(), self))
    }
}
