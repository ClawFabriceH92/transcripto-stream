package com.transcripto.stream.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LiveTranscriptTest {

    private val start = 1_759_000_000_000L

    @Test
    fun liveDocumentIsFlaggedReadableAndCompatible() {
        val doc = LiveTranscript.document("Bonjour à tous", start, 65_000, inProgress = true)
        assertTrue(LiveTranscript.isInProgress(doc))
        // Les lecteurs existants coupent à « ---- » : le marqueur ne pollue pas le texte
        assertEquals("Bonjour à tous", RecordingRepository.bodyOf(doc))
        assertTrue(doc.contains("Durée : 01:05"))
        assertTrue(doc.startsWith("Transcripto Stream\n"))
        // Même en-tête qu'un .txt définitif, plus la ligne « En cours »
        val final = LiveTranscript.document("Bonjour à tous", start, 65_000)
        assertFalse(LiveTranscript.isInProgress(final))
        assertEquals(
            final.lines().filterNot { it == LiveTranscript.IN_PROGRESS_FIELD },
            doc.lines().filterNot { it == LiveTranscript.IN_PROGRESS_FIELD },
        )
    }

    @Test
    fun finalHeaderKeepsEncryptionAndHashLines() {
        val doc = LiveTranscript.document(
            text = "Texte",
            startedAtMs = start,
            durationMs = 1000,
            sha256 = "a".repeat(64),
            encrypted = true,
        )
        assertTrue(doc.contains("Chiffré : oui"))
        assertTrue(doc.contains("SHA-256 (PCM) : " + "a".repeat(64)))
        assertFalse(LiveTranscript.isInProgress(doc))
    }

    @Test
    fun inProgressNeedsHeaderSeparatorAndExactField() {
        assertFalse("marqueur dans le corps uniquement", LiveTranscript.isInProgress("Transcripto Stream\n----\n\n" + LiveTranscript.IN_PROGRESS_FIELD))
        assertFalse("ancien .txt sans séparateur", LiveTranscript.isInProgress("En cours : oui"))
        assertTrue(LiveTranscript.isInProgress("En cours : oui\n----\n\ntexte"))
        // Tolérance casse/espaces : un en-tête relu après édition manuelle reste reconnu
        assertTrue(LiveTranscript.isInProgress("  en cours : OUI  \n----\n\nx"))
    }

    @Test
    fun defaultBaseJoinsStartAndEndMinutes() {
        val end = start + 55 * 60_000L
        val format = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
        assertEquals(
            "${format.format(Date(start))}-${format.format(Date(end))}",
            LiveTranscript.defaultBase(start, end),
        )
        assertTrue(LiveTranscript.defaultBase(start, end).matches(Regex("\\d{8}_\\d{4}-\\d{8}_\\d{4}")))
    }

    @Test
    fun workingNameGivesStartInstantStrictly() {
        val expected = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).parse("20260914_143210")!!.time
        assertEquals(expected, LiveTranscript.startedAtFromWorkingName("rec_20260914_143210.wav"))
        assertEquals(expected, LiveTranscript.startedAtFromWorkingName("rec_20260914_143210.txt"))
        assertNull("préfixe absent", LiveTranscript.startedAtFromWorkingName("20260914_143210.wav"))
        assertNull("horodatage incomplet", LiveTranscript.startedAtFromWorkingName("rec_20260914.wav"))
        assertNull("nom libre", LiveTranscript.startedAtFromWorkingName("réunion client.wav"))
    }

    @Test
    fun shouldSaveOnlyWhenUseful() {
        assertFalse("rien à écrire", LiveTranscript.shouldSave(null, ""))
        assertFalse("espaces seulement", LiveTranscript.shouldSave(null, "   \n"))
        assertTrue("premier texte", LiveTranscript.shouldSave(null, "Bonjour"))
        assertFalse("texte inchangé", LiveTranscript.shouldSave("Bonjour", "Bonjour"))
        assertFalse("espaces de bord ignorés", LiveTranscript.shouldSave("Bonjour", " Bonjour "))
        assertTrue("texte complété", LiveTranscript.shouldSave("Bonjour", "Bonjour à tous"))
    }

    @Test
    fun previewIsCompactedAndTruncated() {
        assertEquals("a b c", LiveTranscript.preview("  a\n b\tc  "))
        val long = LiveTranscript.preview("mot ".repeat(100), limit = 20)
        assertTrue(long.endsWith("…"))
        assertTrue(long.length <= 21)
    }
}
