package com.example.chess.lessons

import com.example.chess.engine.Piece

/**
 * The chess puzzle ladder behind the Puzzles menu. Written by hand, but every answer below was worked out by the engine
 * (web-tests/puzzle-check.mjs), and PuzzleCatalogTest checks them all. Puzzle sets look like lessons, so the same screens run
 * them. The web copy is docs/play/js/lessons/puzzles.js: change both together.
 */
object PuzzleCatalog {

    /** One puzzle. [solved] explains the idea once it's solved; [label] names the goal on the side panel. */
    private fun p(fen: String, instruction: String, goal: Goal, label: String, solved: String, wrong: String? = null) =
        Challenge(fen, instruction, goal, wrongText = wrong, label = label, solvedText = solved)

    private fun set(id: String, title: String, tagline: String, icon: Int, intro: List<String>, challenges: List<Challenge>) =
        Lesson(id = "puz_$id", title = title, tagline = tagline, icon = icon, intro = intro, challenges = challenges, puzzles = true)

    private val mate1a = set(
        "mate1a", "Mate in One: Warm-Up", "Find the move that traps the King", Piece.QUEEN,
        listOf(
            "Welcome to the puzzles! In each one you are White, and it's your move. There is one great move to find.",
            "In these puzzles, the winning move is checkmate: the King is attacked and has nowhere to go.",
            "Check every square the Black King could run to. When none are safe, you've found it!",
        ),
        listOf(
            p(
                "7k/8/5K2/8/8/8/8/6Q1 w - - 0 1",
                "The Black King is stuck on the edge. Use your Queen to give checkmate!",
                Goal.Checkmate, "Checkmate in one",
                "Queen to g7 is checkmate. Your King guards the Queen, so the Black King can't capture her.",
            ),
            p(
                "k7/7R/1K6/8/8/8/8/8 w - - 0 1",
                "Your Rook and King can trap this King in the corner. Find checkmate!",
                Goal.Checkmate, "Checkmate in one",
                "Rook to h8 attacks the King along the top row, and your King covers the squares a7 and b7.",
            ),
            p(
                "6k1/5ppp/8/8/8/8/8/R3K3 w - - 0 1",
                "Black's King is hiding behind its own pawns. Find checkmate!",
                Goal.Checkmate, "Checkmate in one",
                "That's a back-rank mate! The King's own pawns block its escape squares.",
            ),
            p(
                "7k/R7/8/8/8/8/8/1R5K w - - 0 1",
                "Two Rooks make a great team. Find checkmate!",
                Goal.Checkmate, "Checkmate in one",
                "One Rook guards the seventh row so the King can't step down, and the other checks on the top row. That's the ladder mate!",
            ),
            p(
                "r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4",
                "Black's pawn on f7 is guarded only by its King. Find checkmate!",
                Goal.Checkmate, "Checkmate in one",
                "The Queen takes f7 with checkmate. Your Bishop on c4 guards her, so the King can't take her back.",
            ),
            p(
                "6rk/6pp/8/6N1/8/8/8/6K1 w - - 0 1",
                "Black's King is surrounded by its own pieces. A Knight can finish the job!",
                Goal.Checkmate, "Checkmate in one",
                "Knight to f7 is a smothered mate. Knights jump over everything, and the King's own pieces trap it.",
            ),
        ),
    )

