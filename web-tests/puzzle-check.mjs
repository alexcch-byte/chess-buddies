// Checks chess puzzles with the real engine, so every answer in the puzzle catalog is computed, not guessed.
// Used by web-tests/puzzles.test.mjs, and from the command line while writing new puzzles:
//   node web-tests/puzzle-check.mjs "<fen>" [depth]     prints which moves win (or save) the most
import { Position, Piece, uci, isCapture } from "../docs/play/js/chess/position.js";
import { LessonRules } from "../docs/play/js/lessons/chess-lessons.js";

/** Bigger than any material lead, so a forced checkmate always beats winning pieces. */
export const MATE = 1000;
const INF = 1_000_000;

/** Kid points (pawn 1 ... queen 9) from the point of view of the side to move. */
const material = (pos) => {
  const lead = pos.materialPoints(true) - pos.materialPoints(false);
  return pos.whiteToMove ? lead : -lead;
};

const captureValue = (pos, m) => (isCapture(m) ? Piece.points(Math.abs(pos.get(m.to))) : 0) + (m.promotion ? 8 : 0);
const ordered = (pos, moves) => moves.sort((a, b) => captureValue(pos, b) - captureValue(pos, a));

function quiesce(pos, alpha, beta) {
  const standPat = material(pos);
  if (standPat >= beta) return standPat;
  let best = standPat;
  if (best > alpha) alpha = best;
  for (const m of ordered(pos, pos.pseudoLegalMoves(true))) {
    const child = pos.makeMove(m);
    if (child.moverLeftKingInCheck()) continue;
    const score = -quiesce(child, -beta, -alpha);
    if (score > best) best = score;
    if (score > alpha) alpha = score;
    if (alpha >= beta) break;
  }
  return best;
}

/** Negamax with a capture search at the end. Scores are in kid points; a mate is MATE minus the plies it takes. */
export function search(pos, depth, alpha = -INF, beta = INF, ply = 0) {
  const inCheck = pos.inCheck();
  if (depth <= 0) {
    if (!inCheck || ply > 12) return quiesce(pos, alpha, beta);
    depth = 1; // look one more move when in check, so a mate isn't missed
  }
  let best = -INF;
  let legal = 0;
  for (const m of ordered(pos, pos.pseudoLegalMoves())) {
    const child = pos.makeMove(m);
    if (child.moverLeftKingInCheck()) continue;
    legal++;
    const score = -search(child, depth - 1, -beta, -alpha, ply + 1);
    if (score > best) best = score;
    if (score > alpha) alpha = score;
    if (alpha >= beta) break;
  }
  if (legal === 0) return inCheck ? -(MATE - ply) : 0;
  return best;
}

const isMateScore = (s) => Math.abs(s) >= MATE - 50;

/** Every legal move that checkmates at once. */
export const matesInOne = (pos) => LessonRules.matingMoves(pos);

/** Every first move after which the opponent has a reply, and every reply allows checkmate on the next move. */
export function matesInTwo(pos) {
  return pos.legalMoves().filter((m) => {
    const child = pos.makeMove(m);
    const replies = child.legalMoves();
    if (replies.length === 0) return false; // already mate or stalemate
    return replies.every((r) => matesInOne(child.makeMove(r)).length > 0);
  });
}

/** The answer Black plays to the first move of a mate in two. The app uses this same rule (LessonRules.defenderReply). */
export const defenderReply = (child) => LessonRules.defenderReply(child);

/**
 * How good every move is: the score after both sides play their best for `depth` moves.
 * `accepted` are the moves that tie for the best score. `pass` is what happens if you do nothing (null when in check).
 */
export function analyse(fen, depth = 4) {
  const pos = Position.fromFen(fen);
  const legal = pos.legalMoves();
  const scores = legal.map((m) => ({ move: uci(m), score: -search(pos.makeMove(m), depth - 1) }));
  const best = Math.max(...scores.map((s) => s.score));
  const accepted = scores.filter((s) => (isMateScore(best) ? isMateScore(s.score) : s.score === best)).map((s) => s.move).sort();
  const current = material(pos);
  const pass = pos.inCheck() ? null : -search(pos.passTurn(), depth - 1);
  return { legal: legal.length, current, pass, best, accepted, scores };
}

/** Basic sanity every puzzle position needs. Returns a list of problems (empty when fine). */
export function positionProblems(fen) {
  const problems = [];
  let pos;
  try { pos = Position.fromFen(fen); } catch (e) { return [`bad FEN: ${e.message}`]; }
  if (!pos.whiteToMove) problems.push("White should be to move");
  if (pos.count(Piece.make(6, true)) !== 1 || pos.count(Piece.make(6, false)) !== 1) problems.push("each side needs exactly one King");
  else {
    if (pos.inCheck(false)) problems.push("Black's King is already attacked");
    if (pos.legalMoves().length === 0) problems.push("White has no legal move");
  }
  return problems;
}

// Run directly (not imported by a test): analyse the position given on the command line.
if (process.argv[1]?.endsWith("puzzle-check.mjs")) {
  const [, , fen, depthArg] = process.argv;
  if (fen) {
    const depth = Number(depthArg) || 4;
    const pos = Position.fromFen(fen);
    console.log(positionProblems(fen).join("; ") || "position ok");
    console.log("mate in 1:", matesInOne(pos).map(uci).join(" ") || "none");
    console.log("mate in 2:", matesInTwo(pos).map(uci).join(" ") || "none");
    const a = analyse(fen, depth);
    console.log(`depth ${depth}: ${a.legal} legal moves, material now ${a.current}, if you pass ${a.pass}, best ${a.best}`);
    console.log("best moves:", a.accepted.join(" "));
    console.log(a.scores.sort((x, y) => y.score - x.score).slice(0, 8).map((s) => `${s.move}:${s.score}`).join("  "));
  }
}
