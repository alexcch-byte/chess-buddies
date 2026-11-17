// Practice positions: set-up games to play out against the animals, each one practising a skill. The player always
// has White and moves first. Port of lessons/PracticePositions.kt (keep the two in step).

/** @type {{ title: string, emoji: string, items: { id: string, title: string, emoji: string, blurb: string, fen: string, intro: string }[] }[]} */
export const PRACTICE_GROUPS = [
  {
    title: "Checkmate practice",
    emoji: "👑",
    items: [
      { id: "queen_mate", title: "Queen Checkmate", emoji: "👸", blurb: "Trap a lone King with your Queen",
        fen: "4k3/8/8/8/8/8/8/3QK3 w - - 0 1",
        intro: "Your Queen and King against a lonely King! Walk the Black King to the edge, then give checkmate. Careful: if Black has no moves and isn't in check, it's a stalemate tie." },
      { id: "rook_mate", title: "Rook Checkmate", emoji: "🏰", blurb: "A trickier checkmate with one Rook",
        fen: "4k3/8/8/8/8/8/8/R3K3 w - - 0 1",
        intro: "A Rook and King against a lonely King. Use the Rook to cut the King off, bring your own King closer, and trap it on the edge." },
      { id: "two_rooks", title: "Two Rooks", emoji: "🪜", blurb: "Chase the King with the ladder checkmate",
        fen: "4k3/8/8/8/8/8/8/R3K2R w - - 0 1",
        intro: "Two Rooks can chase the King off the board, one row at a time. One Rook cuts off a row, then the other cuts off the next. That's the ladder checkmate!" },
    ],
  },
  {
    title: "Playing with extra pieces",
    emoji: "🎁",
    items: [
      { id: "up_queen", title: "Up a Queen", emoji: "👑", blurb: "Black starts without a Queen",
        fen: "rnb1kbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
        intro: "Black starts without a Queen! Use your extra power, but don't leave pieces hanging, because Black will grab any gift." },
      { id: "up_rook", title: "Up a Rook", emoji: "🏰", blurb: "Black starts without a Rook",
        fen: "1nbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQk - 0 1",
        intro: "You have an extra Rook! Develop your pieces, castle, and trade whenever you can. Fewer pieces means an even bigger lead." },
      { id: "up_knight", title: "Up a Knight", emoji: "🐴", blurb: "A small lead: swap pieces to win",
        fen: "r1bqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
        intro: "You're a Knight ahead. When you're winning, swapping pieces one for one makes your lead count for even more. Play carefully!" },
    ],
  },
  {
    title: "Opening practice",
    emoji: "🚀",
    items: [
      { id: "italian", title: "Italian Game", emoji: "🍕", blurb: "A classic way to start the game",
        fen: "r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 2 3",
        intro: "This is the Italian Game. Try Bishop to c4 to aim at Black's weak f7 pawn, then bring out your other pieces and castle early." },
      { id: "queens_pawn", title: "Queen's Pawn", emoji: "♟️", blurb: "Fight for the center with pawns",
        fen: "rnbqkbnr/ppp1pppp/8/3p4/3P4/8/PPP1PPPP/RNBQKBNR w KQkq - 0 2",
        intro: "Both sides pushed a pawn to the center. Try c4 to challenge Black's pawn, bring out your Knights, and castle to keep your King safe." },
    ],
  },
];

export const PRACTICE_POSITIONS = PRACTICE_GROUPS.flatMap((g) => g.items);
export const positionById = (id) => PRACTICE_POSITIONS.find((p) => p.id === id) ?? null;
