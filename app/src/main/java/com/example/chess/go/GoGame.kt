package com.example.chess.go

/** The "move" for passing. */
const val GO_PASS = -1

/** Capture Go: the first to capture enough stones wins. A full game: play on, pass when done, and count the points. */
enum class GoMode { CAPTURE, FULL }

enum class GoEndReason { CAPTURES, SCORE, STUCK }

/**
 * How a Go game is set up: the board, and the kind of game. It is also what two tablets agree on before they play each
 * other, so it can be written as text ([toKind]) and read back ([parse]).
 */
data class GoSetup(val size: Int = 7, val mode: GoMode = GoMode.FULL, val target: Int = 3) {
    /** "go:7:full" or "go:5:capture:3" (the first to capture three stones wins). */
    fun toKind(): String = if (mode == GoMode.CAPTURE) "go:$size:capture:$target" else "go:$size:full"

    companion object {
        val SIZES = listOf(5, 7, 9)

        /** What a kind means for Go, or null when the kind is some other game. A damaged kind falls back to something safe. */
        fun parse(kind: String?): GoSetup? {
            val parts = kind?.split(":") ?: return null
            if (parts.firstOrNull() != "go") return null
            val size = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it in SIZES } ?: 7
            val mode = if (parts.getOrNull(2) == "capture") GoMode.CAPTURE else GoMode.FULL
            val target = (parts.getOrNull(3)?.toIntOrNull() ?: 3).coerceIn(1, 9)
            return GoSetup(size, mode, target)
        }
    }
}

/** The rules a game is played by: [target] is how many captures win Capture Go, [komi] what White gets in a full game. */
data class GoOptions(val size: Int, val mode: GoMode, val target: Int = 1, val komi: Double = komiFor(size))

/**
 * How a game ended. [blackWins] is null for a draw. A counted game also says each side's points: [black] and [white]
 * (before komi), the [dead] stones that were taken off, who owns each point ([owner]) and the winning [margin].
 */
class GoOutcome(
    val blackWins: Boolean?,
    val reason: GoEndReason,
    val black: Int = 0,
    val white: Int = 0,
    val komi: Double = 0.0,
    val dead: List<Int> = emptyList(),
    val owner: IntArray = IntArray(0),
    val margin: Double = 0.0,
)

/**
 * A game of Go between two players: the moves so far, the captures, and who won. A port of go-game.js. It never changes:
 * playing a move gives a new game.
 */
class GoGame private constructor(
    val options: GoOptions,
    val positions: List<GoPosition>,
    /** Every move so far: a point number, or [GO_PASS]. */
    val moves: List<Int>,
    /** Stones captured so far, as (by Black, by White), after each move (the first entry is the empty board). */
    private val caps: List<Pair<Int, Int>>,
) {
    val position: GoPosition get() = positions.last()
    val toPlay: Int get() = position.toPlay
    val lastMove: Int? get() = moves.lastOrNull()
    val capturedByBlack: Int get() = caps.last().first
    val capturedByWhite: Int get() = caps.last().second
    fun capturedBy(color: Int): Int = if (color == Stone.BLACK) capturedByBlack else capturedByWhite

    /** How many passes in a row have just been played. */
    val passes: Int get() = moves.takeLastWhile { it == GO_PASS }.size

    /** The game after a stone is placed on point [i], or null if the rules don't allow it (or the game is over). */
    fun play(i: Int): GoGame? {
        if (outcome != null) return null
        val mover = toPlay
        val r = position.play(i)
        val next = r.position ?: return null
        val (b, w) = caps.last()
        val c = if (mover == Stone.BLACK) (b + r.captured.size) to w else b to (w + r.captured.size)
        return GoGame(options, positions + next, moves + i, caps + c)
    }

    /** The game after the side to move passes, or null if the game is over. */
    fun pass(): GoGame? {
        if (outcome != null) return null
        return GoGame(options, positions + position.passTurn(), moves + GO_PASS, caps + caps.last())
    }

    /** Takes back up to [count] moves (never past the empty board). */
    fun undo(count: Int = 1): GoGame {
        val n = minOf(count, moves.size)
        if (n == 0) return this
        return GoGame(options, positions.dropLast(n), moves.dropLast(n), caps.dropLast(n))
    }

    /** Null while the game goes on. */
    val outcome: GoOutcome? by lazy(LazyThreadSafetyMode.NONE) { compute() }

    private fun compute(): GoOutcome? {
        val (size, mode, target, komi) = options
        if (mode == GoMode.CAPTURE) {
            if (capturedByBlack >= target) return GoOutcome(true, GoEndReason.CAPTURES)
            if (capturedByWhite >= target) return GoOutcome(false, GoEndReason.CAPTURES)
            if (position.legalMoves().isEmpty()) return GoOutcome(null, GoEndReason.STUCK)
            return null
        }
        if (passes < 2 && moves.size < size * size * 3) return null
        // Seed the dead-stone guess from the moves, so the same game always gets the same answer.
        var seed = 17
        for (m in moves) seed = seed * 31 + m + 2
        val s = scoreGame(position, GoRng(seed), 200)
        val margin = s.black - (s.white + komi)
        return GoOutcome(margin > 0, GoEndReason.SCORE, s.black, s.white, komi, s.dead, s.owner, kotlin.math.abs(margin))
    }

    companion object {
        fun start(options: GoOptions): GoGame = GoGame(options, listOf(GoPosition.empty(options.size)), emptyList(), listOf(0 to 0))

        fun start(setup: GoSetup): GoGame = start(GoOptions(setup.size, setup.mode, setup.target))
    }
}
