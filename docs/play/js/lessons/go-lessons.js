// Go lessons: the goals, the rules that check them, a hint solver and the catalog. Port of go/GoLessons.kt.
// The child always plays Black. Positions are drawn as pictures (X Black, O White, . empty, k the point the ko rule
// forbids) and points are named like spreadsheet cells: column letters from the left, row numbers from the top.
import { GoPosition, GoError, BLACK, WHITE, EMPTY } from "../go/go.js";

const SIZE_OF = (rows) => rows.length;
const index = (size, name) => (name.charCodeAt(0) - 97) + (Number(name.slice(1)) - 1) * size;
/** "c3 d4" -> a Set of point numbers on a board of this size. */
const points = (size, names) => new Set(names.split(" ").filter(Boolean).map((n) => index(size, n)));

/** What the child has to do to finish a Go challenge. */
export const GoGoal = {
  /** Tap each marked point to put a stone there. The points are shown as stars. */
  placeOn: (names) => ({ kind: "placeOn", names, multiMove: true }),
  /** Tap each of these points (liberties, territory, stones in atari). Nothing is shown; the child works it out. */
  mark: (names) => ({ kind: "mark", names, multiMove: true }),
  /** Place a stone that captures at least this many stones. */
  capture: (atLeast = 1) => ({ kind: "capture", atLeast, multiMove: false }),
  /** Place a stone that leaves a White stone with just one liberty, without putting your own stone in atari. */
  atari: { kind: "atari", multiMove: false },
  /** Save the Black stone on this point: afterwards its group must have at least two liberties. */
  escape: (name) => ({ kind: "escape", name, multiMove: false }),
  /** The one good move, or a few. */
  playMove: (names) => ({ kind: "playMove", names, multiMove: false }),
  /** Place a stone so the Black group on this point has two eyes. */
  twoEyes: (name) => ({ kind: "twoEyes", name, multiMove: false }),
  /** Place a stone so the White group on this point can't make two eyes, whatever White plays next. */
  killEyes: (name) => ({ kind: "killEyes", name, multiMove: false }),
  /** Try to place a stone on this point: it breaks a rule (suicide or ko), and that's the lesson. */
  breakRule: (name, rule) => ({ kind: "breakRule", name, rule, multiMove: false }),
  /** Put two different White groups in atari with one stone, without putting your own stone in atari. */
  doubleAtari: { kind: "doubleAtari", multiMove: false },
  /** Join the Black stones on points a and b into one group. */
  connect: (a, b) => ({ kind: "connect", a, b, multiMove: false }),
  /**
   * A puzzle in two steps: one of the first moves (names) traps the White group on this point so that, whatever White
   * plays next (or even passes), Black can capture it with the second move.
   */
  captureInTwo: (name, firstNames) => ({ kind: "captureInTwo", name, names: firstNames, multiMove: false }),
};

/** Resolves the point names of a goal against a board size. */
function resolve(goal, size) {
  const g = { ...goal };
  if (goal.names !== undefined) g.points = points(size, goal.names);
  if (goal.name !== undefined) g.point = index(size, goal.name);
  if (goal.a !== undefined) g.pointA = index(size, goal.a);
  if (goal.b !== undefined) g.pointB = index(size, goal.b);
  return g;
}

