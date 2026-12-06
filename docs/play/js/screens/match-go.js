// The Go match screen: the board, both players, Sir Hops and the game buttons. Against an animal, or (when `nearby` is
// given) against a friend in another browser. Port of ui/screens/GoMatchScreen.kt.
import { h } from "../ui/dom.js";
import { stoneIcon, animalAvatar, sirHops } from "../ui/art.js";
import { kidButton, topBar, createCoach, confirmDialog, openDialog, confetti, fitBoard } from "../ui/components.js";
import { GoBoard } from "../ui/go-board.js";
import { botById } from "../chess/ai.js";
import { BLACK, WHITE } from "../go/go.js";
import { GoMatchController } from "../controllers/match-go.js";

/** Name, avatar and captures for one side. The top strip is the opponent, the bottom one is you. */
function playerStrip(c, color) {
  // Two players on one screen: both strips are "mine", and are told apart by their colour.
  const mine = c.hotSeat || color === c.humanColor;
  const isBot = c.bot !== null && !mine;
  const name = isBot ? c.bot.displayName : c.hotSeat ? c.sideName(color) : c.nearby ? (mine ? "You" : "Your friend") : "You";
  const toMove = c.outcome === null && c.game.toPlay === color;
  const icon = isBot ? animalAvatar(c.bot, { thinking: c.thinking, cls: "avatar strip-img" }) : stoneIcon(color, "icon strip-img");
  let sub;
  if (isBot && c.thinking) sub = h("span", { class: "thinking" }, "Thinking", h("i", null, "."), h("i", null, "."), h("i", null, "."));
  else if (toMove && mine && (!c.nearby || c.isHumanTurn)) sub = h("span", { class: "your-turn" }, "Your turn!");
  else if (c.passedLast(color)) sub = h("span", null, "Passed");
  else sub = h("span", null, " ");
  const taken = c.capturesOf(color);
  const side = color === BLACK ? "Black" : "White";
  return h("div", { class: `strip card${toMove ? " active" : ""}` },
    h("div", { class: "strip-avatar" }, icon),
    h("div", { class: "strip-text" }, h("div", { class: "strip-name" }, name), h("div", { class: "strip-sub" }, sub)),
    h("div", { class: "captured", title: `${side} has captured ${taken}` },
      stoneIcon(color === BLACK ? WHITE : BLACK, "icon cap small"),
      h("span", { class: "lead" }, c.isCapture ? `${taken} / ${c.target}` : String(taken))));
}

