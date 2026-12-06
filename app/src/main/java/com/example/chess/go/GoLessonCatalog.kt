package com.example.chess.go

import com.example.chess.lessons.LessonUnit

/**
 * The Go lessons, in the order children should learn them. Every picture and sentence here matches the web copy in
 * docs/play/js/lessons/go-lessons.js (the web tests compare them): change both together.
 */
object GoLessonCatalog {

    private fun c(rows: List<String>, instruction: String, goal: GoGoal, label: String, solved: String, wrong: String? = null) =
        GoChallenge(rows, instruction, goal, label, solved, wrong)

    private val goStones = GoLesson(
        id = "go_stones",
        title = "Stones and Points",
        tagline = "Where stones go",
        icon = Stone.BLACK,
        intro = listOf(
            "Welcome to Go! Two players take turns placing stones: Black goes first, then White. The goal is to surround more space than your opponent.",
            "Stones go on the points where the lines cross, not inside the squares. Once a stone is placed, it never moves!",
            "Let's practice. Tap each star to put a stone on that point.",
        ),
        challenges = listOf(
            c(
                listOf(".....", ".....", ".....", ".....", "....."),
                "Tap the star to place your first stone.",
                GoGoal.PlaceOn("c3"),
                "Place a stone",
                "Your first stone! It sits right on a crossing of the lines.",
            ),
            c(
                listOf(".......", ".......", ".......", ".......", ".......", ".......", "......."),
                "Boards come in different sizes. Place a stone on every star.",
                GoGoal.PlaceOn("b2 f2 d6"),
                "Place the stones",
                "Stones always go on the points where lines cross.",
            ),
            c(
                listOf(".........", ".........", ".........", ".........", ".........", ".........", ".........", ".........", "........."),
                "On a 9x9 board the five dots are called star points. Cover every star!",
                GoGoal.PlaceOn("c3 g3 e5 c7 g7"),
                "Place the stones",
                "Those dots are only markers. They help you find your way around the board.",
            ),
        ),
    )

    private val goLiberties = GoLesson(
        id = "go_liberties",
        title = "Liberties",
        tagline = "Room to breathe",
        icon = Stone.WHITE,
        intro = listOf(
            "Every stone needs room to breathe! The empty points right next to a stone, straight up, down, left and right, are its liberties.",
            "A stone in the middle has four liberties. On the edge it has three, and in a corner only two. Diagonal points don't count!",
            "Stones that touch join into a group, and the group shares its liberties. And a stone from the other side takes a liberty away.",
        ),
        challenges = listOf(
            c(
                listOf(".....", ".....", "..X..", ".....", "....."),
                "Tap every liberty of the Black stone.",
                GoGoal.Mark("c2 b3 d3 c4"),
                "Tap the liberties",
                "A stone in the middle has four liberties.",
                "Liberties are the empty points right next to a stone: straight up, down, left or right. Not diagonal, and not points that already have a stone!",
            ),
            c(
                listOf(".....", ".....", "X....", ".....", "....."),
                "This stone is on the edge. Tap its liberties.",
                GoGoal.Mark("a2 b3 a4"),
                "Tap the liberties",
                "On the edge there is one fewer point to breathe: just three.",
                "Liberties are the empty points right next to a stone: straight up, down, left or right. Not diagonal, and not points that already have a stone!",
            ),
            c(
                listOf("X....", ".....", ".....", ".....", "....."),
                "Now a stone in the corner. Tap its liberties.",
                GoGoal.Mark("b1 a2"),
                "Tap the liberties",
                "In a corner a stone has only two liberties, so it is easy to surround.",
                "Liberties are the empty points right next to a stone: straight up, down, left or right. Not diagonal, and not points that already have a stone!",
            ),
            c(
                listOf(".....", ".....", ".XX..", ".....", "....."),
                "These two stones touch, so they are a group. Tap all of the group's liberties.",
                GoGoal.Mark("b2 c2 a3 d3 b4 c4"),
                "Tap the liberties",
                "Touching stones share their liberties: this group has six.",
                "Liberties are the empty points right next to a stone: straight up, down, left or right. Not diagonal, and not points that already have a stone!",
            ),
            c(
                listOf(".....", ".....", "..XO.", ".....", "....."),
                "A White stone is next to the Black stone. Tap the Black stone's liberties.",
                GoGoal.Mark("c2 b3 c4"),
                "Tap the liberties",
                "The White stone sits on one of the points, so Black has just three liberties left.",
                "Liberties are the empty points right next to a stone: straight up, down, left or right. Not diagonal, and not points that already have a stone!",
            ),
        ),
        demo = "c2 b3 d3 c4",
    )

