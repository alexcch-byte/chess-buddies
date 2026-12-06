// A Go game against one of the animals, against a friend in another browser (when `nearby` is given), or between two
// players sharing the screen (when there is no bot and no `nearby`). The child plays Black (who moves first) or White.
// The two gentlest animals play Capture Go, where the first to capture enough stones wins; the others play a full game
// that ends when both players pass and is then counted. Two players on one screen pick the game themselves.
// Port of ui/screens/GoMatchController.kt.
import { BLACK, WHITE, other, pointName } from "../go/go.js";
import { GoGame, PASS } from "../go/go-game.js";
import { chooseGoMove, goModeFor } from "../go/go-bots.js";
import { komiFor } from "../go/go-fast.js";
import { GoRules } from "../lessons/go-lessons.js";
import { sleep, pick } from "../ui/dom.js";
import { NearbyMatch } from "../nearby/match-link.js";
import { Controller, Mood } from "./base.js";

/** How long an animal takes at least before it plays, so the child can follow what happened. Tests set it to 0. */
export const timing = { minThinkMs: 650 };
const YOUR_TURN = ["Your turn!", "Your move! Take your time.", "What will you do next?", "Your turn. Look for stones in atari!"];
const TIPS = [
  "Tip: Stones on the edge and in the corners have fewer liberties, so they are easier to capture.",
  "Tip: Stones that touch each other make a group, and the group shares its liberties.",
  "Tip: Before you play, count the liberties of the stones nearby.",
  "Tip: When a stone is in atari, you can run away or capture it. Don't wait!",
  "Tip: A group with two eyes can never be captured.",
];
const FULL_TIPS = [
  "Tip: Territory is the empty space you surround. Try to surround more than the other side!",
  "Tip: When nothing useful is left to play, tap Pass. If we both pass, we count.",
];

const stones = (n) => (n === 1 ? "1 stone" : `${n} stones`);
const points = (n) => (Number.isInteger(n) ? String(n) : n.toFixed(1));
/** How a move is named when it is sent to the friend: the point number, or "p" for a pass. */
export const wireOf = (m) => (m === PASS ? "p" : String(m));

export class GoMatchController extends Controller {
  /**
   * setup: { size, mode, target }. Against an animal the mode comes from its level; against a friend the host picks it.
   * playerBlack: whether this player has Black (and so moves first).
   */
  constructor(bot, playerBlack, setup, { progress, sound }, nearby = null) {
    super();
    this.bot = bot;
    this.nearby = nearby;
    /** Two players taking turns on this screen. Black moves first. */
    this.hotSeat = bot === null && nearby === null;
    this.link = null;
    /** What the friend's last move was, for the coach to mention: { pass, captured }. */
    this.friendMove = null;
    this.playerBlack = playerBlack;
    this.size = setup.size;
    this.progress = progress;
    this.sound = sound;
    const rules = bot ? goModeFor(bot.level) : { mode: setup.mode ?? "full", target: setup.target ?? 3 };
    this.options = { size: setup.size, ...rules, komi: komiFor(setup.size) };
    this.game = GoGame.start(this.options);
    this.thinking = false;
    this.coachText = "";
    this.mood = Mood.NORMAL;
    this.hint = null;
    this.wrongPoint = null;
    this.takeback = null;
    this.outcome = null;
    this.showResult = false;
    this.gameNumber = 0;
    this.botToken = 0;
    this.hintToken = 0;
    this.botMovesSinceTip = 0;
    this.#greet();
    if (bot && !playerBlack) this.#scheduleBotMove();
    if (nearby) this.link = new NearbyMatch(nearby, this, () => this.emit());
  }

  // ---------- a friend in another browser ----------

