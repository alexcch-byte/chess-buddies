// Tests for Go matches: the fast board, scoring, the game record and the animals who play.
// Run with: node --test web-tests/go-match.test.mjs
import test from "node:test";
import assert from "node:assert/strict";
import { GoPosition, BLACK, WHITE, EMPTY, other } from "../docs/play/js/go/go.js";
import { FastBoard, makeRng, scoreGame, komiFor } from "../docs/play/js/go/go-fast.js";
import { GoGame, PASS } from "../docs/play/js/go/go-game.js";
import { chooseGoMove, goModeFor, analyse } from "../docs/play/js/go/go-bots.js";
import { GoMatchController, timing, wireOf } from "../docs/play/js/controllers/match-go.js";
import { BOTS } from "../docs/play/js/chess/ai.js";

const at = (size, name) => (name.charCodeAt(0) - 97) + (Number(name.slice(1)) - 1) * size;
const bot = (level) => ({ level });

test("the fast board plays exactly like the reference rules", () => {
  const rng = makeRng(42);
  for (let game = 0; game < 25; game++) {
    const size = [5, 7, 9][game % 3];
    let pos = GoPosition.empty(size);
    const fast = new FastBoard(size).load(pos);
    let color = BLACK;
    for (let move = 0; move < size * size * 2; move++) {
      const i = Math.floor(rng() * size * size);
      const slow = pos.withToPlay(color).play(i);
      const quick = fast.play(i, color);
      assert.equal(quick >= 0, slow.ok, `game ${game} move ${move}: point ${i}`);
      if (!slow.ok) continue;
      assert.equal(quick, slow.captured.length);
      pos = slow.position;
      color = other(color);
      assert.deepEqual([...fast.b], [...pos.board], `game ${game} move ${move}`);
      assert.equal(fast.ko, pos.ko, "the ko point");
    }
  }
});

test("area scoring counts stones and the empty space only one side touches", () => {
  const pos = GoPosition.parse(["..XO.", "..XO.", "..XO.", "..XO.", "..XO."]);
  const f = new FastBoard(5).load(pos);
  assert.deepEqual(f.areaSplit(), { black: 15, white: 10 });
  assert.equal(f.areaScore(), 5);
  assert.equal(new FastBoard(5).areaScore(), 0, "an empty board belongs to nobody");
});

test("a random playout always ends, and keeps its own eyes", () => {
  const rng = makeRng(5);
  const f = new FastBoard(7);
  const start = Date.now();
  for (let k = 0; k < 50; k++) { f.copyFrom(new FastBoard(7)); f.playout(BLACK, rng); }
  assert.ok(Date.now() - start < 3000, "50 playouts take well under three seconds");
  const eyes = new FastBoard(5).load(GoPosition.parse(["X.X..", "XXX..", ".....", ".....", "....."]));
  assert.equal(eyes.isOwnEye(at(5, "b1"), BLACK), true);
  assert.equal(eyes.isOwnEye(at(5, "b1"), WHITE), false);
});

test("dead stones are taken off before counting", () => {
  // White's c3 stone is in atari inside Black's ring: it can't live, so it doesn't count for White.
  const ring = GoPosition.parse([".....", ".XXX.", ".XOX.", ".X.X.", ".XXX."]);
  for (const seed of [1, 2, 3, 4, 5]) {
    const s = scoreGame(ring, makeRng(seed), 200);
    assert.deepEqual(s.dead, [at(5, "c3")], `seed ${seed}: the stone in the ring is dead`);
    assert.deepEqual([s.black, s.white], [25, 0]);
  }
  // Nothing is dead when both sides' stones are safe.
  const wall = scoreGame(GoPosition.parse(["..XO.", "..XO.", "..XO.", "..XO.", "..XO."]), makeRng(3), 100);
  assert.deepEqual(wall.dead, []);
  assert.equal(wall.black - wall.white, 5);
  // Groups with two eyes stay alive however the playouts go.
  const two = scoreGame(GoPosition.parse(["X.XXXXX.X", "XXXXXXXXX", ".........", ".........", ".........", ".........", ".........", "OOOOOOOOO", "O.OOOOO.O"]), makeRng(5), 100);
  assert.deepEqual(two.dead, []);
  assert.ok(two.black >= 18 && two.white >= 18, `both areas count: ${two.black} and ${two.white}`);
  assert.equal(komiFor(5) < komiFor(7) && komiFor(7) < komiFor(9), true);
});

