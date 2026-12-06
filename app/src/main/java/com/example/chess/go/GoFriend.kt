package com.example.chess.go

/** One line from the coach, and how it feels: a plain line, a warning, or a cheer. */
class GoSay(val text: String, val feel: Feel = Feel.NORMAL) {
    enum class Feel { NORMAL, WARNING, CHEER }
}

/**
 * The words for two players sharing one screen: Black and White take turns, and the coach and the result talk about the
 * colours instead of "you" and the animal. The same words as match-go.js.
 */
object GoFriend {
    fun sideName(color: Int): String = if (color == Stone.BLACK) "Black" else "White"

    private fun stones(n: Int) = if (n == 1) "1 stone" else "$n stones"

    private fun points(n: Double): String = if (n == Math.floor(n)) n.toInt().toString() else "%.1f".format(java.util.Locale.US, n)

    /** What the coach says before the first move. */
    fun greeting(options: GoOptions): String {
        val rule = if (options.mode == GoMode.CAPTURE) "The first to capture ${if (options.target == 1) "a stone" else stones(options.target)} wins."
        else "Surround empty space and capture stones. When nothing useful is left, tap Pass."
        return "Black moves first. $rule Take turns, and have fun!"
    }

    /** After [mover] played (taking [taken] stones, or passing): who is next, and anything worth a warning. */
    fun coach(game: GoGame, mover: Int, taken: Int, passed: Boolean, tips: Boolean): GoSay {
        val side = sideName(game.toPlay)
        val prev = sideName(mover)
        val pos = game.position
        val mine = pos.stonesInAtari(game.toPlay)
        val theirs = pos.stonesInAtari(mover)
        val size = game.options.size
        return when {
            passed -> GoSay("$prev passed. $side, if you pass too, the game ends and we count the points.")
            taken > 0 -> GoSay("$prev captured ${stones(taken)}! $side's turn.", GoSay.Feel.WARNING)
            tips && mine.isNotEmpty() ->
                GoSay("Careful, $side! Your stones on ${GoPosition.pointName(size, mine[0])} are in atari. Save them, or they will be captured!", GoSay.Feel.WARNING)
            tips && theirs.isNotEmpty() ->
                GoSay("✨ $prev's stones on ${GoPosition.pointName(size, theirs[0])} are in atari. $side, can you capture them?", GoSay.Feel.CHEER)
            else -> GoSay("$side's turn!")
        }
    }

    /** "Black wins!", or "It's a draw!". */
    fun headline(o: GoOutcome): String = when (o.blackWins) {
        null -> "It's a draw!"
        true -> "Black wins!"
        false -> "White wins!"
    }

    /** Why the game ended, in a counted game with each side's points. */
    fun explanation(o: GoOutcome, target: Int): String {
        if (o.reason == GoEndReason.STUCK) return "Nobody could play any more, so nobody wins."
        val winner = if (o.blackWins == true) "Black" else "White"
        if (o.reason == GoEndReason.CAPTURES) {
            return "$winner was the first to capture ${if (target == 1) "a stone" else stones(target)}. Well done!"
        }
        val white = "${points(o.white.toDouble())} plus ${points(o.komi)} for going second"
        return buildString {
            append("Black had ${points(o.black.toDouble())} points. White had ${points(o.white + o.komi)} ($white). ")
            append("$winner wins by ${points(o.margin)}!")
            if (o.dead.isNotEmpty()) append(" Stones that couldn't live are faded, and were taken off before counting.")
        }
    }
}
