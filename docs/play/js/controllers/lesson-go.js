// Runs one Go lesson. The child always plays Black. Port of ui/screens/GoLessonController.kt.
import { BLACK, WHITE, GoError } from "../go/go.js";
import { GoRules, GoSolver } from "../lessons/go-lessons.js";
import { sleep, pick } from "../ui/dom.js";
import { Controller, Mood, LessonPhase, PRAISE } from "./base.js";

export class GoLessonController extends Controller {
  constructor(lesson, { progress, sound }) {
    super();
    this.lesson = lesson;
    this.progress = progress;
    this.sound = sound;
    this.phase = LessonPhase.INTRO;
    this.introPage = 0;
    this.index = 0;
    this.position = lesson.challenges[0].position;
    /** For "place on the stars": the stars still to cover. For "tap the points": the points found so far. */
    this.starsLeft = new Set();
    this.marked = new Set();
    this.moves = 0;
    this.par = null;
    this.coachText = lesson.intro[0];
    this.mood = Mood.NORMAL;
    this.lastMove = null;
    this.hint = null;
    this.wrongPoint = null;
    this.earned = 0;
    this.mistakes = 0;
    this.usedHint = false;
    this.token = 0; // changes whenever a challenge (re)starts, so late timers can be ignored
  }

  get challenge() { return this.lesson.challenges[this.index]; }
  get challengeCount() { return this.lesson.challenges.length; }
  get isLastIntroPage() { return this.introPage === this.lesson.intro.length - 1; }
  /** Go lessons have no "Moves / Best" counter. */
  get isMultiMove() { return false; }

  get goalLabel() {
    const c = this.challenge;
    const goal = c.goal;
    if (goal.kind === "placeOn") return `⭐ ${goal.points.size - this.starsLeft.size} of ${goal.points.size} stars`;
    if (goal.kind === "mark") return `${c.label}: ${this.marked.size} of ${goal.points.size}`;
    return c.label ?? "";
  }

  /** What the board shows besides the stones. */
  get decor() {
    return {
      lastMove: this.lastMove,
      stars: this.starsLeft,
      marks: this.marked,
      hint: this.hint,
      wrongPoint: this.wrongPoint,
      dots: this.phase === LessonPhase.INTRO ? this.lesson.demo : new Set(),
    };
  }

  nextIntroPage() {
    if (this.isLastIntroPage) { this.startChallenge(0); return; }
    this.introPage++;
    this.coachText = this.lesson.intro[this.introPage];
    this.emit();
  }

  skipIntro() { this.startChallenge(0); }
  restartChallenge() { this.startChallenge(this.index); }

  nextChallenge() {
    if (this.index + 1 < this.challengeCount) { this.startChallenge(this.index + 1); return; }
    this.phase = LessonPhase.FINISHED;
    this.mood = Mood.HAPPY;
    this.coachText = `You finished "${this.lesson.title}"! You're getting good at Go!`;
    this.sound.play("win");
    this.emit();
  }

  startChallenge(i) {
    this.token++;
    this.index = i;
    this.mistakes = 0;
    this.usedHint = false;
    this.#resetBoard();
    const c = this.challenge;
    this.position = c.position;
    this.starsLeft = c.goal.kind === "placeOn" ? new Set(c.goal.points) : new Set();
    this.coachText = c.instruction;
    this.mood = Mood.NORMAL;
    this.phase = LessonPhase.PLAYING;
    this.emit();
  }

