package com.transcripto.stream

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Journal local des plantages : sans boutique d'applications, c'est le seul
 * moyen de retrouver la cause exacte d'un incident. Chaque entrée = date,
 * version, thread, trace (tronquée). Consultable, partageable et effaçable
 * depuis Réglages → À propos. Aucune donnée n'est envoyée nulle part.
 */
object CrashLog {

    const val FILE = "crash.log"
    /** Taille maximale du journal, en caractères (≈ 200 à 400 Ko sur disque). */
    private const val MAX_CHARS = 200_000
    /** Tête de trace conservée intégralement ; au-delà, seules les lignes « Caused by » (la cause racine). */
    private const val HEAD_LINES = 30
    private const val SEPARATOR = "=== "

    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                append(app, thread, throwable)
            } catch (_: Throwable) {
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    @Synchronized
    private fun append(context: Context, thread: Thread, t: Throwable) {
        val trace = traceOf(t)
        val entry = buildString {
            append(SEPARATOR).append(stamp()).append(" · v").append(version(context))
                .append(" · Android ").append(android.os.Build.VERSION.RELEASE)
                .append(" · ").append(android.os.Build.MANUFACTURER).append(' ').append(android.os.Build.MODEL)
                .append(" · thread ").append(thread.name).append('\n')
            append(trace).append("\n\n")
        }
        writeEntry(context, entry)
    }

    /**
     * Note un incident **non fatal** (erreur de transcription, d'écriture, moteur
     * arrêté…) dans le même journal : c'est le seul moyen de diagnostiquer après
     * coup un flux qui s'est tu sans planter l'application.
     */
    @Synchronized
    fun note(context: Context, tag: String, message: String, throwable: Throwable? = null) {
        try {
            val entry = buildString {
                append(SEPARATOR).append(stamp()).append(" · v").append(version(context))
                    .append(" · Android ").append(android.os.Build.VERSION.RELEASE)
                    .append(" · ").append(tag).append('\n')
                append(message).append('\n')
                if (throwable != null) append(traceOf(throwable)).append('\n')
                append('\n')
            }
            writeEntry(context, entry)
        } catch (_: Throwable) {
            // Le journal ne doit jamais faire échouer l'appelant
        }
    }

    private fun stamp(): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.FRANCE).format(Date())

    private fun version(context: Context): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
    } catch (e: Exception) {
        "?"
    }

    /** Tête de trace + causes racines : les lignes intermédiaires sont sans valeur ici. */
    private fun traceOf(t: Throwable): String {
        val lines = StringWriter().also { t.printStackTrace(PrintWriter(it)) }.toString().lines()
        return (lines.take(HEAD_LINES) + lines.drop(HEAD_LINES).filter { it.startsWith("Caused by") })
            .joinToString("\n")
    }

    private fun writeEntry(context: Context, entry: String) {
        val f = File(context.filesDir, FILE)
        val existing = if (f.exists()) f.readText() else ""
        f.writeText((entry + existing).take(MAX_CHARS))
    }

    fun read(context: Context): String = try {
        val f = File(context.filesDir, FILE)
        if (f.exists()) f.readText() else ""
    } catch (e: Exception) {
        ""
    }

    fun count(context: Context): Int = read(context).lines().count { it.startsWith(SEPARATOR) }

    /** Fichier du journal (partage via FileProvider) ou null s'il n'existe pas. */
    fun file(context: Context): File? = File(context.filesDir, FILE).takeIf { it.exists() && it.length() > 0 }

    fun clear(context: Context) {
        try {
            File(context.filesDir, FILE).delete()
        } catch (_: Exception) {
        }
    }
}
