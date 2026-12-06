package com.example.chess.go

import com.example.chess.lessons.LessonInfo

/**
 * What the child has to do to finish a Go challenge. The child always plays Black. Points are named like spreadsheet
 * cells: column letters from the left, row numbers from the top ("c3" is the middle of a 5x5 board).
 */
sealed interface GoGoal {
    /** Multi-move goals are tapped one point at a time; the others are solved by a single move. */
    val multiMove: Boolean get() = false

    /** Tap each marked point to put a stone there. The points are shown as stars. */
    data class PlaceOn(val names: String) : GoGoal {
        override val multiMove get() = true
    }

    /** Tap each of these points (liberties, territory, stones in atari). Nothing is shown; the child works it out. */
    data class Mark(val names: String) : GoGoal {
        override val multiMove get() = true
    }

    /** Place a stone that captures at least [atLeast] stones. */
    data class Capture(val atLeast: Int = 1) : GoGoal

    /** Place a stone that leaves a White stone with just one liberty, without putting your own stone in atari. */
    data object Atari : GoGoal

    /** Save the Black stone on [name]: afterwards its group must have at least two liberties. */
    data class Escape(val name: String) : GoGoal

    /** The one good move, or a few. */
    data class PlayMove(val names: String) : GoGoal

    /** Place a stone so the Black group on [name] has two eyes. */
    data class TwoEyes(val name: String) : GoGoal

    /** Place a stone so the White group on [name] can't make two eyes, whatever White plays next. */
    data class KillEyes(val name: String) : GoGoal

    /** Try to place a stone on [name]: it breaks a rule ([rule] is suicide or ko), and that's the lesson. */
    data class BreakRule(val name: String, val rule: GoError) : GoGoal
}

/** One Go challenge, drawn as a picture: X Black, O White, . empty, k the point the ko rule forbids. */
class GoChallenge(
    val rows: List<String>,
    val instruction: String,
    val goal: GoGoal,
    /** Names the goal on the side panel. */
    val label: String,
    /** Explains the idea once the challenge is solved. */
    val solvedText: String,
    val wrongText: String? = null,
) {
    val size: Int get() = rows.size
    val position: GoPosition = GoPosition.parse(rows)

    private fun points(names: String): Set<Int> =
        names.split(' ').filter { it.isNotBlank() }.map { GoPosition.pointIndex(size, it) }.toSet()

    /** The points a [GoGoal.PlaceOn], [GoGoal.Mark] or [GoGoal.PlayMove] goal lists. */
    val points: Set<Int> = when (goal) {
        is GoGoal.PlaceOn -> points(goal.names)
        is GoGoal.Mark -> points(goal.names)
        is GoGoal.PlayMove -> points(goal.names)
        else -> emptySet()
    }

    /** The point a single-point goal is about, or -1. */
    val target: Int = when (goal) {
        is GoGoal.Escape -> GoPosition.pointIndex(size, goal.name)
        is GoGoal.TwoEyes -> GoPosition.pointIndex(size, goal.name)
        is GoGoal.KillEyes -> GoPosition.pointIndex(size, goal.name)
        is GoGoal.BreakRule -> GoPosition.pointIndex(size, goal.name)
        else -> -1
    }
}

class GoLesson(
    override val id: String,
    override val title: String,
    override val tagline: String,
    /** Stone drawn on the lesson card: [Stone.BLACK] or [Stone.WHITE]. */
    val icon: Int,
    override val intro: List<String>,
    val challenges: List<GoChallenge>,
    /** Points the board shows during the intro (for example the liberties of the first stone). */
    demo: String = "",
) : LessonInfo {
    override val challengeCount: Int get() = challenges.size
    val demoPoints: Set<Int> = demo.split(' ').filter { it.isNotBlank() }
        .map { GoPosition.pointIndex(challenges.first().size, it) }.toSet()
}

object GoRules {
    fun explain(error: GoError): String = when (error) {
        GoError.OCCUPIED -> "There's already a stone on that point. Stones never move once they are placed."
        GoError.SUICIDE -> "That would be suicide! A stone can't go where it would have no liberties, unless it captures something."
        GoError.KO -> "That's the ko rule! You can't take back right away. Play somewhere else first, then you may retake."
    }

    /** Can White, with one move, give the group on this point two eyes? */
    fun whiteCanLive(after: GoPosition, target: Int): Boolean {
        val white = after.withToPlay(Stone.WHITE)
        for (i in 0 until white.pointCount) {
            val r = white.play(i)
            if (r.ok && r.position!!.eyes(target) >= 2) return true
        }
        return false
    }

    /** For one-shot goals: does this move solve the challenge? [result] is what play() gave back. */
    fun solves(challenge: GoChallenge, before: GoPosition, move: Int, result: GoResult): Boolean {
        if (!result.ok) return false
        val after = result.position!!
        return when (val goal = challenge.goal) {
            is GoGoal.Capture -> result.captured.size >= goal.atLeast
            GoGoal.Atari -> {
                val already = before.stonesInAtari(Stone.WHITE).toSet()
                val fresh = after.stonesInAtari(Stone.WHITE).filter { it !in already }
                fresh.isNotEmpty() && after.group(move)!!.liberties.size >= 2
            }
            is GoGoal.Escape -> after.group(challenge.target)?.let { it.color == Stone.BLACK && it.liberties.size >= 2 } ?: false
            is GoGoal.PlayMove -> move in challenge.points
            is GoGoal.TwoEyes -> after.eyes(challenge.target) >= 2
            is GoGoal.KillEyes -> after.eyes(challenge.target) < 2 && !whiteCanLive(after, challenge.target)
            else -> false
        }
    }

    /** Explains why a legal move didn't solve a one-shot challenge. */
    fun wrongAnswerText(challenge: GoChallenge, move: Int, result: GoResult): String {
        challenge.wrongText?.let { return it }
        return when (challenge.goal) {
            is GoGoal.Capture -> "That doesn't capture anything. Look for a White stone with only one liberty left, and fill it!"
            GoGoal.Atari ->
                if (result.position!!.group(move)!!.liberties.size < 2) "Careful! That puts your own stone in atari. Choose a point with more room."
                else "That doesn't leave a White stone with just one liberty. Take away a liberty from a White stone that has only two."
            is GoGoal.Escape -> "Your stone still has just one liberty, so White can capture it. Find a move that gives it more room!"
            is GoGoal.BreakRule -> "That move is allowed! Find the point where the rule stops you."
            else -> "Not quite! Try again."
        }
    }
}

object GoSolver {
    /** The first move that solves a one-shot challenge, for hints. */
    fun solveOneShot(challenge: GoChallenge): Int? {
        val pos = challenge.position
        for (i in 0 until pos.pointCount) {
            val r = pos.play(i)
            if (r.ok && GoRules.solves(challenge, pos, i, r)) return i
        }
        return if (challenge.goal is GoGoal.BreakRule) challenge.target else null
    }
}
