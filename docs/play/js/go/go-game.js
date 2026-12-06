// A game of Go between two players: the moves so far, the captures, and who won. Port of go/GoGame.kt.
// Two kinds of game: "capture" (the first to capture enough stones wins, the way children first meet Go) and "full"
// (play on, pass when nothing is left to do, and count territory when both players pass).
import { GoPosition, BLACK, WHITE, EMPTY } from "./go.js";
import { makeRng, scoreGame, komiFor } from "./go-fast.js";

export const PASS = -1;

export class GoGame {
  /** options: { size, mode: "capture" | "full", target (captures to win), komi }. */
  constructor(options, positions = null, moves = null, caps = null) {
    this.options = options;
    this.positions = positions ?? [GoPosition.empty(options.size)];
    this.moves = moves ?? [];
    /** Stones captured so far, as [by Black, by White], after each move (the first entry is the empty board). */
    this.caps = caps ?? [[0, 0]];
    this._outcome = undefined;
  }

  static start({ size = 9, mode = "full", target = 1, komi = komiFor(size) } = {}) {
    return new GoGame({ size, mode, target, komi });
  }

  get size() { return this.options.size; }
  get position() { return this.positions[this.positions.length - 1]; }
  get toPlay() { return this.position.toPlay; }
  get lastMove() { return this.moves.length ? this.moves[this.moves.length - 1] : null; }
  get capturedByBlack() { return this.caps[this.caps.length - 1][0]; }
  get capturedByWhite() { return this.caps[this.caps.length - 1][1]; }

  /** How many passes in a row have just been played. */
  get passes() {
    let n = 0;
    for (let i = this.moves.length - 1; i >= 0 && this.moves[i] === PASS; i--) n++;
    return n;
  }

  /** The game after a stone is placed on point i, or null if the rules don't allow it. */
  play(i) {
    if (this.outcome) return null;
    const mover = this.toPlay;
    const r = this.position.play(i);
    if (!r.ok) return null;
    const [b, w] = this.caps[this.caps.length - 1];
    const caps = mover === BLACK ? [b + r.captured.length, w] : [b, w + r.captured.length];
    return new GoGame(this.options, [...this.positions, r.position], [...this.moves, i], [...this.caps, caps]);
  }

  /** The game after the side to move passes. */
  pass() {
    if (this.outcome) return null;
    return new GoGame(this.options, [...this.positions, this.position.passTurn()], [...this.moves, PASS], [...this.caps, this.caps[this.caps.length - 1]]);
  }

  /** Takes back up to count moves (never past the empty board). */
  undo(count = 1) {
    const n = Math.min(count, this.moves.length);
    if (n === 0) return this;
    return new GoGame(this.options, this.positions.slice(0, -n), this.moves.slice(0, -n), this.caps.slice(0, -n));
  }

  /**
   * null while the game goes on. Otherwise { blackWins: boolean|null, reason: "captures" | "score" | "stuck", ... }.
   * A scored game also says each side's points ({ black, white, komi, dead, owner, margin }): owner[i] is who owns point i.
   */
  get outcome() {
    if (this._outcome === undefined) this._outcome = this.#compute();
    return this._outcome;
  }

  get isOver() { return this.outcome !== null; }

  #compute() {
    const { mode, target, komi, size } = this.options;
    if (mode === "capture") {
      if (this.capturedByBlack >= target) return { blackWins: true, reason: "captures" };
      if (this.capturedByWhite >= target) return { blackWins: false, reason: "captures" };
      if (this.position.legalMoves().length === 0) return { blackWins: null, reason: "stuck" };
      return null;
    }
    if (this.passes < 2 && this.moves.length < size * size * 3) return null;
    // Seed the dead-stone guess from the position, so the same game always gets the same answer.
    let seed = 17;
    for (const m of this.moves) seed = (Math.imul(seed, 31) + m + 2) | 0;
    const { black, white, dead, owner } = scoreGame(this.position, makeRng(seed), 200);
    const margin = black - (white + komi);
    return { blackWins: margin > 0, reason: "score", black, white, komi, dead, owner, margin: Math.abs(margin) };
  }
}

export { BLACK, WHITE, EMPTY };
