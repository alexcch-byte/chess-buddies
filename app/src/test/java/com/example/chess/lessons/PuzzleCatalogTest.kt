package com.example.chess.lessons

import com.example.chess.engine.Game
import com.example.chess.engine.Piece
import com.example.chess.engine.Position
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Checks the puzzle ladder and the practice positions. Every puzzle answer is worked out again here by a small
 * material-only search, so a typo in the catalog, or a change to the rules, shows up as a failing test.
 * (The web tests do the same thing in JavaScript, and compare the two catalogs.)
 */
class PuzzleCatalogTest {

    private data class Entry(val set: Lesson, val index: Int, val challenge: Challenge) {
        val label get() = "${set.id} #${index + 1}"
    }

    private val all = PuzzleCatalog.lessons.flatMap { set -> set.challenges.mapIndexed { i, c -> Entry(set, i, c) } }

    private fun pos(fen: String) = Position.fromFen(fen)

    @Test
    fun puzzleSetsAreSetUpLikeLessonsButKeptApart() {
        val ids = PuzzleCatalog.lessons.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue("puzzle ids can't clash with lesson ids", ids.all { it.startsWith("puz_") })
        assertTrue(LessonCatalog.lessons.none { it.puzzles })
        assertEquals(66, all.size)
        assertEquals(PuzzleCatalog.lessons.size, PuzzleCatalog.units.sumOf { it.lessons.size })
        assertTrue(PuzzleCatalog.lessons.all { it.puzzles && it.intro.size >= 2 })
        assertEquals("puz_mate1b", PuzzleCatalog.nextAfter("puz_mate1a")?.id)
        assertNull(PuzzleCatalog.nextAfter(PuzzleCatalog.lessons.last().id))
        assertNull(PuzzleCatalog.nextAfter("rook"))
        assertNotNull(PuzzleCatalog.byId("puz_forks"))
        assertNotNull(PuzzleCatalog.byId("puz_pins"))
        assertNotNull(PuzzleCatalog.byId("puz_discovered"))
    }

    @Test
    fun everyPuzzleHasAPositionWordsAndALabel() {
        for (e in all) {
            val c = e.challenge
            val p = pos(c.fen)
            assertTrue("${e.label}: White should be to move", p.whiteToMove)
            assertFalse("${e.label}: Black is already in check", p.inCheck(white = false))
            assertFalse("${e.label}: White starts in check", p.inCheck(white = true))
            assertEquals("${e.label}: one King each", 1, p.count(Piece.KING))
            assertEquals("${e.label}: one King each", 1, p.count(-Piece.KING))
            assertTrue(e.label, p.legalMoves().isNotEmpty())
            assertTrue("${e.label} instruction", c.instruction.length in 21..189)
            assertNotNull("${e.label} needs a goal label", c.label)
            assertTrue("${e.label} needs an explanation", (c.solvedText?.length ?: 0) > 20)
            assertNull(c.setupMove)
            assertFalse(c.goal.multiMove)
        }
        val fens = all.map { it.challenge.fen }
        assertEquals("no position appears twice", fens.size, fens.toSet().size)
    }

    @Test
    fun everyCheckmateInOnePuzzleHasACheckmateToFind() {
        val mates = all.filter { it.challenge.goal == Goal.Checkmate }
        assertEquals(12, mates.size)
        for (e in mates) {
            val p = pos(e.challenge.fen)
            val found = LessonRules.matingMoves(p)
            assertTrue(e.label, found.isNotEmpty())
            assertTrue(e.label, found.size < p.legalMoves().size)
        }
    }

    @Test
    fun everyCheckmateInTwoPuzzleListsExactlyTheFirstMovesThatForceMate() {
        val twos = all.filter { it.challenge.goal is Goal.MateInTwo }
        assertEquals(12, twos.size)
        for (e in twos) {
            val p = pos(e.challenge.fen)
            val goal = e.challenge.goal as Goal.MateInTwo
            assertTrue("${e.label} must not have a mate in one", LessonRules.matingMoves(p).isEmpty())
            val forcing = p.legalMoves().filter { first ->
                val child = p.makeMove(first)
                val replies = child.legalMoves()
                replies.isNotEmpty() && replies.all { LessonRules.matingMoves(child.makeMove(it)).isNotEmpty() }
            }.map { it.uci() }.toSet()
            assertEquals(e.label, forcing, goal.moves)
            assertTrue(e.label, goal.moves.size <= 4)
            for (first in goal.moves) {
                val child = p.makeMove(p.findMove(first)!!)
                val reply = LessonRules.defenderReply(child)
                assertNotNull("${e.label}: Black needs an answer", reply)
                assertTrue("${e.label}: after $first and the answer there must be a mate", LessonRules.matingMoves(child.makeMove(reply!!)).isNotEmpty())
            }
        }
    }

    // ----- a small material-only search, the same one the web tests use -----

    private companion object {
        const val MATE = 1000
        const val INF = 1_000_000
    }

