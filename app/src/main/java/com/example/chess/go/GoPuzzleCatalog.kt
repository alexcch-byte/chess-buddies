package com.example.chess.go

import com.example.chess.lessons.LessonUnit

/**
 * The Go puzzle ladder behind the Go Puzzles menu. Every picture and sentence here matches the web copy in
 * docs/play/js/lessons/go-puzzles.js (the web tests compare them): change both together.
 */
object GoPuzzleCatalog {

    private fun c(rows: List<String>, instruction: String, goal: GoGoal, label: String, solved: String, wrong: String? = null) =
        GoChallenge(rows, instruction, goal, label, solved, wrong)

    private val gpCapture = GoLesson(
        id = "gp_capture",
        title = "Capture in One",
        tagline = "Find the stone to take",
        icon = Stone.BLACK,
        intro = listOf(
            "Time for some real puzzles! You play Black, and it's your move. There is one best move to find.",
            "In these puzzles, count the liberties of every White stone. Only one of them can be captured right now.",
        ),
        challenges = listOf(
            c(
                listOf(".......", "...X...", "..XO...", "...X...", ".......", ".......", "......O"),
                "Two White stones are on the board, but only one can be captured. Find it!",
                GoGoal.Capture(1),
                "Capture a stone",
                "That White stone had just one liberty, so filling it captured the stone.",
                "That doesn't capture anything. Count each White stone's liberties and look for one that has only one left!",
            ),
            c(
                listOf(".......", ".X.....", "XOX....", ".......", ".......", ".......", "......O"),
                "Which White stone has only one liberty left? Capture it!",
                GoGoal.Capture(1),
                "Capture a stone",
                "The stone on the edge only had one liberty left. The other stone still had room.",
                "That doesn't capture anything. Count each White stone's liberties and look for one that has only one left!",
            ),
            c(
                listOf("......O", ".......", "OX.....", "X.O....", ".......", ".......", "......."),
                "Look at the edge. Which White stone can you capture?",
                GoGoal.Capture(1),
                "Capture a stone",
                "Stones on the edge are easier to surround, because the edge takes away a liberty.",
                "That doesn't capture anything. Count each White stone's liberties and look for one that has only one left!",
            ),
            c(
                listOf("..O....", "..X....", "...X...", "..XOX..", ".......", ".......", "......."),
                "Find the White stone you can capture. Careful, the stone at the top is a decoy!",
                GoGoal.Capture(1),
                "Capture a stone",
                "The stone in the middle was surrounded on three sides. The one at the top still had two liberties.",
                "That doesn't capture anything. Count each White stone's liberties and look for one that has only one left!",
            ),
            c(
                listOf("......O", ".......", "....XX.", "...XOOX", ".....X.", ".......", "......."),
                "A White group has one liberty left. Capture the whole group!",
                GoGoal.Capture(2),
                "Capture the group",
                "A group dies together: when its last liberty is filled, every stone in it is captured.",
                "That doesn't capture anything. Count each White stone's liberties and look for one that has only one left!",
            ),
            c(
                listOf(".......", ".......", ".......", "XX.....", "OO.....", "XXXOX..", "......."),
                "Two White stones stand side by side. Can you capture them both?",
                GoGoal.Capture(2),
                "Capture the group",
                "The two stones shared one last liberty. The single stone on the bottom still has two.",
                "That doesn't capture anything. Count each White stone's liberties and look for one that has only one left!",
            ),
        ),
        puzzles = true,
    )

