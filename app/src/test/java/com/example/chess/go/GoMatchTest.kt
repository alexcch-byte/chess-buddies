package com.example.chess.go

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Go matches: the fast board, scoring, the game record and the animals who play. A port of web-tests/go-match.test.mjs.
 * The expected numbers in some tests were produced by the web page's engine, so the two agree move for move.
 */
class GoMatchTest {

    private fun at(size: Int, name: String) = GoPosition.pointIndex(size, name)

    @Test
    fun theRandomNumbersAreTheSameAsTheWebPages() {
        val a = GoRng(1)
        val first = List(4) { a.next() }
        listOf(0.6270739405881613, 0.002735721180215478, 0.5274470399599522, 0.9810509674716741).forEachIndexed { i, v ->
            assertEquals(v, first[i], 1e-12)
        }
        val b = GoRng(42)
        val second = List(4) { b.next() }
        listOf(0.6011037519201636, 0.44829055899754167, 0.8524657934904099, 0.6697340414393693).forEachIndexed { i, v ->
            assertEquals(v, second[i], 1e-12)
        }
    }

    @Test
    fun theFastBoardPlaysExactlyLikeTheReferenceRules() {
        val rng = GoRng(42)
        for (game in 0 until 25) {
            val size = listOf(5, 7, 9)[game % 3]
            var pos = GoPosition.empty(size)
            val fast = FastBoard(size).load(pos)
            var color = Stone.BLACK
            for (move in 0 until size * size * 2) {
                val i = rng.nextInt(size * size)
                val slow = pos.withToPlay(color).play(i)
                val quick = fast.play(i, color)
                assertEquals("game $game move $move: point $i", slow.ok, quick >= 0)
                if (!slow.ok) continue
                assertEquals(slow.captured.size, quick)
                pos = slow.position!!
                color = Stone.other(color)
                for (p in 0 until size * size) assertEquals("game $game move $move point $p", pos[p], fast.b[p])
                assertEquals("the ko point", pos.ko, fast.ko)
            }
        }
    }

    @Test
    fun areaScoringCountsStonesAndTheEmptySpaceOnlyOneSideTouches() {
        val f = FastBoard(5).load(GoPosition.parse(listOf("..XO.", "..XO.", "..XO.", "..XO.", "..XO.")))
        val a = f.areaSplit()
        assertEquals(15, a.black)
        assertEquals(10, a.white)
        assertEquals(5, f.areaScore())
        assertEquals(0, FastBoard(5).areaScore())
    }

    @Test
    fun aPlayoutEndsAndKeepsItsOwnEyes() {
        val rng = GoRng(5)
        val f = FastBoard(7)
        repeat(50) { f.copyFrom(FastBoard(7)); f.playout(Stone.BLACK, rng) }
        val eyes = FastBoard(5).load(GoPosition.parse(listOf("X.X..", "XXX..", ".....", ".....", ".....")))
        assertTrue(eyes.isOwnEye(at(5, "b1"), Stone.BLACK))
        assertFalse(eyes.isOwnEye(at(5, "b1"), Stone.WHITE))
    }

    @Test
    fun deadStonesAreTakenOffBeforeCounting() {
        val ring = GoPosition.parse(listOf(".....", ".XXX.", ".XOX.", ".X.X.", ".XXX."))
        for (seed in 1..5) {
            val s = scoreGame(ring, GoRng(seed), 200)
            assertEquals("seed $seed: the stone in the ring is dead", listOf(at(5, "c3")), s.dead)
            assertEquals(25, s.black)
            assertEquals(0, s.white)
        }
        val fromWeb = scoreGame(ring, GoRng(5), 200)
        assertArrayEquals(IntArray(25) { Stone.BLACK }, fromWeb.owner)
        // Where the web page gets "black 5, white 11, nothing dead" for this wall and this seed, so does the app.
        val wall = GoPosition.parse(listOf("..XO.", ".OXO.", "..XO.", "..XO.", "..XO."))
        val s = scoreGame(wall, GoRng(2), 200)
        assertEquals(5, s.black)
        assertEquals(11, s.white)
        assertTrue(s.dead.isEmpty())
        val safe = scoreGame(GoPosition.parse(listOf("..XO.", "..XO.", "..XO.", "..XO.", "..XO.")), GoRng(3), 100)
        assertTrue(safe.dead.isEmpty())
        assertEquals(5, safe.black - safe.white)
        val two = scoreGame(
            GoPosition.parse(listOf("X.XXXXX.X", "XXXXXXXXX", ".........", ".........", ".........", ".........", ".........", "OOOOOOOOO", "O.OOOOO.O")),
            GoRng(5), 100,
        )
        assertTrue(two.dead.isEmpty())
        assertTrue(two.black >= 18 && two.white >= 18)
        assertTrue(komiFor(5) < komiFor(7) && komiFor(7) < komiFor(9))
    }