export const GoRules = {
  explain(error) {
    switch (error) {
      case GoError.OCCUPIED: return "There's already a stone on that point. Stones never move once they are placed.";
      case GoError.SUICIDE: return "That would be suicide! A stone can't go where it would have no liberties, unless it captures something.";
      case GoError.KO: return "That's the ko rule! You can't take back right away. Play somewhere else first, then you may retake.";
      default: return "That move isn't allowed.";
    }
  },

  /** Every point the child may tap to place a stone, as the board shows it. */
  stonesInAtari: (pos, color) => pos.stonesInAtari(color),

  /** Can White, with one move, give the group on this point two eyes? */
  whiteCanLive(after, target) {
    const white = after.withToPlay(WHITE);
    for (let i = 0; i < white.board.length; i++) {
      const r = white.play(i);
      if (r.ok && r.position.eyes(target) >= 2) return true;
    }
    return false;
  },

  /** White groups that this move newly put in atari. */
  freshAtari(before, after) {
    const already = new Set(before.stonesInAtari(WHITE));
    return after.groups(WHITE).filter((g) => g.liberties.length === 1 && !g.stones.some((s) => already.has(s)));
  },

  /**
   * White's answer to the first move of a net. White tries to run: it considers extending the trapped group (playing on one
   * of its liberties) or capturing something, and picks the move that leaves the group the most liberties (the first by
   * point number if several do). If nothing like that is possible it passes (-1). Both apps use this same rule, so the
   * board always shows the same reply.
   */
  netReply(after, target) {
    const white = after.withToPlay(WHITE);
    const here = white.group(target);
    if (!here) return -1;
    let best = -1;
    let bestScore = -1;
    for (let i = 0; i < white.board.length; i++) {
      const r = white.play(i);
      if (!r.ok) continue;
      if (!here.liberties.includes(i) && r.captured.length === 0) continue;
      const g = r.position.group(target);
      const score = g ? g.liberties.length : 0;
      if (score > bestScore) { best = i; bestScore = score; }
    }
    return best;
  },

  /** For one-shot goals: does this move solve the challenge? result is what play() gave back. */
  solves(goal, before, move, result) {
    if (!result.ok) return false;
    const after = result.position;
    switch (goal.kind) {
      case "capture": return result.captured.length >= goal.atLeast;
      case "atari": {
        const already = new Set(before.stonesInAtari(WHITE));
        const fresh = after.stonesInAtari(WHITE).filter((s) => !already.has(s));
        return fresh.length > 0 && after.group(move).liberties.length >= 2;
      }
      case "escape": {
        const g = after.group(goal.point);
        return g !== null && g.color === BLACK && g.liberties.length >= 2;
      }
      case "playMove": return goal.points.has(move);
      case "twoEyes": return after.eyes(goal.point) >= 2;
      case "killEyes": return after.eyes(goal.point) < 2 && !GoRules.whiteCanLive(after, goal.point);
      case "doubleAtari": return GoRules.freshAtari(before, after).length >= 2 && after.group(move).liberties.length >= 2;
      case "connect": {
        const g = after.group(goal.pointA);
        return g !== null && g.stones.includes(goal.pointB);
      }
      default: return false;
    }
  },

  /** Explains why a legal move didn't solve a one-shot challenge. */
  wrongAnswerText(challenge, move, result) {
    if (challenge.wrongText) return challenge.wrongText;
    const goal = challenge.goal;
    switch (goal.kind) {
      case "capture": return "That doesn't capture anything. Look for a White stone with only one liberty left, and fill it!";
      case "atari": {
        const after = result.position;
        if (after.group(move).liberties.length < 2) return "Careful! That puts your own stone in atari. Choose a point with more room.";
        return "That doesn't leave a White stone with just one liberty. Take away a liberty from a White stone that has only two.";
      }
      case "escape": return "Your stone still has just one liberty, so White can capture it. Find a move that gives it more room!";
      case "doubleAtari": return "That doesn't put two White groups in atari at once. Look for one point that touches two groups that each have only two liberties.";
      case "connect": return "Your stones can still be cut apart. Find a move that joins them into one group!";
      case "breakRule": return "That move is allowed! Find the point where the rule stops you.";
      default: return "Not quite! Try again.";
    }
  },
};

/** The first move that solves a one-shot challenge, for hints. */
export const GoSolver = {
  solveOneShot(pos, goal) {
    for (let i = 0; i < pos.board.length; i++) {
      const r = pos.play(i);
      if (r.ok && GoRules.solves(goal, pos, i, r)) return i;
    }
    return goal.kind === "breakRule" ? goal.point : null;
  },
};

// ---------- the catalog ----------