    private val mate1b = set(
        "mate1b", "Mate in One: Teamwork", "Two pieces working together", Piece.ROOK,
        listOf(
            "Many checkmates happen when two pieces work as a team: one gives check, and the other guards it or covers the escape squares.",
            "Before you move, ask: which piece protects my checking piece? And which squares can the King still reach?",
        ),
        listOf(
            p(
                "5rk1/5ppp/8/8/8/3Q4/8/1B4K1 w - - 0 1",
                "Your Queen and Bishop line up like a cannon pointing at Black's King. Find checkmate!",
                Goal.Checkmate, "Checkmate in one",
                "The Queen takes h7 with checkmate. The Bishop behind her guards her, and Black's own Rook blocks the King's way out.",
            ),
            p(
                "8/4N1pk/8/8/8/8/8/K2R4 w - - 0 1",
                "Your Knight watches two squares next to the Black King, and a Black pawn blocks another. Find checkmate with the Rook!",
                Goal.Checkmate, "Checkmate in one",
                "Rook to h1 checks the King down the h-file. The Knight covers g8 and g6, and the pawn on g7 blocks the King's own way out.",
            ),
            p(
                "7k/R7/5N2/8/8/8/8/6K1 w - - 0 1",
                "Your Rook is on the seventh row, and a Knight is ready to help. Find checkmate!",
                Goal.Checkmate, "Checkmate in one",
                "Rook to h7 is checkmate. The Knight on f6 guards the Rook and covers g8, so the King has no escape.",
            ),
            p(
                "1kB5/5K2/8/8/4Q3/2r5/8/8 w - - 0 1",
                "Your Bishop and your Queen are close to the Black King. Find checkmate!",
                Goal.Checkmate, "Checkmate in one",
                "Queen to b7 is checkmate. Your Bishop on c8 guards her, and the King is boxed into the corner.",
            ),
            p(
                "8/8/4b3/8/8/7Q/1K3R2/4k3 w - - 0 1",
                "Your Queen and Rook are close to the lonely Black King. Find checkmate!",
                Goal.Checkmate, "Checkmate in one",
                "Queen to f1 is checkmate. Your Rook on f2 guards the Queen and takes away the squares on the second row.",
            ),
            p(
                "6nk/1R4pp/8/8/8/6Q1/7K/8 w - - 0 1",
                "Your Rook is on the seventh row, and your Queen is ready to join it. Find checkmate!",
                Goal.Checkmate, "Checkmate in one",
                "The Queen takes the pawn on g7 with checkmate. Your Rook on b7 guards her along the seventh row.",
            ),
        ),
    )

    private val mate2a = set(
        "mate2a", "Mate in Two: First Steps", "Think two moves ahead", Piece.BISHOP,
        listOf(
            "Now think two moves ahead! You make a move, Black answers, and then you give checkmate.",
            "Look for checks that leave Black only one way to answer. Then see what checkmates next.",
            "Black always defends as well as it can, so your plan has to work against every answer.",
        ),
        listOf(
            p(
                "4k3/3ppp2/8/6rQ/8/8/8/K7 w - - 0 1",
                "Find checkmate in two moves. Start with a check!",
                Goal.MateInTwo(setOf("h5h8")), "Checkmate in two",
                "Queen to h8 is check, and Black has to block with the Rook. Then your Queen takes the Rook with checkmate!",
            "That doesn't lead to a checkmate in two moves. Look for a check, or a move that takes squares away from the King.",
            ),
            p(
                "7k/8/8/8/8/8/R7/1R5K w - - 0 1",
                "Two Rooks can march the King off the board. Find checkmate in two moves!",
                Goal.MateInTwo(setOf("a2a7", "b1b7", "b1g1")), "Checkmate in two",
                "The Rooks take turns: one cuts off a row, and the other gives checkmate.",
            "That doesn't lead to a checkmate in two moves. Look for a check, or a move that takes squares away from the King.",
            ),
            p(
                "6k1/5p1p/6p1/8/2B2Q2/8/6PP/6K1 w - - 0 1",
                "Black's f7 pawn is guarded only by the King. Find checkmate in two moves!",
                Goal.MateInTwo(setOf("f4f7")), "Checkmate in two",
                "The Queen takes f7 with check, and your Bishop guards her, so the King has to step to h8. Then Queen to f8 is checkmate!",
            "That doesn't lead to a checkmate in two moves. Look for a check, or a move that takes squares away from the King.",
            ),
            p(
                "5r1k/6pp/7N/3Q4/8/8/8/6K1 w - - 0 1",
                "Sometimes you have to give up your Queen! Find checkmate in two moves.",
                Goal.MateInTwo(setOf("d5g8")), "Checkmate in two",
                "Queen to g8 is check, and Black has to take her with the Rook. Then Knight to f7 is a smothered checkmate!",
            "That doesn't lead to a checkmate in two moves. Look for a check, or a move that takes squares away from the King.",
            ),
            p(
                "6k1/5ppp/8/4K3/8/8/2r5/RB6 w - - 0 1",
                "Your Rook can give check, but Black can block. Find checkmate in two moves!",
                Goal.MateInTwo(setOf("a1a8")), "Checkmate in two",
                "Rook to a8 is check, and Black has to block with the Rook. Then you take it with checkmate!",
            "That doesn't lead to a checkmate in two moves. Look for a check, or a move that takes squares away from the King.",
            ),
            p(
                "3r3k/pp2N1pp/4p3/7Q/8/R7/5PPP/7K w - - 0 1",
                "Sometimes you must give up your Queen! Find checkmate in two moves.",
                Goal.MateInTwo(setOf("h5h7")), "Checkmate in two",
                "Queen takes h7 is check, and Black has to take her with the King. Then Rook to h3 is checkmate!",
            "That doesn't lead to a checkmate in two moves. Look for a check, or a move that takes squares away from the King.",
            ),
        ),
    )

