package com.transcripto.stream.data

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.crypto.KeyGenerator

class RecordingRepositoryMetaConcurrencyTest {

    private lateinit var dir: File
    private lateinit var repo: RecordingRepository
    private val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    @Before
    fun setUp() {
        dir = Files.createTempDirectory("metarace").toFile()
        repo = RecordingRepository(dir)
        TextVault.keyProvider = KeyProvider { key }
        TextVault.enabled = false
    }

    @After
    fun tearDown() {
        TextVault.enabled = false
        dir.deleteRecursively()
    }

    @Test
    fun `des mises a jour simultanees du meta ne s'ecrasent pas`() {
        val audio = File(dir, "reunion.wav").apply { writeBytes(ByteArray(44)) }
        val fils = 24
        val depart = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(8)
        val taches = (1..fils).map { intervenant ->
            pool.submit {
                depart.await()
                // Chaque thread ajoute son nom d'intervenant : sans verrou, deux lectures
                // concurrentes repartent du même état et la dernière écriture écrase l'autre.
                repo.updateMeta(audio) { meta ->
                    meta.copy(speakers = meta.speakers + (intervenant to "Nom $intervenant"))
                }
            }
        }
        depart.countDown()
        taches.forEach { it.get(30, TimeUnit.SECONDS) }
        pool.shutdown()

        val noms = repo.readMeta(audio).speakers
        assertEquals(fils, noms.size)
        assertEquals("Nom 1", noms[1])
        assertEquals("Nom $fils", noms[fils])
    }
}