  /** Whether this player has Black in a game against a friend, or null when it isn't one. */
  get nearbySideFirst() { return this.nearby ? this.playerBlack : null; }
  get connectionNote() {
    if (!this.link || this.link.linkLive) return null;
    return this.nearby.disconnected ? "The connection was lost. Go back, then invite your friend again." : "Waiting for your friend to come back…";
  }
  get friendRequest() { return this.link?.request ?? null; }
  get friendLeft() { return this.link?.friendLeft === true; }
  answerFriendRequest(yes) { this.link?.answerRequest(yes); }
  /** Says goodbye to the friend and closes the connection. */
  leaveNearby() { this.link?.leave(); }

  // What NearbyMatch needs from a game (see nearby/match-link.js).
  wires() { return this.game.moves.map(wireOf); }
  get isOver() { return this.game.outcome !== null; }

  playRemote(wire, animate) {
    const next = this.#parse(this.game, wire);
    if (!next) return false;
    this.hintToken++;
    this.#applyFriend(next);
    return true;
  }

  rebuild(wires) {
    let g = GoGame.start(this.options);
    for (const w of wires) {
      g = this.#parse(g, w);
      if (!g) return false;
    }
    this.game = g;
    this.hint = null;
    this.wrongPoint = null;
    this.outcome = null;
    this.showResult = false;
    this.friendMove = null;
    return true;
  }

