package com.transcripto.stream.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class LiveTextMergeTest {

    @Test
    fun firstWindowFillsTheText() {
        assertEquals("Bonjour à tous", LiveTextMerge.merge("", "  Bonjour à tous  "))
        assertEquals("", LiveTextMerge.merge("", "   "))
    }

    @Test
    fun overlapIsRemovedExactlyOnce() {
        assertEquals(
            "Bonjour à tous mes amis",
            LiveTextMerge.merge("Bonjour à tous", "à tous mes amis"),
        )
        assertEquals(
            "nous validons le bilan est signé",
            LiveTextMerge.merge("nous validons le bilan", "le bilan est signé"),
        )
    }

    @Test
    fun repeatedWindowDoesNotDuplicateText() {
        val phrase = "nous validons le bilan annuel et les comptes de l'exercice"
        assertEquals(phrase, LiveTextMerge.merge(phrase, phrase))
        // Fenêtre plus courte entièrement contenue à la fin du texte validé
        assertEquals(phrase, LiveTextMerge.merge(phrase, "les comptes de l'exercice"))
    }

    @Test
    fun punctuationAndCaseChangesDoNotBreakTheOverlap() {
        // Whisper change la ponctuation et la casse d'une fenêtre à l'autre
        assertEquals(
            "Bonjour à tous mes amis.",
            LiveTextMerge.merge("Bonjour à tous", "À tous, mes amis."),
        )
        assertEquals(
            "Le total s'élève à 1 200 euros.",
            LiveTextMerge.merge("Le total s'élève à 1 200", "à 1 200 euros."),
        )
    }

    @Test
    fun markersStayInPlaceAndDoNotBlockOverlap() {
        assertEquals(
            "nous validons le bilan [⭐01:05] est signé",
            LiveTextMerge.merge("nous validons le bilan [⭐01:05]", "le bilan est signé"),
        )
        assertEquals(
            "décision prise [⭐00:10]",
            LiveTextMerge.merge("décision prise", "[⭐00:10]"),
        )
    }

    @Test
    fun noOverlapAppendsTheWholeWindow() {
        assertEquals(
            "Première phrase. Deuxième phrase.",
            LiveTextMerge.merge("Première phrase.", "Deuxième phrase."),
        )
    }
}