    private val goCapture = GoLesson(
        id = "go_capture",
        title = "Capturing Stones",
        tagline = "Surround and take",
        icon = Stone.WHITE,
        intro = listOf(
            "When a stone has no liberties left, it is captured and taken off the board.",
            "To capture a stone, surround it: fill all of its liberties with your own stones. You only need to place the last one!",
            "Find the White stone with one liberty left, and take it.",
        ),
        challenges = listOf(
            c(
                listOf(".....", "..X..", ".XO..", "..X..", "....."),
                "The White stone has just one liberty left. Capture it!",
                GoGoal.Capture(1),
                "Capture a stone",
                "No liberties left, so the stone is captured and taken away.",
            ),
            c(
                listOf(".....", "X....", "O....", "X....", "....."),
                "Stones on the edge are easier to capture. Take the White stone!",
                GoGoal.Capture(1),
                "Capture a stone",
                "On the edge there are fewer liberties to fill.",
            ),
            c(
                listOf("OX...", ".....", ".....", ".....", "....."),
                "A stone in the corner has only two liberties, and one is already filled. Capture it!",
                GoGoal.Capture(1),
                "Capture a stone",
                "A corner stone is the easiest of all to capture.",
            ),
            c(
                listOf(".......", "..X....", ".XO....", "..X....", ".....X.", "....XO.", "......."),
                "Two White stones, but only one can be captured right now. Find it!",
                GoGoal.Capture(1),
                "Capture a stone",
                "Always count liberties first. The other stone still had two.",
            ),
        ),
    )

    private val goAtari = GoLesson(
        id = "go_atari",
        title = "Atari!",
        tagline = "One liberty left",
        icon = Stone.BLACK,
        intro = listOf(
            "When a stone has only one liberty left, it is in atari. That means it is about to be captured!",
            "Players often say \"atari!\" out loud as a friendly warning. The other side then has one move to save the stone.",
            "To put a stone in atari, take away a liberty from a stone that has just two.",
        ),
        challenges = listOf(
            c(
                listOf(".....", "..X..", ".XO..", ".....", "....."),
                "The White stone has two liberties. Put it in atari!",
                GoGoal.Atari,
                "Make an atari",
                "Now the White stone has only one liberty. Atari!",
            ),
            c(
                listOf(".....", "X....", "O....", ".....", "....."),
                "Another stone with two liberties, on the edge. Put it in atari!",
                GoGoal.Atari,
                "Make an atari",
                "One liberty left: that's atari.",
            ),
            c(
                listOf(".X...", ".O...", ".....", "..XO.", "...X."),
                "Two White stones, but only one can be put in atari in a single move. Find it!",
                GoGoal.Atari,
                "Make an atari",
                "The other White stone still had three liberties, so one move couldn't make an atari.",
                "Not that stone! Count the liberties: one White stone has just two, and that's the one to attack.",
            ),
        ),
    )

    private val goGroups = GoLesson(
        id = "go_groups",
        title = "Capturing Groups",
        tagline = "Stronger together",
        icon = Stone.WHITE,
        intro = listOf(
            "Stones that touch in a line are connected. A group lives or dies together: it is captured when its last liberty is filled, and then every stone in it comes off.",
            "Stones that only touch at a corner are not connected. They are separate stones.",
            "Look for the last liberty of a group.",
        ),
        challenges = listOf(
            c(
                listOf(".....", "..XX.", ".XOO.", "..XX.", "....."),
                "Two White stones form a group with one liberty. Capture them both!",
                GoGoal.Capture(2),
                "Capture the group",
                "The whole group had one liberty, so both stones are captured.",
            ),
            c(
                listOf(".....", "..X..", ".XO..", ".XOOX", "..XX."),
                "A group of three, and one liberty left. Take them all!",
                GoGoal.Capture(3),
                "Capture the group",
                "Three stones captured with one move!",
            ),
            c(
                listOf(".....", ".X.X.", "XO.OX", ".X.X.", "....."),
                "These two White stones aren't connected, but they share the same last liberty. Capture them both!",
                GoGoal.Capture(2),
                "Capture two stones",
                "One stone filled the last liberty of both groups at once.",
            ),
        ),
    )