    private val gpAtari = GoLesson(
        id = "gp_atari",
        title = "Atari!",
        tagline = "Squeeze, but stay safe",
        icon = Stone.WHITE,
        intro = listOf(
            "Atari means a stone has only one liberty left. Now you have to make it happen!",
            "To put a stone in atari, take away a liberty from a stone that has two. But look out: don't put your own stone in atari!",
        ),
        challenges = listOf(
            c(
                listOf(".......", ".......", ".O.....", "OX.....", ".......", ".......", "......."),
                "Put a White stone in atari. Be careful where you play!",
                GoGoal.Atari,
                "Make an atari",
                "Black took the liberty from the safe side. The other point would have put your own stone in atari.",
                "Not quite. Take a liberty away from a White stone that has just two, and keep your own stone safe!",
            ),
            c(
                listOf(".......", "OX.....", ".......", ".......", ".......", ".......", "....O.."),
                "Put the White stone on the edge in atari, without putting yourself in danger.",
                GoGoal.Atari,
                "Make an atari",
                "In the corner your stone would have only one liberty. The point on the side keeps you safe.",
                "Not quite. Take a liberty away from a White stone that has just two, and keep your own stone safe!",
            ),
            c(
                listOf(".....O.", ".....X.", "....O..", ".......", ".......", ".......", "......."),
                "Atari! One of the two ways is a trap for you. Find the safe one.",
                GoGoal.Atari,
                "Make an atari",
                "A stone in the corner has just two liberties, so putting it there is risky.",
                "Not quite. Take a liberty away from a White stone that has just two, and keep your own stone safe!",
            ),
            c(
                listOf(".......", ".......", ".......", ".X.....", "OOX....", "X......", "......."),
                "Two White stones are connected. Put the group in atari!",
                GoGoal.Atari,
                "Make an atari",
                "A group can be put in atari too. It shares its liberties, so take one of its last two.",
                "Not quite. Take a liberty away from a White stone that has just two, and keep your own stone safe!",
            ),
            c(
                listOf(".......", ".......", ".......", ".....X.", "...XOO.", "....XX.", "......."),
                "Put this White group in atari with one stone.",
                GoGoal.Atari,
                "Make an atari",
                "The group had two liberties. After your stone it has just one.",
                "Not quite. Take a liberty away from a White stone that has just two, and keep your own stone safe!",
            ),
        ),
        puzzles = true,
    )

    private val gpDouble = GoLesson(
        id = "gp_double",
        title = "Double Trouble",
        tagline = "Two ataris at once",
        icon = Stone.WHITE,
        intro = listOf(
            "A double atari puts two White groups in atari with one stone! White can only save one of them, so you capture the other.",
            "Look for a point that touches two White groups that each have only two liberties.",
        ),
        challenges = listOf(
            c(
                listOf(".......", ".......", ".XOX...", "XO.....", ".......", ".......", "......."),
                "Find the point that puts two White stones in atari at once!",
                GoGoal.DoubleAtari,
                "Make a double atari",
                "Both stones now have one liberty. White can only save one.",
                "That doesn't put two White groups in atari at once. Look for one point that touches two groups with only two liberties each.",
            ),
            c(
                listOf(".......", ".......", "X.X....", "O.OX...", ".......", ".......", "......."),
                "Two White stones, one move. Make a double atari!",
                GoGoal.DoubleAtari,
                "Make a double atari",
                "One stone in the gap took a liberty from both White stones.",
                "That doesn't put two White groups in atari at once. Look for one point that touches two groups with only two liberties each.",
            ),
            c(
                listOf(".......", ".......", "...X...", "...OX..", "....OX.", ".......", "......."),
                "Find the double atari.",
                GoGoal.DoubleAtari,
                "Make a double atari",
                "A double atari wins at least one stone, because White can't save both.",
                "That doesn't put two White groups in atari at once. Look for one point that touches two groups with only two liberties each.",
            ),
            c(
                listOf(".......", ".......", "..XO...", "...XO..", "....X..", ".......", "......."),
                "Put both White stones in atari with a single move.",
                GoGoal.DoubleAtari,
                "Make a double atari",
                "Great! Both stones are in atari now.",
                "That doesn't put two White groups in atari at once. Look for one point that touches two groups with only two liberties each.",
            ),
        ),
        puzzles = true,
    )

