// Checks Go puzzles with the real rules engine, so the answers in the puzzle catalog are computed, not guessed.
// Used by web-tests/go-puzzles.test.mjs, and from the command line while writing new puzzles:
//   node web-tests/go-check.mjs "<rows separated by />" [target]     e.g. ".....//..O..//....." c3
import { GoPosition, BLACK, WHITE, EMPTY, pointName } from "../docs/play/js/go/go.js";
import { GoRules, GoGoal } from "../docs/play/js/lessons/go-lessons.js";

const names = (size, set) => [...set].sort((a, b) => a - b).map((p) => pointName(size, p));

/** Every Black move that captures the White stone on `target` right now. */
export function capturingMoves(pos, target) {
  const out = [];
  for (const m of pos.legalMoves()) {
    const r = pos.play(m);
    if (r.ok && r.position.get(target) !== WHITE) out.push(m);
  }
  return out;
}

/**
 * The first moves that trap the White group on `target`: it isn't captured yet, but whatever White plays next (or
 * if White passes), Black has a move that captures it. A puzzle needs these and no capture in one move.
 */
export function netFirstMoves(pos, target) {
  const first = [];
  for (const m of pos.legalMoves()) {
    const r = pos.play(m);
    if (!r.ok || r.position.get(target) !== WHITE) continue; // captured at once: that's a capture in one
    const white = r.position.withToPlay(WHITE);
    const replies = [null, ...white.legalMoves()];
    const trapped = replies.every((w) => {
      const after = w === null ? white.passTurn().withToPlay(BLACK) : white.play(w).position.withToPlay(BLACK);
      return capturingMoves(after, target).length > 0;
    });
    if (trapped) first.push(m);
  }
  return first;
}

/** Every move that solves a one-shot goal (the same test the app uses). */
export function solutions(pos, goal) {
  return pos.legalMoves().filter((m) => GoRules.solves(goal, pos, m, pos.play(m)));
}

export { names };

// Run directly (not imported by a test): analyse a picture given on the command line.
if (process.argv[1]?.endsWith("go-check.mjs") && process.argv[2]) {
  const rows = process.argv[2].split("/").filter((r) => r.length);
  const pos = GoPosition.parse(rows);
  console.log(pos.toText());
  const target = process.argv[3];
  const t = target ? (target.charCodeAt(0) - 97) + (Number(target.slice(1)) - 1) * pos.size : -1;
  console.log("captures at once:", names(pos.size, new Set(pos.legalMoves().filter((m) => pos.play(m).captured.length))).join(" ") || "none");
  const atari = solutions(pos, GoGoal.atari);
  console.log("atari moves:", names(pos.size, new Set(atari)).join(" ") || "none");
  const double = solutions(pos, { kind: "doubleAtari" });
  console.log("double atari:", names(pos.size, new Set(double)).join(" ") || "none");
  if (t >= 0) console.log("net first moves for", target, ":", names(pos.size, new Set(netFirstMoves(pos, t))).join(" ") || "none");
}
