package com.example.chess.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.chess.audio.SoundFx
import com.example.chess.audio.SoundFx.Effect
import com.example.chess.data.GameKind
import com.example.chess.data.ProgressStore
import com.example.chess.engine.Bot
import com.example.chess.go.GO_PASS
import com.example.chess.go.GoBots
import com.example.chess.go.GoEndReason
import com.example.chess.go.GoError
import com.example.chess.go.GoFriend
import com.example.chess.go.GoGame
import com.example.chess.go.GoMode
import com.example.chess.go.GoOptions
import com.example.chess.go.GoOutcome
import com.example.chess.go.GoPosition
import com.example.chess.go.GoRules
import com.example.chess.go.GoSay
import com.example.chess.go.GoSetup
import com.example.chess.go.Stone
import com.example.chess.net.NearbySession
import com.example.chess.ui.components.Mood
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * A Go game against one of the animals, against a friend on another tablet when [nearby] is set, or between two players
 * sharing the screen when there is neither (see [hotSeat]). The player has Black (who moves first) or White. The two
 * gentlest animals play Capture Go, where the first to capture enough stones wins; the others play a full game that ends
 * when both players pass and is then counted. Two players on one screen pick the game themselves. A port of match-go.js.
 */
class GoMatchController(
    override val bot: Bot?,
    playerBlackAtStart: Boolean,
    setup: GoSetup,
    private val scope: CoroutineScope,
    private val sound: SoundFx,
    private val progress: ProgressStore,
    private val nearby: NearbySession? = null,
) : MatchSession {
    /** Which colour the player has. In a game on two tablets the colours swap each time you play again. */
    var playerBlack by mutableStateOf(playerBlackAtStart)
        private set

    /** Against an animal its level says how the game is played; against a friend the host chose. */
    val options: GoOptions = (bot?.let { GoBots.setupFor(it.level, setup.size) } ?: setup).let { GoOptions(it.size, it.mode, it.target) }

    var game by mutableStateOf(GoGame.start(options))
        private set
    override var thinking by mutableStateOf(false)
        private set
    override var coachText by mutableStateOf("")
        private set
    override var mood by mutableStateOf(Mood.NORMAL)
        private set
    var hint by mutableStateOf<Int?>(null)
        private set
    var wrongPoint by mutableStateOf<Int?>(null)
        private set
    override var takeback by mutableStateOf<String?>(null)
        private set
    var outcome by mutableStateOf<GoOutcome?>(null)
        private set
    override var showResult by mutableStateOf(false)
    override var gameNumber by mutableIntStateOf(0)
        private set
    /** Go boards never turn around, but the strips under and over the board put the player at the bottom. */
    override var flipped by mutableStateOf(!playerBlackAtStart)

    private var botJob: Job? = null
    private var hintJob: Job? = null
    private var botMovesSinceTip = 0

    /** Two players taking turns on this screen. Black moves first. */
    val hotSeat: Boolean = bot == null && nearby == null

    /** Go stones are round, so turning the board round for the player across the table would change nothing. */
    override val canFlip: Boolean get() = false

    val size: Int get() = options.size
    val position: GoPosition get() = game.position
    val isCapture: Boolean get() = options.mode == GoMode.CAPTURE
    val target: Int get() = options.target
    val humanColor: Int get() = if (playerBlack) Stone.BLACK else Stone.WHITE
    val botColor: Int get() = Stone.other(humanColor)
    private val botName: String get() = bot?.displayName?.substringBefore(' ') ?: "Your friend"
    /** The last stone placed (not a pass), for the ring on the board. */
    val lastMove: Int? get() = game.lastMove?.takeIf { it != GO_PASS }

    override val playerFirst: Boolean get() = playerBlack
    override val firstSideName: String get() = "Black"
    override val secondSideName: String get() = "White"
    override val firstSideToMove: Boolean get() = game.toPlay == Stone.BLACK

    override val isHumanTurn: Boolean
        get() = outcome == null && takeback == null && !thinking &&
            when {
                nearby != null -> link?.linkLive == true && !friendLeft && game.toPlay == humanColor
                hotSeat -> true
                else -> game.toPlay == humanColor
            }

    override val canUndo: Boolean
        get() = when {
            nearby != null -> false
            hotSeat -> game.moves.isNotEmpty()
            else -> game.moves.size > (if (playerBlack) 0 else 1)
        }

    override val hasPass: Boolean get() = !isCapture
    override val canPass: Boolean get() = !isCapture && isHumanTurn
    override fun passedLast(firstSide: Boolean): Boolean {
        val color = if (firstSide) Stone.BLACK else Stone.WHITE
        return game.lastMove == GO_PASS && game.toPlay != color && outcome == null
    }

    /** Dead stones and who owns each point, once a full game has been counted. */
    val scoring: GoOutcome? get() = outcome?.takeIf { it.reason == GoEndReason.SCORE }

    override val result: MatchResult?
        get() = outcome?.let { o ->
            // Two players on one screen: whoever wins, somebody has won, so the party is on.
            val won = o.blackWins != null && (hotSeat || o.blackWins == playerBlack)
            MatchResult(
                headline = resultHeadline(o),
                explanation = resultExplanation(o),
                emoji = when {
                    o.blackWins == null -> "🤝"
                    won -> "🏆"
                    else -> "💪"
                },
                celebrate = won,
            )
        }

    // ---------- a friend on another tablet ----------

    /** Set up in [init] for a game on two tablets. */
    private var link: NearbyMatch? = null
    /** What the friend's last move was, for the coach to mention. */
    private var friendPassed = false
    private var friendCaptured = 0

    override val nearbySideFirst: Boolean? get() = if (nearby != null) playerBlack else null
    override val connectionNote: String?
        get() = if (link?.linkLive == false) "Waiting for your friend to come back…" else null
    override val friendRequest: String? get() = link?.request
    override val friendLeft: Boolean get() = link?.friendLeft == true
    override fun answerFriendRequest(yes: Boolean) {
        link?.answerRequest(yes)
    }

    private fun wireOf(m: Int) = if (m == GO_PASS) "p" else m.toString()

    private fun parse(g: GoGame, wire: String): GoGame? =
        if (wire == "p") g.pass() else wire.toIntOrNull()?.let { g.play(it) }

    private val nearbyGame = object : NearbyGame {
        override fun wires(): List<String> = game.moves.map { wireOf(it) }
        override val isOver: Boolean get() = game.outcome != null

        override fun playRemote(wire: String, animate: Boolean): Boolean {
            val next = parse(game, wire) ?: return false
            hintJob?.cancel()
            val mover = game.toPlay
            friendCaptured = next.capturedBy(mover) - game.capturedBy(mover)
            friendPassed = next.lastMove == GO_PASS
            game = next
            hint = null
            wrongPoint = null
            sound.play(if (friendCaptured > 0) Effect.CAPTURE else Effect.MOVE)
            return true
        }

        override fun rebuild(wires: List<String>): Boolean {
            var g = GoGame.start(options)
            for (w in wires) g = parse(g, w) ?: return false
            game = g
            hint = null
            wrongPoint = null
            outcome = null
            showResult = false
            friendPassed = false
            friendCaptured = 0
            return true
        }

        override fun afterRemoteMoves() {
            if (game.outcome != null) finish() else nearbyCoach()
        }

        override fun onConnection(live: Boolean) {
            if (live) nearbyCoach() else {
                mood = Mood.OOPS
                coachText = "Your friend's tablet went quiet. Waiting for it to come back…"
            }
        }

        override fun onRematchDeclined() {
            mood = Mood.NORMAL
            coachText = "Your friend doesn't want to play again right now. You can look at the board."
        }

        override fun onNewGame(iAmFirst: Boolean) {
            playerBlack = iAmFirst
            flipped = !iAmFirst
            resetGame()
        }

        override fun onFriendLeft() {
            mood = Mood.NORMAL
            coachText = "Your friend left the game."
        }
    }

    init {
        greet()
        if (bot != null && !playerBlack) scheduleBotMove()
        if (nearby != null) link = NearbyMatch(nearby, nearbyGame)
    }

    private fun stones(n: Int) = if (n == 1) "1 stone" else "$n stones"

    private fun greet() {
        mood = Mood.NORMAL
        val rule = if (isCapture) "The first to capture ${if (target == 1) "a stone" else stones(target)} wins."
        else "Surround empty space and capture stones. When nothing useful is left, tap Pass."
        coachText = when {
            hotSeat -> GoFriend.greeting(options)
            nearby != null -> "You're playing a friend! ${if (playerBlack) "You're Black, so you go first." else "You're White, so your friend goes first."} $rule"
            isCapture -> "$botName wants to play Capture Go! $rule ${side()}"
            else -> "$botName wants to play Go! $rule ${side()}"
        }
    }

    private fun side() = if (playerBlack) "You're Black, so you go first." else "You're White, so $botName goes first."

    override fun newGame() {
        if (nearby != null) {
            // Both players have to agree. The board resets when the friend says yes.
            link?.askRematch()
            showResult = false
            mood = Mood.NORMAL
            coachText = "I asked your friend to play again. Waiting for a yes…"
        } else {
            resetGame()
        }
    }

    private fun resetGame() {
        botJob?.cancel()
        hintJob?.cancel()
        game = GoGame.start(options)
        thinking = false
        hint = null
        wrongPoint = null
        takeback = null
        outcome = null
        showResult = false
        friendPassed = false
        friendCaptured = 0
        botMovesSinceTip = 0
        gameNumber++
        greet()
        if (bot != null && !playerBlack) scheduleBotMove()
    }

    /** The player tapped a crossing. */
    fun onPoint(i: Int) {
        if (!isHumanTurn) return
        hintJob?.cancel()
        hint = null
        val next = game.play(i)
        if (next == null) {
            illegal(i)
            return
        }
        val mover = game.toPlay
        val takenBefore = game.capturedBy(mover)
        apply(next)
        link?.sendMove(wireOf(i))
        when {
            game.outcome != null -> finish()
            hotSeat -> hotSeatCoach(mover, game.capturedBy(mover) - takenBefore, passed = false)
            nearby != null -> {
                friendPassed = false
                friendCaptured = 0
                nearbyCoach()
            }
            else -> {
                val warning = if (progress.coachTips) blunderWarning() else null
                if (warning != null) {
                    takeback = warning
                    mood = Mood.OOPS
                    coachText = warning
                    sound.play(Effect.OOPS)
                } else {
                    scheduleBotMove()
                }
            }
        }
    }

    /** The player passed: nothing useful is left for them to play. */
    override fun pass() {
        if (!canPass) return
        hintJob?.cancel()
        hint = null
        val next = game.pass() ?: return
        val mover = game.toPlay
        game = next
        sound.play(Effect.SELECT)
        link?.sendMove(wireOf(GO_PASS))
        if (game.outcome != null) {
            finish()
            return
        }
        if (hotSeat) {
            hotSeatCoach(mover, 0, passed = true)
            return
        }
        mood = Mood.NORMAL
        coachText = "You passed. If $botName passes too, the game ends and we count."
        friendPassed = false
        friendCaptured = 0
        if (bot != null) scheduleBotMove()
    }

    private fun illegal(i: Int) {
        val error = game.position.play(i).error ?: GoError.OCCUPIED
        sound.play(Effect.ILLEGAL)
        mood = Mood.OOPS
        wrongPoint = i
        coachText = GoRules.explain(error)
        val shown = game
        scope.launch {
            delay(900)
            if (game === shown && wrongPoint == i) wrongPoint = null
        }
    }

    private fun apply(next: GoGame) {
        val before = game
        game = next
        hint = null
        wrongPoint = null
        val taken = next.capturedByBlack + next.capturedByWhite - before.capturedByBlack - before.capturedByWhite
        sound.play(if (taken > 0) Effect.CAPTURE else Effect.MOVE)
    }

    /** After the child's move: do their stones sit in atari, with the animal about to take them? */
    private fun blunderWarning(): String? {
        val mine = position.stonesInAtari(humanColor)
        if (mine.isEmpty()) return null
        val where = GoPosition.pointName(size, mine[0])
        val group = position.group(mine[0])!!.stones.size
        return if (group == 1) "Careful! Your stone on $where is in atari, so $botName can capture it next. Want to take that move back?"
        else "Careful! Your stones around $where are in atari, so $botName can capture them next. Want to take that move back?"
    }

    override fun acceptTakeback() {
        if (takeback == null) return
        takeback = null
        game = game.undo(1)
        hint = null
        mood = Mood.NORMAL
        coachText = "Okay! Look for a move that keeps your stones safe."
    }

    override fun declineTakeback() {
        if (takeback == null) return
        takeback = null
        mood = Mood.NORMAL
        scheduleBotMove()
    }

    override fun undo() {
        if (!canUndo) return
        botJob?.cancel()
        hintJob?.cancel()
        thinking = false
        takeback = null
        outcome = null
        showResult = false
        hint = null
        wrongPoint = null
        var g = game.undo(1)
        // Against an animal, go back to the player's own turn. Two players on one screen just take back one move.
        while (!hotSeat && g.moves.isNotEmpty() && g.toPlay != humanColor) g = g.undo(1)
        game = g
        mood = Mood.NORMAL
        coachText = if (hotSeat) "Move taken back. ${GoFriend.sideName(g.toPlay)}, try something new!" else "Move taken back. Try something new!"
        if (game.toPlay != humanColor) scheduleBotMove()
    }

    override fun requestHint() {
        if (!isHumanTurn || bot == null) return
        val start = game
        hintJob?.cancel()
        mood = Mood.NORMAL
        coachText = "Hmm, let me think… 🤔"
        hintJob = scope.launch {
            val move = withContext(Dispatchers.Default) { GoBots.chooseMove(start, if (isCapture) 3 else 4) }
            if (game !== start) return@launch
            if (move == GO_PASS) {
                coachText = "💡 I think passing is fine here. Nothing useful is left to play."
            } else {
                hint = move
                coachText = "💡 How about playing on ${GoPosition.pointName(size, move)}? Look for the green circle."
            }
        }
    }

    /** Lets the animal reply. Takes at least a moment so the child can see what happened. */
    private fun scheduleBotMove() {
        val b = bot ?: return
        thinking = true
        val start = game
        botJob?.cancel()
        botJob = scope.launch {
            val begun = System.currentTimeMillis()
            val chosen = withContext(Dispatchers.Default) { GoBots.chooseMove(start, b.level) }
            val wait = minThinkMs - (System.currentTimeMillis() - begun)
            if (wait > 0) delay(wait)
            if (game !== start) {
                thinking = false
                return@launch
            }
            var move = chosen
            var next = if (move == GO_PASS) start.pass() else start.play(move)
            if (next == null) {
                move = GO_PASS
                next = start.pass()
            }
            if (next == null) {
                thinking = false
                return@launch
            }
            val takenBefore = start.capturedBy(botColor)
            apply(next)
            thinking = false
            if (game.outcome != null) finish() else botCoach(move, game.capturedBy(botColor) - takenBefore)
        }
    }

    private fun botCoach(move: Int, takenNow: Int) {
        val pos = position
        val tips = progress.coachTips
        val mineInAtari = pos.stonesInAtari(humanColor)
        val theirsInAtari = pos.stonesInAtari(botColor)
        mood = Mood.NORMAL
        coachText = when {
            move == GO_PASS -> "$botName passed. If you pass too, the game ends and we count the points. Or keep playing if you can still gain something."
            takenNow > 0 -> {
                mood = Mood.OOPS
                "$botName captured ${stones(takenNow)} of yours!" +
                    if (mineInAtari.isNotEmpty() && tips) " Watch out: your stones on ${GoPosition.pointName(size, mineInAtari[0])} are in atari." else ""
            }
            tips && mineInAtari.isNotEmpty() -> {
                mood = Mood.OOPS
                "Careful! Your stones on ${GoPosition.pointName(size, mineInAtari[0])} are in atari. Save them, or they will be captured!"
            }
            tips && theirsInAtari.isNotEmpty() -> {
                mood = Mood.HAPPY
                "✨ $botName's stones on ${GoPosition.pointName(size, theirsInAtari[0])} are in atari. Can you capture them?"
            }
            tips && ++botMovesSinceTip >= 3 -> {
                botMovesSinceTip = 0
                (if (isCapture) TIPS else TIPS + FULL_TIPS).random()
            }
            else -> YOUR_TURN.random()
        }
    }

    /** What the coach says when two players share the screen: who took what, and whose turn it is. */
    private fun hotSeatCoach(mover: Int, taken: Int, passed: Boolean) {
        val say = GoFriend.coach(game, mover, taken, passed, progress.coachTips)
        mood = when (say.feel) {
            GoSay.Feel.NORMAL -> Mood.NORMAL
            GoSay.Feel.WARNING -> Mood.OOPS
            GoSay.Feel.CHEER -> Mood.HAPPY
        }
        coachText = say.text
    }

    /** What the coach says in a game on two tablets, after either player's move. */
    private fun nearbyCoach() {
        val mine = game.toPlay == humanColor
        mood = Mood.NORMAL
        val atari = position.stonesInAtari(humanColor)
        coachText = when {
            !mine -> "Your friend is thinking…"
            friendCaptured > 0 -> {
                mood = Mood.OOPS
                "Your friend captured ${stones(friendCaptured)} of yours!"
            }
            friendPassed -> "Your friend passed. If you pass too, the game ends and we count the points."
            progress.coachTips && atari.isNotEmpty() -> {
                mood = Mood.OOPS
                "Careful! Your stones on ${GoPosition.pointName(size, atari[0])} are in atari."
            }
            else -> YOUR_TURN.random()
        }
    }

    private fun finish() {
        val o = game.outcome ?: return
        outcome = o
        thinking = false
        hint = null
        takeback = null
        val b = bot
        when {
            o.blackWins == null -> {
                mood = Mood.NORMAL
                sound.play(Effect.SUCCESS)
            }
            hotSeat || o.blackWins == playerBlack -> {
                // Two players on one screen: somebody always wins, and no wins are counted against the animals.
                mood = Mood.HAPPY
                if (b != null) progress.recordWin(GameKind.GO, b)
                sound.play(Effect.WIN)
            }
            else -> {
                mood = Mood.OOPS
                sound.play(Effect.LOSE)
            }
        }
        coachText = resultHeadline(o) + " " + resultExplanation(o)
        val mine = gameNumber
        scope.launch {
            delay(1100)
            if (gameNumber == mine && outcome != null) showResult = true
        }
    }

    private fun resultHeadline(o: GoOutcome): String = when {
        hotSeat -> GoFriend.headline(o)
        o.blackWins == null -> "It's a draw!"
        o.blackWins == playerBlack -> "You won!"
        nearby != null -> "Your friend won this time."
        else -> "$botName won this time."
    }

    private fun points(n: Double): String = if (n == Math.floor(n)) n.toInt().toString() else "%.1f".format(java.util.Locale.US, n)

    private fun resultExplanation(o: GoOutcome): String {
        if (hotSeat) return GoFriend.explanation(o, target)
        val won = o.blackWins != null && o.blackWins == playerBlack
        return when (o.reason) {
            GoEndReason.STUCK -> "Nobody could play any more, so nobody wins."
            GoEndReason.CAPTURES -> {
                val n = if (target == 1) "a stone" else stones(target)
                if (won) "You were the first to capture $n. Well done!" else "$botName was the first to capture $n. Want a rematch?"
            }
            GoEndReason.SCORE -> {
                // Each side's stones and the empty space only it surrounds, and White gets komi for moving second.
                val white = "${points(o.white.toDouble())} plus ${points(o.komi)} for going second"
                val mine = if (playerBlack) points(o.black.toDouble()) else "${points(o.white + o.komi)} ($white)"
                val theirs = if (playerBlack) "${points(o.white + o.komi)} ($white)" else points(o.black.toDouble())
                buildString {
                    append("You had $mine points. $botName had $theirs. ")
                    append(if (won) "You win by ${points(o.margin)}!" else "$botName wins by ${points(o.margin)}.")
                    if (o.dead.isNotEmpty()) append(" Stones that couldn't live are faded, and were taken off before counting.")
                }
            }
        }
    }

    companion object {
        /** How long an animal takes at least before it plays, so the child can follow what happened. Tests set it to 0. */
        var minThinkMs = 650L

        private val YOUR_TURN = listOf("Your turn!", "Your move! Take your time.", "What will you do next?", "Your turn. Look for stones in atari!")

        private val TIPS = listOf(
            "Tip: Stones on the edge and in the corners have fewer liberties, so they are easier to capture.",
            "Tip: Stones that touch each other make a group, and the group shares its liberties.",
            "Tip: Before you play, count the liberties of the stones nearby.",
            "Tip: When a stone is in atari, you can run away or capture it. Don't wait!",
            "Tip: A group with two eyes can never be captured.",
        )

        private val FULL_TIPS = listOf(
            "Tip: Territory is the empty space you surround. Try to surround more than the other side!",
            "Tip: When nothing useful is left to play, tap Pass. If we both pass, we count.",
        )
    }
}