    @Test
    fun aGameOfCaptureGoEndsWithTheFirstCapture() {
        var g = GoGame.start(GoOptions(5, GoMode.CAPTURE, 1))
        assertNull(g.outcome)
        for (n in listOf("c2", "c3", "b3", "a1", "d3", "e1")) g = g.play(at(5, n))!!
        assertNull(g.outcome)
        g = g.play(at(5, "c4"))!!
        assertEquals(1, g.capturedByBlack)
        assertEquals(true, g.outcome!!.blackWins)
        assertEquals(GoEndReason.CAPTURES, g.outcome!!.reason)
        assertNull("nothing can be played after the end", g.play(at(5, "e5")))
        assertNull(g.undo(1).outcome)
    }

    @Test
    fun aFullGameEndsWhenBothPassAndIsCounted() {
        var g = GoGame.start(GoOptions(5, GoMode.FULL, komi = 0.5))
        for (n in listOf("c2", "c4", "b3", "d4", "d3", "b4")) g = g.play(at(5, n))!!
        assertEquals(0, g.passes)
        g = g.pass()!!
        assertEquals(1, g.passes)
        assertNull(g.outcome)
        g = g.pass()!!
        assertEquals(2, g.passes)
        val o = g.outcome!!
        assertEquals(GoEndReason.SCORE, o.reason)
        assertTrue(o.black + o.white <= 25)
        assertNull(g.pass())
        assertNull(g.undo(2).outcome)
        assertEquals(0, g.undo(99).moves.size)
        assertEquals(5.5, GoGame.start(GoSetup(9)).options.komi, 0.0)
    }

    @Test
    fun theAnimalsPlayCaptureGoOrAFullGameByLevel() {
        assertEquals(GoSetup(7, GoMode.CAPTURE, 1), GoBots.setupFor(1, 7))
        assertEquals(GoSetup(5, GoMode.CAPTURE, 3), GoBots.setupFor(2, 5))
        for (level in 3..5) assertEquals(GoMode.FULL, GoBots.setupFor(level, 9).mode)
    }

    @Test
    fun aGameSetupSurvivesBeingSentToAFriend() {
        assertEquals("go:7:full", GoSetup(7, GoMode.FULL).toKind())
        assertEquals("go:5:capture:3", GoSetup(5, GoMode.CAPTURE, 3).toKind())
        assertEquals(GoSetup(9, GoMode.FULL, 3), GoSetup.parse("go:9:full"))
        assertEquals(GoSetup(5, GoMode.CAPTURE, 1), GoSetup.parse("go:5:capture:1"))
        assertEquals(GoSetup(7, GoMode.FULL, 3), GoSetup.parse("go:42:nonsense:x"))
        assertNull(GoSetup.parse("chess"))
        assertNull(GoSetup.parse(null))
    }

    @Test
    fun everyAnimalPlaysOnlyLegalMovesAndTakesAStoneWhenItCan() = runBlocking {
        var game = GoGame.start(GoOptions(5, GoMode.FULL))
        for (n in listOf("c2", "c3", "b3", "a1", "c4", "e1")) game = game.play(at(5, n))!!
        // Black: c2 b3 c4; White: c3 a1 e1. d3 captures c3.
        for (level in 2..5) {
            val move = GoBots.chooseMove(game, level, GoRng(9), clock = fastClock())
            assertEquals("level $level should capture", at(5, "d3"), move)
        }
        for (level in 1..5) {
            val move = GoBots.chooseMove(game, level, GoRng(level), clock = fastClock())
            assertTrue("level $level played something illegal", move == GO_PASS || game.position.play(move).ok)
        }
    }

    @Test
    fun theAnimalsSaveAStoneInAtari() = runBlocking {
        var game = GoGame.start(GoOptions(5, GoMode.FULL))
        for (n in listOf("b3", "c3", "c2", "e5", "d3")) game = game.play(at(5, n))!!
        // White (to move) has a stone on c3 with one liberty, at c4.
        assertEquals(listOf(at(5, "c3")), game.position.stonesInAtari(Stone.WHITE))
        val move = GoBots.chooseMove(game, 3, GoRng(1))
        val after = game.position.play(move).position!!
        assertTrue("Felix saved the stone", after.group(at(5, "c3"))!!.liberties.size >= 2)
    }