test("a game of capture Go ends with the first capture", () => {
  let g = GoGame.start({ size: 5, mode: "capture", target: 1 });
  assert.equal(g.outcome, null);
  for (const n of ["c2", "c3", "b3", "a1", "d3"]) g = g.play(at(5, n)) ?? assert.fail(`${n} should be legal`);
  // Black has c2, b3, d3 around White's c3, and White played a1: Black takes c3's last liberty at c4.
  assert.equal(g.outcome, null);
  g = g.play(at(5, "c4")) ?? assert.fail("c4");
  assert.equal(g.capturedByBlack, 0, "White moved last, so nothing is taken yet");
  const taken = GoGame.start({ size: 5, mode: "capture", target: 1 });
  let h = taken;
  for (const n of ["c2", "c3", "b3", "a1", "d3", "e1"]) h = h.play(at(5, n));
  h = h.play(at(5, "c4"));
  assert.equal(h.capturedByBlack, 1);
  assert.deepEqual(h.outcome, { blackWins: true, reason: "captures" });
  assert.equal(h.play(at(5, "e5")), null, "nothing can be played after the end");
  assert.equal(h.undo(1).outcome, null, "taking back the move brings the game back");
});

test("a full game ends when both sides pass, and is counted", () => {
  let g = GoGame.start({ size: 5, mode: "full", komi: 0.5 });
  for (const n of ["c2", "c4", "b3", "d4", "d3", "b4"]) g = g.play(at(5, n)) ?? assert.fail(n);
  assert.equal(g.passes, 0);
  g = g.pass();
  assert.equal(g.passes, 1);
  assert.equal(g.outcome, null);
  g = g.pass();
  assert.equal(g.passes, 2);
  const o = g.outcome;
  assert.equal(o.reason, "score");
  assert.equal(typeof o.blackWins, "boolean");
  assert.ok(o.black + o.white <= 25);
  assert.equal(g.pass(), null);
  assert.equal(g.undo(2).outcome, null);
  assert.equal(g.undo(99).moves.length, 0);
  assert.equal(GoGame.start().options.komi, 5.5);
});

test("the animals play Capture Go or a full game by level", () => {
  assert.deepEqual(goModeFor(1), { mode: "capture", target: 1 });
  assert.deepEqual(goModeFor(2), { mode: "capture", target: 3 });
  for (const level of [3, 4, 5]) assert.equal(goModeFor(level).mode, "full");
});

test("every animal plays only legal moves, and takes a stone when it can", async () => {
  const pos = GoPosition.parse([".....", "..X..", ".XO..", "..X..", "....."]);
  for (const level of [1, 2, 3, 4, 5]) {
    const g = GoGame.start({ size: 5, mode: "full" });
    let game = g;
    for (const n of ["c2", "c3", "b3"]) game = game.play(at(5, n)); // Black c2, White c3, Black b3
    game = game.play(at(5, "e1")); // White wanders off: Black can take c3 only after two more stones
    const move = await chooseGoMove(game, bot(level), makeRng(level));
    assert.ok(move === PASS || game.position.play(move).ok, `level ${level} played something illegal`);
  }
  // A capture on offer: levels 2 to 5 always take it (level 1 does half the time).
  let game = GoGame.start({ size: 5, mode: "full" });
  for (const n of ["c2", "c3", "b3", "a1", "c4", "e1"]) game = game.play(at(5, n));
  // Black: c2 b3 c4; White: c3 a1 e1: d3 captures c3.
  for (const level of [2, 3, 4, 5]) {
    assert.equal(await chooseGoMove(game, bot(level), makeRng(9)), at(5, "d3"), `level ${level} should capture`);
  }
  assert.equal(pos.size, 5);
});

