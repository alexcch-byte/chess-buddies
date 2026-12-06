// Tests for the rules of Go: liberties, captures, suicide, ko, territory and eyes.
// Run with: node --test web-tests/go.test.mjs
import test from "node:test";
import assert from "node:assert/strict";
import { GoPosition, GoError, BLACK, WHITE, EMPTY, other, pointName } from "../docs/play/js/go/go.js";

const at = (pos, name) => (name.charCodeAt(0) - 97) + (Number(name.slice(1)) - 1) * pos.size;

test("a picture of the board turns into stones and back again", () => {
  const rows = ["..X..", ".XO..", "..X..", ".....", "....."];
  const pos = GoPosition.parse(rows);
  assert.equal(pos.size, 5);
  assert.equal(pos.get(at(pos, "c1")), BLACK);
  assert.equal(pos.get(at(pos, "c2")), WHITE);
  assert.equal(pos.get(at(pos, "a1")), EMPTY);
  assert.equal(pos.toText(), rows.join("\n"));
  assert.equal(GoPosition.parse(". . X\n. O .\nX . .").size, 3, "spaces are ignored");
  assert.throws(() => GoPosition.parse(["..", "."]), /Row 1/);
  assert.throws(() => GoPosition.parse(["a.", ".."]), /Unknown point/);
  assert.equal(pointName(5, 7), "c2");
});

test("liberties are the empty points straight up, down, left and right", () => {
  const pos = GoPosition.parse(["X....", ".....", "..X..", ".....", "....X"]);
  assert.equal(pos.group(at(pos, "c3")).liberties.length, 4, "middle");
  assert.equal(pos.group(at(pos, "a1")).liberties.length, 2, "corner");
  const edge = GoPosition.parse([".....", ".....", "X....", ".....", "....."]);
  assert.equal(edge.group(at(edge, "a3")).liberties.length, 3, "edge");
  assert.equal(pos.group(at(pos, "b1")), null, "an empty point has no group");
});

test("stones that touch share their liberties, but diagonals are not connected", () => {
  const pair = GoPosition.parse([".....", ".....", ".XX..", ".....", "....."]);
  const g = pair.group(at(pair, "b3"));
  assert.equal(g.stones.length, 2);
  assert.equal(g.liberties.length, 6);
  const diagonal = GoPosition.parse([".....", ".....", ".X...", "..X..", "....."]);
  assert.equal(diagonal.group(at(diagonal, "b3")).stones.length, 1);
  assert.equal(diagonal.groups(BLACK).length, 2);
  const crowded = GoPosition.parse([".....", "..O..", ".XOX.", ".....", "....."]);
  assert.equal(crowded.group(at(crowded, "b3")).liberties.length, 3, "a stone next to an enemy stone has fewer liberties");
});

test("a stone with one liberty is in atari", () => {
  const pos = GoPosition.parse(["..X..", ".XO..", "..X..", ".....", "....."]);
  assert.deepEqual(pos.stonesInAtari(WHITE), [at(pos, "c2")]);
  assert.deepEqual(pos.stonesInAtari(BLACK), []);
});

test("taking the last liberty captures the stone", () => {
  const pos = GoPosition.parse(["..X..", ".XO..", "..X..", ".....", "....."]);
  const r = pos.play(at(pos, "d2"));
  assert.equal(r.ok, true);
  assert.deepEqual(r.captured, [at(pos, "c2")]);
  assert.equal(r.position.get(at(pos, "c2")), EMPTY);
  assert.equal(r.position.toPlay, WHITE);
  assert.equal(pos.get(at(pos, "c2")), WHITE, "the old position is untouched");
});

test("a whole group is captured at once", () => {
  const pos = GoPosition.parse(["XXX..", "XOOX.", "..X..", ".....", "....."]);
  assert.equal(pos.group(at(pos, "b2")).liberties.length, 1);
  const r = pos.play(at(pos, "b3"));
  assert.equal(r.ok, true);
  assert.deepEqual(r.captured.length, 2);
});

test("you can't play on a stone, and you can't play a stone with no liberties", () => {
  const pos = GoPosition.parse([".....", "..O..", ".O.O.", "..O..", "....."]);
  assert.equal(pos.play(at(pos, "c2")).error, GoError.OCCUPIED);
  const hole = pos.play(at(pos, "c3"));
  assert.equal(hole.ok, false);
  assert.equal(hole.error, GoError.SUICIDE);
  // The same hole is fine for White: it joins its own stones.
  assert.equal(pos.withToPlay(WHITE).play(at(pos, "c3")).ok, true);
});