const STONE_BLACK = 1, STONE_WHITE = 2;

const ch = (rows, instruction, goal, extra = {}) => {
  const size = SIZE_OF(rows);
  return {
    rows, size, position: GoPosition.parse(rows), instruction, goal: resolve(goal, size),
    wrongText: null, label: null, solvedText: null, ...extra,
  };
};

const lesson = (id, title, tagline, icon, intro, challenges, extra = {}) => {
  const size = challenges[0].size;
  return {
    id, title, tagline, icon, intro, challenges, game: "go", challengeCount: challenges.length, puzzles: extra.puzzles ?? false,
    demoNames: extra.demo ?? "",
    demo: extra.demo ? points(size, extra.demo) : new Set(),
  };
};

const LIBERTY_HELP = "Liberties are the empty points right next to a stone: straight up, down, left or right. Not diagonal, and not points that already have a stone!";

const stones = lesson("go_stones", "Stones and Points", "Where stones go", STONE_BLACK, [
  "Welcome to Go! Two players take turns placing stones: Black goes first, then White. The goal is to surround more space than your opponent.",
  "Stones go on the points where the lines cross, not inside the squares. Once a stone is placed, it never moves!",
  "Let's practice. Tap each star to put a stone on that point.",
], [
  ch([".....", ".....", ".....", ".....", "....."], "Tap the star to place your first stone.", GoGoal.placeOn("c3"),
    { label: "Place a stone", solvedText: "Your first stone! It sits right on a crossing of the lines." }),
  ch([".......", ".......", ".......", ".......", ".......", ".......", "......."], "Boards come in different sizes. Place a stone on every star.", GoGoal.placeOn("b2 f2 d6"),
    { label: "Place the stones", solvedText: "Stones always go on the points where lines cross." }),
  ch([".........", ".........", ".........", ".........", ".........", ".........", ".........", ".........", "........."],
    "On a 9x9 board the five dots are called star points. Cover every star!", GoGoal.placeOn("c3 g3 e5 c7 g7"),
    { label: "Place the stones", solvedText: "Those dots are only markers. They help you find your way around the board." }),
]);

const liberties = lesson("go_liberties", "Liberties", "Room to breathe", STONE_WHITE, [
  "Every stone needs room to breathe! The empty points right next to a stone, straight up, down, left and right, are its liberties.",
  "A stone in the middle has four liberties. On the edge it has three, and in a corner only two. Diagonal points don't count!",
  "Stones that touch join into a group, and the group shares its liberties. And a stone from the other side takes a liberty away.",
], [
  ch([".....", ".....", "..X..", ".....", "....."], "Tap every liberty of the Black stone.", GoGoal.mark("c2 b3 d3 c4"),
    { label: "Tap the liberties", wrongText: LIBERTY_HELP, solvedText: "A stone in the middle has four liberties." }),
  ch([".....", ".....", "X....", ".....", "....."], "This stone is on the edge. Tap its liberties.", GoGoal.mark("a2 b3 a4"),
    { label: "Tap the liberties", wrongText: LIBERTY_HELP, solvedText: "On the edge there is one fewer point to breathe: just three." }),
  ch(["X....", ".....", ".....", ".....", "....."], "Now a stone in the corner. Tap its liberties.", GoGoal.mark("b1 a2"),
    { label: "Tap the liberties", wrongText: LIBERTY_HELP, solvedText: "In a corner a stone has only two liberties, so it is easy to surround." }),
  ch([".....", ".....", ".XX..", ".....", "....."], "These two stones touch, so they are a group. Tap all of the group's liberties.", GoGoal.mark("b2 c2 a3 d3 b4 c4"),
    { label: "Tap the liberties", wrongText: LIBERTY_HELP, solvedText: "Touching stones share their liberties: this group has six." }),
  ch([".....", ".....", "..XO.", ".....", "....."], "A White stone is next to the Black stone. Tap the Black stone's liberties.", GoGoal.mark("c2 b3 c4"),
    { label: "Tap the liberties", wrongText: LIBERTY_HELP, solvedText: "The White stone sits on one of the points, so Black has just three liberties left." }),
], { demo: "c2 b3 d3 c4" });