export function goMatchScreen(ctx, { botId, playerFirst, nearby = null, goSetup = null }) {
  const { progress, back } = ctx;
  const bot = botId ? botById(botId) : null;
  const setup = goSetup ?? { size: 7 };
  const c = new GoMatchController(bot, playerFirst, setup, ctx, nearby);
  const isNearby = nearby !== null;
  const title = isNearby ? "Go Nearby" : bot === null ? "Go with a Friend" : "Go Practice";
  // In a game on two browsers, leaving ends the game for the friend too, so ask first.
  const leave = isNearby
    ? () => confirmDialog({ title: "Leave this game?", message: "Your friend will be told that you left.", confirmText: "Leave", dismissText: "Stay", onConfirm: back })
    : back;

  const board = new GoBoard({ onPoint: (i) => c.onPoint(i) });
  const coach = createCoach({ compact: true });
  const area = h("div", { class: "play match" });
  const root = h("div", { class: "screen" }, topBar(title, leave), area);

  let wide = null;
  const stopFit = fitBoard(area, { narrowHeightRatio: 0.62, onChange: (w) => { wide = w; render(); } });
  let resultClose = null, leftClose = null, confettiKey = null;

  /** "Waiting for your friend…" and "Your friend wants to play again!", shown above the game buttons. */
  const friendNotes = () => {
    const note = c.connectionNote, question = c.friendRequest;
    return [
      note ? h("div", { class: "note", role: "status" }, h("span", { "aria-hidden": "true" }, "📡"), h("span", null, note)) : null,
      question ? h("div", { class: "friend-ask" },
        h("div", { class: "friend-ask-text" }, question),
        h("div", { class: "row" },
          kidButton({ text: "Yes!", emoji: "👍", color: "green", small: true, onClick: () => c.answerFriendRequest(true) }),
          kidButton({ text: "Not now", color: "grey", small: true, onClick: () => c.answerFriendRequest(false) }))) : null,
    ];
  };

  const takebackButtons = () => (c.takeback === null ? null : h("div", { class: "row" },
    kidButton({ text: "Take it back", emoji: "↩️", color: "orange", small: true, onClick: () => c.acceptTakeback() }),
    kidButton({ text: "Keep my move", color: "grey", small: true, onClick: () => c.declineTakeback() })));

  const controls = () => h("div", { class: "row wrap" },
    bot ? kidButton({ text: "Hint", emoji: "💡", color: "orange", small: true, enabled: c.isHumanTurn, onClick: () => c.requestHint() }) : null,
    !c.isCapture ? kidButton({ text: "Pass", emoji: "✋", color: "green", small: true, enabled: c.canPass, onClick: () => c.pass() }) : null,
    !isNearby ? kidButton({ text: "Undo", emoji: "↩️", color: "blue", small: true, enabled: c.canUndo, onClick: () => c.undo() }) : null,
    kidButton({
      text: isNearby ? "Play again" : "New game", emoji: "✨", color: "purple", small: true,
      onClick: () => confirmDialog(isNearby
        ? { title: "Play again?", message: "I'll ask your friend. If they say yes, you swap colors and start a fresh board.", confirmText: "Ask my friend", onConfirm: () => c.newGame() }
        : { title: "Start a new game?", message: "This game will end and a fresh board will be set up.", confirmText: "New game", onConfirm: () => c.newGame() }),
    }));

  const showFriendLeftDialog = () => {
    leftClose = openDialog(h("div", { class: "dialog-body" },
      h("div", { class: "result-emoji" }, "👋"),
      h("h2", null, "Your friend left"),
      h("p", null, "The game is over. You can look at the board, or go home."),
      h("div", { class: "row" },
        kidButton({ text: "See the board", color: "blue", small: true, onClick: () => { leftClose?.(); } }),
        kidButton({ text: "Home", color: "purple", small: true, onClick: () => { leftClose?.(); back(); } }))));
  };

  const showResultDialog = () => {
    const r = c.result;
    if (!r) return;
    const art = r.celebrate ? sirHops({ happy: true, cls: "avatar result-art" }) : bot ? animalAvatar(bot, { cls: "avatar result-art" }) : h("div", { class: "result-emoji" }, r.emoji);
    let close;
    close = openDialog(h("div", { class: "dialog-body" },
      art, h("h2", null, r.headline), h("p", null, r.explanation),
      h("div", { class: "stack" },
        kidButton({ text: "Play again", emoji: "🔄", color: "green", onClick: () => { close(); resultClose = null; c.newGame(); } }),
        h("div", { class: "row" },
          kidButton({ text: "See the board", color: "blue", small: true, onClick: () => { close(); resultClose = null; c.showResult = false; c.emit(); } }),
          kidButton({ text: bot ? "New opponent" : "Home", color: "purple", small: true, onClick: () => { close(); resultClose = null; back(); } })))),
    { onDismiss: () => { resultClose = null; c.showResult = false; c.emit(); } });
    resultClose = close;
  };

  const render = () => {
    coach.set(c.coachText, c.mood);
    const scoring = c.scoring;
    board.update({
      position: c.position, interactive: c.isHumanTurn,
      decor: {
        lastMove: c.lastMove, hint: c.hint, wrongPoint: c.wrongPoint, stars: null, marks: null, dots: null,
        dead: scoring?.dead ?? null, owner: scoring?.owner ?? null,
      },
    });

    if (wide !== null) {
      // Two players on one screen: White across the board, Black nearest (Black moves first).
      const top = playerStrip(c, c.hotSeat ? WHITE : c.botColor), bottom = playerStrip(c, c.hotSeat ? BLACK : c.humanColor);
      const boardHolder = h("div", { class: "board-holder" }, board.el);
      if (wide) {
        area.replaceChildren(boardHolder, h("div", { class: "side" }, top, coach.el, friendNotes(), takebackButtons(), controls(), bottom));
      } else {
        area.replaceChildren(h("div", { class: "match-col" }, top, boardHolder, bottom, coach.el, friendNotes(), takebackButtons(), controls()));
      }
    }

    if (c.showResult && !resultClose) showResultDialog();
    else if (!c.showResult && resultClose) { resultClose(); resultClose = null; }

    if (c.friendLeft && !leftClose) showFriendLeftDialog();

    if (c.result?.celebrate) {
      const key = String(c.gameNumber);
      if (key !== confettiKey) { confettiKey = key; confetti(); }
    }
  };

  const unsubC = c.subscribe(render);
  const unsubP = progress.subscribe(render);
  return {
    el: root,
    destroy() {
      unsubC(); unsubP();
      c.leaveNearby(); // leaving the screen ends a game against a friend
      c.destroy(); board.destroy(); stopFit(); resultClose?.(); leftClose?.();
    },
  };
}
