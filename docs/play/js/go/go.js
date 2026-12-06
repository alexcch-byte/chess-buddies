// The rules of Go, small enough for teaching: stones, groups, liberties, captures, the no-suicide rule and the ko rule.
// A direct port of go/Go.kt, so the app and the web page agree. Points are numbered row by row from the top left:
// index = y * size + x, so the top left point is 0.

export const EMPTY = 0, BLACK = 1, WHITE = 2;
export const other = (color) => (color === BLACK ? WHITE : BLACK);
export const colorName = (color) => (color === BLACK ? "Black" : "White");

/** Why a stone can't be placed. */
export const GoError = Object.freeze({ OCCUPIED: "occupied", SUICIDE: "suicide", KO: "ko" });

export class GoPosition {
  /** board is a flat array of size * size with EMPTY, BLACK or WHITE. ko is the point nobody may play now, or -1. */
  constructor(size, board, toPlay = BLACK, ko = -1) {
    this.size = size;
    this.board = board;
    this.toPlay = toPlay;
    this.ko = ko;
  }

  /**
   * Builds a position from a picture: one string per row, X for Black, O for White, . for empty and k for an empty
   * point that the ko rule forbids. Spaces are ignored, so "X . O" and "X.O" are the same row.
   */
  static parse(rows, toPlay = BLACK) {
    const list = (typeof rows === "string" ? rows.trim().split("\n") : rows).map((r) => r.replace(/\s+/g, ""));
    const size = list.length;
    const board = new Array(size * size).fill(EMPTY);
    let ko = -1;
    list.forEach((row, y) => {
      if (row.length !== size) throw new Error(`Row ${y} has ${row.length} points, but the board is ${size} wide: ${row}`);
      [...row].forEach((c, x) => {
        if (c === "X") board[y * size + x] = BLACK;
        else if (c === "O") board[y * size + x] = WHITE;
        else if (c === "k") ko = y * size + x;
        else if (c !== ".") throw new Error(`Unknown point '${c}' in ${row}`);
      });
    });
    return new GoPosition(size, board, toPlay, ko);
  }

  static empty(size) { return new GoPosition(size, new Array(size * size).fill(EMPTY)); }

  get(i) { return this.board[i]; }
  index(x, y) { return y * this.size + x; }
  x(i) { return i % this.size; }
  y(i) { return Math.floor(i / this.size); }
  onBoard(x, y) { return x >= 0 && y >= 0 && x < this.size && y < this.size; }

  /** The points straight up, down, left and right. Diagonals never count in Go. */
  neighbors(i) {
    const x = this.x(i), y = this.y(i);
    const out = [];
    if (y > 0) out.push(i - this.size);
    if (x > 0) out.push(i - 1);
    if (x < this.size - 1) out.push(i + 1);
    if (y < this.size - 1) out.push(i + this.size);
    return out;
  }

  /** The stones connected to the one on point i, and the empty points next to them. null for an empty point. */
  group(i) {
    const color = this.board[i];
    if (color === EMPTY) return null;
    const stones = [];
    const liberties = new Set();
    const seen = new Set([i]);
    const stack = [i];
    while (stack.length) {
      const p = stack.pop();
      stones.push(p);
      for (const n of this.neighbors(p)) {
        const c = this.board[n];
        if (c === EMPTY) liberties.add(n);
        else if (c === color && !seen.has(n)) { seen.add(n); stack.push(n); }
      }
    }
    return { color, stones: stones.sort((a, b) => a - b), liberties: [...liberties].sort((a, b) => a - b) };
  }

  /** Every group of the given colour. */
  groups(color) {
    const seen = new Set();
    const out = [];
    for (let i = 0; i < this.board.length; i++) {
      if (this.board[i] !== color || seen.has(i)) continue;
      const g = this.group(i);
      g.stones.forEach((s) => seen.add(s));
      out.push(g);
    }
    return out;
  }

  /** Every stone of the given colour whose group has exactly one liberty left. */
  stonesInAtari(color) {
    return this.groups(color).filter((g) => g.liberties.length === 1).flatMap((g) => g.stones);
  }

  count(color) { return this.board.reduce((n, c) => (c === color ? n + 1 : n), 0); }