    private val mate2b = set(
        "mate2b", "Mate in Two: Quiet Moves", "The best move isn't always a check", Piece.KNIGHT,
        listOf(
            "Some of the best moves don't give check at all! A quiet move can make a checkmate threat that Black can't stop.",
            "Ask yourself: if I had one more move, where could I give checkmate? Then find a move that makes it happen.",
        ),
        listOf(
            p(
                "3R4/8/Q7/8/5k2/8/5PPP/6K1 w - - 0 1",
                "Black's King has wandered out into the open. Find checkmate in two moves!",
                Goal.MateInTwo(setOf("d8d5")), "Checkmate in two",
                "Rook to d5 cuts the King off and takes away its squares. Whatever Black plays, your Queen gives checkmate next.",
            "That doesn't lead to a checkmate in two moves. Try a quiet move that takes away the King's squares.",
            ),
            p(
                "6k1/1Q3p1p/6p1/p7/8/8/2KB4/8 w - - 0 1",
                "Your Queen is ready to strike on g7. Find a quiet move that makes checkmate unstoppable!",
                Goal.MateInTwo(setOf("d2h6")), "Checkmate in two",
                "Bishop to h6 guards g7 and takes away the King's escape squares. Next, Queen to g7 is checkmate whatever Black does.",
            "That doesn't lead to a checkmate in two moves. Try a quiet move that takes away the King's squares.",
            ),
            p(
                "1R6/8/8/8/2k5/8/K7/3Q4 w - - 0 1",
                "Your Rook has Black's King cut off. Find checkmate in two moves!",
                Goal.MateInTwo(setOf("d1d6")), "Checkmate in two",
                "Queen to d6 takes away almost every square. Black has only one move left, and then your Rook gives checkmate.",
            "That doesn't lead to a checkmate in two moves. Try a quiet move that takes away the King's squares.",
            ),
            p(
                "4k3/8/8/5R2/p5Q1/8/6PP/6K1 w - - 0 1",
                "Your Queen and Rook are ready to attack the King. Find checkmate in two moves!",
                Goal.MateInTwo(setOf("g4g7")), "Checkmate in two",
                "Queen to g7 takes away the King's squares and threatens Rook to f8, checkmate. Black can't stop it.",
            "That doesn't lead to a checkmate in two moves. Try a quiet move that takes away the King's squares.",
            ),
            p(
                "5K1k/6pp/6R1/2p5/8/8/8/1B3b2 w - - 0 1",
                "Black's King is stuck in the corner behind two pawns. Find checkmate in two moves!",
                Goal.MateInTwo(setOf("g6g7")), "Checkmate in two",
                "The Rook takes the pawn on g7, guarded by your King. Now Black can't stop Rook takes h7, checkmate, with help from your Bishop.",
            "That doesn't lead to a checkmate in two moves. Try a quiet move that takes away the King's squares.",
            ),
            p(
                "k7/8/2K5/8/8/8/8/3R4 w - - 0 1",
                "Your King and Rook have the King cornered. Find a quiet move that makes checkmate unstoppable!",
                Goal.MateInTwo(setOf("c6b6", "c6c7")), "Checkmate in two",
                "King to b6 (or King to c7) leaves Black with only one legal move. Then your Rook gives checkmate on the next turn.",
            "That doesn't lead to a checkmate in two moves. Try a quiet move that takes away the King's squares.",
            ),
        ),
    )

