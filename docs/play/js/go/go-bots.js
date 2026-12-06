// The Go opponents. The same five animals play, from Bubbles (who plays almost at random) to Drake (who plays a thousand
// quick imaginary games before every move). Port of go/GoBots.kt.
//   level 1 Bubbles  random moves, takes a stone now and then
//   level 2 Kiki     takes stones, sometimes saves her own, otherwise random but careful
//   level 3 Felix    takes stones, saves his own, puts yours in atari, plays near the action
//   level 4 Owl      imagines a few hundred random games per move
//   level 5 Drake    imagines thousands, and stops early when it's decided
import { BLACK, WHITE, EMPTY, other } from "./go.js";
import { FastBoard } from "./go-fast.js";
import { PASS } from "./go-game.js";

/** Which kind of game each animal plays: the two gentlest play Capture Go, the others a full game. */
export function goModeFor(level) {
  if (level <= 1) return { mode: "capture", target: 1 };
  if (level === 2) return { mode: "capture", target: 3 };
  return { mode: "full", target: 1 };
}

/** What every legal move would do, so a bot can weigh them. Moves that fill the bot's own eye are left out. */
export function analyse(pos) {
  const me = pos.toPlay, opp = other(me);
  const fast = new FastBoard(pos.size).load(pos);
  const atariBefore = pos.stonesInAtari(me);
  const oppAtariBefore = new Set(pos.stonesInAtari(opp));
  const stones = [];
  for (let i = 0; i < pos.board.length; i++) if (pos.board[i] !== EMPTY) stones.push(i);
  const mid = (pos.size - 1) / 2;
  const out = [];
  for (let i = 0; i < pos.board.length; i++) {
    if (pos.board[i] !== EMPTY || fast.isOwnEye(i, me)) continue;
    const r = pos.play(i);
    if (!r.ok) continue;
    const after = r.position;
    const captured = r.captured.length;
    const selfAtari = captured === 0 && after.group(i).liberties.length === 1;
    let saved = 0;
    if (atariBefore.length) {
      const still = new Set(after.stonesInAtari(me));
      for (const s of atariBefore) if (after.get(s) === me && !still.has(s)) saved++;
    }
    let atari = 0;
    for (const s of after.stonesInAtari(opp)) if (!oppAtariBefore.has(s)) atari++;
    let dist = pos.size;
    for (const s of stones) dist = Math.min(dist, Math.abs(pos.x(s) - pos.x(i)) + Math.abs(pos.y(s) - pos.y(i)));
    const centre = Math.abs(pos.x(i) - mid) + Math.abs(pos.y(i) - mid);
    out.push({ i, captured, selfAtari, saved, atari, dist, centre });
  }
  return out;
}

const pick = (list, rng) => list[Math.floor(rng() * list.length)];
const best = (list, key, rng) => {
  const top = Math.max(...list.map(key));
  return pick(list.filter((c) => key(c) === top), rng);
};

/** Levels 1 to 3 don't think ahead: they look at what each move does right now. */
function chooseSimple(game, level, rng) {
  const pos = game.position;
  const full = game.options.mode === "full";
  const cands = analyse(pos);
  if (full && (game.lastMove === PASS || cands.length === 0 || game.moves.length >= pos.size * pos.size * 2.5)) return PASS;
  if (cands.length === 0) return PASS;
  const captures = cands.filter((c) => c.captured > 0);
  const safe = cands.filter((c) => !c.selfAtari);
  if (level <= 1) {
    if (captures.length && rng() < 0.5) return pick(captures, rng).i;
    return pick(cands, rng).i;
  }
  if (captures.length) return best(captures, (c) => c.captured, rng).i;
  const saves = cands.filter((c) => c.saved > 0 && !c.selfAtari);
  if (saves.length && (level >= 3 || rng() < 0.7)) return best(saves, (c) => c.saved, rng).i;
  if (level <= 2) return pick(safe.length ? safe : cands, rng).i;
  const ataris = safe.filter((c) => c.atari > 0);
  if (ataris.length) return best(ataris, (c) => c.atari, rng).i;
  const pool = safe.length ? safe : cands;
  // Play near the stones already on the board, and early on near the middle.
  const weights = pool.map((c) => 1 + (c.dist <= 2 ? 4 : 0) + Math.max(0, 3 - c.centre));
  let roll = rng() * weights.reduce((a, b) => a + b, 0);
  for (let k = 0; k < pool.length; k++) { roll -= weights[k]; if (roll <= 0) return pool[k].i; }
  return pool[pool.length - 1].i;
}