    @Test
    fun theAnimalsPassWhenTheOtherSidePasses() = runBlocking {
        var game = GoGame.start(GoOptions(5, GoMode.FULL))
        for (n in listOf("c3", "c2", "b3", "b2")) game = game.play(at(5, n))!!
        game = game.pass()!!
        for (level in 1..3) assertEquals("level $level", GO_PASS, GoBots.chooseMove(game, level, GoRng(2)))
    }

    @Test
    fun aThinkingAnimalFindsAMoveWithinItsTime() = runBlocking {
        val started = System.currentTimeMillis()
        val game = GoGame.start(GoOptions(5, GoMode.FULL))
        val move = GoBots.chooseMove(game, 5, GoRng(4))
        assertTrue("Drake answers within a few seconds on a small board", System.currentTimeMillis() - started < 6000)
        assertTrue(move in 0 until 25)
    }

    /** A clock that runs out of time at once, so a thinking animal plays one imaginary game and answers. */
    private fun fastClock(): () -> Long {
        var t = 0L
        return { t += 100_000; t }
    }

    private fun playGame(blackLevel: Int, whiteLevel: Int, seed: Int, options: GoOptions): Pair<List<Int>, GoOutcome> = runBlocking {
        val rng = GoRng(seed)
        var game = GoGame.start(options)
        val moves = ArrayList<Int>()
        while (game.outcome == null && moves.size < 400) {
            val level = if (game.toPlay == Stone.BLACK) blackLevel else whiteLevel
            val mv = GoBots.chooseMove(game, level, rng, clock = fastClock())
            moves.add(mv)
            game = (if (mv == GO_PASS) game.pass() else game.play(mv)) ?: throw AssertionError("an animal played an illegal move: $mv")
        }
        moves to game.outcome!!
    }

    @Test
    fun wholeGamesPlayOutMoveForMoveLikeTheWebPage() {
        val (m1, o1) = playGame(1, 3, 5, GoOptions(7, GoMode.CAPTURE, 3))
        assertEquals(listOf(33, 39, 10, 30, 3, 28, 35, 36, 45, 42, 37, 38, 26, 44, 17, 46), m1)
        assertEquals(false, o1.blackWins)
        assertEquals(GoEndReason.CAPTURES, o1.reason)

        val (m2, o2) = playGame(3, 2, 9, GoOptions(5, GoMode.FULL, komi = 0.5))
        assertEquals(
            listOf(6, 21, 2, 20, 16, 17, 15, 4, 22, 14, 12, 18, 3, 13, 9, 10, 11, 24, 5, 23, 21, 8, 4, 0, 1, 7, 19, 13, 7, 23, 24, 18, 14, 8, 17, 13, 18, -1, -1),
            m2,
        )
        assertEquals(true, o2.blackWins)
        assertEquals(GoEndReason.SCORE, o2.reason)
        assertEquals(25, o2.black)
        assertEquals(0, o2.white)
        assertEquals(listOf(13), o2.dead)

        val (m3, o3) = playGame(2, 1, 21, GoOptions(5, GoMode.CAPTURE, 1))
        assertEquals(listOf(10, 11, 6, 9, 14, 22, 21, 7, 13, 19, 2, 5, 0), m3)
        assertEquals(true, o3.blackWins)
    }

    @Test
    fun felixBeatsBubblesAtCaptureGo() {
        var wins = 0
        for (seed in 1..6) {
            val felixBlack = seed % 2 == 1
            val (_, o) = playGame(if (felixBlack) 3 else 1, if (felixBlack) 1 else 3, seed, GoOptions(7, GoMode.CAPTURE, 3))
            if (o.blackWins == felixBlack) wins++
        }
        assertTrue("Felix won $wins of 6", wins >= 5)
    }

    @Test
    fun aThinkingAnimalPlaysAWholeSmallGame() {
        val (moves, o) = playGame(4, 3, 11, GoOptions(5, GoMode.FULL, komi = 0.5))
        assertEquals(GoEndReason.SCORE, o.reason)
        assertTrue(o.black + o.white <= 25)
        assertNotNull(moves.lastOrNull())
    }
}
