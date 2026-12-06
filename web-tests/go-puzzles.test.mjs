// Tests for the Go puzzle ladder: every answer is decided again by the rules engine, and the puzzle flows run.
// Run with: node --test web-tests/go-puzzles.test.mjs
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import { GoPosition, BLACK, WHITE, EMPTY, pointName } from "../docs/play/js/go/go.js";
import { GoRules } from "../docs/play/js/lessons/go-lessons.js";
import { GO_PUZZLE_SETS, GO_PUZZLE_UNITS } from "../docs/play/js/lessons/go-puzzles.js";
import { GAMES, GO_PUZZLES, lessonById, nextLessonAfter, puzzlesFor } from "../docs/play/js/lessons/catalog.js";
import { ProgressStore } from "../docs/play/js/progress.js";
import { GoLessonController } from "../docs/play/js/controllers/lesson-go.js";
import { LessonPhase } from "../docs/play/js/controllers/base.js";
import { capturingMoves, netFirstMoves, solutions, names } from "./go-check.mjs";

const all = GO_PUZZLE_SETS.flatMap((set) => set.challenges.map((c, i) => ({ set, c, i, label: `${set.id} #${i + 1}` })));
const at = (c, name) => (name.charCodeAt(0) - 97) + (Number(name.slice(1)) - 1) * c.position.size;

test("the Go puzzle ladder is set up like the chess one, and kept apart from the lessons", () => {
  assert.equal(GO_PUZZLE_SETS.length, 8);
  assert.equal(all.length, 38);
  const ids = GO_PUZZLE_SETS.map((s) => s.id);
  assert.equal(ids.length, new Set(ids).size);
  assert.ok(ids.every((id) => id.startsWith("gp_")), "ids can't clash with lessons or chess puzzles");
  assert.equal(GO_PUZZLE_UNITS.flatMap((u) => u.lessons).length, 8);
  for (const set of GO_PUZZLE_SETS) {
    assert.equal(set.puzzles, true);
    assert.equal(set.game, "go");
    assert.equal(set.challengeCount, set.challenges.length);
    assert.ok(set.intro.length >= 2 && set.title && set.tagline);
  }
  assert.equal(GAMES.go.lessons.length, 11, "the lessons don't include the puzzles");
  assert.ok(GAMES.go.lessons.every((l) => !l.puzzles));
  assert.equal(puzzlesFor("go"), GO_PUZZLES);
  assert.equal(lessonById("gp_net").title, "Nets");
  assert.equal(lessonById("go_ko").title, "The Ko Rule");
  assert.equal(nextLessonAfter("go", "gp_capture").id, "gp_atari");
  assert.equal(nextLessonAfter("go", GO_PUZZLE_SETS.at(-1).id), null);
  assert.equal(nextLessonAfter("go", "go_stones").id, "go_liberties");
});

test("every puzzle is a legal picture with words, a label and an explanation", () => {
  for (const { c, label } of all) {
    assert.equal(c.position.toPlay, BLACK, label);
    assert.ok(c.instruction.length > 20 && c.instruction.length < 200, `${label} instruction length`);
    assert.ok(c.label && c.solvedText.length > 20 && c.wrongText, label);
    for (const color of [BLACK, WHITE]) for (const g of c.position.groups(color)) assert.ok(g.liberties.length > 0, `${label}: a group has no liberties`);
  }
  const pictures = all.map((a) => a.c.rows.join("/"));
  assert.equal(pictures.length, new Set(pictures).size, "no picture appears twice");
});

test("every one-move puzzle has a few answers, and the rules agree with the goal", () => {
  let nets = 0;
  for (const { c, label } of all) {
    const g = c.goal;
    const pos = c.position;
    if (g.kind === "captureInTwo") {
      nets++;
      assert.deepEqual(capturingMoves(pos, g.point), [], `${label}: the stone can't be captured at once`);
      assert.deepEqual(names(pos.size, new Set(netFirstMoves(pos, g.point))), names(pos.size, g.points), `${label}: first moves`);
      assert.ok(g.points.size >= 1 && g.points.size <= 2, label);
      // White's answer never gets out of the net.
      for (const m of g.points) {
        const after = pos.play(m).position;
        const reply = GoRules.netReply(after, g.point);
        const white = after.withToPlay(WHITE);
        const next = reply === -1 ? white.passTurn().withToPlay(BLACK) : white.play(reply).position.withToPlay(BLACK);
        assert.ok(capturingMoves(next, g.point).length > 0, `${label}: White escapes after ${pointName(pos.size, m)} and ${reply}`);
      }
      continue;
    }
    const sol = solutions(pos, g);
    assert.ok(sol.length >= 1 && sol.length <= 2, `${label}: ${sol.length} answers`);
    assert.ok(sol.length < pos.legalMoves().length / 3, `${label}: too many moves solve it`);
    if (g.kind === "capture") assert.equal(sol.length, 1, `${label}: one capture`);
    if (g.kind === "escape") assert.ok(pos.group(g.point).liberties.length === 1 && pos.get(g.point) === BLACK, `${label}: the stone is in atari`);
    if (g.kind === "twoEyes") { assert.equal(pos.get(g.point), BLACK); assert.ok(pos.eyes(g.point) < 2, `${label}: not alive yet`); }
    if (g.kind === "killEyes") assert.equal(pos.get(g.point), WHITE);
  }
  assert.equal(nets, 5);
});

test("the kinds of puzzle add up", () => {
  const count = (kind) => all.filter((a) => a.c.goal.kind === kind).length;
  assert.deepEqual(
    ["capture", "atari", "doubleAtari", "escape", "connect", "captureInTwo", "twoEyes", "killEyes"].map(count),
    [6, 5, 4, 5, 4, 5, 5, 4],
  );
});

