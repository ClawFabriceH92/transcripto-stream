package com.transcripto.stream.data

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Réglages persistés de l'app (SharedPreferences).
 */
class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    // ---- Langue de transcription : "fr" | "en" | "auto" ----
    var language: String
        get() = prefs.getString("language", "fr") ?: "fr"
        set(v) = prefs.edit().putString("language", v).apply()

    // ---- Gain micro (amplification des échantillons avant transcription) ----
    var micGain: Float
        get() = prefs.getFloat("mic_gain", 1.0f)
        set(v) = prefs.edit().putFloat("mic_gain", v).apply()

    // ---- Vocabulaire personnalisé (termes injectés dans Whisper / hints Google) ----
    var vocabulary: String
        get() = prefs.getString("vocabulary", DEFAULT_VOCAB) ?: DEFAULT_VOCAB
        set(v) = prefs.edit().putString("vocabulary", v).apply()

    // ---- Rétention RGPD : 0 = désactivé, sinon jours de conservation ----
    var retentionDays: Int
        get() = prefs.getInt("retention_days", 0)
        set(v) = prefs.edit().putInt("retention_days", v).apply()

    // ---- Diarisation par empreintes vocales (modèle de locuteur embarqué) ; sinon hauteur de voix ----
    var speakerEmbeddings: Boolean
        get() = prefs.getBoolean("speaker_embeddings", true)
        set(v) = prefs.edit().putBoolean("speaker_embeddings", v).apply()

    // ---- Intervenants attendus : 0 = automatique, sinon nombre imposé (1..6) ----
    var expectedSpeakers: Int
        get() = prefs.getInt("expected_speakers", 0)
        set(v) = prefs.edit().putInt("expected_speakers", v).apply()

    // ---- Relecture assistée : la fiche s'ouvre en mode Vérification ----
    var reviewByDefault: Boolean
        get() = prefs.getBoolean("review_by_default", false)
        set(v) = prefs.edit().putBoolean("review_by_default", v).apply()

    // ---- Rappel de sauvegarde : 0 = jamais, sinon nombre de jours entre deux sauvegardes ----
    var backupReminderDays: Int
        get() = prefs.getInt("backup_reminder_days", 0)
        set(v) = prefs.edit().putInt("backup_reminder_days", v).apply()

    // ---- Date (ms) du dernier export de sauvegarde ; 0 = jamais ----
    var lastBackupAt: Long
        get() = prefs.getLong("last_backup_at", 0L)
        set(v) = prefs.edit().putLong("last_backup_at", v).apply()

    // ---- PIN (PBKDF2-HMAC-SHA256 salé, vide = désactivé) ----
    var pinHash: String
        get() = prefs.getString("pin_hash", "") ?: ""
        set(v) = prefs.edit().putString("pin_hash", v).apply()

    /** Tentatives échouées consécutives (persistant : un redémarrage ne remet pas le compteur à zéro). */
    val pinFailures: Int
        get() = prefs.getInt("pin_failures", 0)

    /** Instant (ms) avant lequel toute tentative est refusée ; 0 = aucune attente en cours. */
    val pinLockedUntil: Long
        get() = prefs.getLong("pin_locked_until", 0L)

    // ---- Chiffrement des WAV (AES-GCM, clé AndroidKeyStore) ----
    var encryptWav: Boolean
        get() = prefs.getBoolean("encrypt_wav", false)
        set(v) = prefs.edit().putBoolean("encrypt_wav", v).apply()

    // ---- Chiffrement des textes (.txt/.srt/.json/.md/.meta) au repos ----
    var encryptTexts: Boolean
        get() = prefs.getBoolean("encrypt_texts", false)
        set(v) = prefs.edit().putBoolean("encrypt_texts", v).apply()

    // ---- Déverrouillage biométrique (empreinte / visage / code de l'appareil) en plus du PIN ----
    var biometricUnlock: Boolean
        get() = prefs.getBoolean("biometric_unlock", false)
        set(v) = prefs.edit().putBoolean("biometric_unlock", v).apply()

    // ---- Verrouillage automatique après N minutes en arrière-plan (0 = immédiat, -1 = au lancement seulement) ----
    var autoLockMinutes: Int
        get() = prefs.getInt("auto_lock_minutes", DEFAULT_AUTO_LOCK_MINUTES)
        set(v) = prefs.edit().putInt("auto_lock_minutes", v).apply()

    // ---- Détection de parole neuronale (Silero VAD) pour le découpage par phrases ----
    var vadSilero: Boolean
        get() = prefs.getBoolean("vad_silero", true)
        set(v) = prefs.edit().putBoolean("vad_silero", v).apply()

    // ---- Thème : "system" | "light" | "dark" ----
    var theme: String
        get() = prefs.getString("theme", "system") ?: "system"
        set(v) = prefs.edit().putString("theme", v).apply()

    // ---- Horodatage [mm:ss] dans la transcription différée ----
    var useTimestamps: Boolean
        get() = prefs.getBoolean("use_timestamps", true)
        set(v) = prefs.edit().putBoolean("use_timestamps", v).apply()

    // ---- Vitesse de lecture du WAV ----
    var playbackSpeed: Float
        get() = prefs.getFloat("playback_speed", 1.0f)
        set(v) = prefs.edit().putFloat("playback_speed", v).apply()

    // ---- Mode dictée : ponctuation dite à la voix (« point », « à la ligne »…) ----
    var dictationMode: Boolean
        get() = prefs.getBoolean("dictation_mode", false)
        set(v) = prefs.edit().putBoolean("dictation_mode", v).apply()

    // ---- Écoute silencieuse : couper les bips système pendant l'écoute Google ----
    var muteWhileListening: Boolean
        get() = prefs.getBoolean("mute_while_listening", true)
        set(v) = prefs.edit().putBoolean("mute_while_listening", v).apply()

    // ---- Synthèse de fin d'enregistrement ----
    /** Proposer (snackbar) une synthèse dès qu'un enregistrement se termine. */
    var proposeSummary: Boolean
        get() = prefs.getBoolean("propose_summary", true)
        set(v) = prefs.edit().putBoolean("propose_summary", v).apply()

    /** Synthèse rédigée par Claude (API Anthropic) au lieu de l'extraction locale. Opt-in. */
    var aiSummaryEnabled: Boolean
        get() = prefs.getBoolean("ai_summary_enabled", false)
        set(v) = prefs.edit().putBoolean("ai_summary_enabled", v).apply()

    /**
     * Fournisseur de la synthèse rédigée : « local » (extraction de phrases),
     * « ollama » (modèle du réseau domestique) ou « claude » (API Anthropic).
     */
    var aiProvider: String
        get() = prefs.getString("ai_provider", "local") ?: "local"
        set(v) = prefs.edit().putString("ai_provider", v).apply()

    /** Serveur Ollama du réseau domestique, pour la synthèse par modèle local. */
    var ollamaUrl: String
        get() = prefs.getString("ollama_url", com.transcripto.stream.summary.OllamaSummarizer.URL_DEFAUT)
            ?: com.transcripto.stream.summary.OllamaSummarizer.URL_DEFAUT
        set(v) = prefs.edit().putString("ollama_url", v).apply()

    var ollamaModel: String
        get() = prefs.getString(
            "ollama_model",
            com.transcripto.stream.summary.OllamaSummarizer.MODELE_DEFAUT,
        ) ?: com.transcripto.stream.summary.OllamaSummarizer.MODELE_DEFAUT
        set(v) = prefs.edit().putString("ollama_model", v).apply()

    /** Identifiant du modèle Claude utilisé pour la synthèse IA. */
    var aiModel: String
        get() = prefs.getString("ai_model", DEFAULT_AI_MODEL) ?: DEFAULT_AI_MODEL
        set(v) = prefs.edit().putString("ai_model", v).apply()

    /** Clé API Anthropic chiffrée (AES-GCM, clé AndroidKeyStore), base64 ; vide = absente. */
    var aiApiKeyEncrypted: String
        get() = prefs.getString("ai_api_key_enc", "") ?: ""
        set(v) = prefs.edit().putString("ai_api_key_enc", v).apply()

    // ---- Modèle Whisper actif ("base" = embarqué, sinon id du catalogue) ----
    var modelId: String
        get() = prefs.getString("model_id", "base") ?: "base"
        set(v) = prefs.edit().putString("model_id", v).apply()

    // ---- Téléchargement de modèle en cours (reprise après redémarrage) ----
    val modelDownloadId: Long
        get() = prefs.getLong("model_download_id", -1L)

    val modelDownloadModel: String
        get() = prefs.getString("model_download_model", "") ?: ""

    /**
     * Les deux clés s'écrivent en UNE transaction : une mort du process entre deux
     * commits laisserait un id sans modèle → reprise impossible et téléchargements
     * refusés à jamais (« déjà en cours »).
     */
    fun setModelDownload(id: Long, model: String) {
        prefs.edit()
            .putLong("model_download_id", id)
            .putString("model_download_model", model)
            .apply()
    }

    val vocabularyList: List<String>
        get() = vocabulary.split(',', '\n', ';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    fun setPin(pin: String) {
        pinHash = hashPin(pin)
        resetPinFailures()
    }

    /**
     * Vérifie le PIN en tenant compte du limiteur d'essais.
     *
     * Un échec incrémente un compteur persistant et impose un délai croissant
     * (voir [delaiEchecsMs]) : les 10 000 combinaisons d'un PIN à 4 chiffres ne
     * peuvent plus être essayées en quelques secondes depuis l'écran de verrouillage.
     */
    fun verifyPin(pin: String): Boolean {
        if (pinLockedForMs() > 0) return false
        if (pinHash.isNotEmpty() && hashMatches(pin, pinHash)) {
            // Ancien hash SHA-256 non salé : migré silencieusement vers PBKDF2 au premier succès
            if (!pinHash.startsWith(PREFIXE_PBKDF2)) pinHash = hashPin(pin)
            resetPinFailures()
            return true
        }
        val echecs = pinFailures + 1
        val attente = delaiEchecsMs(echecs)
        val editeur = prefs.edit().putInt("pin_failures", echecs)
        if (attente > 0) editeur.putLong("pin_locked_until", System.currentTimeMillis() + attente)
        editeur.apply()
        return false
    }

    /** Millisecondes restantes avant d'accepter une nouvelle tentative (0 = aucune attente). */
    fun pinLockedForMs(): Long = (pinLockedUntil - System.currentTimeMillis()).coerceAtLeast(0L)

    fun resetPinFailures() {
        prefs.edit().remove("pin_failures").remove("pin_locked_until").apply()
    }

    fun clearPin() {
        pinHash = ""
        resetPinFailures()
    }

    companion object {
        const val DEFAULT_AI_MODEL = "claude-opus-5"
        /** -1 = verrouillage au lancement seulement (comportement historique). */
        const val DEFAULT_AUTO_LOCK_MINUTES = -1
        val DEFAULT_VOCAB = "CAC, commissaire aux comptes, commissariat aux comptes, exercice, normes, audit, bilan, expert-comptable, comptabilité, résultat, bilan comptable, contrôle légal, mission légale"

        /** Itérations PBKDF2 : coût ≈ quelques dizaines de ms sur un téléphone, 10 000 essais ne sont plus instantanés. */
        const val PIN_ITERATIONS = 120_000
        private const val PREFIXE_PBKDF2 = "pbkdf2"
        private const val TAILLE_SEL = 16
        private const val TAILLE_HASH = 32

        /** Délai imposé après [echecs] tentatives manquées consécutives. */
        fun delaiEchecsMs(echecs: Int): Long = when {
            echecs < 3 -> 0L
            echecs < 5 -> 5_000L
            echecs < 7 -> 30_000L
            echecs < 10 -> 120_000L
            else -> 600_000L
        }

        /** Dérivation lente et salée : « pbkdf2$itérations$sel(base64)$empreinte(base64) ». */
        fun hashPin(pin: String, iterations: Int = PIN_ITERATIONS): String {
            val sel = ByteArray(TAILLE_SEL).also { SecureRandom().nextBytes(it) }
            val empreinte = pbkdf2(pin, sel, iterations)
            return "$PREFIXE_PBKDF2\$$iterations\$${Base64.getEncoder().encodeToString(sel)}\$${Base64.getEncoder().encodeToString(empreinte)}"
        }

        /** Compare [pin] à un hash stocké (format PBKDF2 courant ou ancien SHA-256 non salé). */
        fun hashMatches(pin: String, stocke: String): Boolean {
            if (stocke.isEmpty()) return false
            if (!stocke.startsWith("$PREFIXE_PBKDF2$")) {
                // Ancien format : SHA-256 hexadécimal, accepté le temps de la migration
                return MessageDigest.isEqual(sha256Hex(pin).toByteArray(), stocke.toByteArray())
            }
            val morceaux = stocke.split('$')
            if (morceaux.size != 4) return false
            val iterations = morceaux[1].toIntOrNull() ?: return false
            if (iterations <= 0) return false
            val sel = runCatching { Base64.getDecoder().decode(morceaux[2]) }.getOrNull() ?: return false
            val attendu = runCatching { Base64.getDecoder().decode(morceaux[3]) }.getOrNull() ?: return false
            return MessageDigest.isEqual(pbkdf2(pin, sel, iterations), attendu)
        }

        private fun pbkdf2(pin: String, sel: ByteArray, iterations: Int): ByteArray {
            val spec = PBEKeySpec(pin.toCharArray(), sel, iterations, TAILLE_HASH * 8)
            return try {
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            } finally {
                spec.clearPassword()
            }
        }

        private fun sha256Hex(pin: String): String =
            MessageDigest.getInstance("SHA-256").digest(pin.toByteArray())
                .joinToString("") { "%02x".format(it) }
    }
}