    private val goEscape = GoLesson(
        id = "go_escape",
        title = "Run Away!",
        tagline = "Save your stones",
        icon = Stone.BLACK,
        intro = listOf(
            "What if your own stone is in atari? You have one move to save it!",
            "You can extend: add a stone next to it. The two stones join into a group with more liberties.",
            "You can also capture the stone that is attacking you. That frees a liberty.",
        ),
        challenges = listOf(
            c(
                listOf(".....", "..O..", ".OXO.", ".....", "....."),
                "Your Black stone is in atari! Save it by extending.",
                GoGoal.Escape("c3"),
                "Save your stone",
                "The two stones joined into a group with three liberties.",
            ),
            c(
                listOf(".....", "O....", "XO...", ".....", "....."),
                "Another stone in atari, on the edge. Save it!",
                GoGoal.Escape("a3"),
                "Save your stone",
                "Extending along the edge gave the group two liberties.",
            ),
            c(
                listOf(".....", ".XOX.", ".OXO.", ".O.O.", "..O.."),
                "Extending would be suicide here. Can you save your stone another way?",
                GoGoal.Escape("c3"),
                "Save your stone",
                "Capturing the White stone gave your stone new liberties. Capturing the attacker is a great way to escape!",
                "Your stone is still in atari. Look at the White stone above it: does it have any liberties left?",
            ),
        ),
    )

    private val goSuicide = GoLesson(
        id = "go_suicide",
        title = "No Suicide!",
        tagline = "The first big rule",
        icon = Stone.BLACK,
        intro = listOf(
            "You are not allowed to place a stone where it would have no liberties. That would be suicide!",
            "But there is one exception: if your stone captures something, it gets liberties back, so the move is fine.",
            "Let's try it. Sir Hops says it's okay to test the rules!",
        ),
        challenges = listOf(
            c(
                listOf(".....", "..O..", ".O.O.", "..O..", "....."),
                "Try to put a Black stone in the hole in the middle of White's stones.",
                GoGoal.BreakRule("c3", GoError.SUICIDE),
                "Try it",
                "That stone would have had no liberties, so it isn't allowed.",
            ),
            c(
                listOf("O.O..", "XO...", ".....", ".....", "....."),
                "This hole looks like suicide, but it isn't. Find the move that captures!",
                GoGoal.Capture(1),
                "Find the capture",
                "The stone in the hole captured the White stone, so it had a liberty again. That's allowed!",
                "Not that one! Look for the White stone that is almost captured.",
            ),
            c(
                listOf(".O...", "O....", ".....", ".....", "....."),
                "Try to put a Black stone in the corner, between the two White stones.",
                GoGoal.BreakRule("a1", GoError.SUICIDE),
                "Try it",
                "No liberties, and nothing to capture, so it is suicide.",
            ),
        ),
    )

    private val goKo = GoLesson(
        id = "go_ko",
        title = "The Ko Rule",
        tagline = "No endless back and forth",
        icon = Stone.WHITE,
        intro = listOf(
            "Sometimes two players could capture one stone back and forth forever. The ko rule stops that.",
            "After someone captures a single stone like this, the other player may not capture right back. They must play somewhere else first.",
            "After one move elsewhere, they may retake, if the other side hasn't fixed things!",
        ),
        challenges = listOf(
            c(
                listOf(".XO..", "XO.O.", ".XO..", ".....", "....."),
                "The White stone is in atari. Capture it! (Then White won't be allowed to take straight back.)",
                GoGoal.Capture(1),
                "Capture a stone",
                "That's a ko: White isn't allowed to capture back straight away.",
            ),
            c(
                listOf(".OX..", "OkOX.", ".OX..", ".....", "....."),
                "White just captured your stone here. Try to capture right back!",
                GoGoal.BreakRule("b2", GoError.KO),
                "Try it",
                "That would repeat the earlier position, so the ko rule says no. Play elsewhere first!",
            ),
        ),
    )