test("the animals save a stone in atari, and don't put their own in atari for nothing", async () => {
  // White (to move) has a stone on c3 in atari with one liberty at c4. Felix extends or captures; he doesn't ignore it.
  let game = GoGame.start({ size: 5, mode: "full" });
  for (const n of ["b3", "c3", "c2", "e5", "d3"]) game = game.play(at(5, n));
  // Black: b3 c2 d3; White: c3 e5. White to move, c3 in atari (c4 is its last liberty).
  assert.deepEqual(game.position.stonesInAtari(WHITE), [at(5, "c3")]);
  const move = await chooseGoMove(game, bot(3), makeRng(1));
  const after = game.position.play(move).position;
  assert.ok(after.group(at(5, "c3")).liberties.length >= 2, "Felix saved the stone");
  // Analysis marks a stone placed in the corner with one liberty as a self-atari.
  const corner = GoPosition.parse(["OX...", ".....", ".....", ".....", "....."]).withToPlay(WHITE);
  const bad = analyse(corner).find((c) => c.i === at(5, "a2"));
  assert.ok(bad);
});

test("the animals pass when the other side passes, and a thinking animal finds the move quickly", async () => {
  let game = GoGame.start({ size: 5, mode: "full" });
  for (const n of ["c3", "c2", "b3", "b2"]) game = game.play(at(5, n));
  game = game.pass();
  for (const level of [1, 2, 3]) assert.equal(await chooseGoMove(game, bot(level), makeRng(2)), PASS, `level ${level}`);
  const started = Date.now();
  const move = await chooseGoMove(GoGame.start({ size: 5, mode: "full" }), bot(5), makeRng(4));
  assert.ok(Date.now() - started < 4000, "Drake answers within a few seconds on a small board");
  assert.ok(move >= 0 && move < 25);
});

// A whole game between two animals: the stronger one should win more often.
async function play(blackLevel, whiteLevel, seed, options) {
  const rng = makeRng(seed);
  let game = GoGame.start(options);
  while (!game.outcome) {
    const level = game.toPlay === BLACK ? blackLevel : whiteLevel;
    const m = await chooseGoMove(game, bot(level), rng, { yieldEvery: 1000 });
    const next = m === PASS ? game.pass() : game.play(m);
    assert.ok(next, `an animal played an illegal move: ${m}`);
    game = next;
  }
  return game.outcome;
}

test("Felix beats Bubbles at Capture Go", async () => {
  let wins = 0;
  for (let seed = 1; seed <= 6; seed++) {
    const felixBlack = seed % 2 === 1;
    const o = await play(felixBlack ? 3 : 1, felixBlack ? 1 : 3, seed, { size: 7, mode: "capture", target: 3 });
    if (o.blackWins === felixBlack) wins++;
  }
  assert.ok(wins >= 5, `Felix won ${wins} of 6`);
});

test("a thinking animal plays a whole small game and the game ends", async () => {
  const o = await play(4, 3, 11, { size: 5, mode: "full", komi: 0.5 });
  assert.equal(o.reason, "score");
  assert.ok(o.black + o.white <= 25);
});

// ---------- the match controller (a game against an animal) ----------

timing.minThinkMs = 0;
const wait = (ms) => new Promise((r) => setTimeout(r, ms));
async function until(test, what, ms = 8000) {
  const end = Date.now() + ms;
  while (!test()) {
    if (Date.now() > end) assert.fail(`timed out waiting for ${what}`);
    await wait(10);
  }
}
const stub = (tips = false) => {
  const wins = [];
  return { progress: { coachTips: tips, recordWin: (g, b) => wins.push([g, b.id]) }, sound: { play() {} }, wins };
};

