// Tests for the chess puzzle ladder and the practice positions. Every puzzle answer is worked out again by the engine,
// so a typo in the catalog, or a change to the rules, shows up here.
// Run with: node --test web-tests/puzzles.test.mjs
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import { Position, uci } from "../docs/play/js/chess/position.js";
import { Game } from "../docs/play/js/chess/game.js";
import { LessonRules } from "../docs/play/js/lessons/chess-lessons.js";
import { PUZZLE_SETS, PUZZLE_UNITS } from "../docs/play/js/lessons/puzzles.js";
import { PUZZLES, lessonById, nextLessonAfter, GAMES } from "../docs/play/js/lessons/catalog.js";
import { PRACTICE_GROUPS, PRACTICE_POSITIONS, positionById } from "../docs/play/js/lessons/positions.js";
import { ChessLessonController } from "../docs/play/js/controllers/lesson-chess.js";
import { ChessMatchController } from "../docs/play/js/controllers/match-chess.js";
import { LessonPhase } from "../docs/play/js/controllers/base.js";
import { analyse, matesInOne, matesInTwo, positionProblems, MATE } from "./puzzle-check.mjs";

const all = PUZZLE_SETS.flatMap((set) => set.challenges.map((c, i) => ({ set, c, label: `${set.id} #${i + 1}` })));
const isDefend = (c) => /^(Save|Stop)/.test(c.label);

test("the puzzle ladder is set up like the lessons, but kept apart from them", () => {
  const ids = PUZZLE_SETS.map((s) => s.id);
  assert.equal(ids.length, new Set(ids).size);
  assert.ok(ids.every((id) => id.startsWith("puz_")), "puzzle ids can't clash with lesson ids");
  assert.equal(all.length, 66, "the README promises 66 puzzles");
  assert.equal(PUZZLE_UNITS.flatMap((u) => u.lessons).length, PUZZLE_SETS.length);
  for (const set of PUZZLE_SETS) {
    assert.equal(set.challengeCount, set.challenges.length);
    assert.equal(set.puzzles, true);
    assert.equal(set.game, "chess");
    assert.ok(set.intro.length >= 2 && set.title && set.tagline);
  }
  // Lessons are not puzzles, and the lesson star total ignores puzzles.
  assert.ok(GAMES.chess.lessons.every((l) => !l.puzzles));
  assert.equal(GAMES.chess.lessons.length, 21);
  assert.equal(lessonById("puz_mate1a").title, "Mate in One: Warm-Up");
  assert.equal(lessonById("rook").title, "The Rook");
  assert.equal(nextLessonAfter("chess", "puz_mate1a").id, "puz_mate1b");
  assert.equal(nextLessonAfter("chess", PUZZLES.lessons.at(-1).id), null);
  assert.equal(nextLessonAfter("chess", "forks").id, "center");
});

test("every puzzle has a position, words and a label", () => {
  for (const { c, label } of all) {
    assert.deepEqual(positionProblems(c.fen), [], label);
    assert.ok(c.instruction.length > 20 && c.instruction.length < 190, `${label} instruction length`);
    assert.ok(c.label, `${label} needs a goal label`);
    assert.ok(c.solvedText && c.solvedText.length > 20, `${label} needs an explanation`);
    assert.equal(c.setupMove, null);
    assert.ok(!c.goal.multiMove);
  }
  const fens = all.map((a) => a.c.fen);
  assert.equal(fens.length, new Set(fens).size, "no position appears twice");
});

test("every checkmate-in-one puzzle has a checkmate to find", () => {
  const mates = all.filter((a) => a.c.goal.kind === "checkmate");
  assert.equal(mates.length, 12);
  for (const { c, label } of mates) {
    const pos = Position.fromFen(c.fen);
    assert.ok(matesInOne(pos).length >= 1, label);
    assert.ok(matesInOne(pos).length < pos.legalMoves().length);
  }
});

test("every checkmate-in-two puzzle lists exactly the first moves that force mate", () => {
  const twos = all.filter((a) => a.c.goal.kind === "mateInTwo");
  assert.equal(twos.length, 12);
  for (const { c, label } of twos) {
    const pos = Position.fromFen(c.fen);
    assert.deepEqual(matesInOne(pos), [], `${label} must not have a mate in one`);
    assert.deepEqual([...c.goal.moves].sort(), matesInTwo(pos).map(uci).sort(), label);
    assert.ok(c.goal.moves.size <= 4, label);
    for (const first of c.goal.moves) {
      const child = pos.makeMove(pos.findMove(first));
      const reply = LessonRules.defenderReply(child);
      assert.ok(reply, `${label}: Black needs an answer`);
      assert.ok(LessonRules.matingMoves(child.makeMove(reply)).length >= 1, `${label}: after ${first} and the answer, there must be a mate`);
    }
  }
});