const BUDGET = { 4: { playouts: 350, ms: 1200 }, 5: { playouts: 2500, ms: 2600 } };
const sleep0 = () => new Promise((r) => setTimeout(r, 0));

/** Levels 4 and 5 try each sensible move by playing the rest of the game at random, again and again. */
async function chooseThinking(game, level, rng, { now, yieldEvery }) {
  const pos = game.position;
  const me = pos.toPlay;
  const { komi } = game.options;
  const budget = BUDGET[level] ?? BUDGET[5];
  const heur = analyse(pos);
  const base = new FastBoard(pos.size).load(pos);
  const scratch = new FastBoard(pos.size);
  const cands = []; // { move, wins, visits }
  const humanPassed = game.lastMove === PASS;
  for (const c of heur) {
    if (c.selfAtari && heur.some((o) => !o.selfAtari)) continue;
    // a little head start for moves that capture, save a stone or make an atari
    const prior = c.captured > 0 ? 3 : c.saved > 0 ? 2 : c.atari > 0 ? 1 : 0;
    cands.push({ move: c.i, wins: prior, visits: prior > 0 ? prior + 1 : 1, prior });
  }
  if (humanPassed || cands.length === 0 || game.moves.length >= pos.size * pos.size * 2.5) cands.push({ move: PASS, wins: 0, visits: 1, prior: 0 });
  if (cands.length === 1) return cands[0].move;
  const started = now();
  let total = cands.reduce((a, c) => a + c.visits, 0);
  for (let it = 0; it < budget.playouts * Math.max(1, Math.sqrt(cands.length / 20)); it++) {
    let pickC = cands[0], bestV = -Infinity;
    for (const c of cands) {
      const v = c.wins / c.visits + 0.6 * Math.sqrt(Math.log(total) / c.visits);
      if (v > bestV) { bestV = v; pickC = c; }
    }
    scratch.copyFrom(base);
    if (pickC.move === PASS) scratch.ko = -1; else scratch.play(pickC.move, me);
    const score = scratch.playout(other(me), rng);
    const blackWins = score - komi > 0;
    const won = (me === BLACK) === blackWins ? 1 : 0;
    pickC.visits++;
    pickC.wins += won;
    total++;
    if (it % yieldEvery === 0) {
      if (now() - started > budget.ms) break;
      await sleep0();
    }
  }
  const rate = (c) => c.wins / c.visits;
  const passCand = cands.find((c) => c.move === PASS);
  const moves = cands.filter((c) => c.move !== PASS);
  // The other side passed: pass too if that still wins; otherwise keep playing.
  if (passCand && (rate(passCand) >= 0.5 || moves.length === 0)) return PASS;
  const mostVisited = Math.max(...moves.map((c) => c.visits));
  const top = moves.filter((c) => c.visits >= mostVisited * 0.9);
  return top.reduce((a, c) => (rate(c) > rate(a) ? c : a)).move;
}

/**
 * Picks the move (a point number) or PASS for the animal whose turn it is. Asynchronous because the thinking animals
 * give the page a breather every few playouts, so the screen never freezes.
 */
export async function chooseGoMove(game, bot, rng = Math.random, { now = () => performance.now(), yieldEvery = 25 } = {}) {
  if (game.outcome) return PASS;
  if (bot.level <= 3 || game.options.mode === "capture") return chooseSimple(game, Math.min(bot.level, 3), rng);
  return chooseThinking(game, bot.level, rng, { now, yieldEvery });
}

export { BLACK, WHITE };
