package com.transcripto.stream.data

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files
import javax.crypto.KeyGenerator

/**
 * Sauvegarde incrémentale et récupération d'une session interrompue, au niveau du
 * dépôt (écriture chiffrée, liste, en-tête WAV réparé).
 */
class LiveTranscriptRepositoryTest {

    private lateinit var dir: File
    private lateinit var repo: RecordingRepository
    private val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    @Before
    fun setUp() {
        dir = Files.createTempDirectory("live-repo").toFile()
        repo = RecordingRepository(dir)
        TextVault.keyProvider = KeyProvider { key }
        TextVault.enabled = false
    }

    @After
    fun tearDown() {
        TextVault.enabled = false
        dir.deleteRecursively()
    }

    private fun crashedWav(name: String, dataBytes: Int): File {
        val f = File(dir, name)
        val header = ByteArray(44)
        "RIFF".toByteArray(Charsets.US_ASCII).copyInto(header, 0)
        "WAVE".toByteArray(Charsets.US_ASCII).copyInto(header, 8)
        "fmt ".toByteArray(Charsets.US_ASCII).copyInto(header, 12)
        "data".toByteArray(Charsets.US_ASCII).copyInto(header, 36)
        f.writeBytes(header + ByteArray(dataBytes))
        return f
    }

    private fun dataSizeOf(f: File): Int = RandomAccessFile(f, "r").use { raf ->
        raf.seek(40)
        val b = ByteArray(4)
        raf.readFully(b)
        (b[0].toInt() and 0xFF) or ((b[1].toInt() and 0xFF) shl 8) or
            ((b[2].toInt() and 0xFF) shl 16) or ((b[3].toInt() and 0xFF) shl 24)
    }

    @Test
    fun liveSnapshotIsReadableAndNeverClaimsTheFinalHash() {
        val start = 1_759_000_000_000L
        val txt = File(dir, "rec_20260914_143210.txt")
        assertTrue(repo.writeLiveTranscript(txt, "Bonjour à tous", start, 12_000))
        val content = TextVault.read(txt)
        assertTrue(LiveTranscript.isInProgress(content))
        assertEquals("Bonjour à tous", RecordingRepository.bodyOf(content))
        assertFalse("le digest PCM est finalisé à l'arrêt seulement", content.contains("SHA-256"))
        // Réécriture : le fichier est remplacé, pas complété
        assertTrue(repo.writeLiveTranscript(txt, "Bonjour à tous mes amis", start, 20_000))
        assertEquals("Bonjour à tous mes amis", RecordingRepository.bodyOf(TextVault.read(txt)))
        // Le chiffrement au repos s'applique comme pour les .txt définitifs
        TextVault.enabled = true
        assertTrue(repo.writeLiveTranscript(txt, "Suite chiffrée", start, 25_000))
        assertTrue(TextVault.isSealed(txt))
        assertEquals("Suite chiffrée", RecordingRepository.bodyOf(TextVault.read(txt)))
    }

    @Test
    fun workingSessionIsHiddenFromTheListUntilFinalized() {
        val wav = crashedWav("rec_20260914_143210.wav", 32_000)
        val txt = File(dir, "rec_20260914_143210.txt")
        repo.writeLiveTranscript(txt, "Bonjour", 1_759_000_000_000L, 1000)
        assertTrue("session en cours masquée", repo.list().items.isEmpty())

        val session = repo.interruptedSessions().single()
        assertEquals(txt, session.textFile)
        assertEquals(wav, session.audioFile)
        assertEquals("Bonjour", session.text)

        val finalFile = repo.finalizeInterrupted(session)
        assertNotNull(finalFile)
        assertTrue(finalFile!!.name.endsWith(".wav"))
        assertFalse(finalFile.name.startsWith("rec_"))
        assertEquals("Bonjour", repo.transcriptBody(finalFile))
        assertFalse(LiveTranscript.isInProgress(TextVault.read(RecordingNames.txtSibling(finalFile))))
        assertEquals(1, repo.list().items.size)
        assertTrue(repo.interruptedSessions().isEmpty())
    }

    @Test
    fun recoveryRepairsTheWavHeaderAndKeepsDuration() {
        val wav = crashedWav("rec_20260914_143210.wav", 32_000) // 1 s
        File(dir, "rec_20260914_143210.txt").also {
            repo.writeLiveTranscript(it, "Texte de la réunion", 1_759_000_000_000L, 1000)
        }
        val session = repo.interruptedSessions().single()
        val finalFile = repo.finalizeInterrupted(session)!!
        assertEquals(32_000, dataSizeOf(finalFile))
        assertEquals(1000L, repo.durationMsOf(finalFile))
    }

    @Test
    fun interruptedWithoutTextIsStillRecoverable() {
        // Mort avant la première sauvegarde du texte : le WAV de travail reste exploitable
        crashedWav("rec_20260914_143210.wav", 32_000)
        val session = repo.interruptedSessions().single()
        assertEquals("", session.text)
        val finalFile = repo.finalizeInterrupted(session)
        assertNotNull(finalFile)
        assertEquals(1, repo.list().items.size)
    }

    @Test
    fun normalRecordingsAreNeverMistakenForSessions() {
        crashedWav("réunion.wav", 32_000)
        repo.writeTranscriptFile(File(dir, "réunion.wav"), "Compte rendu", 1000)
        File(dir, "note.txt").writeText("Transcripto Stream\n----\n\nNote libre")
        assertTrue(repo.interruptedSessions().isEmpty())
        assertEquals(2, repo.list().items.size)
    }
}
