// Tests for the Go lessons: every challenge starts from a legal picture, can be solved, and is a real puzzle.
// Run with: node --test web-tests/go-lessons.test.mjs
import test from "node:test";
import fs from "node:fs";
import assert from "node:assert/strict";
import { GoPosition, GoError, BLACK, WHITE, EMPTY, pointName } from "../docs/play/js/go/go.js";
import { GoRules, GoSolver, GO_UNITS, GO_LESSONS } from "../docs/play/js/lessons/go-lessons.js";
import { GAMES, lessonById, nextLessonAfter } from "../docs/play/js/lessons/catalog.js";

const all = GO_LESSONS.flatMap((lesson) => lesson.challenges.map((c, i) => ({ lesson, c, i, label: `${lesson.id} #${i + 1}` })));
const names = (size, set) => [...set].sort((a, b) => a - b).map((p) => pointName(size, p));

test("the Go lessons are a third game in the catalog", () => {
  assert.equal(GO_LESSONS.length, 11);
  assert.equal(all.length, 33);
  const ids = GO_LESSONS.map((l) => l.id);
  assert.equal(ids.length, new Set(ids).size);
  assert.ok(ids.every((id) => id.startsWith("go_")));
  assert.equal(GO_UNITS.flatMap((u) => u.lessons).length, GO_LESSONS.length);
  assert.equal(GAMES.go.title, "Go");
  assert.equal(GAMES.go.lessons.length, 11);
  assert.equal(lessonById("go_atari").title, "Atari!");
  assert.equal(lessonById("go_atari").game, "go");
  assert.equal(nextLessonAfter("go", "go_stones").id, "go_liberties");
  assert.equal(nextLessonAfter("go", "go_spot"), null);
  assert.equal(lessonById("rook").title, "The Rook", "chess lessons are still there");
  for (const lesson of GO_LESSONS) {
    assert.ok(lesson.intro.length >= 2 && lesson.title && lesson.tagline, lesson.id);
    assert.equal(lesson.challengeCount, lesson.challenges.length);
  }
});

test("every challenge is a legal picture with words, a label and an explanation", () => {
  for (const { c, label } of all) {
    assert.equal(c.position.size, c.rows.length, label);
    assert.equal(c.position.toPlay, BLACK, `${label}: the child plays Black`);
    assert.ok(c.instruction.length > 15 && c.instruction.length < 200, `${label} instruction length`);
    assert.ok(c.label, `${label} needs a goal label`);
    assert.ok(c.solvedText && c.solvedText.length > 15, `${label} needs an explanation`);
    // No stone starts with no liberties: that could never happen in a real game.
    for (const color of [BLACK, WHITE]) {
      for (const g of c.position.groups(color)) assert.ok(g.liberties.length > 0, `${label}: a group on ${pointName(c.position.size, g.stones[0])} has no liberties`);
    }
  }
});

test("tapping challenges list real points, and the answers are what the rules say", () => {
  for (const { c, label } of all) {
    const g = c.goal;
    const pos = c.position;
    if (g.kind === "placeOn") {
      assert.ok(g.points.size >= 1, label);
      for (const p of g.points) assert.equal(pos.get(p), EMPTY, `${label}: ${pointName(pos.size, p)} should be empty`);
    }
    if (g.kind !== "mark") continue;
    assert.ok(g.points.size >= 1, label);
    if (c.label === "Tap the liberties") {
      const libs = new Set(pos.groups(BLACK).flatMap((grp) => grp.liberties));
      assert.deepEqual(names(pos.size, g.points), names(pos.size, libs), `${label}: these are the Black liberties`);
    } else if (c.label === "Tap Black's territory") {
      assert.deepEqual(names(pos.size, g.points), names(pos.size, pos.territory().black), label);
    } else if (c.label === "Tap White's territory") {
      assert.deepEqual(names(pos.size, g.points), names(pos.size, pos.territory().white), label);
    } else if (c.label === "Tap the stones in atari") {
      const inAtari = new Set([...pos.stonesInAtari(BLACK), ...pos.stonesInAtari(WHITE)]);
      assert.deepEqual(names(pos.size, g.points), names(pos.size, inAtari), `${label}: stones in atari`);
    } else {
      assert.fail(`${label}: unknown marking challenge '${c.label}'`);
    }
  }
});

