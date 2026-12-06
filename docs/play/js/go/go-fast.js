// A fast, mutable Go board for random playouts, plus area scoring and a dead-stone guess. The slower GoPosition (go.js)
// is the reference for the rules; this one does the same moves with no allocation, so the bots can play thousands of
// games in their heads. Port of go/GoFast.kt.
import { GoPosition, BLACK, WHITE, EMPTY } from "./go.js";

/** Small seedable random numbers (mulberry32), so a test can replay a game exactly. */
export function makeRng(seed = 1) {
  let a = seed >>> 0;
  return () => {
    a = (a + 0x6D2B79F5) | 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

export class FastBoard {
  constructor(size) {
    this.size = size;
    this.n = size * size;
    this.b = new Int8Array(this.n);
    this.ko = -1;
    this.koFor = 0;
    this.nbr = []; // neighbours of every point
    for (let i = 0; i < this.n; i++) {
      const x = i % size, y = (i / size) | 0, list = [];
      if (y > 0) list.push(i - size);
      if (x > 0) list.push(i - 1);
      if (x < size - 1) list.push(i + 1);
      if (y < size - 1) list.push(i + size);
      this.nbr.push(list);
    }
    this.mark = new Int32Array(this.n);
    this.lmark = new Int32Array(this.n);
    this.gen = 0;
    this.stones = new Int16Array(this.n);
    this.stoneCount = 0;
    this.libs = 0;
    this.found = new Int16Array(40); // moves that answer an atari, found during a playout
  }

  load(pos) {
    for (let i = 0; i < this.n; i++) this.b[i] = pos.board[i];
    this.ko = pos.ko;
    this.koFor = pos.ko >= 0 ? pos.toPlay : 0;
    return this;
  }

  copyFrom(other) {
    this.b.set(other.b);
    this.ko = other.ko;
    this.koFor = other.koFor;
    return this;
  }

  /** Flood-fills the group on point p: fills this.stones / this.stoneCount and this.libs. */
  #flood(p) {
    const color = this.b[p];
    const g = ++this.gen;
    let count = 0, libs = 0;
    this.stones[count++] = p;
    this.mark[p] = g;
    for (let k = 0; k < count; k++) {
      const q = this.stones[k];
      const around = this.nbr[q];
      for (let j = 0; j < around.length; j++) {
        const r = around[j];
        const c = this.b[r];
        if (c === EMPTY) { if (this.lmark[r] !== g) { this.lmark[r] = g; libs++; } }
        else if (c === color && this.mark[r] !== g) { this.mark[r] = g; this.stones[count++] = r; }
      }
    }
    this.stoneCount = count;
    this.libs = libs;
  }

  /** Places a stone. Returns the number of stones captured, or -1 if the move isn't allowed (occupied, ko or suicide). */
  play(i, color) {
    if (this.b[i] !== EMPTY) return -1;
    if (i === this.ko && color === this.koFor) return -1;
    const opp = 3 - color;
    this.b[i] = color;
    let captured = 0, lastCaptured = -1;
    const around = this.nbr[i];
    for (let j = 0; j < around.length; j++) {
      const n = around[j];
      if (this.b[n] !== opp) continue;
      this.#flood(n);
      if (this.libs === 0) {
        const count = this.stoneCount;
        for (let k = 0; k < count; k++) { this.b[this.stones[k]] = EMPTY; lastCaptured = this.stones[k]; }
        captured += count;
      }
    }
    this.#flood(i);
    if (this.libs === 0) { this.b[i] = EMPTY; return -1; } // suicide (nothing was captured, or it would have liberties)
    if (captured === 1 && this.stoneCount === 1 && this.libs === 1) { this.ko = lastCaptured; this.koFor = opp; }
    else this.ko = -1;
    return captured;
  }

  /** Liberties of the group on p (0 for an empty point). */
  liberties(p) {
    if (this.b[p] === EMPTY) return 0;
    this.#flood(p);
    return this.libs;
  }

  /** True for a point that only the given colour surrounds, so filling it would be a silly thing for a bot to do. */
  isOwnEye(p, color) {
    const around = this.nbr[p];
    for (let j = 0; j < around.length; j++) if (this.b[around[j]] !== color) return false;
    const x = p % this.size, y = (p / this.size) | 0, s = this.size;
    let bad = 0, edge = 0;
    for (const [dx, dy] of [[-1, -1], [1, -1], [-1, 1], [1, 1]]) {
      const cx = x + dx, cy = y + dy;
      if (cx < 0 || cy < 0 || cx >= s || cy >= s) { edge = 1; continue; }
      if (this.b[cy * s + cx] !== color) bad++;
    }
    return bad + edge < 2; // a stone of the other colour on a diagonal, or the edge plus one, makes it a false eye
  }

  /** A random legal move for `color` that doesn't fill its own eye, or -1 if there is none (so it should pass). */
  randomMove(color, rng) {
    const start = (rng() * this.n) | 0;
    for (let k = 0; k < this.n; k++) {
      const p = (start + k) % this.n;
      if (this.b[p] !== EMPTY || this.isOwnEye(p, color)) continue;
      if (this.play(p, color) >= 0) return p;
    }
    return -1;
  }

  /**
   * Each side's area: its stones plus the empty regions only that colour touches. If an array is given it is filled
   * with who owns each point (BLACK, WHITE, or EMPTY for points nobody owns).
   */
  areaSplit(owners = null) {
    let black = 0, white = 0;
    const g = ++this.gen;
    if (owners) owners.fill(EMPTY);
    for (let i = 0; i < this.n; i++) {
      const c = this.b[i];
      if (c === BLACK) { black++; if (owners) owners[i] = BLACK; }
      else if (c === WHITE) { white++; if (owners) owners[i] = WHITE; }
      else if (this.mark[i] !== g) {
        let count = 0, touchB = false, touchW = false;
        this.stones[count++] = i;
        this.mark[i] = g;
        for (let k = 0; k < count; k++) {
          const q = this.stones[k];
          const around = this.nbr[q];
          for (let j = 0; j < around.length; j++) {
            const r = around[j];
            const cc = this.b[r];
            if (cc === EMPTY) { if (this.mark[r] !== g) { this.mark[r] = g; this.stones[count++] = r; } }
            else if (cc === BLACK) touchB = true;
            else touchW = true;
          }
        }
        const side = touchB && !touchW ? BLACK : touchW && !touchB ? WHITE : EMPTY;
        if (side === BLACK) black += count;
        else if (side === WHITE) white += count;
        if (owners && side !== EMPTY) for (let k = 0; k < count; k++) owners[this.stones[k]] = side;
      }
    }
    return { black, white };
  }

  /** Black's area minus White's. */
  areaScore() {
    const { black, white } = this.areaSplit();
    return black - white;
  }

  /**
   * The playouts' one bit of sense: if the stone just played, or one next to it, has a group in atari, the side to move
   * either takes it or runs with it (when that doesn't fill its own eye). Returns the move played, or -1.
   */
  #answer(color, last, rng) {
    const found = this.found;
    let n = 0;
    const look = (r) => {
      if (this.b[r] === EMPTY) return;
      this.#flood(r);
      if (this.libs !== 1) return;
      for (let k = 0; k < this.stoneCount; k++) {
        const around = this.nbr[this.stones[k]];
        for (let j = 0; j < around.length; j++) {
          const q = around[j];
          if (this.b[q] === EMPTY) { if (n < found.length) found[n++] = q; return; }
        }
      }
    };
    look(last);
    const around = this.nbr[last];
    for (let j = 0; j < around.length; j++) look(around[j]);
    if (n === 0) return -1;
    const start = (rng() * n) | 0;
    for (let k = 0; k < n; k++) {
      const q = found[(start + k) % n];
      if (this.b[q] !== EMPTY || this.isOwnEye(q, color)) continue;
      if (this.play(q, color) >= 0) return q;
    }
    return -1;
  }

  /** Plays random moves for both sides until neither can do anything useful. Returns Black's area minus White's. */
  playout(toPlay, rng) {
    let color = toPlay, passes = 0, last = -1;
    const cap = this.n * 3;
    for (let moves = 0; moves < cap && passes < 2; moves++) {
      let m = last >= 0 ? this.#answer(color, last, rng) : -1;
      if (m < 0) m = this.randomMove(color, rng);
      if (m < 0) { passes++; this.ko = -1; last = -1; } else { passes = 0; last = m; }
      color = 3 - color;
    }
    return this.areaScore();
  }
}

