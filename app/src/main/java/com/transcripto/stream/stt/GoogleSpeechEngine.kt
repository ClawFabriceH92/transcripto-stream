package com.transcripto.stream.stt

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log

/**
 * Moteur de reconnaissance vocale système (Google / Samsung…) — la même qualité
 * que Gboard / l'assistant Android.
 *
 * ⚠️ Confidentialité : par défaut l'audio est envoyé au service de reconnaissance
 * du fournisseur (cloud Google). Hors-ligne possible si le pack de langue est
 * téléchargé dans les réglages du téléphone.
 *
 * Le moteur relance automatiquement une session à chaque résultat final → flux continu.
 * Les erreurs transitoires sont réessayées avec un court délai : une relance immédiate
 * en boucle chaude saturait le service et pouvait arrêter la session sans prévenir.
 */
class GoogleSpeechEngine(
    private val context: Context,
    private val onPartial: (String) -> Unit,
    private val onFinal: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val language: String = "fr",
    private val hints: List<String> = emptyList(),
) {

    companion object {
        private const val TAG = "GoogleSpeech"
        private const val MAX_RESTARTS_ON_BUSY = 5
        /** Erreurs consécutives (moteur occupé, client, serveur) avant d'abandonner. */
        private const val MAX_CONSECUTIVE_ERRORS = 4
        private const val RETRY_DELAY_MS = 400L
        private const val SILENCE_RETRY_DELAY_MS = 250L
    }

    private val handler = Handler(Looper.getMainLooper())

    private var recognizer: SpeechRecognizer? = null
    @Volatile private var running = false
    private var busyRestarts = 0
    private var consecutiveErrors = 0

    /** Relance différée (jamais depuis le callback d'erreur directement). */
    private val restart = Runnable {
        if (running) startListening()
    }

    fun start(): Boolean {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Reconnaissance vocale indisponible sur cet appareil")
            return false
        }
        try {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        } catch (e: Exception) {
            onError("Impossible de créer le moteur de reconnaissance")
            return false
        }
        recognizer?.setRecognitionListener(listener)
        running = true
        busyRestarts = 0
        consecutiveErrors = 0
        startListening()
        return true
    }

    fun stop() {
        running = false
        handler.removeCallbacks(restart)
        try {
            recognizer?.stopListening()
            recognizer?.destroy()
        } catch (_: Exception) {}
        recognizer = null
    }

    /** Met en pause : arrête l'écoute en cours (le texte déjà validé reste). */
    fun pause() {
        running = false
        handler.removeCallbacks(restart)
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {}
    }

    /** Reprend l'écoute après une pause. */
    fun resume() {
        if (recognizer == null) return
        running = true
        busyRestarts = 0
        consecutiveErrors = 0
        startListening()
    }

    private fun startListening() {
        if (!running) return
        handler.removeCallbacks(restart)
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                when (language) {
                    "en" -> putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                    "fr" -> putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
                    else -> {} // "auto" : on laisse le moteur détecter
                }
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                if (hints.isNotEmpty() && android.os.Build.VERSION.SDK_INT >= 31) {
                    putExtra(RecognizerIntent.EXTRA_BIASING_STRINGS, ArrayList(hints))
                }
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            }
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "startListening: ${e.message}")
            onError("Erreur de démarrage de la reconnaissance")
            running = false
        }
    }

    /** Relance différée tant que la session tourne ; abandonne et prévient après trop d'échecs. */
    private fun retry(error: Int, delayMs: Long = RETRY_DELAY_MS, counts: Boolean = true) {
        if (!running) return
        if (counts) {
            if (consecutiveErrors >= MAX_CONSECUTIVE_ERRORS) {
                running = false
                handler.removeCallbacks(restart)
                onError("La reconnaissance s'est arrêtée (code $error)")
                return
            }
            consecutiveErrors++
        }
        handler.removeCallbacks(restart)
        handler.postDelayed(restart, delayMs)
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            // Session réellement démarrée : les échecs précédents ne comptent plus
            consecutiveErrors = 0
            busyRestarts = 0
        }
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}

        override fun onPartialResults(partialResults: Bundle?) {
            val text = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?: ""
            if (running) onPartial(text)
        }

        override fun onResults(results: Bundle?) {
            val text = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?: ""
            if (text.isNotBlank()) {
                onFinal(text)
                consecutiveErrors = 0
                busyRestarts = 0
            }
            if (running) startListening() // flux continu
        }

        override fun onError(error: Int) {
            if (!running) return // arrêt ou pause demandés : l'erreur est la conséquence
            when (error) {
                // Silence : on relance sans compter comme un échec (jamais de boucle chaude)
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                -> retry(error, SILENCE_RETRY_DELAY_MS, counts = false)

                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    if (busyRestarts < MAX_RESTARTS_ON_BUSY) {
                        busyRestarts++
                        retry(error, RETRY_DELAY_MS)
                    } else {
                        running = false
                        handler.removeCallbacks(restart)
                        onError("Moteur de reconnaissance occupé — relance l'enregistrement")
                    }
                }

                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    running = false
                    handler.removeCallbacks(restart)
                    onError("Permission micro manquante")
                }

                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                -> {
                    running = false
                    handler.removeCallbacks(restart)
                    onError("Réseau requis (ou pack de langue hors-ligne non téléchargé)")
                }

                else -> retry(error)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }
}