test("every other puzzle's answers are the moves the engine rates best, and the position is a real puzzle", () => {
  const rest = all.filter((a) => a.c.goal.kind === "playMove");
  assert.equal(rest.length, 42);
  for (const { c, label } of rest) {
    const pos = Position.fromFen(c.fen);
    assert.deepEqual(matesInOne(pos), [], `${label}: White could just give checkmate`);
    const a = analyse(c.fen, 6);
    assert.deepEqual([...c.goal.moves].sort(), a.accepted, label);
    assert.ok(a.accepted.length >= 1 && a.accepted.length < a.legal / 1.5, `${label}: ${a.accepted.length} of ${a.legal} moves is too many`);
    assert.ok(Math.abs(a.best) < MATE - 50, `${label}: this is a mate, not a material puzzle`);
    if (isDefend(c)) {
      assert.ok(a.pass <= a.current - 3, `${label}: there's no real threat to meet (${a.pass} vs ${a.current})`);
      assert.ok(a.best >= a.current - 3, `${label}: the position is already lost`);
      if (/^Stop/.test(c.label)) assert.ok(matesInOne(pos.passTurn()).length >= 1, `${label}: Black has no checkmate to stop`);
    } else {
      assert.ok(a.best - a.current >= 3, `${label}: only wins ${a.best - a.current}`);
      assert.ok(a.accepted.length <= 3, label);
    }
  }
});

test("a correct answer to a puzzle solves it, and a wrong one doesn't", () => {
  for (const { c, label } of all.filter((a) => a.c.goal.kind === "playMove")) {
    const pos = Position.fromFen(c.fen);
    const good = pos.legalMoves().filter((m) => LessonRules.solves(c.goal, pos, m, pos.makeMove(m)));
    assert.deepEqual(good.map(uci).sort(), [...c.goal.moves].sort(), label);
  }
});

// ---------- running a puzzle ----------

const wait = (ms) => new Promise((r) => setTimeout(r, ms));
function lessonCtx() {
  const stars = new Map();
  const played = [];
  return {
    stars, played,
    progress: { recordStars: (id, i, n) => stars.set(`${id}:${i}`, Math.max(stars.get(`${id}:${i}`) ?? 0, n)) },
    sound: { play: (name) => played.push(name) },
  };
}
const sq = (name) => ({ a: 0, b: 1, c: 2, d: 3, e: 4, f: 5, g: 6, h: 7 }[name[0]] + (Number(name[1]) - 1) * 8);
const tryMove = (c, u) => c.onBoardMove(sq(u.slice(0, 2)), sq(u.slice(2, 4)), true);

test("a checkmate in one: a wrong move starts the puzzle over, the right one earns stars and a spoken explanation", async () => {
  const ctx = lessonCtx();
  const lesson = lessonById("puz_mate1a");
  const c = new ChessLessonController(lesson, ctx);
  assert.equal(c.coachText, lesson.intro[0]);
  c.skipIntro();
  assert.equal(c.phase, LessonPhase.PLAYING);
  assert.equal(c.goalLabel, "Checkmate in one");
  tryMove(c, "g1g2");
  assert.equal(c.phase, LessonPhase.BUSY);
  assert.match(c.coachText, /Find a move that attacks the King|Not quite/);
  await wait(1700);
  assert.equal(c.phase, LessonPhase.PLAYING);
  assert.equal(c.position.toFen(), Position.fromFen(lesson.challenges[0].fen).toFen());
  tryMove(c, "g1g7");
  assert.equal(c.phase, LessonPhase.SOLVED);
  assert.match(c.coachText, /Queen to g7 is checkmate/);
  assert.equal(c.earned, 2, "one mistake costs a star");
  assert.equal(ctx.stars.get("puz_mate1a:0"), 2);
  c.destroy();
});

test("a checkmate in two: the first move forces a reply, then the child finds the mate", async () => {
  const ctx = lessonCtx();
  const lesson = lessonById("puz_mate2a");
  const c = new ChessLessonController(lesson, ctx);
  c.startChallenge(0);
  assert.equal(c.goalLabel, "Checkmate in two");
  assert.equal(c.stage, 0);
  tryMove(c, "h5h8"); // Queen to h8, check
  assert.equal(c.stage, 1);
  assert.equal(c.phase, LessonPhase.BUSY, "the board waits while Black answers");
  await wait(1600);
  assert.equal(c.phase, LessonPhase.PLAYING);
  assert.match(c.coachText, /Now give checkmate/);
  assert.equal(c.position.get(sq("g8")), -4, "Black blocked with the Rook");
  tryMove(c, "h8g8"); // the Queen takes the Rook: checkmate
  assert.equal(c.phase, LessonPhase.SOLVED);
  assert.match(c.coachText, /Queen to h8 is check/);
  assert.equal(c.earned, 3);
  c.destroy();
});

