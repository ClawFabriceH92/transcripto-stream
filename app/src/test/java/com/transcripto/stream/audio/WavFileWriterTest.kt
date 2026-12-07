package com.transcripto.stream.audio

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files

class WavFileWriterTest {

    private lateinit var dir: File

    @Before
    fun setUp() {
        dir = Files.createTempDirectory("wavrepair").toFile()
    }

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    private fun readIntLe(f: File, offset: Long): Int = RandomAccessFile(f, "r").use { raf ->
        raf.seek(offset)
        val b = ByteArray(4)
        raf.readFully(b)
        (b[0].toInt() and 0xFF) or ((b[1].toInt() and 0xFF) shl 8) or
            ((b[2].toInt() and 0xFF) shl 16) or ((b[3].toInt() and 0xFF) shl 24)
    }

    /** WAV « planté » : header de 44 octets à zéro (dataSize jamais écrit par close). */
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

    @Test
    fun repairFillsDataAndRiffSizes() {
        val f = crashedWav("rec_20260914_143210.wav", 32_000) // 1 s de PCM 16 kHz
        assertEquals(0, readIntLe(f, 40))
        assertTrue(WavFileWriter.repair(f))
        assertEquals(32_000, readIntLe(f, 40))
        assertEquals(36 + 32_000, readIntLe(f, 4))
        // Idempotent : une seconde récupération ne change rien
        assertTrue(WavFileWriter.repair(f))
        assertEquals(32_000, readIntLe(f, 40))
    }

    @Test
    fun repairRefusesForeignOrEmptyFiles() {
        val empty = File(dir, "vide.wav").apply { writeBytes(ByteArray(10)) }
        assertFalse(WavFileWriter.repair(empty))
        val foreign = File(dir, "notes.wav").apply { writeBytes(ByteArray(100) { 7 }) }
        assertFalse(WavFileWriter.repair(foreign))
        assertFalse(WavFileWriter.repair(File(dir, "absent.wav")))
    }
}