const capturing = lesson("go_capture", "Capturing Stones", "Surround and take", STONE_WHITE, [
  "When a stone has no liberties left, it is captured and taken off the board.",
  "To capture a stone, surround it: fill all of its liberties with your own stones. You only need to place the last one!",
  "Find the White stone with one liberty left, and take it.",
], [
  ch([".....", "..X..", ".XO..", "..X..", "....."], "The White stone has just one liberty left. Capture it!", GoGoal.capture(1),
    { label: "Capture a stone", solvedText: "No liberties left, so the stone is captured and taken away." }),
  ch([".....", "X....", "O....", "X....", "....."], "Stones on the edge are easier to capture. Take the White stone!", GoGoal.capture(1),
    { label: "Capture a stone", solvedText: "On the edge there are fewer liberties to fill." }),
  ch(["OX...", ".....", ".....", ".....", "....."], "A stone in the corner has only two liberties, and one is already filled. Capture it!", GoGoal.capture(1),
    { label: "Capture a stone", solvedText: "A corner stone is the easiest of all to capture." }),
  ch([".......", "..X....", ".XO....", "..X....", ".....X.", "....XO.", "......."],
    "Two White stones, but only one can be captured right now. Find it!", GoGoal.capture(1),
    { label: "Capture a stone", solvedText: "Always count liberties first. The other stone still had two." }),
]);

const atari = lesson("go_atari", "Atari!", "One liberty left", STONE_BLACK, [
  "When a stone has only one liberty left, it is in atari. That means it is about to be captured!",
  "Players often say \"atari!\" out loud as a friendly warning. The other side then has one move to save the stone.",
  "To put a stone in atari, take away a liberty from a stone that has just two.",
], [
  ch([".....", "..X..", ".XO..", ".....", "....."], "The White stone has two liberties. Put it in atari!", GoGoal.atari,
    { label: "Make an atari", solvedText: "Now the White stone has only one liberty. Atari!" }),
  ch([".....", "X....", "O....", ".....", "....."], "Another stone with two liberties, on the edge. Put it in atari!", GoGoal.atari,
    { label: "Make an atari", solvedText: "One liberty left: that's atari." }),
  ch([".X...", ".O...", ".....", "..XO.", "...X."], "Two White stones, but only one can be put in atari in a single move. Find it!", GoGoal.atari,
    { label: "Make an atari", wrongText: "Not that stone! Count the liberties: one White stone has just two, and that's the one to attack.",
      solvedText: "The other White stone still had three liberties, so one move couldn't make an atari." }),
]);

const groups = lesson("go_groups", "Capturing Groups", "Stronger together", STONE_WHITE, [
  "Stones that touch in a line are connected. A group lives or dies together: it is captured when its last liberty is filled, and then every stone in it comes off.",
  "Stones that only touch at a corner are not connected. They are separate stones.",
  "Look for the last liberty of a group.",
], [
  ch([".....", "..XX.", ".XOO.", "..XX.", "....."], "Two White stones form a group with one liberty. Capture them both!", GoGoal.capture(2),
    { label: "Capture the group", solvedText: "The whole group had one liberty, so both stones are captured." }),
  ch([".....", "..X..", ".XO..", ".XOOX", "..XX."], "A group of three, and one liberty left. Take them all!", GoGoal.capture(3),
    { label: "Capture the group", solvedText: "Three stones captured with one move!" }),
  ch([".....", ".X.X.", "XO.OX", ".X.X.", "....."], "These two White stones aren't connected, but they share the same last liberty. Capture them both!", GoGoal.capture(2),
    { label: "Capture two stones", solvedText: "One stone filled the last liberty of both groups at once." }),
]);