    private val gpEscape = GoLesson(
        id = "gp_escape",
        title = "Save Your Stones",
        tagline = "Don't get captured",
        icon = Stone.BLACK,
        intro = listOf(
            "Now it's your stone in danger! When a stone is in atari, extend it to give it more liberties.",
            "Count the liberties of the group after your move. Two or more is safe for now.",
        ),
        challenges = listOf(
            c(
                listOf(".......", "O......", "XO.....", ".......", ".......", ".......", "......."),
                "Your Black stone is in atari. Save it!",
                GoGoal.Escape("a3"),
                "Save your stone",
                "Extending down the edge gave the group two liberties.",
                "Your stone still has just one liberty, so White can capture it. Find a move that gives it more room!",
            ),
            c(
                listOf(".......", ".......", ".......", ".......", ".......", "...O...", "..OX..."),
                "Your stone on the edge is in atari. Find a way out!",
                GoGoal.Escape("d7"),
                "Save your stone",
                "Extending along the edge was the only way to get more liberties.",
                "Your stone still has just one liberty, so White can capture it. Find a move that gives it more room!",
            ),
            c(
                listOf(".......", ".......", ".......", ".......", "OXOO...", ".O.....", "......."),
                "White has your stone almost surrounded. Save it!",
                GoGoal.Escape("b5"),
                "Save your stone",
                "Extending to the open side gave your stone room to breathe.",
                "Your stone still has just one liberty, so White can capture it. Find a move that gives it more room!",
            ),
            c(
                listOf(".......", ".......", ".....OO", "......X", "......O", ".......", "......."),
                "Your stone has been squeezed against the edge. Save it!",
                GoGoal.Escape("g4"),
                "Save your stone",
                "Stepping out toward the middle gave the stone more liberties.",
                "Your stone still has just one liberty, so White can capture it. Find a move that gives it more room!",
            ),
            c(
                listOf(".......", ".......", ".......", ".......", ".......", ".....OX", ".....OX"),
                "A group of two Black stones is in trouble. Can you save it?",
                GoGoal.Escape("g6"),
                "Save your stone",
                "Extending the group up the edge gave it a way out.",
                "Your stone still has just one liberty, so White can capture it. Find a move that gives it more room!",
            ),
        ),
        puzzles = true,
    )

    private val gpConnect = GoLesson(
        id = "gp_connect",
        title = "Stay Connected",
        tagline = "Don't get cut apart",
        icon = Stone.WHITE,
        intro = listOf(
            "Two stones that touch only at a corner are not connected. White can push in between and cut them apart!",
            "To connect them, play on one of the points that touch both stones. Look for the one White hasn't taken.",
        ),
        challenges = listOf(
            c(
                listOf(".......", ".X.....", ".OX....", ".......", ".......", ".......", "......."),
                "White could cut your two stones apart. Connect them!",
                GoGoal.Connect("b2", "c3"),
                "Connect the stones",
                "White already had one of the two cutting points, so you had to take the other.",
                "Your stones can still be cut apart. Find a move that joins them into one group!",
            ),
            c(
                listOf(".......", ".......", ".......", ".......", ".......", "...OX..", "...X..."),
                "Join your two stones into one group.",
                GoGoal.Connect("e6", "d7"),
                "Connect the stones",
                "Now the stones are one group. White can't push between them any more.",
                "Your stones can still be cut apart. Find a move that joins them into one group!",
            ),
            c(
                listOf(".......", ".......", ".......", ".......", ".X.....", "XO.....", "......."),
                "Your stones are only touching at a corner. Connect them!",
                GoGoal.Connect("b5", "a6"),
                "Connect the stones",
                "A connected group has more liberties and is much harder to capture.",
                "Your stones can still be cut apart. Find a move that joins them into one group!",
            ),
            c(
                listOf("..X....", ".XO....", "..O....", ".......", ".......", ".......", "......."),
                "White is pushing in. Connect your two stones!",
                GoGoal.Connect("c1", "b2"),
                "Connect the stones",
                "You connected at the point White hadn't taken yet.",
                "Your stones can still be cut apart. Find a move that joins them into one group!",
            ),
        ),
        puzzles = true,
    )