test("every one-move challenge has an answer, and isn't solved by every move", () => {
  const counts = {};
  for (const { c, label } of all) {
    const g = c.goal;
    if (g.multiMove) continue;
    const pos = c.position;
    if (g.kind === "breakRule") {
      const r = pos.play(g.point);
      assert.equal(r.ok, false, `${label}: the point should be against the rules`);
      assert.equal(r.error, g.rule, label);
      continue;
    }
    const legal = pos.legalMoves();
    const solutions = legal.filter((m) => GoRules.solves(g, pos, m, pos.play(m)));
    assert.ok(solutions.length > 0, `${label} has no solution`);
    assert.ok(solutions.length < legal.length / 2, `${label}: ${solutions.length} of ${legal.length} moves solve it, so it isn't a puzzle`);
    counts[label] = names(pos.size, new Set(solutions)).join(" ");
    assert.equal(GoSolver.solveOneShot(pos, g) !== null, true, `${label}: the hint finds a move`);
  }
  // A few answers are worth pinning down, so a change in the rules is noticed.
  assert.equal(counts["go_capture #1"], "d3");
  assert.equal(counts["go_capture #4"], "d3", "only the White stone with one liberty can be captured");
  assert.equal(counts["go_atari #1"], "d3 c4");
  assert.equal(counts["go_atari #3"], "d3 e4", "only the White stone with two liberties can be put in atari");
  assert.equal(counts["go_groups #1"], "e3");
  assert.equal(counts["go_groups #3"], "c3");
  assert.equal(counts["go_escape #1"], "c4");
  assert.equal(counts["go_escape #3"], "c1", "extending is suicide, so capturing the attacker is the only way");
  assert.equal(counts["go_suicide #2"], "b1");
  assert.equal(counts["go_eyes #1"], "c1");
  assert.equal(counts["go_eyes #2"], "a3");
  assert.equal(counts["go_eyes #3"], "c1");
});

test("a wrong answer gets a helpful message", () => {
  const atari = lessonById("go_atari").challenges[0];
  const selfAtari = atari.position.play(atari.position.legalMoves().find((m) => !GoRules.solves(atari.goal, atari.position, m, atari.position.play(m))));
  assert.match(GoRules.wrongAnswerText(atari, 0, selfAtari), /White stone|atari/);
  assert.match(GoRules.explain(GoError.SUICIDE), /suicide/);
  assert.match(GoRules.explain(GoError.KO), /ko rule/);
  assert.match(GoRules.explain(GoError.OCCUPIED), /already a stone/);
});

test("the intro of the liberties lesson shows the liberties of its first stone", () => {
  const lesson = lessonById("go_liberties");
  const first = lesson.challenges[0];
  const libs = first.position.group(first.position.board.indexOf(BLACK)).liberties;
  assert.deepEqual(names(first.size, lesson.demo), names(first.size, new Set(libs)));
  assert.equal(lessonById("go_stones").demo.size, 0);
});

// ---------- running a lesson ----------

import { GoLessonController } from "../docs/play/js/controllers/lesson-go.js";
import { LessonPhase } from "../docs/play/js/controllers/base.js";

const wait = (ms) => new Promise((r) => setTimeout(r, ms));
function ctx() {
  const stars = new Map();
  const played = [];
  return { stars, played, progress: { recordStars: (id, i, n) => stars.set(`${id}:${i}`, Math.max(stars.get(`${id}:${i}`) ?? 0, n)) }, sound: { play: (n) => played.push(n) } };
}
const pt = (c, name) => (name.charCodeAt(0) - 97) + (Number(name.slice(1)) - 1) * c.position.size;

