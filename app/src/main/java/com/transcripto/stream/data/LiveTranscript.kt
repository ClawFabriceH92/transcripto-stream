package com.transcripto.stream.data

import com.transcripto.stream.export.TranscriptExporter
import java.io.File
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Session laissée « en cours » par une mort du process : fichier texte de travail
 * et/ou WAV, avec l'instant de début déduit du nom `rec_<yyyyMMdd_HHmmss>`.
 */
data class InterruptedRecording(
    val textFile: File?,
    val audioFile: File?,
    val startedAtMs: Long,
    val text: String,
) {
    /** Caractères déjà conservés (aperçu et message de récupération). */
    val chars: Int get() = text.length
}

/**
 * Transcription conservée pendant l'enregistrement : en-tête « en cours », nommage,
 * décision de sauvegarde et repérage des sessions interrompues.
 *
 * Logique pure (aucune E/S) : testable en JVM. L'écriture passe par
 * [RecordingRepository.writeLiveTranscript] → [TextVault] (chiffrement au repos).
 *
 * Le marqueur `En cours : oui` vit dans l'en-tête, avant `----` : les lecteurs
 * existants ([RecordingRepository.bodyOf], `TranscriptExporter.parseDurationMs`)
 * l'ignorent, donc un fichier de travail reste lisible par l'ancienne version.
 */
object LiveTranscript {

    /** Ligne d'en-tête reconnue par [isInProgress]. */
    const val IN_PROGRESS_FIELD = "En cours : oui"

    /** Séparateur en-tête / texte, identique aux `.txt` définitifs. */
    const val HEADER_END = "----\n"

    /** Préfixe des fichiers de travail (`rec_<horodatage>`), jamais un nom définitif. */
    const val WORKING_PREFIX = "rec_"

    /** Cadence de sauvegarde : au pire quelques secondes de texte perdues. */
    const val SAVE_INTERVAL_MS = 7_000L

    /** Premier instantané plus tôt : une fermeture brutale ne doit pas coûter 7 s de texte. */
    const val FIRST_SAVE_MS = 2_000L

    private const val DATE_PATTERN = "yyyy-MM-dd HH:mm"
    private const val WORKING_PATTERN = "yyyyMMdd_HHmmss"
    private const val DEFAULT_PATTERN = "yyyyMMdd_HHmm"

    private fun format(pattern: String): SimpleDateFormat = SimpleDateFormat(pattern, Locale.US)

    /**
     * Nom par défaut d'un enregistrement : date, heure de début et heure de fin
     * (`20260809_1435-1530`) — la même convention qu'avant la sauvegarde live.
     */
    fun defaultBase(startedAtMs: Long, endedAtMs: Long): String {
        val f = format(DEFAULT_PATTERN)
        return "${f.format(Date(startedAtMs))}-${f.format(Date(endedAtMs))}"
    }

    /**
     * Instant de début lu dans un nom de travail (`rec_20260914_143210.wav` ou `.txt`),
     * ou null si le nom ne suit pas la convention. L'analyse est stricte (pas de
     * `SimpleDateFormat` tolérant) pour ne pas inventer une date sur un nom libre.
     */
    fun startedAtFromWorkingName(name: String): Long? {
        val base = RecordingNames.baseName(name)
        if (!base.startsWith(WORKING_PREFIX)) return null
        val stamp = base.removePrefix(WORKING_PREFIX)
        if (stamp.length != WORKING_PATTERN.length) return null
        val f = format(WORKING_PATTERN)
        val pos = ParsePosition(0)
        val date = f.parse(stamp, pos) ?: return null
        return if (pos.index == stamp.length) date.time else null
    }

    /**
     * En-tête d'un `.txt`. [inProgress] ajoute `En cours : oui` (session vivante) ;
     * [encrypted] et [sha256] sont ceux des enregistrements définitifs.
     */
    fun header(
        startedAtMs: Long,
        durationMs: Long,
        sha256: String? = null,
        encrypted: Boolean = false,
        inProgress: Boolean = false,
    ): String = buildString {
        append("Transcripto Stream\n")
        append("Date : ").append(format(DATE_PATTERN).format(Date(startedAtMs))).append('\n')
        append("Durée : ").append(TranscriptExporter.formatHms(durationMs)).append('\n')
        if (inProgress) append(IN_PROGRESS_FIELD).append('\n')
        if (encrypted) append("Chiffré : oui\n")
        if (sha256 != null) append("SHA-256 (PCM) : ").append(sha256).append('\n')
        append(HEADER_END)
    }

    /** Document complet (en-tête + ligne vide + texte), au format des `.txt` existants. */
    fun document(
        text: String,
        startedAtMs: Long,
        durationMs: Long,
        sha256: String? = null,
        encrypted: Boolean = false,
        inProgress: Boolean = false,
    ): String = header(startedAtMs, durationMs, sha256, encrypted, inProgress) + "\n" + text

    /** Le fichier porte-t-il le marqueur de session en cours ? (en-tête seul examiné) */
    fun isInProgress(content: String): Boolean {
        val end = content.indexOf(HEADER_END)
        if (end < 0) return false
        return content.substring(0, end).lineSequence()
            .any { it.trim().equals(IN_PROGRESS_FIELD, ignoreCase = true) }
    }

    /**
     * Faut-il écrire un nouvel instantané ? On ne réécrit pas un texte identique
     * (la cadence est portée par la boucle) et on ignore un texte vide : un fichier
     * de travail sans parole ne doit pas apparaître.
     */
    fun shouldSave(previous: String?, current: String): Boolean {
        if (current.isBlank()) return false
        return previous == null || current.trim() != previous.trim()
    }

    /**
     * Aperçu d'une session interrompue : texte après l'en-tête, espaces compactés,
     * tronqué pour un message d'interface.
     */
    fun preview(text: String, limit: Int = 160): String {
        val clean = text.replace(Regex("\\s+"), " ").trim()
        return if (clean.length <= limit) clean else clean.take(limit).trimEnd() + "…"
    }
}
