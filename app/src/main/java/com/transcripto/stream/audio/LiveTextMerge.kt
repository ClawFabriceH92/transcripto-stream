package com.transcripto.stream.audio

/**
 * Fusion du texte validé avec la dernière fenêtre transcrite.
 *
 * Whisper produit chaque fenêtre indépendamment : les 1 000 ms de chevauchement
 * reviennent dans le texte, avec une ponctuation et une casse parfois différentes
 * (« Bonjour à tous » / « bonjour à tous, »). Comparer les caractères à l'identique
 * dupliquait alors la fin de phrase ; on compare donc des mots normalisés
 * (casse et ponctuation ignorées) et on ne conserve que l'audio neuf.
 *
 * Les marqueurs `[⭐ mm:ss]` ne viennent pas du moteur : ils ne participent pas au
 * recoupement, sinon le suffixe ne correspondrait plus et le texte se dupliquerait.
 */
object LiveTextMerge {

    /** Nombre maximal de mots comparés en suffixe (une seconde de parole ≈ 2-4 mots). */
    private const val MAX_OVERLAP_WORDS = 12

    private val EDGE_PUNCTUATION = charArrayOf(
        ',', '.', ';', ':', '!', '?', '…', '«', '»', '"', '\'', '(', ')', '[', ']', '—', '–',
    )

    /** Texte fusionné : [existing] suivi de la partie neuve de [incoming]. */
    fun merge(existing: String, incoming: String): String {
        val base = existing.trim()
        val window = incoming.trim()
        if (window.isEmpty()) return base
        if (base.isEmpty()) return window

        val baseWords = base.split(' ').filter { it.isNotBlank() && !it.contains('⭐') }
        val windowWords = window.split(' ').filter { it.isNotBlank() }
        if (baseWords.isEmpty() || windowWords.isEmpty()) return "$base $window".trim()

        // Fenêtre entièrement déjà présente (le moteur a réémis tout le contexte)
        if (windowWords.size <= baseWords.size &&
            normalise(baseWords.takeLast(windowWords.size)) == normalise(windowWords)
        ) {
            return base
        }

        val max = minOf(baseWords.size, windowWords.size, MAX_OVERLAP_WORDS)
        for (n in max downTo 1) {
            val suffix = baseWords.takeLast(n)
            val prefix = windowWords.take(n)
            val key = normalise(suffix)
            if (key.isNotEmpty() && key == normalise(prefix)) {
                val extra = windowWords.drop(n).joinToString(" ")
                return if (extra.isEmpty()) base else "$base $extra"
            }
        }
        return "$base $window"
    }

    private fun normalise(words: List<String>): String =
        words.joinToString(" ") { normaliseWord(it) }.trim()

    private fun normaliseWord(word: String): String =
        word.lowercase().trim(*EDGE_PUNCTUATION)
}
