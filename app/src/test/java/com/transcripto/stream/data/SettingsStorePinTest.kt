package com.transcripto.stream.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsStorePinTest {

    private val settings = SettingsStore(ApplicationProvider.getApplicationContext<Context>())

    @After
    fun tearDown() {
        settings.clearPin()
        settings.resetPinFailures()
    }

    @Test
    fun `le pin est derive en pbkdf2 sale et se verifie`() {
        settings.setPin("1234")

        assertTrue(settings.pinHash.startsWith("pbkdf2\$"))
        // Deux dérivations du même PIN donnent des empreintes différentes (sel aléatoire)
        assertNotEquals(settings.pinHash, SettingsStore.hashPin("1234"))
        assertTrue(settings.verifyPin("1234"))
        assertFalse(settings.verifyPin("4321"))
        assertTrue(settings.pinHash.startsWith("pbkdf2\$"))
    }

    @Test
    fun `un ancien hash sha-256 non sale reste accepte puis est migre`() {
        // Format v0.15.x : SHA-256 hexadécimal, sans sel
        settings.pinHash = MessageDigest.getInstance("SHA-256")
            .digest("1234".toByteArray())
            .joinToString("") { "%02x".format(it) }

        assertTrue(settings.verifyPin("1234"))
        assertTrue("le hash doit être migré vers PBKDF2", settings.pinHash.startsWith("pbkdf2\$"))
        assertTrue(settings.verifyPin("1234"))
    }

    @Test
    fun `les echecs repetes imposent un delai et persistent`() {
        settings.setPin("1234")

        repeat(3) { assertFalse(settings.verifyPin("0000")) }

        assertTrue("trois échecs doivent imposer une attente", settings.pinLockedForMs() > 0)
        // Même le bon PIN est refusé pendant l'attente : le compteur ne se contourne pas
        assertFalse(settings.verifyPin("1234"))

        // Le compteur est persistant (SharedPreferences), pas seulement en mémoire
        val relu = SettingsStore(ApplicationProvider.getApplicationContext<Context>())
        assertTrue(relu.pinLockedForMs() > 0)
        assertTrue(relu.pinFailures >= 3)
    }
}