    private val free = set(
        "free", "Free Pieces", "Spot the piece nobody protects", Piece.PAWN,
        listOf(
            "A free piece is one that the other side forgot to protect. If you can capture it and nothing can take you back, you win it for nothing!",
            "Before you capture, check two things: is that piece protected? And is my piece safe on its new square?",
        ),
        listOf(
            p(
                "7k/6pp/8/3nbP2/8/5N2/8/1K6 w - - 0 1",
                "Black's Bishop on e5 has no protection. Can you take it?",
                Goal.PlayMove(setOf("f3e5")), "Win a free piece",
                "Your Knight captures the Bishop, and nothing can take it back. A free piece!",
            "Not quite! Look for a piece that nothing protects, and make sure your piece is safe after you take it.",
            ),
            p(
                "1b6/8/4k3/1Q6/3p2K1/2P5/8/8 w - - 0 1",
                "Black's Bishop on b8 is far away from its friends. Can your Queen win it?",
                Goal.PlayMove(setOf("b5b3", "b5b8")), "Win a free piece",
                "Nothing protects the Bishop on b8. Your Queen wins it, either by taking it right away or by giving check first.",
            "Not quite! Look for a piece that nothing protects, and make sure your piece is safe after you take it.",
            ),
            p(
                "6k1/5ppp/6n1/8/6B1/7r/K7/8 w - - 0 1",
                "Black's Rook on h3 is attacked by your Bishop, and nothing protects it. Take it!",
                Goal.PlayMove(setOf("g4h3")), "Win a free piece",
                "Your Bishop captures the Rook. A Rook is worth more than a Bishop, so that's a big win!",
            "Not quite! Look for a piece that nothing protects, and make sure your piece is safe after you take it.",
            ),
            p(
                "8/8/8/2pk2B1/8/8/5nPP/6K1 w - - 0 1",
                "Black's Knight on f2 is right next to your King, and nothing protects it. What can you do?",
                Goal.PlayMove(setOf("g1f2")), "Win a free piece",
                "Kings can capture too, as long as the piece isn't protected. Free Knight!",
            "Not quite! Look for a piece that nothing protects, and make sure your piece is safe after you take it.",
            ),
            p(
                "8/6K1/p7/P1k5/8/1Q6/2n5/8 w - - 0 1",
                "Black's Knight on c2 has no protection. Can you win it?",
                Goal.PlayMove(setOf("b3c2")), "Win a free piece",
                "Your Queen captures the Knight on c2, and nothing can take her back.",
            "Not quite! Look for a piece that nothing protects, and make sure your piece is safe after you take it.",
            ),
            p(
                "8/K7/8/8/4p1R1/6n1/8/2k5 w - - 0 1",
                "Black's Knight on g3 is unprotected. Win it with your Rook!",
                Goal.PlayMove(setOf("g4g3")), "Win a free piece",
                "Your Rook takes the Knight for free. Taking the pawn on e4 would win less, so always look for the biggest free piece.",
            "Not quite! Look for a piece that nothing protects, and make sure your piece is safe after you take it.",
            ),
        ),
    )

    private val forks = set(
        "forks", "Forks", "Attack two pieces at once", Piece.KNIGHT,
        listOf(
            "A fork is a move that attacks two pieces at the same time. The other side can only save one!",
            "Knights are great at forks because they jump in an L shape, and nothing can block them.",
            "A fork is strongest when one of the pieces is the King, because the King has to move first.",
        ),
        listOf(
            p(
                "3k4/8/8/4N3/1r6/8/6PP/6K1 w - - 0 1",
                "Your Knight can attack two pieces at once. Find the fork!",
                Goal.PlayMove(setOf("e5c6")), "Find the fork",
                "Knight to c6 attacks the King and the Rook at the same time. The King has to move, and then you take the Rook!",
            "Not quite! Find a move that attacks two pieces at the same time, and make sure it can't be captured.",
            ),
            p(
                "8/8/2P5/8/7r/4k1N1/8/2K5 w - - 0 1",
                "Black's King and Rook are a Knight's jump apart. Find the fork!",
                Goal.PlayMove(setOf("g3f5")), "Find the fork",
                "Knight to f5 gives check and attacks the Rook on h4 too. Black has to save the King, so you win the Rook.",
            "Not quite! Find a move that attacks two pieces at the same time, and make sure it can't be captured.",
            ),
            p(
                "7k/6pp/4K3/4N1q1/4B3/6r1/8/8 w - - 0 1",
                "Look at where your Knight can jump. It can attack two big pieces!",
                Goal.PlayMove(setOf("e5f7")), "Find the fork",
                "Knight to f7 gives check and attacks the Queen on g5 too. Black has to move the King, and you win the Queen!",
            "Not quite! Find a move that attacks two pieces at the same time, and make sure it can't be captured.",
            ),
            p(
                "5k2/8/6K1/8/8/r7/5B2/8 w - - 0 1",
                "Bishops can fork too! Find the move that gives check and attacks another piece.",
                Goal.PlayMove(setOf("f2c5")), "Find the fork",
                "Bishop to c5 gives check and attacks the Rook on a3 too. The King has to move, and then you take the Rook.",
            "Not quite! Find a move that attacks two pieces at the same time, and make sure it can't be captured.",
            ),
            p(
                "8/3r4/8/8/k6b/8/PPP5/1K4Q1 w - - 0 1",
                "Queens can fork too! Find a move that attacks the King and another piece.",
                Goal.PlayMove(setOf("g1g4")), "Find the fork",
                "Queen to g4 gives check along the fourth row and attacks the Bishop on h4. Black can't save both, so you win the Bishop.",
            "Not quite! Find a move that attacks two pieces at the same time, and make sure it can't be captured.",
            ),
            p(
                "8/8/8/2K5/4b3/8/3k3r/5Q2 w - - 0 1",
                "Black's pieces are scattered all over. Find the Queen fork!",
                Goal.PlayMove(setOf("f1f4")), "Find the fork",
                "Queen to f4 gives check and attacks both the Bishop and the Rook. After the King moves, you win the Rook.",
            "Not quite! Find a move that attacks two pieces at the same time, and make sure it can't be captured.",
            ),
        ),
    )

