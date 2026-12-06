package com.example.chess.go

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Go puzzle ladder: every answer is decided again by the rules engine. A port of web-tests/go-puzzles.test.mjs. */
class GoPuzzleCatalogTest {

    private class Entry(val set: GoLesson, val index: Int, val c: GoChallenge) {
        val label get() = "${set.id} #${index + 1}"
    }

    private val all = GoPuzzleCatalog.lessons.flatMap { l -> l.challenges.mapIndexed { i, c -> Entry(l, i, c) } }

    private fun names(size: Int, points: Collection<Int>) = points.sorted().joinToString(" ") { GoPosition.pointName(size, it) }

    private fun capturingMoves(pos: GoPosition, target: Int): List<Int> =
        pos.legalMoves().filter { pos.play(it).position!![target] != Stone.WHITE }

    private fun netFirstMoves(pos: GoPosition, target: Int): List<Int> = pos.legalMoves().filter { m ->
        val after = pos.play(m).position!!
        if (after[target] != Stone.WHITE) {
            false // captured at once: that's a capture in one
        } else {
            val white = after.withToPlay(Stone.WHITE)
            val replies = listOf(white.passTurn().withToPlay(Stone.BLACK)) +
                white.legalMoves().map { white.play(it).position!!.withToPlay(Stone.BLACK) }
            replies.all { capturingMoves(it, target).isNotEmpty() }
        }
    }

    @Test
    fun theGoPuzzleLadderIsSetUpLikeTheChessOneAndKeptApartFromTheLessons() {
        assertEquals(8, GoPuzzleCatalog.lessons.size)
        assertEquals(38, all.size)
        val ids = GoPuzzleCatalog.lessons.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.all { it.startsWith("gp_") })
        assertEquals(8, GoPuzzleCatalog.units.sumOf { it.lessons.size })
        assertTrue(GoPuzzleCatalog.lessons.all { it.puzzles && it.intro.size >= 2 })
        assertTrue(GoLessonCatalog.lessons.none { it.puzzles })
        assertEquals(11, com.example.chess.data.GameKind.GO.lessons.size)
        assertEquals("gp_atari", GoPuzzleCatalog.nextAfter("gp_capture")?.id)
        assertNull(GoPuzzleCatalog.nextAfter(GoPuzzleCatalog.lessons.last().id))
        assertNull(GoPuzzleCatalog.nextAfter("go_stones"))
        assertNotNull(GoPuzzleCatalog.byId("gp_net"))
    }

    @Test
    fun everyPuzzleIsALegalPictureWithWordsALabelAndAnExplanation() {
        for (e in all) {
            val c = e.c
            assertEquals(e.label, Stone.BLACK, c.position.toPlay)
            assertTrue("${e.label} instruction length", c.instruction.length in 21..199)
            assertTrue(e.label, c.label.isNotBlank() && c.solvedText.length > 20 && !c.wrongText.isNullOrBlank())
            for (color in listOf(Stone.BLACK, Stone.WHITE)) {
                for (g in c.position.groups(color)) assertTrue("${e.label}: a group has no liberties", g.liberties.isNotEmpty())
            }
        }
        val pictures = all.map { it.c.rows.joinToString("/") }
        assertEquals("no picture appears twice", pictures.size, pictures.toSet().size)
    }

    @Test
    fun everyPuzzleHasAFewAnswersAndTheRulesAgreeWithTheGoal() {
        var nets = 0
        for (e in all) {
            val c = e.c
            val pos = c.position
            val goal = c.goal
            if (goal is GoGoal.CaptureInTwo) {
                nets++
                assertEquals("${e.label}: the stone can't be captured at once", emptyList<Int>(), capturingMoves(pos, c.target))
                assertEquals("${e.label}: first moves", names(pos.size, netFirstMoves(pos, c.target)), names(pos.size, c.points))
                assertTrue(e.label, c.points.size in 1..2)
                for (m in c.points) {
                    val after = pos.play(m).position!!
                    val reply = GoRules.netReply(after, c.target)
                    val white = after.withToPlay(Stone.WHITE)
                    val next = if (reply == -1) white.passTurn().withToPlay(Stone.BLACK) else white.play(reply).position!!.withToPlay(Stone.BLACK)
                    assertTrue("${e.label}: White escapes after $m and $reply", capturingMoves(next, c.target).isNotEmpty())
                }
                continue
            }
            val legal = pos.legalMoves()
            val sol = legal.filter { GoRules.solves(c, pos, it, pos.play(it)) }
            assertTrue("${e.label}: ${sol.size} answers", sol.size in 1..2)
            assertTrue("${e.label}: too many moves solve it", sol.size < legal.size / 3.0)
            if (goal is GoGoal.Capture) assertEquals("${e.label}: one capture", 1, sol.size)
            if (goal is GoGoal.Escape) {
                assertEquals(e.label, Stone.BLACK, pos[c.target])
                assertEquals("${e.label}: the stone is in atari", 1, pos.group(c.target)!!.liberties.size)
            }
            if (goal is GoGoal.TwoEyes) {
                assertEquals(e.label, Stone.BLACK, pos[c.target])
                assertTrue("${e.label}: not alive yet", pos.eyes(c.target) < 2)
            }
            if (goal is GoGoal.KillEyes) assertEquals(e.label, Stone.WHITE, pos[c.target])
            assertNotNull("${e.label}: the hint finds a move", GoSolver.solveOneShot(c))
        }
        assertEquals(5, nets)
    }

    @Test
    fun theKindsOfPuzzleAddUp() {
        fun count(f: (GoGoal) -> Boolean) = all.count { f(it.c.goal) }
        assertEquals(6, count { it is GoGoal.Capture })
        assertEquals(5, count { it == GoGoal.Atari })
        assertEquals(4, count { it == GoGoal.DoubleAtari })
        assertEquals(5, count { it is GoGoal.Escape })
        assertEquals(4, count { it is GoGoal.Connect })
        assertEquals(5, count { it is GoGoal.CaptureInTwo })
        assertEquals(5, count { it is GoGoal.TwoEyes })
        assertEquals(4, count { it is GoGoal.KillEyes })
        assertFalse(all.any { it.c.goal.multiMove })
    }

    @Test
    fun theKeyPointOfABentThreeMakesTwoEyes() {
        val pos = GoPosition.parse(listOf("..XO.", ".XXO.", "XXO..", "OO...", "....."))
        val target = pos.index(2, 0)
        assertEquals(1, pos.eyes(target))
        val made = pos.play(pos.index(0, 0)).position!!
        assertEquals("a stone of the same colour inside the eye space still leaves two eyes", 2, made.eyes(target))
    }
}
