package com.example.chess.lessons

/** A set-up game to play out against the animals, practising one skill. */
data class PracticePosition(
    val id: String,
    val title: String,
    val emoji: String,
    val blurb: String,
    val fen: String,
    /** What Sir Hops says when the game starts. */
    val intro: String,
)

data class PracticeGroup(val title: String, val emoji: String, val items: List<PracticePosition>)

/**
 * Practice positions for the Practice Match screen. The player always has White and moves first.
 * The web copy is docs/play/js/lessons/positions.js: change both together.
 */
object PracticePositions {
    val groups: List<PracticeGroup> = listOf(
        PracticeGroup(
            "Checkmate practice", "👑",
            listOf(
                PracticePosition(
                    "queen_mate", "Queen Checkmate", "👸", "Trap a lone King with your Queen",
                    "4k3/8/8/8/8/8/8/3QK3 w - - 0 1",
                    "Your Queen and King against a lonely King! Walk the Black King to the edge, then give checkmate. Careful: if Black has no moves and isn't in check, it's a stalemate tie.",
                ),
                PracticePosition(
                    "rook_mate", "Rook Checkmate", "🏰", "A trickier checkmate with one Rook",
                    "4k3/8/8/8/8/8/8/R3K3 w - - 0 1",
                    "A Rook and King against a lonely King. Use the Rook to cut the King off, bring your own King closer, and trap it on the edge.",
                ),
                PracticePosition(
                    "two_rooks", "Two Rooks", "🪜", "Chase the King with the ladder checkmate",
                    "4k3/8/8/8/8/8/8/R3K2R w - - 0 1",
                    "Two Rooks can chase the King off the board, one row at a time. One Rook cuts off a row, then the other cuts off the next. That's the ladder checkmate!",
                ),
            ),
        ),
        PracticeGroup(
            "Playing with extra pieces", "🎁",
            listOf(
                PracticePosition(
                    "up_queen", "Up a Queen", "👑", "Black starts without a Queen",
                    "rnb1kbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
                    "Black starts without a Queen! Use your extra power, but don't leave pieces hanging, because Black will grab any gift.",
                ),
                PracticePosition(
                    "up_rook", "Up a Rook", "🏰", "Black starts without a Rook",
                    "1nbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQk - 0 1",
                    "You have an extra Rook! Develop your pieces, castle, and trade whenever you can. Fewer pieces means an even bigger lead.",
                ),
                PracticePosition(
                    "up_knight", "Up a Knight", "🐴", "A small lead: swap pieces to win",
                    "r1bqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
                    "You're a Knight ahead. When you're winning, swapping pieces one for one makes your lead count for even more. Play carefully!",
                ),
            ),
        ),
        PracticeGroup(
            "Opening practice", "🚀",
            listOf(
                PracticePosition(
                    "italian", "Italian Game", "🍕", "A classic way to start the game",
                    "r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 2 3",
                    "This is the Italian Game. Try Bishop to c4 to aim at Black's weak f7 pawn, then bring out your other pieces and castle early.",
                ),
                PracticePosition(
                    "queens_pawn", "Queen's Pawn", "♟️", "Fight for the center with pawns",
                    "rnbqkbnr/ppp1pppp/8/3p4/3P4/8/PPP1PPPP/RNBQKBNR w KQkq - 0 2",
                    "Both sides pushed a pawn to the center. Try c4 to challenge Black's pawn, bring out your Knights, and castle to keep your King safe.",
                ),
            ),
        ),
    )

    val positions: List<PracticePosition> = groups.flatMap { it.items }

    fun byId(id: String?): PracticePosition? = positions.firstOrNull { it.id == id }
}