test("a stone in a hole is allowed when it captures", () => {
  // b1 is a hole: every neighbour is White. Black may still play there, because it takes the White stone on a1.
  const pos = GoPosition.parse(["O.O..", "XO...", ".....", ".....", "....."]);
  const r = pos.play(at(pos, "b1"));
  assert.equal(r.ok, true);
  assert.deepEqual(r.captured, [at(pos, "a1")]);
  // Without the Black stone on a2 the White stone has a liberty left, so nothing is captured and the move is suicide.
  const noHelp = GoPosition.parse(["O.O..", ".O...", ".....", ".....", "....."]);
  assert.equal(noHelp.play(at(noHelp, "b1")).error, GoError.SUICIDE);
});

test("the ko rule stops an immediate recapture, and ends after another move", () => {
  const pos = GoPosition.parse([".XO.", "XO.O", ".XO.", "...."]);
  const take = pos.play(at(pos, "c2"));
  assert.equal(take.ok, true);
  assert.deepEqual(take.captured, [at(pos, "b2")]);
  const after = take.position;
  assert.equal(after.ko, at(pos, "b2"));
  const retake = after.play(at(pos, "b2"));
  assert.equal(retake.ok, false);
  assert.equal(retake.error, GoError.KO);
  // After two passes (both sides play elsewhere) the point is free again.
  const later = after.passTurn().passTurn();
  assert.equal(later.ko, -1);
  assert.equal(after.passTurn().play(at(pos, "b2")).ok, true, "even the other side may play there once the ko is over");
  // Capturing more than one stone is never a ko.
  const bigPos = GoPosition.parse(["XXX..", "XOOX.", "..X..", ".....", "....."]);
  assert.equal(bigPos.play(at(bigPos, "b3")).position.ko, -1);
});

test("a position can say which point the ko forbids", () => {
  const pos = GoPosition.parse([".XO.", "XkXO", ".XO.", "...."]);
  assert.equal(pos.ko, at(pos, "b2"));
  assert.equal(pos.play(at(pos, "b2")).error, GoError.KO);
  assert.equal(pos.toText().includes("k"), true);
});

test("territory is the empty space only one side touches", () => {
  const pos = GoPosition.parse(["..XO.", "..XO.", "..XO.", "..XO.", "..XO."]);
  const t = pos.territory();
  assert.equal(t.black.length, 10);
  assert.equal(t.white.length, 5);
  assert.equal(t.neutral.length, 0);
  const open = GoPosition.parse(["X....", ".....", ".....", ".....", "....O"]);
  assert.equal(open.territory().neutral.length, 23, "an empty board edge touching both colours belongs to nobody");
});

test("a group with two separate eyes is alive", () => {
  const alive = GoPosition.parse(["X.X.X", "XXXXX", "OOOOO", ".....", "....."]);
  assert.equal(alive.eyes(at(alive, "a1")), 2);
  const oneEye = GoPosition.parse(["X...X", "XXXXX", "OOOOO", ".....", "....."]);
  assert.equal(oneEye.eyes(at(oneEye, "a1")), 1);
  const none = GoPosition.parse(["XXXXX", "XXXXX", "OOOOO", ".....", "....."]);
  assert.equal(none.eyes(at(none, "a1")), 0);
  // Playing the middle of three empty points makes two eyes.
  const made = oneEye.play(at(oneEye, "c1")).position;
  assert.equal(made.eyes(at(made, "a1")), 2);
  // An empty region that White also touches is not an eye: only b1 counts here.
  const shared = GoPosition.parse(["X.XOX", "XXXXX", "OOOOO", ".....", "....."]);
  assert.equal(shared.eyes(at(shared, "a1")), 1);
  const touched = GoPosition.parse(["X.XO.", "XXXXO", "OOOO.", ".....", "....."]);
  assert.equal(touched.eyes(at(touched, "a1")), 1, "the empty space on the right is touched by White, so it is not an eye");
});

test("the other side, and legal moves", () => {
  assert.equal(other(BLACK), WHITE);
  assert.equal(other(WHITE), BLACK);
  const pos = GoPosition.empty(5);
  assert.equal(pos.legalMoves().length, 25);
  assert.equal(pos.play(12).position.legalMoves().length, 24);
});
