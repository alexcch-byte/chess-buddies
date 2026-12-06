package com.example.chess.go

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The words two players sharing one Go screen hear. They match what the browser says (web-tests/go-match.test.mjs). */
class GoFriendTest {
    private fun at(name: String) = GoPosition.pointIndex(5, name)

    private fun start(mode: GoMode, target: Int = 3) = GoGame.start(GoSetup(5, mode, target))

    private fun play(g: GoGame, vararg names: String): GoGame {
        var game = g
        for (n in names) game = game.play(at(n)) ?: throw AssertionError("$n should be legal")
        return game
    }

    @Test
    fun theGreetingSaysBlackGoesFirstAndWhatWins() {
        assertTrue(GoFriend.greeting(GoOptions(5, GoMode.FULL)).startsWith("Black moves first."))
        assertTrue(GoFriend.greeting(GoOptions(5, GoMode.FULL)).contains("tap Pass"))
        assertTrue(GoFriend.greeting(GoOptions(5, GoMode.CAPTURE, 1)).contains("first to capture a stone wins"))
        assertTrue(GoFriend.greeting(GoOptions(5, GoMode.CAPTURE, 3)).contains("first to capture 3 stones wins"))
    }

    @Test
    fun theCoachSaysWhoseTurnItIsAndTakesNoSides() {
        val g = play(start(GoMode.FULL), "c3")
        val say = GoFriend.coach(g, Stone.BLACK, 0, passed = false, tips = false)
        assertEquals("White's turn!", say.text)
        assertEquals(GoSay.Feel.NORMAL, say.feel)
        assertEquals("Black's turn!", GoFriend.coach(play(g, "b2"), Stone.WHITE, 0, passed = false, tips = false).text)
    }

    @Test
    fun aCaptureAndAPassAreAnnounced() {
        val g = play(start(GoMode.FULL), "c2", "c3", "b3", "a1", "d3", "e1", "c4")
        val took = GoFriend.coach(g, Stone.BLACK, 1, passed = false, tips = true)
        assertEquals("Black captured 1 stone! White's turn.", took.text)
        assertEquals(GoSay.Feel.WARNING, took.feel)
        val passed = g.pass()!!
        assertEquals(
            "White passed. Black, if you pass too, the game ends and we count the points.",
            GoFriend.coach(passed, Stone.WHITE, 0, passed = true, tips = true).text,
        )
    }

    @Test
    fun theSideToMoveIsWarnedAboutItsOwnStonesInAtari() {
        val g = play(start(GoMode.FULL), "c3", "b1", "a1") // Black's a1 has one liberty, a2
        val cheer = GoFriend.coach(g, Stone.BLACK, 0, passed = false, tips = true)
        assertEquals("✨ Black's stones on a1 are in atari. White, can you capture them?", cheer.text)
        assertEquals(GoSay.Feel.CHEER, cheer.feel)
        assertEquals("tips off: no warnings", "White's turn!", GoFriend.coach(g, Stone.BLACK, 0, passed = false, tips = false).text)
        val warn = GoFriend.coach(play(g, "e5"), Stone.WHITE, 0, passed = false, tips = true)
        assertEquals("Careful, Black! Your stones on a1 are in atari. Save them, or they will be captured!", warn.text)
        assertEquals(GoSay.Feel.WARNING, warn.feel)
    }

    @Test
    fun captureGoNamesTheWinnerByColour() {
        val black = play(start(GoMode.CAPTURE, 1), "c2", "c3", "b3", "a1", "d3", "e1", "c4")
        val o = black.outcome!!
        assertEquals("Black wins!", GoFriend.headline(o))
        assertEquals("Black was the first to capture a stone. Well done!", GoFriend.explanation(o, 1))

        val white = play(start(GoMode.CAPTURE, 3), "a1", "b1", "e5", "a2") // White takes a1
        assertNull("one stone isn't enough for three", white.outcome)
        val w = play(start(GoMode.CAPTURE, 1), "a1", "b1", "e5", "a2").outcome!!
        assertEquals("White wins!", GoFriend.headline(w))
        assertEquals("White was the first to capture a stone. Well done!", GoFriend.explanation(w, 1))
        assertTrue(GoFriend.explanation(GoOutcome(true, GoEndReason.CAPTURES), 3).startsWith("Black was the first to capture 3 stones."))
    }

    @Test
    fun aCountedGameExplainsBothSidesPoints() {
        val g = play(start(GoMode.FULL), "c2", "c3", "b3", "a1", "d3", "e1", "c4").pass()!!.pass()!!
        val o = g.outcome
        assertNotNull(o)
        assertEquals("Black wins!", GoFriend.headline(o!!))
        val text = GoFriend.explanation(o, 3)
        assertTrue(text, Regex("""^Black had \d+(\.5)? points\. White had \d+(\.5)? \(\d+ plus 0\.5 for going second\)\. Black wins by \d+(\.5)?!""").containsMatchIn(text))
        assertTrue(text, text.contains("faded"))
    }

    @Test
    fun aGameNobodyCanFinishIsADraw() {
        val o = GoOutcome(null, GoEndReason.STUCK)
        assertEquals("It's a draw!", GoFriend.headline(o))
        assertEquals("Nobody could play any more, so nobody wins.", GoFriend.explanation(o, 3))
    }

    @Test
    fun colourNamesAreBlackAndWhite() {
        assertEquals("Black", GoFriend.sideName(Stone.BLACK))
        assertEquals("White", GoFriend.sideName(Stone.WHITE))
    }
}
