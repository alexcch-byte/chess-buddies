package com.example.chess.go

import kotlinx.coroutines.yield
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sqrt

/** What every legal move would do, so a bot can weigh them. */
class GoCandidate(
    val i: Int,
    val captured: Int,
    val selfAtari: Boolean,
    /** How many of the bot's own stones that were in atari this move gets out of it. */
    val saved: Int,
    /** How many of the other side's stones it newly puts in atari. */
    val atari: Int,
    /** Distance to the nearest stone already on the board. */
    val dist: Int,
    /** Distance from the middle of the board. */
    val centre: Double,
)

/**
 * The Go opponents. The same five animals play, from Bubbles (who plays almost at random) to Drake (who plays thousands of
 * quick imaginary games before every move). A port of go-bots.js.
 *   level 1 Bubbles  random moves, takes a stone now and then
 *   level 2 Kiki     takes stones, sometimes saves her own, otherwise random but careful
 *   level 3 Felix    takes stones, saves his own, puts yours in atari, plays near the action
 *   level 4 Owl      imagines a few hundred random games per move
 *   level 5 Drake    imagines thousands, and stops early when it's decided
 */
object GoBots {
    /** Which kind of game each animal plays: the two gentlest play Capture Go, the others a full game. */
    fun setupFor(level: Int, size: Int): GoSetup = when {
        level <= 1 -> GoSetup(size, GoMode.CAPTURE, 1)
        level == 2 -> GoSetup(size, GoMode.CAPTURE, 3)
        else -> GoSetup(size, GoMode.FULL)
    }

    /** Every legal move, with what it does. Moves that fill the bot's own eye are left out. */
    fun analyse(pos: GoPosition): List<GoCandidate> {
        val me = pos.toPlay
        val opp = Stone.other(me)
        val fast = FastBoard(pos.size).load(pos)
        val atariBefore = pos.stonesInAtari(me)
        val oppAtariBefore = pos.stonesInAtari(opp).toSet()
        val stones = (0 until pos.pointCount).filter { pos[it] != Stone.EMPTY }
        val mid = (pos.size - 1) / 2.0
        val out = ArrayList<GoCandidate>()
        for (i in 0 until pos.pointCount) {
            if (pos[i] != Stone.EMPTY || fast.isOwnEye(i, me)) continue
            val r = pos.play(i)
            val after = r.position ?: continue
            val captured = r.captured.size
            val selfAtari = captured == 0 && after.group(i)!!.liberties.size == 1
            var saved = 0
            if (atariBefore.isNotEmpty()) {
                val still = after.stonesInAtari(me).toSet()
                for (s in atariBefore) if (after[s] == me && s !in still) saved++
            }
            var atari = 0
            for (s in after.stonesInAtari(opp)) if (s !in oppAtariBefore) atari++
            var dist = pos.size
            for (s in stones) dist = minOf(dist, abs(pos.x(s) - pos.x(i)) + abs(pos.y(s) - pos.y(i)))
            val centre = abs(pos.x(i) - mid) + abs(pos.y(i) - mid)
            out.add(GoCandidate(i, captured, selfAtari, saved, atari, dist, centre))
        }
        return out
    }

    private fun <T> pick(list: List<T>, rng: GoRng): T = list[rng.nextInt(list.size)]

    private fun best(list: List<GoCandidate>, key: (GoCandidate) -> Int, rng: GoRng): GoCandidate {
        val top = list.maxOf(key)
        return pick(list.filter { key(it) == top }, rng)
    }

    /** Levels 1 to 3 don't think ahead: they look at what each move does right now. */
    private fun chooseSimple(game: GoGame, level: Int, rng: GoRng): Int {
        val pos = game.position
        val full = game.options.mode == GoMode.FULL
        val cands = analyse(pos)
        if (full && (game.lastMove == GO_PASS || cands.isEmpty() || game.moves.size >= pos.size * pos.size * 2.5)) return GO_PASS
        if (cands.isEmpty()) return GO_PASS
        val captures = cands.filter { it.captured > 0 }
        val safe = cands.filter { !it.selfAtari }
        if (level <= 1) {
            if (captures.isNotEmpty() && rng.next() < 0.5) return pick(captures, rng).i
            return pick(cands, rng).i
        }
        if (captures.isNotEmpty()) return best(captures, { it.captured }, rng).i
        val saves = cands.filter { it.saved > 0 && !it.selfAtari }
        if (saves.isNotEmpty() && (level >= 3 || rng.next() < 0.7)) return best(saves, { it.saved }, rng).i
        if (level <= 2) return pick(safe.ifEmpty { cands }, rng).i
        val ataris = safe.filter { it.atari > 0 }
        if (ataris.isNotEmpty()) return best(ataris, { it.atari }, rng).i
        val pool = safe.ifEmpty { cands }
        // Play near the stones already on the board, and early on near the middle.
        val weights = pool.map { 1.0 + (if (it.dist <= 2) 4 else 0) + max(0.0, 3 - it.centre) }
        var roll = rng.next() * weights.sum()
        for (k in pool.indices) {
            roll -= weights[k]
            if (roll <= 0) return pool[k].i
        }
        return pool.last().i
    }