    private val gpNet = GoLesson(
        id = "gp_net",
        title = "Nets",
        tagline = "Trap a runaway stone",
        icon = Stone.BLACK,
        intro = listOf(
            "Sometimes a stone can't be captured right away, but it can't escape either! A net traps it in two moves.",
            "Find the first move. Then White will try to run, and you capture it with your second move.",
        ),
        challenges = listOf(
            c(
                listOf(".......", ".......", ".......", ".......", ".......", ".....XO", "......."),
                "Trap the White stone on the edge so it can't get away. Capture it in two moves!",
                GoGoal.CaptureInTwo("g6", "g5"),
                "Trap the stone",
                "Whichever way White ran, there was no room left, and Black captured it.",
                "That doesn't trap the stone. Find the move that leaves White with nowhere to run.",
            ),
            c(
                listOf(".......", ".......", ".......", ".X.....", ".OX....", "X......", "......."),
                "The White stone isn't in atari yet. Find the move that traps it!",
                GoGoal.CaptureInTwo("b5", "b6"),
                "Trap the stone",
                "Your first stone closed the exit. The stone had nowhere to go.",
                "That doesn't trap the stone. Find the move that leaves White with nowhere to run.",
            ),
            c(
                listOf(".......", ".....X.", "....XO.", "......X", ".......", ".......", "......."),
                "Trap this White stone. It will try to run, so plan two moves ahead!",
                GoGoal.CaptureInTwo("f3", "f4"),
                "Trap the stone",
                "A net doesn't chase the stone. It closes the door ahead of it.",
                "That doesn't trap the stone. Find the move that leaves White with nowhere to run.",
            ),
            c(
                listOf(".......", ".......", ".......", ".......", "...X...", "..XO...", "...OX.."),
                "Catch the White stones before they run away!",
                GoGoal.CaptureInTwo("d7", "e6"),
                "Trap the stone",
                "You blocked the only way out, so White couldn't make enough liberties.",
                "That doesn't trap the stone. Find the move that leaves White with nowhere to run.",
            ),
            c(
                listOf(".......", ".......", ".......", "......X", ".......", ".....XO", "......O"),
                "A tricky one near the corner. Trap the White stones in two moves!",
                GoGoal.CaptureInTwo("g6", "g5 f7"),
                "Trap the stone",
                "Near the edge there is little room to run, and your net took it all.",
                "That doesn't trap the stone. Find the move that leaves White with nowhere to run.",
            ),
        ),
        puzzles = true,
    )