  #parse(game, wire) {
    if (wire === "p") return game.pass();
    const i = Number(wire);
    return Number.isInteger(i) ? game.play(i) : null;
  }

  #applyFriend(next) {
    const before = this.game;
    const mover = before.toPlay;
    const taken = this.#capturesBy(mover, next) - this.#capturesBy(mover, before);
    this.friendMove = { pass: next.lastMove === PASS, captured: taken };
    this.game = next;
    this.hint = null;
    this.wrongPoint = null;
    this.sound.play(taken > 0 ? "capture" : "move");
    this.emit();
  }

  afterRemoteMoves() {
    if (this.game.outcome) this.#finish(); else this.#nearbyCoach();
  }

  onConnection(live) {
    if (live) this.#nearbyCoach();
    else {
      this.mood = Mood.OOPS;
      this.coachText = "Your friend's connection went quiet. Waiting for it to come back…";
    }
  }

  onRematchDeclined() {
    this.mood = Mood.NORMAL;
    this.coachText = "Your friend doesn't want to play again right now. You can look at the board.";
  }

  onNewGame(iAmFirst) {
    this.playerBlack = iAmFirst;
    this.#resetGame();
  }

  onFriendLeft() {
    this.mood = Mood.NORMAL;
    this.coachText = "Your friend left the game.";
  }

  /** What the coach says in a game against a friend, after either player's move. */
  #nearbyCoach() {
    const mine = this.game.toPlay === this.humanColor;
    const f = this.friendMove;
    this.mood = Mood.NORMAL;
    if (!mine) this.coachText = "Your friend is thinking…";
    else if (f && f.captured > 0) {
      this.mood = Mood.OOPS;
      this.coachText = `Your friend captured ${stones(f.captured)} of yours!`;
    } else if (f && f.pass) {
      this.coachText = "Your friend passed. If you pass too, the game ends and we count the points.";
    } else if (this.progress.coachTips && this.position.stonesInAtari(this.humanColor).length) {
      this.mood = Mood.OOPS;
      this.coachText = `Careful! Your stones on ${pointName(this.size, this.position.stonesInAtari(this.humanColor)[0])} are in atari.`;
    } else this.coachText = pick(YOUR_TURN);
  }

  // ---------- the game ----------

  get position() { return this.game.position; }
  get isCapture() { return this.options.mode === "capture"; }
  get target() { return this.options.target; }
  get humanColor() { return this.playerBlack ? BLACK : WHITE; }
  get botColor() { return other(this.humanColor); }
  get botName() { return this.bot ? this.bot.displayName.split(" ")[0] : "Your friend"; }
  get lastMove() { const m = this.game.lastMove; return m === null || m === PASS ? null : m; }
  /** How many stones each side has captured. */
  capturesOf(color) { return this.#capturesBy(color, this.game); }
  #capturesBy(color, game) { return color === BLACK ? game.capturedByBlack : game.capturedByWhite; }
  /** Whether the side that just played passed (shown under that player's name). */
  passedLast(color) { return this.game.lastMove === PASS && this.game.toPlay !== color && !this.outcome; }

  get isHumanTurn() {
    if (this.outcome !== null || this.takeback !== null || this.thinking) return false;
    if (this.nearby) return this.link?.linkLive === true && !this.friendLeft && this.game.toPlay === this.humanColor;
    if (this.hotSeat) return true;
    return this.game.toPlay === this.humanColor;
  }
  get canPass() { return !this.isCapture && this.isHumanTurn; }
  get canUndo() {
    if (this.nearby) return false;
    if (this.hotSeat) return this.game.moves.length > 0;
    return this.game.moves.length > (this.playerBlack ? 0 : 1);
  }
  /** "Black" or "White": how two players on one screen are told apart. */
  sideName(color) { return color === BLACK ? "Black" : "White"; }

  /** Dead stones and who owns each point, once a full game has been counted. */
  get scoring() {
    const o = this.outcome;
    return o && o.reason === "score" ? { dead: new Set(o.dead), owner: o.owner } : null;
  }

  get result() {
    const o = this.outcome;
    if (!o) return null;
    // Two players on one screen: whoever wins, somebody has won, so the party is on.
    const won = o.blackWins !== null && (this.hotSeat || o.blackWins === this.playerBlack);
    return {
      headline: this.#resultHeadline(o),
      explanation: this.#resultExplanation(o),
      emoji: o.blackWins === null ? "🤝" : won ? "🏆" : "💪",
      celebrate: won,
    };
  }

  #greet() {
    this.mood = Mood.NORMAL;
    const rule = this.isCapture
      ? `The first to capture ${this.target === 1 ? "a stone" : stones(this.target)} wins.`
      : "Surround empty space and capture stones. When nothing useful is left, tap Pass.";
    if (this.nearby) {
      this.coachText = `You're playing a friend! ${this.playerBlack ? "You're Black, so you go first." : "You're White, so your friend goes first."} ${rule}`;
      return;
    }
    if (this.hotSeat) {
      this.coachText = `Black moves first. ${rule} Take turns, and have fun!`;
      return;
    }
    const side = this.playerBlack ? "You're Black, so you go first." : `You're White, so ${this.botName} goes first.`;
    this.coachText = this.isCapture
      ? `${this.botName} wants to play Capture Go! ${rule} ${side}`
      : `${this.botName} wants to play Go! ${rule} ${side}`;
  }

  newGame() {
    if (this.nearby) {
      // Both players have to agree. The board resets when the friend says yes.
      this.link?.askRematch();
      this.showResult = false;
      this.mood = Mood.NORMAL;
      this.coachText = "I asked your friend to play again. Waiting for a yes…";
      this.emit();
      return;
    }
    this.#resetGame();
    this.emit();
  }

  #resetGame() {
    this.botToken++; this.hintToken++;
    this.game = GoGame.start(this.options);
    this.thinking = false;
    this.hint = null;
    this.wrongPoint = null;
    this.takeback = null;
    this.outcome = null;
    this.showResult = false;
    this.friendMove = null;
    this.botMovesSinceTip = 0;
    this.gameNumber++;
    this.#greet();
    if (this.bot && !this.playerBlack) this.#scheduleBotMove();
  }

  /** The player tapped a crossing. */
  onPoint(i) {
    if (!this.isHumanTurn) return;
    this.hintToken++;
    this.hint = null;
    const next = this.game.play(i);
    if (!next) { this.#illegal(i); return; }
    const mover = this.game.toPlay;
    const takenBefore = this.#capturesBy(mover, this.game);
    this.#apply(next);
    this.link?.sendMove(wireOf(i));
    if (this.game.outcome) { this.#finish(); return; }
    if (this.nearby) { this.friendMove = null; this.#nearbyCoach(); this.emit(); return; }
    if (this.hotSeat) { this.#hotSeatCoach(mover, this.#capturesBy(mover, this.game) - takenBefore, false); return; }
    if (this.progress.coachTips) {
      const warning = this.#blunderWarning();
      if (warning) {
        this.takeback = warning;
        this.mood = Mood.OOPS;
        this.coachText = warning;
        this.sound.play("oops");
        this.emit();
        return;
      }
    }
    this.#scheduleBotMove();
  }

  /** The player passed: nothing useful is left for them to play. */
  pass() {
    if (!this.canPass) return;
    this.hintToken++;
    this.hint = null;
    const next = this.game.pass();
    if (!next) return;
    const mover = this.game.toPlay;
    this.game = next;
    this.sound.play("select");
    this.link?.sendMove(wireOf(PASS));
    if (this.game.outcome) { this.#finish(); return; }
    if (this.hotSeat) { this.#hotSeatCoach(mover, 0, true); return; }
    this.mood = Mood.NORMAL;
    this.coachText = `You passed. If ${this.botName} passes too, the game ends and we count.`;
    if (this.nearby) this.friendMove = null;
    this.emit();
    if (this.bot) this.#scheduleBotMove();
  }

  #illegal(i) {
    const error = this.position.play(i).error;
    this.sound.play("illegal");
    this.mood = Mood.OOPS;
    this.wrongPoint = i;
    this.coachText = GoRules.explain(error);
    this.emit();
    const my = this.gameNumber, shown = this.game;
    sleep(900).then(() => {
      if (this.dead || this.gameNumber !== my || this.game !== shown || this.wrongPoint !== i) return;
      this.wrongPoint = null;
      this.emit();
    });
  }

  #apply(next) {
    const before = this.game;
    this.game = next;
    this.hint = null;
    this.wrongPoint = null;
    const taken = (next.capturedByBlack + next.capturedByWhite) - (before.capturedByBlack + before.capturedByWhite);
    this.sound.play(taken > 0 ? "capture" : "move");
    this.emit();
  }

  /** After the child's move: do their stones sit in atari, with the animal about to take them? */
  #blunderWarning() {
    const mine = this.position.stonesInAtari(this.humanColor);
    if (mine.length === 0) return null;
    const where = pointName(this.size, mine[0]);
    const group = this.position.group(mine[0]).stones.length;
    return group === 1
      ? `Careful! Your stone on ${where} is in atari, so ${this.botName} can capture it next. Want to take that move back?`
      : `Careful! Your stones around ${where} are in atari, so ${this.botName} can capture them next. Want to take that move back?`;
  }

  acceptTakeback() {
    if (this.takeback === null) return;
    this.takeback = null;
    this.game = this.game.undo(1);
    this.hint = null;
    this.mood = Mood.NORMAL;
    this.coachText = "Okay! Look for a move that keeps your stones safe.";
    this.emit();
  }

  declineTakeback() {
    if (this.takeback === null) return;
    this.takeback = null;
    this.mood = Mood.NORMAL;
    this.#scheduleBotMove();
  }

  undo() {
    if (!this.canUndo) return;
    this.botToken++; this.hintToken++;
    this.thinking = false;
    this.takeback = null;
    this.outcome = null;
    this.showResult = false;
    this.hint = null;
    this.wrongPoint = null;
    let g = this.game.undo(1);
    // Against an animal, go back to the player's own turn. Two players on one screen just take back one move.
    while (!this.hotSeat && g.moves.length && g.toPlay !== this.humanColor) g = g.undo(1);
    this.game = g;
    this.mood = Mood.NORMAL;
    this.coachText = this.hotSeat ? `Move taken back. ${this.sideName(g.toPlay)}, try something new!` : "Move taken back. Try something new!";
    if (this.game.toPlay !== this.humanColor) this.#scheduleBotMove();
    this.emit();
  }

  async requestHint() {
    if (!this.isHumanTurn || !this.bot) return;
    const game = this.game;
    const my = ++this.hintToken;
    this.mood = Mood.NORMAL;
    this.coachText = "Hmm, let me think… 🤔";
    this.emit();
    let move = null;
    try { move = await chooseGoMove(game, { level: this.isCapture ? 3 : 4 }); } catch { move = null; }
    if (move === null || my !== this.hintToken || this.game !== game || this.dead) return;
    if (move === PASS) {
      this.coachText = "💡 I think passing is fine here. Nothing useful is left to play.";
    } else {
      this.hint = move;
      this.coachText = `💡 How about playing on ${pointName(this.size, move)}? Look for the green circle.`;
    }
    this.emit();
  }

  /** Lets the animal reply. Takes at least a moment so the child can see what happened. */
  async #scheduleBotMove() {
    if (!this.bot) return;
    this.thinking = true;
    const start = this.game;
    const my = ++this.botToken;
    this.emit();
    const begun = performance.now();
    let move = null;
    try { move = await chooseGoMove(start, this.bot); } catch { move = null; }
    const wait = timing.minThinkMs - (performance.now() - begun);
    if (wait > 0) await sleep(wait);
    if (this.dead || my !== this.botToken) return;
    if (this.game !== start || move === null) { this.thinking = false; this.emit(); return; }
    let next = move === PASS ? start.pass() : start.play(move);
    if (!next) { move = PASS; next = start.pass(); }
    const takenBefore = this.#capturesBy(this.botColor, start);
    this.#apply(next);
    this.thinking = false;
    if (this.game.outcome) this.#finish();
    else this.#botCoach(move, this.#capturesBy(this.botColor, this.game) - takenBefore);
  }

  #botCoach(move, takenNow) {
    const pos = this.position;
    const tips = this.progress.coachTips;
    const me = this.humanColor;
    this.mood = Mood.NORMAL;
    let text;
    if (move === PASS) {
      text = `${this.botName} passed. If you pass too, the game ends and we count the points. Or keep playing if you can still gain something.`;
    } else if (takenNow > 0) {
      this.mood = Mood.OOPS;
      text = `${this.botName} captured ${stones(takenNow)} of yours!`;
      const mine = pos.stonesInAtari(me);
      if (mine.length && tips) text += ` Watch out: your stones on ${pointName(this.size, mine[0])} are in atari.`;
    } else if (tips && pos.stonesInAtari(me).length) {
      this.mood = Mood.OOPS;
      text = `Careful! Your stones on ${pointName(this.size, pos.stonesInAtari(me)[0])} are in atari. Save them, or they will be captured!`;
    } else if (tips && pos.stonesInAtari(this.botColor).length) {
      this.mood = Mood.HAPPY;
      text = `✨ ${this.botName}'s stones on ${pointName(this.size, pos.stonesInAtari(this.botColor)[0])} are in atari. Can you capture them?`;
    } else if (tips && ++this.botMovesSinceTip >= 3) {
      this.botMovesSinceTip = 0;
      text = pick(this.isCapture ? TIPS : [...TIPS, ...FULL_TIPS]);
    } else {
      text = pick(YOUR_TURN);
    }
    this.coachText = text;
    this.emit();
  }

  async #finish() {
    const o = this.game.outcome;
    if (!o) return;
    this.outcome = o;
    this.thinking = false;
    this.hint = null;
    this.takeback = null;
    if (o.blackWins === null) {
      this.mood = Mood.NORMAL;
      this.sound.play("success");
    } else if (this.hotSeat || o.blackWins === this.playerBlack) {
      // Two players on one screen: somebody always wins, and no wins are counted against the animals.
      this.mood = Mood.HAPPY;
      if (this.bot) this.progress.recordWin("go", this.bot);
      this.sound.play("win");
    } else {
      this.mood = Mood.OOPS;
      this.sound.play("lose");
    }
    this.coachText = this.#resultHeadline(o) + " " + this.#resultExplanation(o);
    this.emit();
    const my = this.gameNumber;
    await sleep(1100);
    if (!this.dead && this.gameNumber === my && this.outcome) { this.showResult = true; this.emit(); }
  }

  /** What the coach says after a move when two players share the screen: who took what, and whose turn it is. */
  #hotSeatCoach(mover, taken, passed) {
    const side = this.sideName(this.game.toPlay), prev = this.sideName(mover);
    const pos = this.position, tips = this.progress.coachTips;
    const mine = pos.stonesInAtari(this.game.toPlay), theirs = pos.stonesInAtari(mover);
    this.mood = Mood.NORMAL;
    if (passed) {
      this.coachText = `${prev} passed. ${side}, if you pass too, the game ends and we count the points.`;
    } else if (taken > 0) {
      this.mood = Mood.OOPS;
      this.coachText = `${prev} captured ${stones(taken)}! ${side}'s turn.`;
    } else if (tips && mine.length) {
      this.mood = Mood.OOPS;
      this.coachText = `Careful, ${side}! Your stones on ${pointName(this.size, mine[0])} are in atari. Save them, or they will be captured!`;
    } else if (tips && theirs.length) {
      this.mood = Mood.HAPPY;
      this.coachText = `✨ ${prev}'s stones on ${pointName(this.size, theirs[0])} are in atari. ${side}, can you capture them?`;
    } else {
      this.coachText = `${side}'s turn!`;
    }
    this.emit();
  }

  #resultHeadline(o) {
    if (o.blackWins === null) return "It's a draw!";
    if (this.hotSeat) return `${o.blackWins ? "Black" : "White"} wins!`;
    if (o.blackWins === this.playerBlack) return "You won!";
    return this.nearby ? "Your friend won this time." : `${this.botName} won this time.`;
  }

  #hotSeatExplanation(o) {
    if (o.reason === "stuck") return "Nobody could play any more, so nobody wins.";
    const winner = o.blackWins ? "Black" : "White";
    if (o.reason === "captures") {
      return `${winner} was the first to capture ${this.target === 1 ? "a stone" : stones(this.target)}. Well done!`;
    }
    const white = `${points(o.white)} plus ${points(o.komi)} for going second`;
    const lines = [`Black had ${points(o.black)} points. White had ${points(o.white + o.komi)} (${white}).`, `${winner} wins by ${points(o.margin)}!`];
    if (o.dead.length) lines.push("Stones that couldn't live are faded, and were taken off before counting.");
    return lines.join(" ");
  }

  #resultExplanation(o) {
    if (this.hotSeat) return this.#hotSeatExplanation(o);
    const won = o.blackWins !== null && o.blackWins === this.playerBlack;
    const other = this.botName;
    if (o.reason === "stuck") return "Nobody could play any more, so nobody wins.";
    if (o.reason === "captures") {
      const n = this.target === 1 ? "a stone" : stones(this.target);
      return won ? `You were the first to capture ${n}. Well done!` : `${other} was the first to capture ${n}. Want a rematch?`;
    }
    // A counted game: each side's stones and the empty space only it surrounds, and White gets komi for moving second.
    const white = `${points(o.white)} plus ${points(o.komi)} for going second`;
    const mine = this.playerBlack ? points(o.black) : `${points(o.white + o.komi)} (${white})`;
    const theirs = this.playerBlack ? `${points(o.white + o.komi)} (${white})` : points(o.black);
    const lines = [
      `You had ${mine} points. ${other} had ${theirs}.`,
      won ? `You win by ${points(o.margin)}!` : `${other} wins by ${points(o.margin)}.`,
    ];
    if (o.dead.length) lines.push("Stones that couldn't live are faded, and were taken off before counting.");
    return lines.join(" ");
  }
}