    private class Budget(val playouts: Int, val ms: Long)

    private class Option(val move: Int, var wins: Double, var visits: Int)

    /**
     * Levels 4 and 5 try each sensible move by playing the rest of the game at random, again and again. [clock] says how
     * many milliseconds have passed, and the thinking stops early when the animal's time is up.
     */
    private suspend fun chooseThinking(game: GoGame, level: Int, rng: GoRng, clock: () -> Long): Int {
        val pos = game.position
        val me = pos.toPlay
        val komi = game.options.komi
        val budget = if (level == 4) Budget(350, 1200) else Budget(2500, 2600)
        val heur = analyse(pos)
        val base = FastBoard(pos.size).load(pos)
        val scratch = FastBoard(pos.size)
        val cands = ArrayList<Option>()
        val humanPassed = game.lastMove == GO_PASS
        for (c in heur) {
            if (c.selfAtari && heur.any { !it.selfAtari }) continue
            // a little head start for moves that capture, save a stone or make an atari
            val prior = if (c.captured > 0) 3 else if (c.saved > 0) 2 else if (c.atari > 0) 1 else 0
            cands.add(Option(c.i, prior.toDouble(), if (prior > 0) prior + 1 else 1))
        }
        if (humanPassed || cands.isEmpty() || game.moves.size >= pos.size * pos.size * 2.5) cands.add(Option(GO_PASS, 0.0, 1))
        if (cands.size == 1) return cands[0].move
        val started = clock()
        var total = cands.sumOf { it.visits }
        val iterations = budget.playouts * max(1.0, sqrt(cands.size / 20.0))
        var it = 0
        while (it < iterations) {
            var pickC = cands[0]
            var bestV = Double.NEGATIVE_INFINITY
            for (c in cands) {
                val v = c.wins / c.visits + 0.6 * sqrt(ln(total.toDouble()) / c.visits)
                if (v > bestV) { bestV = v; pickC = c }
            }
            scratch.copyFrom(base)
            if (pickC.move == GO_PASS) scratch.ko = -1 else scratch.play(pickC.move, me)
            val score = scratch.playout(Stone.other(me), rng)
            val blackWins = score - komi > 0
            val won = if ((me == Stone.BLACK) == blackWins) 1 else 0
            pickC.visits++
            pickC.wins += won
            total++
            if (it % 25 == 0) {
                if (clock() - started > budget.ms) break
                yield()
            }
            it++
        }
        fun rate(c: Option) = c.wins / c.visits
        val passCand = cands.firstOrNull { it.move == GO_PASS }
        val moves = cands.filter { it.move != GO_PASS }
        // The other side passed: pass too if that still wins; otherwise keep playing.
        if (passCand != null && (rate(passCand) >= 0.5 || moves.isEmpty())) return GO_PASS
        val mostVisited = moves.maxOf { it.visits }
        val top = moves.filter { it.visits >= mostVisited * 0.9 }
        return top.reduce { a, c -> if (rate(c) > rate(a)) c else a }.move
    }

    /**
     * Picks the move (a point number) or [GO_PASS] for the animal whose turn it is. Suspends so that a game that is left
     * can stop the thinking.
     */
    suspend fun chooseMove(
        game: GoGame,
        level: Int,
        rng: GoRng = GoRng((System.nanoTime() and 0x7FFFFFFF).toInt()),
        clock: () -> Long = { System.nanoTime() / 1_000_000 },
    ): Int {
        if (game.outcome != null) return GO_PASS
        if (level <= 3 || game.options.mode == GoMode.CAPTURE) return chooseSimple(game, minOf(level, 3), rng)
        return chooseThinking(game, level, rng, clock)
    }
}