test("tapping points: a wrong tap costs a star, the right ones are marked, and the last one finishes", async () => {
  const x = ctx();
  const c = new GoLessonController(lessonById("go_liberties"), x);
  assert.equal(c.coachText, c.lesson.intro[0]);
  assert.equal(c.decor.dots.size, 4, "the intro shows the liberties");
  c.skipIntro();
  assert.equal(c.phase, LessonPhase.PLAYING);
  assert.equal(c.decor.dots.size, 0);
  assert.match(c.goalLabel, /0 of 4/);
  c.onPoint(pt(c, "b2")); // diagonal: not a liberty
  assert.equal(c.mistakes, 1);
  assert.equal(c.decor.wrongPoint, pt(c, "b2"));
  assert.match(c.coachText, /Liberties are the empty points/);
  c.onPoint(pt(c, "c2"));
  c.onPoint(pt(c, "c2")); // the same point twice does nothing
  assert.equal(c.marked.size, 1);
  assert.match(c.goalLabel, /1 of 4/);
  for (const n of ["b3", "d3"]) c.onPoint(pt(c, n));
  assert.equal(c.phase, LessonPhase.PLAYING);
  c.onPoint(pt(c, "c4"));
  assert.equal(c.phase, LessonPhase.SOLVED);
  assert.equal(c.earned, 2);
  assert.equal(x.stars.get("go_liberties:0"), 2);
  assert.match(c.coachText, /four liberties/);
  c.destroy();
});

test("placing stones on stars: other taps are only a hint, not a mistake", () => {
  const c = new GoLessonController(lessonById("go_stones"), ctx());
  c.startChallenge(1);
  assert.equal(c.starsLeft.size, 3);
  c.onPoint(pt(c, "a1"));
  assert.equal(c.starsLeft.size, 3);
  assert.equal(c.mistakes, 0);
  assert.match(c.coachText, /star/);
  for (const n of ["b2", "f2"]) c.onPoint(pt(c, n));
  assert.equal(c.position.get(pt(c, "b2")), BLACK, "the stone is on the board");
  assert.equal(c.position.toPlay, BLACK, "the child keeps playing Black");
  assert.match(c.goalLabel, /2 of 3/);
  c.onPoint(pt(c, "d6"));
  assert.equal(c.phase, LessonPhase.SOLVED);
  assert.equal(c.earned, 3);
  c.destroy();
});