    private val pins = set(
        "pins", "Pins", "Freeze a piece so it can't move", Piece.BISHOP,
        listOf(
            "A pin freezes an enemy piece because a more valuable piece is right behind it. If the pinned piece moves, you can take what's behind it!",
            "An absolute pin is when the piece behind is the King: the pinned piece is not legally allowed to move at all.",
            "Look for enemy pieces lined up with their King or Queen along a row, file, or diagonal.",
        ),
        listOf(
            p(
                "4k3/ppp1qppp/8/8/8/8/PPPP1PPP/R4RK1 w - - 0 1",
                "Black's Queen and King are on the same open line. Pin the Queen with your Rook!",
                Goal.PlayMove(setOf("a1e1", "f1e1")), "Pin and win",
                "Rook to e1 pins Black's Queen to its King! The Queen cannot move away, so you win the Queen.",
                "Find a move that pins the Queen to the King along the open line.",
            ),
            p(
                "1k6/ppq5/8/8/8/8/PPP4P/4B2K w - - 0 1",
                "Black's Queen and King line up on the diagonal. Pin the Queen with your Bishop!",
                Goal.PlayMove(setOf("e1g3")), "Pin and win",
                "Bishop to g3 pins Black's Queen to its King! The Queen cannot escape, so you win the Queen.",
                "Find a move that pins the Queen to the King along the diagonal.",
            ),
            p(
                "2k5/pp1p4/8/2q5/8/8/PP4PP/R4R1K w - - 0 1",
                "Black's Queen and King are on the same open file. Pin the Queen with a Rook!",
                Goal.PlayMove(setOf("a1c1", "f1c1")), "Pin and win",
                "Rook to c1 pins Black's Queen to its King! The Queen is frozen to the file, and your other Rook guards c1.",
                "Find a move that pins the Queen to the King along the open file.",
            ),
            p(
                "4k3/p1p2ppp/2np4/1B2N3/8/8/PPPP1PPP/RNB3K1 w - - 0 1",
                "Black's Knight is pinned to its King by your Bishop. It cannot move! Capture it with your Knight.",
                Goal.PlayMove(setOf("e5c6")), "Pin and win",
                "Knight takes c6! The Black Knight was pinned to the King, so it couldn't run away or fight back.",
                "The Knight on c6 cannot move. Capture it with your Knight!",
            ),
            p(
                "6k1/ppp3pp/4q3/8/8/1P6/P1P3PP/5B1K w - - 0 1",
                "Black's Queen and King line up along the diagonal. Pin the Queen with your Bishop!",
                Goal.PlayMove(setOf("f1c4")), "Pin and win",
                "Bishop to c4 pins the Queen to the King! The Queen cannot move away, so you win the Queen.",
                "Find a move that pins the Queen to the King along the open diagonal.",
            ),
            p(
                "7k/ppp2p1p/3p1qp1/8/8/2P1B3/PP3PPP/7K w - - 0 1",
                "Black's Queen and King are on the long diagonal. Pin the Queen with your Bishop!",
                Goal.PlayMove(setOf("e3d4")), "Pin and win",
                "Bishop to d4 pins Black's Queen to its King! The Queen cannot step off the diagonal, winning the Queen.",
                "Find a move that pins the Queen to the King along the long diagonal.",
            ),
        ),
    )