  #resetBoard() {
    this.moves = 0;
    this.hint = null;
    this.wrongPoint = null;
    this.lastMove = null;
    this.marked = new Set();
  }

  async showHint() {
    if (this.phase !== LessonPhase.PLAYING) return;
    this.usedHint = true;
    const goal = this.challenge.goal;
    let point;
    if (goal.kind === "placeOn") point = [...this.starsLeft].sort((a, b) => a - b)[0];
    else if (goal.kind === "mark") point = [...goal.points].filter((p) => !this.marked.has(p)).sort((a, b) => a - b)[0];
    else point = GoSolver.solveOneShot(this.position, goal);
    if (point === undefined || point === null) return;
    this.hint = point;
    this.mood = Mood.NORMAL;
    this.coachText = goal.kind === "mark" ? "Look at the green circle. That's one of the points!" : "Look at the green circle. Place your stone there!";
    this.emit();
  }

  /** The child tapped a crossing. */
  onPoint(i) {
    if (this.phase !== LessonPhase.PLAYING) return;
    this.hint = null;
    this.wrongPoint = null;
    const goal = this.challenge.goal;
    if (goal.kind === "placeOn") this.#placeOnStar(i, goal);
    else if (goal.kind === "mark") this.#markPoint(i, goal);
    else this.#playMove(i, goal);
  }

  #placeOnStar(i, goal) {
    if (!this.starsLeft.has(i)) {
      this.sound.play("illegal");
      this.mood = Mood.NORMAL;
      this.coachText = this.position.get(i) !== 0 ? GoRules.explain(GoError.OCCUPIED) : "Put your stone on a star!";
      this.emit();
      return;
    }
    const r = this.position.play(i);
    this.position = r.position.withToPlay(BLACK);
    this.lastMove = i;
    this.moves++;
    const left = new Set(this.starsLeft);
    left.delete(i);
    this.starsLeft = left;
    this.sound.play("move");
    if (left.size === 0) { this.#solved(); return; }
    this.mood = Mood.NORMAL;
    this.coachText = left.size === 1 ? "Nice! Just 1 more star." : `Nice! ${left.size} more stars to go.`;
    this.emit();
  }

  #markPoint(i, goal) {
    if (this.marked.has(i)) return;
    if (goal.points.has(i)) {
      this.marked = new Set(this.marked).add(i);
      this.sound.play("star");
      if (this.marked.size === goal.points.size) { this.#solved(); return; }
      this.mood = Mood.NORMAL;
      const left = goal.points.size - this.marked.size;
      this.coachText = left === 1 ? "Yes! Just 1 more to find." : `Yes! ${left} more to find.`;
      this.emit();
      return;
    }
    // Not one of the points: say so, flash the point, and let the child carry on.
    const my = this.token;
    this.mistakes++;
    this.mood = Mood.OOPS;
    this.wrongPoint = i;
    this.coachText = this.challenge.wrongText ?? "Not quite. Try another point!";
    this.sound.play("oops");
    this.emit();
    sleep(900).then(() => {
      if (this.token !== my || this.dead || this.wrongPoint !== i) return;
      this.wrongPoint = null;
      this.emit();
    });
  }

  #playMove(i, goal) {
    const c = this.challenge;
    const before = this.position;
    const r = before.play(i);
    if (goal.kind === "breakRule" && i === goal.point && !r.ok && r.error === goal.rule) {
      this.lastMove = null;
      this.coachText = GoRules.explain(r.error);
      this.sound.play("illegal");
      this.#solved();
      return;
    }
    if (!r.ok) {
      // A move the rules don't allow: explain it, and let the child try again. It isn't counted as a mistake.
      this.sound.play("illegal");
      this.mood = Mood.OOPS;
      this.wrongPoint = i;
      this.coachText = GoRules.explain(r.error);
      this.emit();
      const my = this.token;
      sleep(900).then(() => { if (this.token === my && !this.dead && this.wrongPoint === i) { this.wrongPoint = null; this.emit(); } });
      return;
    }
    this.position = r.position.withToPlay(BLACK);
    this.lastMove = i;
    this.moves++;
    this.sound.play(r.captured.length ? "capture" : "move");
    if (GoRules.solves(goal, before, i, r)) { this.#solved(); return; }
    this.#wrongAnswer(i, r);
  }

  #wrongAnswer(i, result) {
    const my = this.token;
    this.mistakes++;
    this.phase = LessonPhase.BUSY;
    this.mood = Mood.OOPS;
    this.coachText = GoRules.wrongAnswerText(this.challenge, i, result);
    this.wrongPoint = i;
    this.emit();
    (async () => {
      this.sound.play("oops");
      await sleep(900); if (this.token !== my || this.dead) return;
      const punished = this.#punish();
      this.emit();
      await sleep(punished ? 1100 : 500); if (this.token !== my || this.dead) return;
      this.#retry();
    })();
  }

  /** If White can now capture one of Black's stones, show it happening. */
  #punish() {
    const white = this.position.withToPlay(WHITE);
    let best = null;
    for (let p = 0; p < white.board.length; p++) {
      const r = white.play(p);
      if (r.ok && r.captured.length && (best === null || r.captured.length > best.r.captured.length)) best = { p, r };
    }
    if (!best) return false;
    this.position = best.r.position.withToPlay(BLACK);
    this.lastMove = best.p;
    this.wrongPoint = null;
    this.sound.play("capture");
    return true;
  }

  /** Back to the start of the current challenge, keeping the mistake count. */
  #retry() {
    this.#resetBoard();
    const c = this.challenge;
    this.position = c.position;
    this.starsLeft = c.goal.kind === "placeOn" ? new Set(c.goal.points) : new Set();
    this.phase = LessonPhase.PLAYING;
    this.emit();
  }

  #solved() {
    this.phase = LessonPhase.SOLVED;
    let stars = 3 - this.mistakes;
    if (this.usedHint) stars = Math.min(stars, 2);
    this.earned = Math.max(1, Math.min(3, stars));
    this.progress.recordStars(this.lesson.id, this.index, this.earned);
    this.hint = null;
    this.wrongPoint = null;
    this.mood = Mood.HAPPY;
    const why = this.challenge.solvedText;
    this.coachText = why ? `${pick(PRAISE)} ${why}` : pick(PRAISE);
    this.sound.play("success");
    this.emit();
  }
}