test("a move that doesn't capture is shown, explained, and the board starts over", async () => {
  const x = ctx();
  const c = new GoLessonController(lessonById("go_capture"), x);
  c.startChallenge(0);
  c.onPoint(pt(c, "b4")); // a legal move that captures nothing
  assert.equal(c.phase, LessonPhase.BUSY);
  assert.equal(c.position.get(pt(c, "b4")), BLACK);
  assert.match(c.coachText, /doesn't capture anything/);
  await wait(1700);
  assert.equal(c.phase, LessonPhase.PLAYING);
  assert.equal(c.position.get(pt(c, "b4")), 0, "back to the start");
  c.onPoint(pt(c, "d3"));
  assert.equal(c.phase, LessonPhase.SOLVED);
  assert.equal(c.position.get(pt(c, "c3")), 0, "the White stone is gone");
  assert.equal(c.earned, 2);
  assert.ok(x.played.includes("capture"));
  c.destroy();
});

test("an illegal tap is explained and is not a mistake", () => {
  const c = new GoLessonController(lessonById("go_capture"), ctx());
  c.startChallenge(0);
  c.onPoint(pt(c, "c3")); // on a stone
  assert.equal(c.phase, LessonPhase.PLAYING);
  assert.equal(c.mistakes, 0);
  assert.match(c.coachText, /already a stone/);
  c.destroy();
});

test("trying a forbidden move solves the challenge, and a legal move doesn't", async () => {
  const c = new GoLessonController(lessonById("go_suicide"), ctx());
  c.startChallenge(0);
  c.onPoint(pt(c, "a1")); // legal, so it isn't the answer
  assert.equal(c.phase, LessonPhase.BUSY);
  assert.match(c.coachText, /allowed/);
  await wait(1700);
  c.onPoint(pt(c, "c3"));
  assert.equal(c.phase, LessonPhase.SOLVED);
  assert.match(c.coachText, /no liberties/);
  assert.equal(c.earned, 2);

  const k = new GoLessonController(lessonById("go_ko"), ctx());
  k.startChallenge(1);
  assert.equal(k.position.ko, pt(k, "b2"));
  k.onPoint(pt(k, "b2"));
  assert.equal(k.phase, LessonPhase.SOLVED);
  assert.match(k.coachText, /ko rule/);
  c.destroy(); k.destroy();
});

test("when your stone is left in atari, White takes it before the board starts over", async () => {
  const c = new GoLessonController(lessonById("go_escape"), ctx());
  c.startChallenge(0);
  c.onPoint(pt(c, "a5")); // far away: the Black stone is still in atari
  assert.equal(c.phase, LessonPhase.BUSY);
  await wait(1100);
  assert.equal(c.position.get(pt(c, "c3")), 0, "White captured the stone in atari");
  await wait(1500);
  assert.equal(c.phase, LessonPhase.PLAYING);
  assert.equal(c.position.get(pt(c, "c3")), BLACK, "and then the board is back");
  c.onPoint(pt(c, "c4"));
  assert.equal(c.phase, LessonPhase.SOLVED);
  c.destroy();
});

test("the hint points at an answer, and using it caps the stars", async () => {
  const c = new GoLessonController(lessonById("go_atari"), ctx());
  c.startChallenge(0);
  await c.showHint();
  assert.ok([pt(c, "d3"), pt(c, "c4")].includes(c.decor.hint));
  c.onPoint(c.decor.hint);
  assert.equal(c.phase, LessonPhase.SOLVED);
  assert.equal(c.earned, 2);
  const m = new GoLessonController(lessonById("go_liberties"), ctx());
  m.startChallenge(0);
  await m.showHint();
  assert.equal(m.challenge.goal.points.has(m.decor.hint), true);
  c.destroy(); m.destroy();
});

test("finishing the last challenge says well done", () => {
  const c = new GoLessonController(lessonById("go_ko"), ctx());
  c.startChallenge(c.challengeCount - 1);
  c.nextChallenge();
  assert.equal(c.phase, LessonPhase.FINISHED);
  assert.match(c.coachText, /You finished "The Ko Rule"/);
  c.destroy();
});

test("the Android Go lessons say exactly the same as the web ones", () => {
  const kt = fs.readFileSync(new URL("../app/src/main/java/com/example/chess/go/GoLessonCatalog.kt", import.meta.url), "utf8");
  const BS = String.fromCharCode(92);
  const kq = (s) => '"' + s.split(BS).join(BS + BS).split('"').join(BS + '"').split("$").join(BS + "$") + '"';
  const ktRows = [...kt.matchAll(/^\s+listOf\(((?:"[.XOk]+"(?:, )?)+)\),$/gm)].map((m) => m[1].split(", ").map((r) => r.slice(1, -1)));
  assert.deepEqual(ktRows, all.map((a) => a.c.rows), "same pictures in the same order");
  for (const l of GO_LESSONS) {
    for (const text of [l.title, l.tagline, ...l.intro]) assert.ok(kt.includes(kq(text)), `Android is missing: ${text}`);
    if (l.demoNames) assert.ok(kt.includes(`demo = ${kq(l.demoNames)}`), `${l.id} demo`);
    for (const c of l.challenges) {
      for (const text of [c.instruction, c.label, c.solvedText, c.wrongText].filter(Boolean)) assert.ok(kt.includes(kq(text)), `Android is missing: ${text}`);
    }
  }
  const goals = [...kt.matchAll(/^\s+GoGoal\.(\w+)(?:\((.*)\))?,/gm)].map((m) => m[1]);
  const kinds = { placeOn: "PlaceOn", mark: "Mark", capture: "Capture", atari: "Atari", escape: "Escape", playMove: "PlayMove", twoEyes: "TwoEyes", killEyes: "KillEyes", breakRule: "BreakRule" };
  assert.deepEqual(goals, all.map((a) => kinds[a.c.goal.kind]));
});