    private fun material(p: Position): Int {
        val lead = p.materialPoints(true) - p.materialPoints(false)
        return if (p.whiteToMove) lead else -lead
    }

    private fun quiesce(p: Position, alphaIn: Int, beta: Int): Int {
        val standPat = material(p)
        if (standPat >= beta) return standPat
        var best = standPat
        var alpha = maxOf(alphaIn, best)
        for (m in p.pseudoLegalMoves(capturesOnly = true)) {
            val child = p.makeMove(m)
            if (child.moverLeftKingInCheck()) continue
            val score = -quiesce(child, -beta, -alpha)
            if (score > best) best = score
            if (score > alpha) alpha = score
            if (alpha >= beta) break
        }
        return best
    }

    private fun search(p: Position, depthIn: Int, alphaIn: Int = -INF, beta: Int = INF, ply: Int = 0): Int {
        val inCheck = p.inCheck()
        var depth = depthIn
        if (depth <= 0) {
            if (!inCheck || ply > 12) return quiesce(p, alphaIn, beta)
            depth = 1 // look one more move when in check, so a mate isn't missed
        }
        var alpha = alphaIn
        var best = -INF
        var legal = 0
        for (m in p.pseudoLegalMoves()) {
            val child = p.makeMove(m)
            if (child.moverLeftKingInCheck()) continue
            legal++
            val score = -search(child, depth - 1, -beta, -alpha, ply + 1)
            if (score > best) best = score
            if (score > alpha) alpha = score
            if (alpha >= beta) break
        }
        if (legal == 0) return if (inCheck) -(MATE - ply) else 0
        return best
    }

    private fun isMate(score: Int) = kotlin.math.abs(score) >= MATE - 50

    @Test
    fun everyOtherPuzzlesAnswersAreTheMovesTheEngineRatesBest() {
        val rest = all.filter { it.challenge.goal is Goal.PlayMove }
        assertEquals(42, rest.size)
        for (e in rest) {
            val c = e.challenge
            val p = pos(c.fen)
            val goal = c.goal as Goal.PlayMove
            assertTrue("${e.label}: White could just give checkmate", LessonRules.matingMoves(p).isEmpty())
            val legal = p.legalMoves()
            val scores = legal.map { it.uci() to -search(p.makeMove(it), 5) }
            val best = scores.maxOf { it.second }
            val accepted = scores.filter { if (isMate(best)) isMate(it.second) else it.second == best }.map { it.first }.toSet()
            assertEquals(e.label, accepted, goal.moves)
            assertTrue("${e.label}: ${accepted.size} of ${legal.size} moves is too many", accepted.isNotEmpty() && accepted.size < legal.size / 1.5)
            assertFalse("${e.label}: this is a mate, not a material puzzle", isMate(best))
            val now = material(p)
            val pass = -search(p.passTurn(), 5)
            val label = c.label ?: error("${e.label} needs a goal label")
            val defend = label.startsWith("Save") || label.startsWith("Stop")
            if (defend) {
                assertTrue("${e.label}: no real threat ($pass vs $now)", pass <= now - 3)
                assertTrue("${e.label}: already lost", best >= now - 3)
                if (label.startsWith("Stop")) assertTrue("${e.label}: Black has no mate to stop", LessonRules.matingMoves(p.passTurn()).isNotEmpty())
            } else {
                assertTrue("${e.label}: only wins ${best - now}", best - now >= 3)
                assertTrue(e.label, accepted.size <= 3)
            }
            // The game's own check agrees with the list.
            val solving = legal.filter { LessonRules.solves(goal, p, it, p.makeMove(it)) }.map { it.uci() }.toSet()
            assertEquals(e.label, accepted, solving)
        }
    }

    // ----- practice positions -----

    @Test
    fun practicePositionsAreFairSetUpsWithWhiteToMove() {
        assertEquals(8, PracticePositions.positions.size)
        val ids = PracticePositions.positions.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        for (p in PracticePositions.positions) {
            val position = pos(p.fen)
            assertTrue(p.id, position.whiteToMove)
            assertEquals(p.id, 1, position.count(Piece.KING))
            assertEquals(p.id, 1, position.count(-Piece.KING))
            assertFalse("${p.id}: the game is already over", Game(position).isOver)
            assertTrue(p.id, p.title.isNotBlank() && p.blurb.isNotBlank() && p.emoji.isNotBlank() && p.intro.length > 40)
        }
        assertEquals(PracticePositions.positions.size, PracticePositions.groups.sumOf { it.items.size })
        assertEquals("Queen Checkmate", PracticePositions.byId("queen_mate")?.title)
        assertNull(PracticePositions.byId("nope"))
        assertNull(PracticePositions.byId(null))
        fun lead(id: String): Int {
            val p = pos(PracticePositions.byId(id)!!.fen)
            return p.materialPoints(true) - p.materialPoints(false)
        }
        assertEquals(9, lead("up_queen"))
        assertEquals(5, lead("up_rook"))
        assertEquals(3, lead("up_knight"))
    }
}