    private val goEyes = GoLesson(
        id = "go_eyes",
        title = "Two Eyes Live",
        tagline = "Stones that can't be captured",
        icon = Stone.BLACK,
        intro = listOf(
            "An eye is an empty point inside your group. If your group has two separate eyes, it can never be captured!",
            "Why? To capture it, White would have to fill both eyes, but filling the last one would be suicide. And suicide isn't allowed.",
            "So the way to make a group safe is to make two eyes.",
        ),
        challenges = listOf(
            c(
                listOf("X...X", "XXXXX", "OOOOO", ".....", "....."),
                "This Black group has one big eye space. Make two eyes!",
                GoGoal.TwoEyes("a1"),
                "Make two eyes",
                "The stone in the middle split the space into two eyes. Now the group can never be captured.",
                "That leaves just one eye. Look for the point that splits the space into two separate eyes.",
            ),
            c(
                listOf("XXOOO", ".XOOO", ".XOOO", ".XOOO", "XXO.."),
                "The same idea down the side. Make two eyes!",
                GoGoal.TwoEyes("a1"),
                "Make two eyes",
                "Two separate eyes. White can't fill both.",
                "That leaves just one eye. Look for the point that splits the space into two separate eyes.",
            ),
            c(
                listOf("O...O", "OOOOO", "XXXXX", ".....", "....."),
                "Now Black attacks! White's group has one big eye space. Stop White from making two eyes.",
                GoGoal.KillEyes("a1"),
                "Take the key point",
                "You took the key point. Whatever White does, it can't make two eyes now.",
                "White can still make two eyes. Play in the middle of the eye space first!",
            ),
        ),
    )

    private val goTerritory = GoLesson(
        id = "go_territory",
        title = "Territory",
        tagline = "Counting your space",
        icon = Stone.WHITE,
        intro = listOf(
            "Empty points that only your stones surround are your territory. At the end of the game, the player with more territory wins!",
            "When neither player wants to place any more useful stones, they pass, and the game ends. Then you count.",
            "Let's practice counting territory.",
        ),
        challenges = listOf(
            c(
                listOf("..XO.", "..XO.", "..XO.", "..XO.", "..XO."),
                "Black's wall and White's wall split the board. Tap every empty point that is Black's territory.",
                GoGoal.Mark("a1 b1 a2 b2 a3 b3 a4 b4 a5 b5"),
                "Tap Black's territory",
                "Black has 10 points of territory.",
                "Black's territory is the empty points that only Black's stones surround, on the left side of the Black wall.",
            ),
            c(
                listOf("..XO.", "..XO.", "..XO.", "..XO.", "..XO."),
                "Now count White's. Tap every empty point that is White's territory.",
                GoGoal.Mark("e1 e2 e3 e4 e5"),
                "Tap White's territory",
                "White has 5 points. Black has more, so Black wins this one!",
                "White's territory is the empty points on the right of the White wall.",
            ),
        ),
    )

    private val goSpot = GoLesson(
        id = "go_spot",
        title = "Spot the Atari",
        tagline = "A sharp eye",
        icon = Stone.BLACK,
        intro = listOf(
            "A good Go player always looks for stones in atari: yours, and your opponent's.",
            "Count the liberties of every group. Any group with only one liberty left is in atari, whichever colour it is!",
        ),
        challenges = listOf(
            c(
                listOf("..X..", ".XOX.", ".....", ".OXO.", "..O.."),
                "Two stones are in atari: one White, one Black. Tap both!",
                GoGoal.Mark("c2 c4"),
                "Tap the stones in atari",
                "Both of them have just one liberty. They share it, too: whoever plays on c3 first gets the upper hand.",
                "Not a stone in atari. Count the liberties: a stone in atari has exactly one left.",
            ),
            c(
                listOf(".....", "..O..", ".OXO.", ".OXO.", "....."),
                "A group of two Black stones is in danger. Tap every stone of the group that is in atari.",
                GoGoal.Mark("c3 c4"),
                "Tap the stones in atari",
                "The whole group has only one liberty, so it is in atari.",
                "Not part of the group in atari. Look for the stones that share just one liberty.",
            ),
        ),
    )

    val units: List<LessonUnit<GoLesson>> = listOf(
        LessonUnit("Meet the Board", "⚫", listOf(goStones, goLiberties)),
        LessonUnit("Capturing", "⚔️", listOf(goCapture, goAtari, goGroups, goEscape)),
        LessonUnit("The Rules", "📜", listOf(goSuicide, goKo)),
        LessonUnit("Winning the Game", "🏆", listOf(goEyes, goTerritory, goSpot)),
    )

    val lessons: List<GoLesson> = units.flatMap { it.lessons }

    fun byId(id: String): GoLesson? = lessons.firstOrNull { it.id == id }

    /** The lesson after [id], or null after the last one. */
    fun nextAfter(id: String): GoLesson? {
        val i = lessons.indexOfFirst { it.id == id }
        return if (i < 0) null else lessons.getOrNull(i + 1)
    }
}