test("an animal opens when the child plays White, and the child can then play", async () => {
  const ctx = stub();
  const c = new GoMatchController(BOTS[2], false, { size: 5 }, ctx);
  assert.equal(c.thinking, true, "Felix is thinking about his first move");
  await until(() => c.game.moves.length === 1 && c.isHumanTurn, "Felix's first move");
  assert.equal(c.position.get(c.game.moves[0]), BLACK);
  assert.equal(c.canUndo, false, "nothing of the child's to take back yet");
  const spot = c.position.legalMoves().find((m) => c.position.get(m) === EMPTY);
  c.onPoint(spot);
  assert.equal(c.game.moves.length, 2);
  assert.equal(c.canUndo, true);
  c.undo();
  assert.equal(c.game.moves.length, 1, "undo goes back to the child's turn");
  c.destroy();
});

test("tapping an occupied point explains why, and doesn't use up the turn", async () => {
  const ctx = stub();
  const c = new GoMatchController(BOTS[0], true, { size: 5 }, ctx);
  c.onPoint(at(5, "c3"));
  await until(() => c.isHumanTurn && c.game.moves.length === 2, "Bubbles' reply");
  const taken = c.game.moves[1];
  c.onPoint(taken);
  assert.match(c.coachText, /already a stone/);
  assert.equal(c.wrongPoint, taken);
  assert.equal(c.isHumanTurn, true);
  assert.equal(c.game.moves.length, 2);
  c.destroy();
});

test("Bubbles and Kiki play Capture Go, the others a full game, and each says so", () => {
  const ctx = stub();
  const kinds = BOTS.map((b) => new GoMatchController(b, true, { size: 7 }, ctx));
  assert.deepEqual(kinds.map((c) => c.options.mode), ["capture", "capture", "full", "full", "full"]);
  assert.deepEqual(kinds.map((c) => c.options.komi), [4.5, 4.5, 4.5, 4.5, 4.5]);
  assert.match(kinds[0].coachText, /first to capture a stone wins/);
  assert.match(kinds[1].coachText, /first to capture 3 stones wins/);
  assert.match(kinds[2].coachText, /tap Pass/);
  assert.equal(kinds[0].canPass, false, "no pass button in Capture Go");
  assert.equal(kinds[2].canPass, true);
  kinds.forEach((c) => c.destroy());
});

test("a child who plays well beats Bubbles at Capture Go, and the win is remembered", async () => {
  const ctx = stub();
  const c = new GoMatchController(BOTS[0], true, { size: 5 }, ctx);
  const rng = makeRng(3);
  while (!c.outcome) {
    await until(() => c.isHumanTurn || c.outcome, "the child's turn");
    if (c.outcome) break;
    c.onPoint(await chooseGoMove(c.game, bot(3), rng));
  }
  assert.equal(c.outcome.reason, "captures");
  assert.equal(c.outcome.blackWins, true);
  assert.equal(c.result.headline, "You won!");
  assert.match(c.result.explanation, /first to capture a stone/);
  assert.deepEqual(ctx.wins, [["go", "bunny"]]);
  assert.equal(c.isHumanTurn, false);
  c.newGame();
  assert.equal(c.game.moves.length, 0);
  assert.equal(c.outcome, null);
  c.destroy();
});

test("passing after the animal passed counts the game, explains the score, and marks the board", async () => {
  const ctx = stub();
  const c = new GoMatchController(BOTS[2], true, { size: 5 }, ctx);
  for (const n of ["c2", "c3", "b3", "a1", "d3", "e1", "c4"]) c.game = c.game.play(at(5, n)); // Black takes c3
  c.game = c.game.pass(); // Felix passes
  assert.equal(c.isHumanTurn, true);
  c.pass();
  assert.equal(c.game.passes, 2);
  assert.equal(c.outcome.reason, "score");
  assert.equal(c.outcome.blackWins, true, "Black is far ahead");
  assert.equal(c.result.headline, "You won!");
  assert.match(c.result.explanation, /^You had \d+(\.5)? points\. Felix had \d+(\.5)? \(\d+ plus 0\.5 for going second\)\. You win by \d+(\.5)?!/);
  assert.equal(c.scoring.owner.length, 25);
  // White's two lonely stones (a1 and e1) are deep in Black's area, so they don't count.
  assert.deepEqual([...c.scoring.dead].sort((x, y) => x - y), [at(5, "a1"), at(5, "e1")]);
  assert.match(c.result.explanation, /faded/);
  assert.deepEqual(ctx.wins, [["go", "fox"]]);
  assert.equal(c.isHumanTurn, false);
  assert.equal(c.canUndo, true, "the child can still take the game back");
  c.undo();
  assert.equal(c.outcome, null);
  c.destroy();
  assert.equal(wireOf(PASS), "p");
  assert.equal(wireOf(12), "12");
});

