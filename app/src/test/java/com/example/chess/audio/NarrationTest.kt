package com.example.chess.audio

import com.example.chess.checkers.CheckersLessonCatalog
import com.example.chess.lessons.LessonCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NarrationTest {

    @Test
    fun voiceChoiceWantsABritishManThenTheNearestThing() {
        fun score(name: String, tag: String, onDevice: Boolean = true) = VoiceChoice.score(name, tag, onDevice)
        val britishMan = score("en-gb-x-rjs-local", "en-GB")
        val anotherBritishMan = score("en-gb-x-gbd-network", "en-GB", onDevice = false)
        val britishWoman = score("en-gb-x-gba-local", "en-GB")
        val americanMan = score("David", "en-US")
        val americanWoman = score("Microsoft Zira", "en-US")
        val plainBritish = score("English United Kingdom", "en-GB")
        val plainAmerican = score("English United States", "en-US")
        assertTrue(britishMan > plainBritish)
        assertTrue(anotherBritishMan > plainBritish)
        assertTrue("a voice on the device beats one on a server", britishMan > anotherBritishMan)
        assertTrue("no gender in the name beats a woman", plainBritish > britishWoman)
        assertTrue("an American man beats a British woman", americanMan > britishWoman)
        assertTrue(plainBritish > plainAmerican)
        assertTrue("a plain American voice is not worth switching to", plainAmerican <= 5)
        assertTrue(americanWoman < plainAmerican)
        assertTrue("'female' is not read as male", score("Google UK English Female", "en-GB") < plainBritish)
        assertTrue(score("Google UK English Male", "en-GB") > plainBritish)
        assertEquals(britishMan, score("en-gb-x-rjs-local", "en_GB"))
    }

    @Test
    fun picturesAndArrowsAreNotRead() {
        assertEquals("How about this: Knight to f3?", Narration.clean("💡 How about this: Knight to f3?"))
        assertEquals("You have a double jump! Can you find it?", Narration.clean("✨ You have a double jump! Can you find it?"))
        assertEquals("Next", Narration.clean("Next ➔"))
        assertEquals("Tip: Control the center!", Narration.clean("Tip: Control the center! ⭐"))
        assertEquals("Got it! 2 more stars to go.", Narration.clean("Got it! 2 more stars to go."))
    }

    @Test
    fun combinedEmojiVanishToo() {
        assertEquals("Coach tips", Narration.clean("🧑‍🏫 Coach tips"))
        assertEquals("Warning!", Narration.clean("⚠️ Warning!"))
        assertEquals("", Narration.clean("🎉"))
    }

    @Test
    fun wordsAndPunctuationAreKept() {
        val line = "Let's go! A Knight's jump looks like an \"L\" — 3 squares."
        assertEquals(line, Narration.clean(line))
        assertEquals("one two", Narration.clean("  one \n  two  "))
    }

    @Test
    fun everyLessonLineHasSomethingToSay() {
        val lines = ArrayList<String>()
        for (lesson in LessonCatalog.lessons) {
            lines += lesson.intro
            for (c in lesson.challenges) { lines += c.instruction; c.wrongText?.let { lines += it } }
        }
        for (lesson in CheckersLessonCatalog.lessons) {
            lines += lesson.intro
            for (c in lesson.challenges) { lines += c.instruction; c.wrongText?.let { lines += it } }
        }
        assertTrue(lines.size > 100)
        for (line in lines) {
            val spoken = Narration.clean(line)
            assertTrue("nothing left to say in: $line", spoken.isNotEmpty())
            assertFalse("symbols left in: $spoken", spoken.any { Character.getType(it) == Character.OTHER_SYMBOL.toInt() })
        }
    }
}