const escapeLesson = lesson("go_escape", "Run Away!", "Save your stones", STONE_BLACK, [
  "What if your own stone is in atari? You have one move to save it!",
  "You can extend: add a stone next to it. The two stones join into a group with more liberties.",
  "You can also capture the stone that is attacking you. That frees a liberty.",
], [
  ch([".....", "..O..", ".OXO.", ".....", "....."], "Your Black stone is in atari! Save it by extending.", GoGoal.escape("c3"),
    { label: "Save your stone", solvedText: "The two stones joined into a group with three liberties." }),
  ch([".....", "O....", "XO...", ".....", "....."], "Another stone in atari, on the edge. Save it!", GoGoal.escape("a3"),
    { label: "Save your stone", solvedText: "Extending along the edge gave the group two liberties." }),
  ch([".....", ".XOX.", ".OXO.", ".O.O.", "..O.."], "Extending would be suicide here. Can you save your stone another way?", GoGoal.escape("c3"),
    { label: "Save your stone", wrongText: "Your stone is still in atari. Look at the White stone above it: does it have any liberties left?",
      solvedText: "Capturing the White stone gave your stone new liberties. Capturing the attacker is a great way to escape!" }),
]);

const suicide = lesson("go_suicide", "No Suicide!", "The first big rule", STONE_BLACK, [
  "You are not allowed to place a stone where it would have no liberties. That would be suicide!",
  "But there is one exception: if your stone captures something, it gets liberties back, so the move is fine.",
  "Let's try it. Sir Hops says it's okay to test the rules!",
], [
  ch([".....", "..O..", ".O.O.", "..O..", "....."], "Try to put a Black stone in the hole in the middle of White's stones.", GoGoal.breakRule("c3", GoError.SUICIDE),
    { label: "Try it", solvedText: "That stone would have had no liberties, so it isn't allowed." }),
  ch(["O.O..", "XO...", ".....", ".....", "....."], "This hole looks like suicide, but it isn't. Find the move that captures!", GoGoal.capture(1),
    { label: "Find the capture", wrongText: "Not that one! Look for the White stone that is almost captured.",
      solvedText: "The stone in the hole captured the White stone, so it had a liberty again. That's allowed!" }),
  ch([".O...", "O....", ".....", ".....", "....."], "Try to put a Black stone in the corner, between the two White stones.", GoGoal.breakRule("a1", GoError.SUICIDE),
    { label: "Try it", solvedText: "No liberties, and nothing to capture, so it is suicide." }),
]);

const ko = lesson("go_ko", "The Ko Rule", "No endless back and forth", STONE_WHITE, [
  "Sometimes two players could capture one stone back and forth forever. The ko rule stops that.",
  "After someone captures a single stone like this, the other player may not capture right back. They must play somewhere else first.",
  "After one move elsewhere, they may retake, if the other side hasn't fixed things!",
], [
  ch([".XO..", "XO.O.", ".XO..", ".....", "....."], "The White stone is in atari. Capture it! (Then White won't be allowed to take straight back.)", GoGoal.capture(1),
    { label: "Capture a stone", solvedText: "That's a ko: White isn't allowed to capture back straight away." }),
  ch([".OX..", "OkOX.", ".OX..", ".....", "....."], "White just captured your stone here. Try to capture right back!", GoGoal.breakRule("b2", GoError.KO),
    { label: "Try it", solvedText: "That would repeat the earlier position, so the ko rule says no. Play elsewhere first!" }),
]);

