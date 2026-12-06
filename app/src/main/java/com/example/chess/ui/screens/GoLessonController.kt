package com.example.chess.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.example.chess.audio.SoundFx
import com.example.chess.audio.SoundFx.Effect
import com.example.chess.data.ProgressStore
import com.example.chess.go.GoChallenge
import com.example.chess.go.GoError
import com.example.chess.go.GoGoal
import com.example.chess.go.GoLesson
import com.example.chess.go.GoLessonCatalog
import com.example.chess.go.GoPosition
import com.example.chess.go.GoPuzzleCatalog
import com.example.chess.go.GoResult
import com.example.chess.go.GoRules
import com.example.chess.go.GoSolver
import com.example.chess.go.Stone
import com.example.chess.lessons.LessonInfo
import com.example.chess.ui.board.GoBoard
import com.example.chess.ui.board.GoDecor
import com.example.chess.ui.components.Mood
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Runs one Go lesson. The child always plays Black. Port of controllers/lesson-go.js. */
class GoLessonController(
    override val lesson: GoLesson,
    private val scope: CoroutineScope,
    private val sound: SoundFx,
    private val progress: ProgressStore,
) : LessonSession {
    override var phase by mutableStateOf(LessonPhase.INTRO)
        private set
    override var introPage by mutableIntStateOf(0)
        private set
    override var index by mutableIntStateOf(0)
        private set
    var position by mutableStateOf(lesson.challenges.first().position)
        private set

    /** For "place on the stars": the stars still to cover. */
    var starsLeft by mutableStateOf<Set<Int>>(emptySet())
        private set

    /** For "tap the points": the points found so far. */
    var marked by mutableStateOf<Set<Int>>(emptySet())
        private set
    override var moves by mutableIntStateOf(0)
        private set
    override var coachText by mutableStateOf(lesson.intro.first())
        private set
    override var mood by mutableStateOf(Mood.NORMAL)
        private set
    var lastMove by mutableStateOf<Int?>(null)
        private set
    var hint by mutableStateOf<Int?>(null)
        private set
    var wrongPoint by mutableStateOf<Int?>(null)
        private set
    override var earned by mutableIntStateOf(0)
        private set

    private var mistakes = 0
    private var usedHint = false

    /** For a net: 0 while the first move is still to be found, 1 once White has answered. */
    private var stage = 0
    private var job: Job? = null

    /** Changes whenever a challenge (re)starts, so late timers can be ignored. */
    private var token = 0

    val challenge: GoChallenge get() = lesson.challenges[index]
    override val challengeCount: Int get() = lesson.challenges.size
    override val isLastIntroPage: Boolean get() = introPage == lesson.intro.lastIndex

    /** Go lessons have no "Moves / Best" counter. */
    override val par: Int? get() = null
    override val isMultiMove: Boolean get() = false

    override val goalLabel: String
        get() = when (challenge.goal) {
            is GoGoal.PlaceOn -> "⭐ ${challenge.points.size - starsLeft.size} of ${challenge.points.size} stars"
            is GoGoal.Mark -> "${challenge.label}: ${marked.size} of ${challenge.points.size}"
            is GoGoal.CaptureInTwo -> if (stage == 1) "Now capture it!" else challenge.label
            else -> challenge.label
        }

    /** What the board shows besides the stones. */
    val decor: GoDecor
        get() = GoDecor(
            lastMove = lastMove,
            stars = starsLeft,
            marks = marked,
            hint = hint,
            wrongPoint = wrongPoint,
            dots = if (phase == LessonPhase.INTRO) lesson.demoPoints else emptySet(),
        )

    override fun nextIntroPage() {
        if (isLastIntroPage) {
            startChallenge(0)
        } else {
            introPage++
            coachText = lesson.intro[introPage]
        }
    }

    override fun skipIntro() = startChallenge(0)
    override fun restartChallenge() = startChallenge(index)

    override fun nextChallenge() {
        if (index + 1 < challengeCount) {
            startChallenge(index + 1)
        } else {
            phase = LessonPhase.FINISHED
            mood = Mood.HAPPY
            coachText = if (lesson.puzzles) "You solved every puzzle in \"${lesson.title}\"! Sharp thinking!"
            else "You finished \"${lesson.title}\"! You're getting good at Go!"
            sound.play(Effect.WIN)
        }
    }

    fun startChallenge(i: Int) {
        job?.cancel()
        token++
        index = i
        mistakes = 0
        usedHint = false
        stage = 0
        resetBoard()
        val c = challenge
        position = c.position
        starsLeft = if (c.goal is GoGoal.PlaceOn) c.points else emptySet()
        coachText = c.instruction
        mood = Mood.NORMAL
        phase = LessonPhase.PLAYING
    }

    private fun resetBoard() {
        moves = 0
        hint = null
        wrongPoint = null
        lastMove = null
        marked = emptySet()
    }

    override fun showHint() {
        if (phase != LessonPhase.PLAYING) return
        usedHint = true
        val goal = challenge.goal
        val point = when (goal) {
            is GoGoal.PlaceOn -> starsLeft.minOrNull()
            is GoGoal.Mark -> (challenge.points - marked).minOrNull()
            is GoGoal.CaptureInTwo -> netHint()
            else -> GoSolver.solveOneShot(challenge)
        } ?: return
        hint = point
        mood = Mood.NORMAL
        coachText = if (goal is GoGoal.Mark) "Look at the green circle. That's one of the points!" else "Look at the green circle. Place your stone there!"
    }

    /** The first of the net's first moves, or (once White has answered) a move that captures the stone. */
    private fun netHint(): Int? {
        if (stage == 0) return challenge.points.minOrNull()
        for (i in 0 until position.pointCount) {
            val r = position.play(i)
            if (r.ok && r.position!![challenge.target] != Stone.WHITE) return i
        }
        return null
    }

    /** The child tapped a crossing. */
    fun onPoint(i: Int) {
        if (phase != LessonPhase.PLAYING) return
        hint = null
        wrongPoint = null
        when (challenge.goal) {
            is GoGoal.PlaceOn -> placeOnStar(i)
            is GoGoal.Mark -> markPoint(i)
            is GoGoal.CaptureInTwo -> netStep(i)
            else -> playMove(i)
        }
    }

    private fun placeOnStar(i: Int) {
        if (i !in starsLeft) {
            sound.play(Effect.ILLEGAL)
            mood = Mood.NORMAL
            coachText = if (position[i] != Stone.EMPTY) GoRules.explain(GoError.OCCUPIED) else "Put your stone on a star!"
            return
        }
        position = position.play(i).position!!.withToPlay(Stone.BLACK)
        lastMove = i
        moves++
        val left = starsLeft - i
        starsLeft = left
        sound.play(Effect.MOVE)
        if (left.isEmpty()) {
            solved()
            return
        }
        mood = Mood.NORMAL
        coachText = if (left.size == 1) "Nice! Just 1 more star." else "Nice! ${left.size} more stars to go."
    }

    private fun markPoint(i: Int) {
        if (i in marked) return
        val points = challenge.points
        if (i in points) {
            marked = marked + i
            sound.play(Effect.STAR)
            if (marked.size == points.size) {
                solved()
                return
            }
            mood = Mood.NORMAL
            val left = points.size - marked.size
            coachText = if (left == 1) "Yes! Just 1 more to find." else "Yes! $left more to find."
            return
        }
        // Not one of the points: say so, flash the point, and let the child carry on.
        val my = token
        mistakes++
        mood = Mood.OOPS
        wrongPoint = i
        coachText = challenge.wrongText ?: "Not quite. Try another point!"
        sound.play(Effect.OOPS)
        job = scope.launch {
            delay(900)
            if (token == my && wrongPoint == i) wrongPoint = null
        }
    }

    private fun playMove(i: Int) {
        val goal = challenge.goal
        val before = position
        val r = before.play(i)
        if (goal is GoGoal.BreakRule && i == challenge.target && !r.ok && r.error == goal.rule) {
            lastMove = null
            sound.play(Effect.ILLEGAL)
            solved()
            return
        }
        if (!r.ok) {
            illegalTap(i, r.error!!)
            return
        }
        position = r.position!!.withToPlay(Stone.BLACK)
        lastMove = i
        moves++
        sound.play(if (r.captured.isNotEmpty()) Effect.CAPTURE else Effect.MOVE)
        if (GoRules.solves(challenge, before, i, r)) {
            solved()
            return
        }
        wrongAnswer(i, r)
    }

    /** A move the rules don't allow: explain it, and let the child try again. It isn't counted as a mistake. */
    private fun illegalTap(i: Int, error: GoError) {
        val my = token
        sound.play(Effect.ILLEGAL)
        mood = Mood.OOPS
        wrongPoint = i
        coachText = GoRules.explain(error)
        job = scope.launch {
            delay(900)
            if (token == my && wrongPoint == i) wrongPoint = null
        }
    }

    /** A net, in two steps: the first move has to trap the stone, then White runs, then the child captures it. */
    private fun netStep(i: Int) {
        val r = position.play(i)
        if (!r.ok) {
            illegalTap(i, r.error!!)
            return
        }
        val my = token
        position = r.position!!.withToPlay(Stone.BLACK)
        lastMove = i
        moves++
        sound.play(if (r.captured.isNotEmpty()) Effect.CAPTURE else Effect.MOVE)
        if (stage == 0 && i in challenge.points) {
            stage = 1
            phase = LessonPhase.BUSY
            mood = Mood.NORMAL
            coachText = "Good move! White has to answer…"
            job = scope.launch {
                delay(900)
                if (token != my) return@launch
                val reply = GoRules.netReply(position, challenge.target)
                if (reply >= 0) {
                    val w = position.withToPlay(Stone.WHITE).play(reply)
                    position = w.position!!.withToPlay(Stone.BLACK)
                    lastMove = reply
                    sound.play(if (w.captured.isNotEmpty()) Effect.CAPTURE else Effect.MOVE)
                }
                delay(500)
                if (token != my) return@launch
                phase = LessonPhase.PLAYING
                coachText = if (reply >= 0) "White tried to run. Now capture the stone!" else "White passed. Now capture the stone!"
            }
            return
        }
        if (stage == 1 && position[challenge.target] != Stone.WHITE) {
            solved()
            return
        }
        mistakes++
        phase = LessonPhase.BUSY
        mood = Mood.OOPS
        coachText = if (stage == 0) (challenge.wrongText ?: "That doesn't trap the stone. Try again!") else "The stone got away. Let's try again from the start!"
        wrongPoint = i
        job = scope.launch {
            sound.play(Effect.OOPS)
            delay(1300)
            if (token == my) retry()
        }
    }

    private fun wrongAnswer(i: Int, result: GoResult) {
        val my = token
        mistakes++
        phase = LessonPhase.BUSY
        mood = Mood.OOPS
        coachText = GoRules.wrongAnswerText(challenge, i, result)
        wrongPoint = i
        job = scope.launch {
            sound.play(Effect.OOPS)
            delay(900)
            if (token != my) return@launch
            val punished = punish()
            delay(if (punished) 1100 else 500)
            if (token != my) return@launch
            retry()
        }
    }

    /** If White can now capture one of Black's stones, show it happening. */
    private fun punish(): Boolean {
        val white = position.withToPlay(Stone.WHITE)
        var bestPoint = -1
        var best: GoResult? = null
        for (p in 0 until white.pointCount) {
            val r = white.play(p)
            if (r.ok && r.captured.isNotEmpty() && (best == null || r.captured.size > best.captured.size)) {
                bestPoint = p
                best = r
            }
        }
        val chosen = best ?: return false
        position = chosen.position!!.withToPlay(Stone.BLACK)
        lastMove = bestPoint
        wrongPoint = null
        sound.play(Effect.CAPTURE)
        return true
    }

    /** Back to the start of the current challenge, keeping the mistake count. */
    private fun retry() {
        resetBoard()
        stage = 0
        val c = challenge
        position = c.position
        starsLeft = if (c.goal is GoGoal.PlaceOn) c.points else emptySet()
        phase = LessonPhase.PLAYING
    }

    private fun solved() {
        phase = LessonPhase.SOLVED
        var stars = 3 - mistakes
        if (usedHint) stars = minOf(stars, 2)
        earned = stars.coerceIn(1, 3)
        progress.recordStars(lesson.id, index, earned)
        hint = null
        wrongPoint = null
        mood = Mood.HAPPY
        coachText = "${PRAISE.random()} ${challenge.solvedText}"
        sound.play(Effect.SUCCESS)
    }

    private companion object {
        val PRAISE = listOf("Great job!", "You did it!", "Super smart move!", "Wow, you're a natural!", "Fantastic!", "That's the way!")
    }
}

@Composable
fun GoLessonScreen(
    lesson: GoLesson,
    progress: ProgressStore,
    sound: SoundFx,
    onNextLesson: (LessonInfo) -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val c = remember(lesson.id) { GoLessonController(lesson, scope, sound, progress) }
    val next = if (lesson.puzzles) GoPuzzleCatalog.nextAfter(lesson.id) else GoLessonCatalog.nextAfter(lesson.id)
    LessonScreen(c, progress, next, onNextLesson, onBack) { modifier ->
        GoBoard(
            position = c.position,
            onPoint = c::onPoint,
            modifier = modifier,
            interactive = c.phase == LessonPhase.PLAYING,
            decor = c.decor,
        )
    }
}