  /**
   * Places a stone for the side to play. Returns { ok, position, captured, error }.
   * Taking the last liberty of enemy stones captures them. A stone with no liberties left is not allowed (suicide),
   * unless it captured something. The ko rule forbids retaking a single stone at once.
   */
  play(i) {
    if (i < 0 || i >= this.board.length || this.board[i] !== EMPTY) return { ok: false, error: GoError.OCCUPIED, captured: [] };
    if (i === this.ko) return { ok: false, error: GoError.KO, captured: [] };
    const me = this.toPlay;
    const board = this.board.slice();
    board[i] = me;
    const next = new GoPosition(this.size, board, me);
    const captured = [];
    for (const n of this.neighbors(i)) {
      if (board[n] !== other(me)) continue;
      const g = next.group(n);
      if (g.liberties.length === 0) {
        for (const s of g.stones) if (board[s] !== EMPTY) { board[s] = EMPTY; captured.push(s); }
      }
    }
    const mine = next.group(i);
    if (mine.liberties.length === 0) return { ok: false, error: GoError.SUICIDE, captured: [] };
    // A single stone that took a single stone and could be taken straight back: that's a ko.
    const ko = captured.length === 1 && mine.stones.length === 1 && mine.liberties.length === 1 ? captured[0] : -1;
    return { ok: true, error: null, captured: captured.sort((a, b) => a - b), position: new GoPosition(this.size, board, other(me), ko) };
  }

  /** Every point the side to play may place a stone on. */
  legalMoves() {
    const out = [];
    for (let i = 0; i < this.board.length; i++) if (this.play(i).ok) out.push(i);
    return out;
  }

  /** Hands the turn to the other side (a pass). The ko rule only lasts for one turn, so it ends. */
  passTurn() { return new GoPosition(this.size, this.board, other(this.toPlay), -1); }

  /** The same stones with the other side to play, keeping a ko if there is one. */
  withToPlay(color) { return new GoPosition(this.size, this.board, color, this.ko); }

  /**
   * Who owns the empty points. A region of empty points belongs to a colour when only that colour's stones touch it.
   * Returns { black, white, neutral } as sorted arrays of points.
   */
  territory() {
    const seen = new Set();
    const out = { black: [], white: [], neutral: [] };
    for (let i = 0; i < this.board.length; i++) {
      if (this.board[i] !== EMPTY || seen.has(i)) continue;
      const region = [];
      const touching = new Set();
      const stack = [i];
      seen.add(i);
      while (stack.length) {
        const p = stack.pop();
        region.push(p);
        for (const n of this.neighbors(p)) {
          const c = this.board[n];
          if (c === EMPTY) { if (!seen.has(n)) { seen.add(n); stack.push(n); } } else touching.add(c);
        }
      }
      const owner = touching.size === 1 ? (touching.has(BLACK) ? "black" : "white") : "neutral";
      out[owner].push(...region);
    }
    for (const k of Object.keys(out)) out[k].sort((a, b) => a - b);
    return out;
  }

  /**
   * How many eyes the group on point i has: separate empty regions next to the group that only stones of its colour
   * (and the edge of the board) surround. A stone of its own colour inside the eye space is fine, even if it isn't
   * joined to the group: that's how the key point of a "bent three" makes two eyes. A group with two eyes can never
   * be captured, because the opponent can't fill both (suicide).
   */
  eyes(i) {
    const g = this.group(i);
    if (!g) return 0;
    const seen = new Set();
    let eyes = 0;
    for (const lib of g.liberties) {
      if (seen.has(lib)) continue;
      let enclosed = true;
      const stack = [lib];
      seen.add(lib);
      while (stack.length) {
        const p = stack.pop();
        for (const n of this.neighbors(p)) {
          if (this.board[n] === EMPTY) { if (!seen.has(n)) { seen.add(n); stack.push(n); } } else if (this.board[n] !== g.color) enclosed = false;
        }
      }
      if (enclosed) eyes++;
    }
    return eyes;
  }

  /** The picture again (the opposite of parse). */
  toText() {
    const rows = [];
    for (let y = 0; y < this.size; y++) {
      let row = "";
      for (let x = 0; x < this.size; x++) {
        const i = this.index(x, y);
        row += this.board[i] === BLACK ? "X" : this.board[i] === WHITE ? "O" : i === this.ko ? "k" : ".";
      }
      rows.push(row);
    }
    return rows.join("\n");
  }
}

/** "c3"-style names for the points of small boards, with columns a, b, c... from the left and rows 1, 2, 3... from the top. */
export const pointName = (size, i) => `${String.fromCharCode(97 + (i % size))}${Math.floor(i / size) + 1}`;