    private val skewers = set(
        "skewers", "Skewers", "Check the King, then take what's behind it", Piece.ROOK,
        listOf(
            "A skewer is like a fork turned around. You attack a valuable piece, and when it moves out of the way, you capture the piece behind it.",
            "Rooks, Bishops and Queens make skewers along straight lines. Give check first, because the King has to move!",
        ),
        listOf(
            p(
                "8/8/q4k2/8/8/7R/6PP/6K1 w - - 0 1",
                "Black's King and Queen stand on the same row. Can you attack them both?",
                Goal.PlayMove(setOf("h3h6")), "Find the skewer",
                "Rook to h6 gives check along the row. When the King moves, your Rook takes the Queen behind it!",
            "Not quite! Look for a check along a line, with another piece standing behind the King.",
            ),
            p(
                "1qk5/ppp5/8/7p/8/7K/4R3/8 w - - 0 1",
                "Black's King and Queen are side by side on the top row. Find the skewer!",
                Goal.PlayMove(setOf("e2e8")), "Find the skewer",
                "Rook to e8 gives check along the top row. When the King steps away, you take the Queen!",
            "Not quite! Look for a check along a line, with another piece standing behind the King.",
            ),
            p(
                "8/1q6/1k2P3/8/8/R7/5PPP/6K1 w - - 0 1",
                "Black's Queen is hiding right behind its King. Find the skewer!",
                Goal.PlayMove(setOf("a3b3")), "Find the skewer",
                "Rook to b3 gives check up the b-file. When the King steps aside, you capture the Queen!",
            "Not quite! Look for a check along a line, with another piece standing behind the King.",
            ),
            p(
                "2k4q/8/8/3Qp3/8/8/6PP/6K1 w - - 0 1",
                "Your Queen can skewer too! Find the check that wins the other Queen.",
                Goal.PlayMove(setOf("d5a8")), "Find the skewer",
                "Queen to a8 gives check along the top row. When the King moves, you take the Queen on h8!",
            "Not quite! Look for a check along a line, with another piece standing behind the King.",
            ),
            p(
                "8/3R4/8/2k5/2q5/8/6PP/6K1 w - - 0 1",
                "Black's Queen is right behind its King. Find the skewer!",
                Goal.PlayMove(setOf("d7c7")), "Find the skewer",
                "Rook to c7 gives check. The King has to leave the file, and then you capture the Queen. Black takes your Rook back, but a Queen is worth more!",
            "Not quite! Look for a check along a line, with another piece standing behind the King.",
            ),
            p(
                "8/6q1/6k1/8/R7/8/6PP/6K1 w - - 0 1",
                "The Black Queen is right behind its King. Find the skewer!",
                Goal.PlayMove(setOf("a4g4")), "Find the skewer",
                "Rook to g4 gives check up the g-file. The King has to move, and then you capture the Queen. Black takes your Rook back, but a Queen is worth more!",
            "Not quite! Look for a check along a line, with another piece standing behind the King.",
            ),
        ),
    )

    private val discovered = set(
        "discovered", "Discovered Attacks", "Move one piece to unleash another", Piece.KNIGHT,
        listOf(
            "A discovered attack happens when you move one piece out of the way, uncovering an attack from a piece behind it!",
            "The moving piece can attack something or give check, while the uncovered piece strikes at the same time.",
            "Discovered checks are especially dangerous because the King must respond to the check immediately.",
        ),
        listOf(
            p(
                "6k1/pppq1ppp/8/3N4/8/8/PPP2PPP/3Q2K1 w - - 0 1",
                "Your Knight can jump with check and unleash your Queen on Black's Queen. Find the move!",
                Goal.PlayMove(setOf("d5f6")), "Discovered attack",
                "Knight to f6 gives check and uncovers your Queen's attack on Black's Queen! After the King moves or pawn takes, you win the Queen.",
                "Jump with your Knight to give check and unleash your Queen!",
            ),
            p(
                "4k3/pppp1ppp/8/8/q3B3/8/PPP2PPP/4R1K1 w - - 0 1",
                "Move your Bishop to give double check and unleash your Rook. Find the move that wins the Queen!",
                Goal.PlayMove(setOf("e4c6")), "Discovered attack",
                "Bishop to c6 gives double check with the Rook and attacks Black's Queen! Black's King must move, so you win the Queen.",
                "Step with your Bishop to give double check and attack Black's Queen!",
            ),
            p(
                "8/ppp2pkp/3q4/8/3N4/8/PPP2PPP/3R3K w - - 0 1",
                "Jump with your Knight to give check and unleash your Rook on Black's Queen. Find the move!",
                Goal.PlayMove(setOf("d4f5")), "Discovered attack",
                "Knight to f5 checks Black's King and uncovers your Rook on the Queen! Black's King must move, so you win the Queen.",
                "Jump with your Knight to give check and unleash your Rook!",
            ),
            p(
                "7k/pp1p1p1p/8/2q5/3N4/8/5PPP/Q6K w - - 0 1",
                "Jump with your Knight to give check and unleash your Queen on Black's King. Find the move!",
                Goal.PlayMove(setOf("d4e6", "d4f5")), "Discovered attack",
                "Knight to e6 (or f5) uncovers a check from your Queen on the King and attacks Black's Queen! After the King steps away, you win the Queen.",
                "Jump with your Knight to give check and attack Black's Queen!",
            ),
            p(
                "3r2k1/ppp2ppp/8/8/8/3B4/PPP2PPP/3R2K1 w - - 0 1",
                "Capture a pawn with check and unleash your Rook on Black's Rook. Find the move!",
                Goal.PlayMove(setOf("d3h7")), "Discovered attack",
                "Bishop takes h7 with check! The check forces the Black King to move, uncovering your Rook to take Black's Rook.",
                "Take the pawn with your Bishop to give check and unleash your Rook!",
            ),
            p(
                "6k1/pq4pp/2p5/3P4/2B5/8/PP3PPP/7K w - - 0 1",
                "Capture on c6 to unleash your Bishop with check and attack Black's Queen. Find the move!",
                Goal.PlayMove(setOf("d5c6")), "Discovered attack",
                "Pawn takes c6 with check! Your Bishop checks the King along the diagonal, while your pawn attacks the Queen. Next you win the Queen!",
                "Take the pawn on c6 to give check and attack Black's Queen!",
            ),
        ),
    )