// ---------- stars ----------

test("Go puzzles keep their own stars, apart from the lessons", () => {
  const p = new ProgressStore();
  assert.equal(p.puzzleMaxStars("go"), 38 * 3);
  assert.equal(p.puzzleStars("go"), 0);
  assert.equal(p.nextPuzzleSet("go").id, "gp_capture");
  p.recordStars("gp_capture", 0, 3);
  p.recordStars("go_stones", 0, 2);
  assert.equal(p.puzzleStars("go"), 3);
  assert.equal(p.totalStars("go"), 2, "lesson stars don't include puzzle stars");
  assert.equal(p.puzzleStars("chess"), 0);
  assert.equal(p.allStars(), 5);
  for (let i = 0; i < 6; i++) p.recordStars("gp_capture", i, 1);
  assert.equal(p.nextPuzzleSet("go").id, "gp_atari");
});

// ---------- running a puzzle ----------

const wait = (ms) => new Promise((r) => setTimeout(r, ms));
function ctx() {
  const stars = new Map();
  return { stars, progress: { recordStars: (id, i, n) => stars.set(`${id}:${i}`, n) }, sound: { play() {} } };
}

test("a net: the first move traps the stone, White runs, then the child captures it", async () => {
  const x = ctx();
  const c = new GoLessonController(lessonById("gp_net"), x);
  c.startChallenge(0); // the stone on g6, trapped by g5
  assert.equal(c.goalLabel, "Trap the stone");
  c.onPoint(at(c, "g5"));
  assert.equal(c.stage, 1);
  assert.equal(c.phase, LessonPhase.BUSY);
  await wait(1700);
  assert.equal(c.phase, LessonPhase.PLAYING);
  assert.match(c.coachText, /White tried to run|White passed/);
  assert.equal(c.goalLabel, "Now capture it!");
  assert.equal(c.position.get(at(c, "g7")), WHITE, "White ran toward the corner");
  await c.showHint();
  const hinted = c.decor.hint;
  assert.ok(c.position.play(hinted).position.get(at(c, "g6")) !== WHITE, "the hint captures");
  c.onPoint(at(c, "f7"));
  assert.equal(c.phase, LessonPhase.SOLVED);
  assert.equal(c.position.get(at(c, "g6")), EMPTY, "the stone is gone");
  assert.equal(c.earned, 2, "the hint costs a star");
  assert.match(c.coachText, /nowhere|no room|Black captured/i);
  c.destroy();
});

test("a net: a wrong first move, or a wrong second move, starts over", async () => {
  const c = new GoLessonController(lessonById("gp_net"), ctx());
  c.startChallenge(0);
  c.onPoint(at(c, "a1")); // nowhere near
  assert.equal(c.phase, LessonPhase.BUSY);
  assert.equal(c.stage, 0);
  assert.match(c.coachText, /doesn't trap/);
  await wait(1500);
  assert.equal(c.phase, LessonPhase.PLAYING);
  assert.equal(c.position.get(at(c, "a1")), EMPTY, "back to the start");
  c.onPoint(at(c, "g5"));
  await wait(1700);
  c.onPoint(at(c, "a1")); // the stone isn't captured
  assert.equal(c.phase, LessonPhase.BUSY);
  assert.match(c.coachText, /got away/);
  await wait(1500);
  assert.equal(c.stage, 0);
  assert.equal(c.position.get(at(c, "g5")), EMPTY);
  c.destroy();
});

test("the other kinds of puzzle run through the same screen", async () => {
  const c = new GoLessonController(lessonById("gp_double"), ctx());
  c.startChallenge(0);
  c.onPoint(at(c, "c4")); // the double atari
  assert.equal(c.phase, LessonPhase.SOLVED);
  assert.match(c.coachText, /White can only save one/);
  const k = new GoLessonController(lessonById("gp_kill"), ctx());
  k.startChallenge(2);
  k.onPoint(at(k, "d1"));
  assert.equal(k.phase, LessonPhase.SOLVED);
  const e = new GoLessonController(lessonById("gp_connect"), ctx());
  e.startChallenge(0);
  e.onPoint(at(e, "c2"));
  assert.equal(e.phase, LessonPhase.SOLVED);
  e.nextChallenge();
  assert.equal(e.index, 1);
  const f = new GoLessonController(lessonById("gp_live"), ctx());
  f.startChallenge(f.challengeCount - 1);
  f.nextChallenge();
  assert.match(f.coachText, /solved every puzzle in "Make Two Eyes"/);
  for (const ctl of [c, k, e, f]) ctl.destroy();
});

test("the Android Go puzzles have the same pictures and words as the web ones", () => {
  const kt = fs.readFileSync(new URL("../app/src/main/java/com/example/chess/go/GoPuzzleCatalog.kt", import.meta.url), "utf8");
  const BS = String.fromCharCode(92);
  const kq = (s) => '"' + s.split(BS).join(BS + BS).split('"').join(BS + '"').split("$").join(BS + "$") + '"';
  const ktRows = [...kt.matchAll(/^\s+listOf\(((?:"[.XOk]+"(?:, )?)+)\),$/gm)].map((m) => m[1].split(", ").map((r) => r.slice(1, -1)));
  assert.deepEqual(ktRows, all.map((a) => a.c.rows));
  for (const set of GO_PUZZLE_SETS) {
    for (const text of [set.title, set.tagline, ...set.intro]) assert.ok(kt.includes(kq(text)), `Android is missing: ${text}`);
    for (const c of set.challenges) for (const text of [c.instruction, c.label, c.solvedText, c.wrongText]) assert.ok(kt.includes(kq(text)), `Android is missing: ${text}`);
  }
});