    private val gpLive = GoLesson(
        id = "gp_live",
        title = "Make Two Eyes",
        tagline = "Live forever",
        icon = Stone.WHITE,
        intro = listOf(
            "You learned that two eyes make a group safe. Now find the move that makes them!",
            "Look at the empty points inside your group. Which point splits them into two separate eyes?",
        ),
        challenges = listOf(
            c(
                listOf("..XO.", ".XXO.", "XXO..", "OO...", "....."),
                "This Black group has an eye space in the corner. Make two eyes!",
                GoGoal.TwoEyes("c1"),
                "Make two eyes",
                "The stone in the corner split the space into two eyes.",
                "That leaves just one eye. Look for the point that splits the empty space into two separate eyes.",
            ),
            c(
                listOf(".....", "...OO", "..OXX", ".OXX.", ".OX.."),
                "The same shape, turned around. Make two eyes!",
                GoGoal.TwoEyes("d3"),
                "Make two eyes",
                "Turned around it's the same idea: play in the middle of the eye space.",
                "That leaves just one eye. Look for the point that splits the empty space into two separate eyes.",
            ),
            c(
                listOf("XX...XX", "XXXXXXX", "OOOOOOO", ".......", ".......", ".......", "......."),
                "Three empty points in a row inside your group. Make two eyes!",
                GoGoal.TwoEyes("a1"),
                "Make two eyes",
                "The stone in the middle split three points into two eyes.",
                "That leaves just one eye. Look for the point that splits the empty space into two separate eyes.",
            ),
            c(
                listOf(".OX..", ".OXX.", "..OXX", "...OO", "....."),
                "Now the eye space is in the other corner. Make two eyes!",
                GoGoal.TwoEyes("c1"),
                "Make two eyes",
                "Whatever corner it is in, the middle point of the eye space makes two eyes.",
                "That leaves just one eye. Look for the point that splits the empty space into two separate eyes.",
            ),
            c(
                listOf("XXO....", "XXO....", ".XO....", ".XO....", ".XO....", "XXO....", "XXO...."),
                "Three empty points in a column. Make two eyes!",
                GoGoal.TwoEyes("a1"),
                "Make two eyes",
                "Two separate eyes: now White can never capture this group.",
                "That leaves just one eye. Look for the point that splits the empty space into two separate eyes.",
            ),
        ),
        puzzles = true,
    )

    private val gpKill = GoLesson(
        id = "gp_kill",
        title = "Kill the Group",
        tagline = "Take the key point",
        icon = Stone.BLACK,
        intro = listOf(
            "Now the other side of the coin: stop White from making two eyes!",
            "Take the point in the middle of White's eye space first. Then White can't split it into two eyes.",
        ),
        challenges = listOf(
            c(
                listOf("..OX.", ".OOX.", "OOX..", "XX...", "....."),
                "White's group has one eye space in the corner. Stop White from making two eyes!",
                GoGoal.KillEyes("c1"),
                "Take the key point",
                "You took the key point, so White can't make two eyes.",
                "White can still make two eyes. Play in the middle of the eye space first!",
            ),
            c(
                listOf(".....", "...XX", "..XOO", ".XOO.", ".XO.."),
                "The same trick, turned around. Take the key point!",
                GoGoal.KillEyes("d3"),
                "Take the key point",
                "The key point is in the middle of the eye space.",
                "White can still make two eyes. Play in the middle of the eye space first!",
            ),
            c(
                listOf("OO...OO", "OOOOOOO", "XXXXXXX", ".......", ".......", ".......", "......."),
                "White has three empty points in a row. Take the key point!",
                GoGoal.KillEyes("a1"),
                "Take the key point",
                "The middle point is the only one that stops two eyes.",
                "White can still make two eyes. Play in the middle of the eye space first!",
            ),
            c(
                listOf("OOX....", "OOX....", ".OX....", ".OX....", ".OX....", "OOX....", "OOX...."),
                "Three points in a column. Stop White from living!",
                GoGoal.KillEyes("a1"),
                "Take the key point",
                "Whatever White plays now, it can't make two eyes.",
                "White can still make two eyes. Play in the middle of the eye space first!",
            ),
        ),
        puzzles = true,
    )

    val units: List<LessonUnit<GoLesson>> = listOf(
        LessonUnit("Capturing", "🎯", listOf(gpCapture, gpAtari, gpDouble)),
        LessonUnit("Defending", "🛡️", listOf(gpEscape, gpConnect)),
        LessonUnit("Traps and Eyes", "🧠", listOf(gpNet, gpLive, gpKill)),
    )

    val lessons: List<GoLesson> = units.flatMap { it.lessons }

    fun byId(id: String): GoLesson? = lessons.firstOrNull { it.id == id }

    /** The lesson after [id], or null after the last one. */
    fun nextAfter(id: String): GoLesson? {
        val i = lessons.indexOfFirst { it.id == id }
        return if (i < 0) null else lessons.getOrNull(i + 1)
    }
}