test("a checkmate in two: a wrong second move starts over from the first move", async () => {
  const c = new ChessLessonController(lessonById("puz_mate2a"), lessonCtx());
  c.startChallenge(0);
  tryMove(c, "h5h8");
  await wait(1600);
  tryMove(c, "h8h7"); // not checkmate
  assert.equal(c.phase, LessonPhase.BUSY);
  assert.match(c.coachText, /not checkmate/);
  await wait(1500);
  assert.equal(c.phase, LessonPhase.PLAYING);
  assert.equal(c.stage, 0);
  assert.equal(c.position.get(sq("h5")), 5, "the Queen is back where she started");
  tryMove(c, "h5h7"); // a first move that doesn't force mate
  assert.equal(c.stage, 0);
  assert.equal(c.phase, LessonPhase.BUSY);
  await wait(1500);
  assert.equal(c.phase, LessonPhase.PLAYING);
  c.destroy();
});

test("the hint points at the first move, then at the checkmate", async () => {
  const c = new ChessLessonController(lessonById("puz_mate2a"), lessonCtx());
  c.startChallenge(0);
  await c.showHint();
  assert.equal(uci(c.hint), "h5h8");
  tryMove(c, "h5h8");
  await wait(1600);
  await c.showHint();
  assert.equal(c.position.makeMove(c.hint).isCheckmate(), true);
  c.destroy();
});

test("finishing a puzzle set talks about puzzles, not lessons", () => {
  const c = new ChessLessonController(lessonById("puz_save"), lessonCtx());
  c.startChallenge(c.challengeCount - 1);
  c.nextChallenge();
  assert.equal(c.phase, LessonPhase.FINISHED);
  assert.match(c.coachText, /solved every puzzle in "Save Your Piece"/);
  c.destroy();
});

// ---------- practice positions ----------

test("practice positions are fair set-ups with White to move", () => {
  assert.equal(PRACTICE_POSITIONS.length, 8);
  const ids = PRACTICE_POSITIONS.map((p) => p.id);
  assert.equal(ids.length, new Set(ids).size);
  for (const p of PRACTICE_POSITIONS) {
    assert.deepEqual(positionProblems(p.fen), [], p.id);
    const g = new Game(Position.fromFen(p.fen));
    assert.equal(g.isOver, false, p.id);
    assert.ok(p.title && p.blurb && p.emoji && p.intro.length > 40, p.id);
  }
  assert.equal(PRACTICE_GROUPS.flatMap((g) => g.items).length, PRACTICE_POSITIONS.length);
  assert.equal(positionById("queen_mate").title, "Queen Checkmate");
  assert.equal(positionById("nope"), null);
  const lead = (id) => { const pos = Position.fromFen(positionById(id).fen); return pos.materialPoints(true) - pos.materialPoints(false); };
  assert.equal(lead("up_queen"), 9);
  assert.equal(lead("up_rook"), 5);
  assert.equal(lead("up_knight"), 3);
});

test("a match can start from a practice position, reset to it, and records the win", () => {
  const wins = [];
  const ctx = { progress: { coachTips: true, recordWin() { wins.push("bot"); }, recordPositionWin: (id) => wins.push(id) }, sound: { play() {} }, ai: null };
  const practice = { id: "test", fen: "7k/8/5K2/8/8/8/8/6Q1 w - - 0 1", intro: "Test intro.", title: "Test" };
  const c = new ChessMatchController(null, true, ctx, null, practice);
  assert.equal(c.position.toFen(), Position.fromFen(practice.fen).toFen());
  assert.equal(c.startPosition.toFen(), c.position.toFen());
  tryMove(c, "g1g7");
  assert.equal(c.result.celebrate, true);
  assert.deepEqual(wins, ["test"], "a practice position records its own win, not a win over a bot");
  c.newGame();
  assert.equal(c.position.toFen(), Position.fromFen(practice.fen).toFen(), "play again starts from the same position");
  c.destroy();

  const normal = new ChessMatchController(null, true, ctx);
  assert.equal(normal.position.toFen(), Position.start().toFen());
  normal.destroy();
});

test("the README, the download page and the web tests agree about how many puzzles there are", () => {
  const readme = fs.readFileSync(new URL("../README.md", import.meta.url), "utf8");
  const page = fs.readFileSync(new URL("../docs/index.html", import.meta.url), "utf8");
  assert.match(readme, /66 chess puzzles/);
  assert.match(page, /66 chess puzzles/);
});

test("the Android puzzle catalog has the same positions in the same order", () => {
  const kt = fs.readFileSync(new URL("../app/src/main/java/com/example/chess/lessons/PuzzleCatalog.kt", import.meta.url), "utf8");
  const ktFens = [...kt.matchAll(/^\s+"([pnbrqkPNBRQK1-8/]+ [wb] [KQkq-]+ [a-h1-8-]+ \d+ \d+)",$/gm)].map((m) => m[1]);
  assert.deepEqual(ktFens, all.map((a) => a.c.fen));
  for (const { set } of all.slice(0, 1)) assert.ok(kt.includes(`"${set.title}"`));
  const ktPos = fs.readFileSync(new URL("../app/src/main/java/com/example/chess/lessons/PracticePositions.kt", import.meta.url), "utf8");
  for (const p of PRACTICE_POSITIONS) assert.ok(ktPos.includes(`"${p.fen}"`) && ktPos.includes(`"${p.id}"`), `Android is missing ${p.id}`);
});