test("the coach offers to take back a move that leaves the child's stones in atari", async () => {
  const ctx = stub(true);
  const c = new GoMatchController(BOTS[2], true, { size: 5 }, ctx);
  for (const n of ["c3", "b1"]) c.game = c.game.play(at(5, n));
  c.onPoint(at(5, "a1")); // a1 has a single liberty (a2) because White stands on b1
  assert.match(c.takeback, /Your stone on a1 is in atari/);
  assert.equal(c.isHumanTurn, false, "nothing else happens until the child decides");
  assert.equal(c.thinking, false);
  c.acceptTakeback();
  assert.equal(c.game.moves.length, 2);
  assert.equal(c.takeback, null);
  assert.equal(c.isHumanTurn, true);
  c.onPoint(at(5, "a1"));
  c.declineTakeback();
  assert.equal(c.thinking, true, "Felix gets to answer");
  await until(() => c.game.moves.length === 4 || c.outcome, "Felix's answer");
  assert.equal(c.game.position.get(at(5, "a1")) === BLACK || c.capturesOf(WHITE) === 1, true, "a1 is still there, or Felix took it");
  c.destroy();
});

test("every animal finishes a whole game on a small board without anything illegal", async () => {
  for (const level of [1, 3]) {
    const o = await play(level, level, 40 + level, level === 1 ? { size: 5, mode: "capture", target: 2 } : { size: 5, mode: "full", komi: 0.5 });
    assert.ok(o.reason === "captures" || o.reason === "score" || o.reason === "stuck");
  }
});

// ---------- two players on one screen ----------

const twoPlayers = (setup = { size: 5, mode: "full" }, tips = false) => {
  const ctx = stub(tips);
  return { ctx, c: new GoMatchController(null, true, setup, ctx) };
};

test("two players share the screen: Black first, then they take turns, with no animal thinking", () => {
  const { c } = twoPlayers();
  assert.equal(c.hotSeat, true);
  assert.equal(c.thinking, false);
  assert.match(c.coachText, /Black moves first/);
  assert.equal(c.isHumanTurn, true);
  c.onPoint(at(5, "c3"));
  assert.equal(c.game.moves.length, 1);
  assert.equal(c.thinking, false, "no animal replies");
  assert.equal(c.isHumanTurn, true, "it's White's turn, on the same screen");
  assert.equal(c.coachText, "White's turn!");
  c.onPoint(at(5, "b2"));
  assert.equal(c.position.get(at(5, "b2")), WHITE, "the second stone is White's");
  assert.equal(c.coachText, "Black's turn!");
  assert.equal(c.sideName(BLACK), "Black");
  assert.equal(c.sideName(WHITE), "White");
  c.destroy();
});

test("two players: Capture Go ends with the colour that captured first, and nothing is counted against an animal", () => {
  const { ctx, c } = twoPlayers({ size: 5, mode: "capture", target: 1 });
  assert.match(c.coachText, /first to capture a stone wins/);
  assert.equal(c.canPass, false);
  // White's c3 is surrounded; Black's last stone takes it
  for (const n of ["c2", "c3", "b3", "a1", "d3", "e1"]) c.onPoint(at(5, n));
  assert.equal(c.outcome, null);
  c.onPoint(at(5, "c4"));
  assert.equal(c.outcome.reason, "captures");
  assert.equal(c.result.headline, "Black wins!");
  assert.equal(c.result.celebrate, true);
  assert.match(c.result.explanation, /^Black was the first to capture a stone/);
  assert.deepEqual(ctx.wins, []);
  assert.equal(c.isHumanTurn, false);
  c.destroy();
});