/**
 * The score of a finished game, after taking away the stones that couldn't have lived.
 * Dead stones are guessed by playing the position out at random many times: a stone is dead if the other side owned
 * its point in about two thirds of the playouts. Returns { black, white, dead, owner } where black and white are the
 * areas (stones plus territory) after the dead stones are taken off, before komi, and owner says who owns each point.
 */
export function scoreGame(pos, rng = makeRng(7), playouts = 200) {
  const size = pos.size, n = size * size;
  const owned = new Int32Array(n); // times each point ended as Black's (+1) or White's (-1)
  const work = new FastBoard(size);
  const start = new FastBoard(size).load(pos);
  for (let k = 0; k < playouts; k++) {
    work.copyFrom(start);
    work.playout(pos.toPlay, rng);
    for (let i = 0; i < n; i++) {
      if (work.b[i] === BLACK) owned[i]++;
      else if (work.b[i] === WHITE) owned[i]--;
      else {
        // an empty point goes to whichever colour borders it
        let touchB = false, touchW = false;
        for (const q of work.nbr[i]) { if (work.b[q] === BLACK) touchB = true; else if (work.b[q] === WHITE) touchW = true; }
        if (touchB && !touchW) owned[i]++;
        else if (touchW && !touchB) owned[i]--;
      }
    }
  }
  const dead = [];
  const cleaned = new FastBoard(size).load(pos);
  for (let i = 0; i < n; i++) {
    const c = pos.board[i];
    if (c === EMPTY) continue;
    const mine = c === BLACK ? owned[i] : -owned[i]; // net times the stone's own colour owned the point
    if (mine < playouts * -0.3) { dead.push(i); cleaned.b[i] = EMPTY; } // the other side owned the point in about two playouts out of three
  }
  const owner = new Int8Array(n);
  const { black, white } = cleaned.areaSplit(owner);
  return { black, white, dead, owner: [...owner] };
}

/** Komi: points White gets for moving second. Small boards need a small one. */
export const komiFor = (size) => (size <= 5 ? 0.5 : size <= 7 ? 4.5 : 5.5);

export { GoPosition };
