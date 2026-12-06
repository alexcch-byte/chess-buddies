package com.example.chess.go

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every Go challenge starts from a legal picture, can be solved, and is a real puzzle. A port of web-tests/go-lessons.test.mjs. */
class GoLessonCatalogTest {

    private class Entry(val lesson: GoLesson, val index: Int, val c: GoChallenge) {
        val label get() = "${lesson.id} #${index + 1}"
    }

    private val all = GoLessonCatalog.lessons.flatMap { l -> l.challenges.mapIndexed { i, c -> Entry(l, i, c) } }

    private fun names(size: Int, points: Collection<Int>) = points.sorted().joinToString(" ") { GoPosition.pointName(size, it) }

    @Test
    fun theGoLessonsAreAThirdGame() {
        assertEquals(11, GoLessonCatalog.lessons.size)
        assertEquals(33, all.size)
        val ids = GoLessonCatalog.lessons.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.all { it.startsWith("go_") })
        assertEquals(GoLessonCatalog.lessons.size, GoLessonCatalog.units.sumOf { it.lessons.size })
        assertEquals("go_liberties", GoLessonCatalog.nextAfter("go_stones")?.id)
        assertNull(GoLessonCatalog.nextAfter("go_spot"))
        assertNotNull(GoLessonCatalog.byId("go_atari"))
        assertTrue(GoLessonCatalog.lessons.all { it.intro.size >= 2 && it.puzzles.not() })
        assertEquals(com.example.chess.data.GameKind.GO, com.example.chess.data.GameKind.ofLesson("go_ko"))
        assertEquals(11, com.example.chess.data.GameKind.GO.lessons.size)
        assertEquals("Go", com.example.chess.data.GameKind.GO.title)
    }

    @Test
    fun everyChallengeIsALegalPictureWithWordsALabelAndAnExplanation() {
        for (e in all) {
            val c = e.c
            assertEquals(e.label, c.rows.size, c.position.size)
            assertEquals(e.label, Stone.BLACK, c.position.toPlay)
            assertTrue("${e.label} instruction length", c.instruction.length in 16..199)
            assertTrue(e.label, c.label.isNotBlank())
            assertTrue(e.label, c.solvedText.length > 15)
            for (color in listOf(Stone.BLACK, Stone.WHITE)) {
                for (g in c.position.groups(color)) assertTrue("${e.label}: a group has no liberties", g.liberties.isNotEmpty())
            }
        }
    }

    @Test
    fun tappingChallengesListRealPointsAndTheAnswersAreWhatTheRulesSay() {
        for (e in all) {
            val c = e.c
            val pos = c.position
            if (c.goal is GoGoal.PlaceOn) {
                assertTrue(e.label, c.points.isNotEmpty())
                for (p in c.points) assertEquals(e.label, Stone.EMPTY, pos[p])
            }
            if (c.goal !is GoGoal.Mark) continue
            assertTrue(e.label, c.points.isNotEmpty())
            val expected: Collection<Int> = when (c.label) {
                "Tap the liberties" -> pos.groups(Stone.BLACK).flatMap { it.liberties }.toSet()
                "Tap Black's territory" -> pos.territory().black
                "Tap White's territory" -> pos.territory().white
                "Tap the stones in atari" -> (pos.stonesInAtari(Stone.BLACK) + pos.stonesInAtari(Stone.WHITE)).toSet()
                else -> { assertTrue("${e.label}: unknown marking challenge ${c.label}", false); emptyList() }
            }
            assertEquals(e.label, names(pos.size, expected), names(pos.size, c.points))
        }
    }

    @Test
    fun everyOneMoveChallengeHasAnAnswerAndIsntSolvedByEveryMove() {
        val answers = HashMap<String, String>()
        for (e in all) {
            val c = e.c
            if (c.goal.multiMove) continue
            val pos = c.position
            val goal = c.goal
            if (goal is GoGoal.BreakRule) {
                val r = pos.play(c.target)
                assertFalse("${e.label}: the point should be against the rules", r.ok)
                assertEquals(e.label, goal.rule, r.error)
                continue
            }
            val legal = pos.legalMoves()
            val solutions = legal.filter { GoRules.solves(c, pos, it, pos.play(it)) }
            assertTrue("${e.label} has no solution", solutions.isNotEmpty())
            assertTrue("${e.label}: ${solutions.size} of ${legal.size} moves solve it", solutions.size < legal.size / 2.0)
            answers[e.label] = names(pos.size, solutions)
            assertNotNull("${e.label}: the hint finds a move", GoSolver.solveOneShot(c))
        }
        assertEquals("d3", answers["go_capture #1"])
        assertEquals("d3", answers["go_capture #4"])
        assertEquals("d3 c4", answers["go_atari #1"])
        assertEquals("d3 e4", answers["go_atari #3"])
        assertEquals("e3", answers["go_groups #1"])
        assertEquals("c3", answers["go_groups #3"])
        assertEquals("c4", answers["go_escape #1"])
        assertEquals("c1", answers["go_escape #3"])
        assertEquals("b1", answers["go_suicide #2"])
        assertEquals("c1", answers["go_eyes #1"])
        assertEquals("a3", answers["go_eyes #2"])
        assertEquals("c1", answers["go_eyes #3"])
    }

    @Test
    fun aWrongAnswerGetsAHelpfulMessage() {
        val atari = GoLessonCatalog.byId("go_atari")!!.challenges[0]
        val pos = atari.position
        val bad = pos.legalMoves().first { !GoRules.solves(atari, pos, it, pos.play(it)) }
        assertTrue(GoRules.wrongAnswerText(atari, bad, pos.play(bad)).isNotBlank())
        assertTrue(GoRules.explain(GoError.SUICIDE).contains("suicide"))
        assertTrue(GoRules.explain(GoError.KO).contains("ko rule"))
        assertTrue(GoRules.explain(GoError.OCCUPIED).contains("already a stone"))
    }

    @Test
    fun theIntroOfTheLibertiesLessonShowsTheLibertiesOfItsFirstStone() {
        val lesson = GoLessonCatalog.byId("go_liberties")!!
        val first = lesson.challenges.first()
        val stone = (0 until first.position.pointCount).first { first.position[it] == Stone.BLACK }
        assertEquals(first.position.group(stone)!!.liberties.toSet(), lesson.demoPoints)
        assertTrue(GoLessonCatalog.byId("go_stones")!!.demoPoints.isEmpty())
    }
}