    private val save = set(
        "save", "Save Your Piece", "Don't leave a piece hanging", Piece.KING,
        listOf(
            "Sometimes the other side attacks one of your pieces! Before you do anything else, look for what is in danger.",
            "You can save a piece by moving it to a safe square, by protecting it, or by capturing the piece that attacks it.",
            "Always check that the new square is safe too!",
        ),
        listOf(
            p(
                "2k4r/ppp5/8/8/8/5K2/4R3/7N w - - 0 1",
                "Black's Rook attacks your Knight on h1, and nothing protects it. Save it!",
                Goal.PlayMove(setOf("e2e1", "f3g2", "h1f2", "h1g3")), "Save your Knight",
                "A piece is safe when it is protected or out of reach. You can move it, or guard it with another piece.",
            "That piece can still be captured! Move it to a safe square, protect it, or capture the piece that attacks it.",
            ),
            p(
                "3k4/8/8/8/2r3B1/2P5/PPP5/1K6 w - - 0 1",
                "Black's Rook is attacking your Bishop. Move it to a safe square!",
                Goal.PlayMove(setOf("g4d1", "g4e2", "g4f3", "g4f5", "g4h3", "g4h5")), "Save your Bishop",
                "Well done! You checked that the new square is safe, too.",
            "That piece can still be captured! Move it to a safe square, protect it, or capture the piece that attacks it.",
            ),
            p(
                "8/8/Rp2p3/1k6/8/4P3/2K5/8 w - - 0 1",
                "Black's King can capture your Rook! Move it to safety.",
                Goal.PlayMove(setOf("a6a1", "a6a2", "a6a3", "a6a7", "a6a8")), "Save your Rook",
                "Kings can capture pieces too. Keep your Rook out of the King's reach.",
            "That piece can still be captured! Move it to a safe square, protect it, or capture the piece that attacks it.",
            ),
            p(
                "7R/8/3k4/P7/8/2b5/8/6K1 w - - 0 1",
                "Black's Bishop attacks your Rook! Save it.",
                Goal.PlayMove(setOf("h8a8", "h8d8", "h8h5", "h8h6")), "Save your Rook",
                "A Rook is worth more than a Bishop, so never let a Bishop take it!",
            "That piece can still be captured! Move it to a safe square, protect it, or capture the piece that attacks it.",
            ),
            p(
                "6k1/4npp1/7p/1K1p4/1P2N3/8/8/8 w - - 0 1",
                "A pawn is attacking your Knight on e4! Move it to a safe square.",
                Goal.PlayMove(setOf("e4c3", "e4c5", "e4d2", "e4d6", "e4f2", "e4g3")), "Save your Knight",
                "Pawns are the smallest pieces, but they can capture big ones. Watch out for pawns!",
            "That piece can still be captured! Move it to a safe square, protect it, or capture the piece that attacks it.",
            ),
            p(
                "1r6/8/4k1P1/7K/8/8/8/1B6 w - - 0 1",
                "Black's Rook attacks your Bishop on b1. Move it to safety!",
                Goal.PlayMove(setOf("b1a2", "b1c2", "b1d3", "b1e4")), "Save your Bishop",
                "Great! Your Bishop slid away to a square the Rook can't reach.",
            "That piece can still be captured! Move it to a safe square, protect it, or capture the piece that attacks it.",
            ),
        ),
    )