const eyes = lesson("go_eyes", "Two Eyes Live", "Stones that can't be captured", STONE_BLACK, [
  "An eye is an empty point inside your group. If your group has two separate eyes, it can never be captured!",
  "Why? To capture it, White would have to fill both eyes, but filling the last one would be suicide. And suicide isn't allowed.",
  "So the way to make a group safe is to make two eyes.",
], [
  ch(["X...X", "XXXXX", "OOOOO", ".....", "....."], "This Black group has one big eye space. Make two eyes!", GoGoal.twoEyes("a1"),
    { label: "Make two eyes", wrongText: "That leaves just one eye. Look for the point that splits the space into two separate eyes.",
      solvedText: "The stone in the middle split the space into two eyes. Now the group can never be captured." }),
  ch(["XXOOO", ".XOOO", ".XOOO", ".XOOO", "XXO.."],
    "The same idea down the side. Make two eyes!", GoGoal.twoEyes("a1"),
    { label: "Make two eyes", wrongText: "That leaves just one eye. Look for the point that splits the space into two separate eyes.",
      solvedText: "Two separate eyes. White can't fill both." }),
  ch(["O...O", "OOOOO", "XXXXX", ".....", "....."], "Now Black attacks! White's group has one big eye space. Stop White from making two eyes.", GoGoal.killEyes("a1"),
    { label: "Take the key point", wrongText: "White can still make two eyes. Play in the middle of the eye space first!",
      solvedText: "You took the key point. Whatever White does, it can't make two eyes now." }),
]);

const territory = lesson("go_territory", "Territory", "Counting your space", STONE_WHITE, [
  "Empty points that only your stones surround are your territory. At the end of the game, the player with more territory wins!",
  "When neither player wants to place any more useful stones, they pass, and the game ends. Then you count.",
  "Let's practice counting territory.",
], [
  ch(["..XO.", "..XO.", "..XO.", "..XO.", "..XO."], "Black's wall and White's wall split the board. Tap every empty point that is Black's territory.",
    GoGoal.mark("a1 b1 a2 b2 a3 b3 a4 b4 a5 b5"),
    { label: "Tap Black's territory", wrongText: "Black's territory is the empty points that only Black's stones surround, on the left side of the Black wall.",
      solvedText: "Black has 10 points of territory." }),
  ch(["..XO.", "..XO.", "..XO.", "..XO.", "..XO."], "Now count White's. Tap every empty point that is White's territory.",
    GoGoal.mark("e1 e2 e3 e4 e5"),
    { label: "Tap White's territory", wrongText: "White's territory is the empty points on the right of the White wall.",
      solvedText: "White has 5 points. Black has more, so Black wins this one!" }),
]);

const review = lesson("go_spot", "Spot the Atari", "A sharp eye", STONE_BLACK, [
  "A good Go player always looks for stones in atari: yours, and your opponent's.",
  "Count the liberties of every group. Any group with only one liberty left is in atari, whichever colour it is!",
], [
  ch(["..X..", ".XOX.", ".....", ".OXO.", "..O.."], "Two stones are in atari: one White, one Black. Tap both!", GoGoal.mark("c2 c4"),
    { label: "Tap the stones in atari", wrongText: "Not a stone in atari. Count the liberties: a stone in atari has exactly one left.",
      solvedText: "Both of them have just one liberty. They share it, too: whoever plays on c3 first gets the upper hand." }),
  ch([".....", "..O..", ".OXO.", ".OXO.", "....."], "A group of two Black stones is in danger. Tap every stone of the group that is in atari.", GoGoal.mark("c3 c4"),
    { label: "Tap the stones in atari", wrongText: "Not part of the group in atari. Look for the stones that share just one liberty.",
      solvedText: "The whole group has only one liberty, so it is in atari." }),
]);

export const GO_UNITS = [
  { title: "Meet the Board", emoji: "⚫", lessons: [stones, liberties] },
  { title: "Capturing", emoji: "⚔️", lessons: [capturing, atari, groups, escapeLesson] },
  { title: "The Rules", emoji: "📜", lessons: [suicide, ko] },
  { title: "Winning the Game", emoji: "🏆", lessons: [eyes, territory, review] },
];
export const GO_LESSONS = GO_UNITS.flatMap((u) => u.lessons);
export { STONE_BLACK, STONE_WHITE, EMPTY };
/** The helpers the Go puzzle catalog (go-puzzles.js) uses to build its sets. */
export { ch as goChallenge, lesson as goLesson };