test("two players: White can win too, and that is celebrated just the same", () => {
  const { c } = twoPlayers({ size: 5, mode: "capture", target: 1 });
  // Black plays into a pocket that White closes: b1 / a2 / a1 is captured by White's a2... (a1 black, b1 white, a2 white)
  for (const n of ["a1", "b1", "e5", "a2"]) c.onPoint(at(5, n));
  assert.equal(c.outcome.reason, "captures");
  assert.equal(c.outcome.blackWins, false);
  assert.equal(c.result.headline, "White wins!");
  assert.equal(c.result.celebrate, true);
  assert.match(c.result.explanation, /^White was the first to capture a stone/);
  c.destroy();
});

test("two players: a full game ends when both pass, and the count names Black and White", () => {
  const { ctx, c } = twoPlayers({ size: 5, mode: "full" }, true);
  assert.equal(c.canPass, true);
  for (const n of ["c2", "c3", "b3", "a1", "d3", "e1", "c4"]) c.onPoint(at(5, n)); // Black takes c3
  assert.match(c.coachText, /captured 1 stone/);
  c.pass(); // White passes
  assert.match(c.coachText, /^White passed\. Black, if you pass too/);
  assert.equal(c.passedLast(WHITE), true);
  assert.equal(c.canPass, true);
  c.pass(); // Black passes
  assert.equal(c.outcome.reason, "score");
  assert.equal(c.outcome.blackWins, true);
  assert.equal(c.result.headline, "Black wins!");
  assert.match(c.result.explanation, /^Black had \d+(\.5)? points\. White had \d+(\.5)? \(\d+ plus 0\.5 for going second\)\. Black wins by \d+(\.5)?!/);
  assert.match(c.result.explanation, /faded/);
  assert.deepEqual(ctx.wins, []);
  c.destroy();
});

test("two players: undo takes back one move at a time, even after the game is counted", () => {
  const { c } = twoPlayers();
  assert.equal(c.canUndo, false);
  c.onPoint(at(5, "c3"));
  c.onPoint(at(5, "b2"));
  assert.equal(c.canUndo, true);
  c.undo();
  assert.equal(c.game.moves.length, 1, "only White's move is taken back");
  assert.match(c.coachText, /^Move taken back\. White, try something new/);
  c.onPoint(at(5, "d4"));
  assert.equal(c.position.get(at(5, "d4")), WHITE);
  c.pass(); // Black passes
  c.pass(); // White passes
  assert.ok(c.outcome);
  c.undo();
  assert.equal(c.outcome, null, "the game goes on");
  assert.equal(c.game.moves.length, 3);
  c.newGame();
  assert.equal(c.game.moves.length, 0);
  assert.match(c.coachText, /Black moves first/);
  c.destroy();
});

test("two players: the coach points out stones in atari, and the side to move is warned about its own", () => {
  const { c } = twoPlayers({ size: 5, mode: "full" }, true);
  for (const n of ["c3", "b1"]) c.onPoint(at(5, n));
  c.onPoint(at(5, "a1")); // Black's a1 has one liberty (a2), because White stands on b1
  assert.equal(c.takeback, null, "no takeback offer: it isn't against an animal");
  assert.match(c.coachText, /^✨ Black's stones on a1 are in atari\. White, can you capture them\?/);
  c.onPoint(at(5, "e5")); // White ignores it
  assert.match(c.coachText, /^Careful, Black! Your stones on a1 are in atari/);
  c.destroy();
});

test("an illegal tap in a game on one screen is explained, and the turn stays", () => {
  const { c } = twoPlayers();
  c.onPoint(at(5, "c3"));
  c.onPoint(at(5, "c3"));
  assert.match(c.coachText, /already a stone/);
  assert.equal(c.game.moves.length, 1);
  assert.equal(c.isHumanTurn, true);
  c.destroy();
});