    private val stop = set(
        "stop", "Stop the Checkmate", "Spot the threat and stop it", Piece.QUEEN,
        listOf(
            "Black is threatening checkmate! Before every move, ask: what is Black planning?",
            "To stop a checkmate, you can block the line, capture the attacker, or give your King an escape square.",
            "A pawn move that makes room for your King to run is a great way to stop a back-rank checkmate.",
        ),
        listOf(
            p(
                "5B1k/6pp/8/8/8/2r5/5PPP/6K1 w - - 0 1",
                "Black's Rook threatens checkmate on c1! Find a way to stop it.",
                Goal.PlayMove(setOf("f2f3", "f2f4", "g1f1", "g2g3", "g2g4", "h2h3", "h2h4")), "Stop the checkmate",
                "Your pawns were trapping your own King. Giving it a square to run to takes the checkmate away.",
            "Black can still give checkmate, or win something! Block the attack, capture the attacker, or give your King an escape square.",
            ),
            p(
                "8/4k1b1/8/8/3r4/2R5/PPP5/1K6 w - - 0 1",
                "Black's Rook is about to give checkmate on d1! Use your Rook to stop it.",
                Goal.PlayMove(setOf("c3d3", "c3e3")), "Stop the checkmate",
                "You can stop a checkmate by blocking the Rook's path, or by giving check so Black has no time for it.",
            "Black can still give checkmate, or win something! Block the attack, capture the attacker, or give your King an escape square.",
            ),
            p(
                "8/8/k7/2r5/3Nn3/8/5PPP/6K1 w - - 0 1",
                "Black's Rook threatens checkmate on c1! There is more than one way to stop it.",
                Goal.PlayMove(setOf("d4b3", "d4e2", "g1f1", "g2g3", "g2g4")), "Stop the checkmate",
                "You can block the Rook's path, give your King a square, or make room with a pawn. Any of them works!",
            "Black can still give checkmate, or win something! Block the attack, capture the attacker, or give your King an escape square.",
            ),
            p(
                "4r1k1/8/8/3b4/8/8/5PPP/N5K1 w - - 0 1",
                "Black's Rook threatens checkmate on e1. Can your Knight help?",
                Goal.PlayMove(setOf("a1c2")), "Stop the checkmate",
                "Knight to c2 guards e1, so the Rook can't give checkmate there. Guarding the key square works too!",
            "Black can still give checkmate, or win something! Block the attack, capture the attacker, or give your King an escape square.",
            ),
            p(
                "5k2/6N1/4r3/5P2/8/8/PPP5/1K6 w - - 0 1",
                "Black's Rook is about to give checkmate on e1. Can you capture it?",
                Goal.PlayMove(setOf("g7e6")), "Stop the checkmate",
                "Sometimes the best defence is to capture the attacker. Knight takes Rook, with check!",
            "Black can still give checkmate, or win something! Block the attack, capture the attacker, or give your King an escape square.",
            ),
            p(
                "1B6/8/3q4/8/1k6/8/5PPP/6K1 w - - 0 1",
                "Black's Queen threatens checkmate on d1! What can you do about it?",
                Goal.PlayMove(setOf("b8d6")), "Stop the checkmate",
                "Your Bishop captures the Queen, with check. That stops the threat and wins a Queen!",
            "Black can still give checkmate, or win something! Block the attack, capture the attacker, or give your King an escape square.",
            ),
        ),
    )

    val units: List<LessonUnit<Lesson>> = listOf(
        LessonUnit("Checkmate in One", "👑", listOf(mate1a, mate1b)),
        LessonUnit("Checkmate in Two", "⚔️", listOf(mate2a, mate2b)),
        LessonUnit("Win Material", "🎯", listOf(free, forks, pins, skewers, discovered)),
        LessonUnit("Defend!", "🛡️", listOf(save, stop)),
    )

    val lessons: List<Lesson> = units.flatMap { it.lessons }

    fun byId(id: String): Lesson? = lessons.firstOrNull { it.id == id }

    /** The puzzle set after [id], or null after the last one. */
    fun nextAfter(id: String): Lesson? {
        val i = lessons.indexOfFirst { it.id == id }
        return if (i < 0) null else lessons.getOrNull(i + 1)
    }
}
