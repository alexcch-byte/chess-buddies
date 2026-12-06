package com.example.chess.go

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** The rules of Go: liberties, captures, suicide, ko, territory and eyes. A port of web-tests/go.test.mjs. */
class GoTest {

    private fun at(pos: GoPosition, name: String) = GoPosition.pointIndex(pos.size, name)

    @Test
    fun aPictureOfTheBoardTurnsIntoStonesAndBackAgain() {
        val rows = listOf("..X..", ".XO..", "..X..", ".....", ".....")
        val pos = GoPosition.parse(rows)
        assertEquals(5, pos.size)
        assertEquals(Stone.BLACK, pos[at(pos, "c1")])
        assertEquals(Stone.WHITE, pos[at(pos, "c2")])
        assertEquals(Stone.EMPTY, pos[at(pos, "a1")])
        assertEquals(rows.joinToString("\n"), pos.toText())
        assertEquals(3, GoPosition.parse(listOf(". . X", ". O .", "X . .")).size)
        try {
            GoPosition.parse(listOf("..", "."))
            fail("a short row should be refused")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("Row 1"))
        }
        assertEquals("c2", GoPosition.pointName(5, 7))
    }

    @Test
    fun libertiesAreTheEmptyPointsStraightUpDownLeftAndRight() {
        val pos = GoPosition.parse(listOf("X....", ".....", "..X..", ".....", "....X"))
        assertEquals(4, pos.group(at(pos, "c3"))!!.liberties.size)
        assertEquals(2, pos.group(at(pos, "a1"))!!.liberties.size)
        val edge = GoPosition.parse(listOf(".....", ".....", "X....", ".....", "....."))
        assertEquals(3, edge.group(at(edge, "a3"))!!.liberties.size)
        assertNull(pos.group(at(pos, "b1")))
    }

    @Test
    fun stonesThatTouchShareLibertiesButDiagonalsAreNotConnected() {
        val pair = GoPosition.parse(listOf(".....", ".....", ".XX..", ".....", "....."))
        val g = pair.group(at(pair, "b3"))!!
        assertEquals(2, g.stones.size)
        assertEquals(6, g.liberties.size)
        val diagonal = GoPosition.parse(listOf(".....", ".....", ".X...", "..X..", "....."))
        assertEquals(1, diagonal.group(at(diagonal, "b3"))!!.stones.size)
        assertEquals(2, diagonal.groups(Stone.BLACK).size)
        val crowded = GoPosition.parse(listOf(".....", "..O..", ".XOX.", ".....", "....."))
        assertEquals(3, crowded.group(at(crowded, "b3"))!!.liberties.size)
    }

    @Test
    fun aStoneWithOneLibertyIsInAtari() {
        val pos = GoPosition.parse(listOf("..X..", ".XO..", "..X..", ".....", "....."))
        assertEquals(listOf(at(pos, "c2")), pos.stonesInAtari(Stone.WHITE))
        assertEquals(emptyList<Int>(), pos.stonesInAtari(Stone.BLACK))
    }

    @Test
    fun takingTheLastLibertyCapturesTheStone() {
        val pos = GoPosition.parse(listOf("..X..", ".XO..", "..X..", ".....", "....."))
        val r = pos.play(at(pos, "d2"))
        assertTrue(r.ok)
        assertEquals(listOf(at(pos, "c2")), r.captured)
        val after = r.position!!
        assertEquals(Stone.EMPTY, after[at(pos, "c2")])
        assertEquals(Stone.WHITE, after.toPlay)
        assertEquals("the old position is untouched", Stone.WHITE, pos[at(pos, "c2")])
    }

    @Test
    fun aWholeGroupIsCapturedAtOnce() {
        val pos = GoPosition.parse(listOf("XXX..", "XOOX.", "..X..", ".....", "....."))
        assertEquals(1, pos.group(at(pos, "b2"))!!.liberties.size)
        val r = pos.play(at(pos, "b3"))
        assertTrue(r.ok)
        assertEquals(2, r.captured.size)
    }

    @Test
    fun youCantPlayOnAStoneAndYouCantPlayAStoneWithNoLiberties() {
        val pos = GoPosition.parse(listOf(".....", "..O..", ".O.O.", "..O..", "....."))
        assertEquals(GoError.OCCUPIED, pos.play(at(pos, "c2")).error)
        val hole = pos.play(at(pos, "c3"))
        assertFalse(hole.ok)
        assertEquals(GoError.SUICIDE, hole.error)
        assertTrue("the same hole is fine for White", pos.withToPlay(Stone.WHITE).play(at(pos, "c3")).ok)
    }

    @Test
    fun aStoneInAHoleIsAllowedWhenItCaptures() {
        val pos = GoPosition.parse(listOf("O.O..", "XO...", ".....", ".....", "....."))
        val r = pos.play(at(pos, "b1"))
        assertTrue(r.ok)
        assertEquals(listOf(at(pos, "a1")), r.captured)
        val noHelp = GoPosition.parse(listOf("O.O..", ".O...", ".....", ".....", "....."))
        assertEquals(GoError.SUICIDE, noHelp.play(at(noHelp, "b1")).error)
    }

    @Test
    fun theKoRuleStopsAnImmediateRecaptureAndEndsAfterAnotherMove() {
        val pos = GoPosition.parse(listOf(".XO.", "XO.O", ".XO.", "...."))
        val take = pos.play(at(pos, "c2"))
        assertTrue(take.ok)
        assertEquals(listOf(at(pos, "b2")), take.captured)
        val after = take.position!!
        assertEquals(at(pos, "b2"), after.ko)
        val retake = after.play(at(pos, "b2"))
        assertFalse(retake.ok)
        assertEquals(GoError.KO, retake.error)
        assertEquals(-1, after.passTurn().passTurn().ko)
        assertTrue(after.passTurn().play(at(pos, "b2")).ok)
        val bigPos = GoPosition.parse(listOf("XXX..", "XOOX.", "..X..", ".....", "....."))
        assertEquals("capturing more than one stone is never a ko", -1, bigPos.play(at(bigPos, "b3")).position!!.ko)
    }

    @Test
    fun aPositionCanSayWhichPointTheKoForbids() {
        val pos = GoPosition.parse(listOf(".XO.", "XkXO", ".XO.", "...."))
        assertEquals(at(pos, "b2"), pos.ko)
        assertEquals(GoError.KO, pos.play(at(pos, "b2")).error)
        assertTrue(pos.toText().contains("k"))
    }

    @Test
    fun territoryIsTheEmptySpaceOnlyOneSideTouches() {
        val pos = GoPosition.parse(listOf("..XO.", "..XO.", "..XO.", "..XO.", "..XO."))
        val t = pos.territory()
        assertEquals(10, t.black.size)
        assertEquals(5, t.white.size)
        assertEquals(0, t.neutral.size)
        val open = GoPosition.parse(listOf("X....", ".....", ".....", ".....", "....O"))
        assertEquals(23, open.territory().neutral.size)
    }

    @Test
    fun aGroupWithTwoSeparateEyesIsAlive() {
        val alive = GoPosition.parse(listOf("X.X.X", "XXXXX", "OOOOO", ".....", "....."))
        assertEquals(2, alive.eyes(at(alive, "a1")))
        val oneEye = GoPosition.parse(listOf("X...X", "XXXXX", "OOOOO", ".....", "....."))
        assertEquals(1, oneEye.eyes(at(oneEye, "a1")))
        val none = GoPosition.parse(listOf("XXXXX", "XXXXX", "OOOOO", ".....", "....."))
        assertEquals(0, none.eyes(at(none, "a1")))
        val made = oneEye.play(at(oneEye, "c1")).position!!
        assertEquals(2, made.eyes(at(made, "a1")))
        val shared = GoPosition.parse(listOf("X.XOX", "XXXXX", "OOOOO", ".....", "....."))
        assertEquals(1, shared.eyes(at(shared, "a1")))
        val touched = GoPosition.parse(listOf("X.XO.", "XXXXO", "OOOO.", ".....", "....."))
        assertEquals("space that White touches is not an eye", 1, touched.eyes(at(touched, "a1")))
    }

    @Test
    fun theOtherSideAndLegalMoves() {
        assertEquals(Stone.WHITE, Stone.other(Stone.BLACK))
        assertEquals(Stone.BLACK, Stone.other(Stone.WHITE))
        val pos = GoPosition.empty(5)
        assertEquals(25, pos.legalMoves().size)
        assertEquals(24, pos.play(12).position!!.legalMoves().size)
    }
}
