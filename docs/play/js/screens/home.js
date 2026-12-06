// Home, lesson map, practice setup and settings screens. Ports of HomeScreen.kt, LessonMapScreen.kt,
// PracticeSetupScreen.kt and SettingsScreen.kt.
import { h } from "../ui/dom.js";
import { pieceIcon, checkerIcon, stoneIcon, animalAvatar, sirHops, lessonIcon } from "../ui/art.js";
import { kidButton, roundIconButton, topBar, card, countPill, sectionLabel, badge, confirmDialog } from "../ui/components.js";
import { THEMES } from "../ui/board.js";
import { BOTS, botById } from "../chess/ai.js";
import { KNIGHT, KING } from "../chess/position.js";
import { Checker } from "../checkers/checkers.js";
import { GAMES, puzzlesFor } from "../lessons/catalog.js";
import { PRACTICE_GROUPS } from "../lessons/positions.js";
import { goModeFor } from "../go/go-bots.js";

// ---------- Home ----------

function menuCard({ emoji, title, subtitle, color, badgeText, onClick, avatar }) {
  return h("button", { class: `menu-card ${color}`, type: "button", onclick: onClick },
    h("div", { class: "menu-icon" }, avatar ?? h("span", null, emoji)),
    h("div", { class: "menu-text" }, h("div", { class: "menu-title" }, title), h("div", { class: "menu-sub" }, subtitle)),
    badgeText ? h("div", { class: "menu-badge" }, badgeText) : null);
}

function gameSwitcher(game, onPick) {
  return h("div", { class: "switcher", role: "tablist" },
    ["chess", "checkers", "go"].map((g) => {
      const selected = g === game;
      return h("button", {
        class: `switch-tab${selected ? " selected" : ""}`, type: "button", role: "tab", "aria-selected": String(selected),
        onclick: () => onPick(g),
      }, g === "chess" ? pieceIcon(selected ? KNIGHT : -KNIGHT, "icon tab-icon")
        : g === "checkers" ? checkerIcon(Checker.RED_KING, "icon tab-icon") : stoneIcon(selected ? 2 : 1, "icon tab-icon"),
      h("span", null, GAMES[g].title));
    }));
}

function hero(game) {
  const art = game === "chess"
    ? [animalAvatar(BOTS[0], { cls: "avatar hero-side left" }), sirHops({ happy: true, cls: "avatar hero-main" }), animalAvatar(BOTS[1], { cls: "avatar hero-side right" })]
    : game === "go"
      ? [stoneIcon(1, "icon hero-side left"), sirHops({ happy: true, cls: "avatar hero-main" }), stoneIcon(2, "icon hero-side right")]
      : [animalAvatar(BOTS[2], { cls: "avatar hero-side left" }), checkerIcon(Checker.RED_KING, "icon hero-main checker"), animalAvatar(BOTS[0], { cls: "avatar hero-side right" })];
  return h("div", { class: "hero" },
    h("div", { class: "hero-art" }, h("div", { class: "hero-glow" }), h("div", { class: "hero-row" }, art)),
    h("h2", { class: "hero-title" }, "Chess Buddies"),
    h("p", { class: "hero-sub" }, "Hi, I'm Sir Hops! Let's learn chess, checkers and Go together."));
}

export function homeScreen(ctx) {
  const { progress, navigate } = ctx;
  const root = h("div", { class: "screen home" });
  const render = () => {
    const game = progress.selectedGame;
    const next = progress.nextLesson(game);
    const nextPuzzle = progress.nextPuzzleSet(game);
    const title = GAMES[game].title;
    const menu = h("div", { class: "menu" },
      gameSwitcher(game, (g) => { progress.selectedGame = g; }),
      menuCard({
        emoji: "📚", title: `Learn ${title}`, color: "purple",
        subtitle: next ? `Next up: ${next.title}` : "All lessons done. Amazing!",
        badgeText: `⭐ ${progress.totalStars(game)} / ${progress.maxStars(game)}`,
        avatar: sirHops({ happy: true, cls: "avatar" }),
        onClick: () => navigate({ name: "lessons", game }),
      }),
      game === "chess" || game === "go" ? menuCard({
        emoji: "🧩", title: `${title} Puzzles`, color: "red",
        subtitle: nextPuzzle ? `Next up: ${nextPuzzle.title}` : "All puzzles solved. Wow!",
        badgeText: `⭐ ${progress.puzzleStars(game)} / ${progress.puzzleMaxStars(game)}`,
        onClick: () => navigate({ name: "lessons", game, puzzles: true }),
      }) : null,
      menuCard({
        emoji: "🦊", title: "Practice Match", color: "green",
        subtitle: `Play ${game === "go" ? "Go" : title.toLowerCase()} with the forest friends`,
        badgeText: `🏆 ${progress.totalWins(game)}`,
        avatar: animalAvatar(BOTS[2]),
        onClick: () => navigate({ name: "practice", game }),
      }),
      menuCard({
        emoji: "🧑‍🤝‍🧑", title: "Play a Friend", color: "orange", subtitle: "Two players, one screen", badgeText: null,
        // In Go the two players first pick the board and the kind of game.
        onClick: () => navigate(game === "go" ? { name: "go-friend" } : { name: "match", game, botId: null, playerFirst: true }),
      }),
      menuCard({
        emoji: "📡", title: "Play Nearby", color: "blue", subtitle: "A friend on another device", badgeText: null,
        onClick: () => navigate({ name: "nearby", game }),
      }),
      // The download page sits one level up from the web version.
      h("a", { class: "get-app", href: "../" }, h("span", { "aria-hidden": "true" }, "📲"), h("span", null, "Get the Android app")));
    root.replaceChildren(
      h("div", { class: "home-body" }, hero(game), menu),
      h("div", { class: "home-settings" }, roundIconButton("⚙️", () => navigate({ name: "settings" }), "Settings")));
  };
  render();
  const unsub = progress.subscribe(render);
  return { el: root, destroy: unsub };
}

// ---------- Lesson map ----------

const UNIT_COLORS = ["#6C5CE7", "#FF9F43", "#E55353", "#0984E3", "#00B894"];

function lessonCard({ number, lesson, color, noun = "Lesson", stars, maxStars, isNext, finished, onClick }) {
  const pct = maxStars === 0 ? 0 : Math.round((stars / maxStars) * 100);
  const ribbon = isNext ? badge("Next!", "orange") : finished ? badge(stars === maxStars ? "Perfect!" : "Done!", "green") : null;
  return h("div", { class: "lesson-card-wrap" },
    h("button", { class: `lesson-card${isNext ? " next" : ""}`, type: "button", onclick: onClick },
      h("div", { class: "lesson-icon", style: { background: color + "2E" } }, lessonIcon(lesson, "icon")),
      h("div", { class: "lesson-text" },
        h("div", { class: "lesson-num", style: { color } }, `${noun} ${number}`),
        h("div", { class: "lesson-title" }, lesson.title),
        h("div", { class: "lesson-tag" }, lesson.tagline),
        h("div", { class: "lesson-progress" },
          h("div", { class: "bar" }, h("div", { class: "bar-fill", style: { width: `${pct}%` } })),
          h("span", null, `⭐ ${stars}/${maxStars}`)))),
    ribbon);
}

export function lessonMapScreen(ctx, { game, puzzles = false }) {
  const { progress, navigate, back } = ctx;
  const root = h("div", { class: "screen" });
  const render = () => {
    const g = puzzles ? puzzlesFor(game) : GAMES[game];
    const next = puzzles ? progress.nextPuzzleSet(game) : progress.nextLesson(game);
    const stars = puzzles ? progress.puzzleStars(game) : progress.totalStars(game);
    const maxStars = puzzles ? progress.puzzleMaxStars(game) : progress.maxStars(game);
    let number = 0;
    const sections = g.units.map((unit, ui) => {
      const color = UNIT_COLORS[ui % UNIT_COLORS.length];
      return [
        h("div", { class: "unit-head" }, h("span", { class: "unit-emoji" }, unit.emoji), h("span", null, puzzles ? unit.title : `Unit ${ui + 1}: ${unit.title}`)),
        h("div", { class: "grid lessons" }, unit.lessons.map((lesson) => lessonCard({
          number: ++number, lesson, color, noun: puzzles ? "Puzzle set" : "Lesson",
          stars: progress.lessonStars(lesson), maxStars: progress.lessonMaxStars(lesson),
          isNext: next === lesson, finished: progress.isLessonFinished(lesson),
          onClick: () => navigate({ name: "lesson", lessonId: lesson.id }),
        }))),
      ];
    });
    root.replaceChildren(
      topBar(puzzles ? g.title : `${g.title} Lessons`, back, countPill("⭐", `${stars} / ${maxStars}`)),
      h("div", { class: "scroll pad" }, sections));
  };
  render();
  const unsub = progress.subscribe(render);
  return { el: root, destroy: unsub };
}

// ---------- Practice setup ----------

const BOT_BG = { bunny: "#FFECEF", kitten: "#FFF0E0", fox: "#FFF2DC", owl: "#EBF3FF", dragon: "#E2F9F5" };
const levelLabel = (level) => "★".repeat(level) + "☆".repeat(5 - level);
/** Which kind of Go game this animal plays. */
const goModeLabel = (bot) => {
  const m = goModeFor(bot.level);
  return m.mode === "full" ? "Plays a full game" : m.target === 1 ? "Capture Go: first to capture 1 stone" : `Capture Go: first to capture ${m.target} stones`;
};

/** One choice in "What do you want to play?": the usual game, or a set-up position to practise. */
function positionCard({ emoji, title, blurb, wins, selected, onClick }) {
  return h("button", {
    class: `pos-card${selected ? " selected" : ""}`, type: "button", role: "radio", "aria-checked": String(selected), onclick: onClick,
  },
  h("span", { class: "pos-emoji", "aria-hidden": "true" }, emoji),
  h("span", { class: "pos-text" }, h("span", { class: "pos-title" }, title), h("span", { class: "pos-blurb" }, blurb)),
  wins > 0 ? h("span", { class: "pos-done", title: `You won ${wins} ${wins === 1 ? "time" : "times"}` }, "✅") : null);
}

export function practiceSetupScreen(ctx, { game }) {
  const { progress, navigate, back } = ctx;
  const root = h("div", { class: "screen" });
  let botId = "bunny";
  let color = "first";
  let positionId = null; // chess only: null is the usual game from the opening
  let size = 7; // Go only: the board is 5 x 5, 7 x 7 or 9 x 9
  const render = () => {
    const bot = botById(botId);
    const botCards = BOTS.map((b) => {
      const wins = progress.winsAgainst(game, b);
      return h("button", {
        class: `bot-card${b.id === botId ? " selected" : ""}`, type: "button", role: "radio", "aria-checked": String(b.id === botId),
        onclick: () => { botId = b.id; render(); },
      },
      h("div", { class: "bot-circle", style: { background: BOT_BG[b.id] } }, animalAvatar(b)),
      h("div", { class: "bot-name" }, b.displayName),
      h("div", { class: "bot-level" }, levelLabel(b.level)),
      h("div", { class: "bot-blurb" }, b.blurb),
      game === "go" ? h("div", { class: "bot-mode" }, goModeLabel(b)) : null,
      wins > 0 ? h("div", { class: "bot-wins" }, `🏆 You won ${wins} ${wins === 1 ? "time" : "times"}!`) : null);
    });
    const chips = ["first", "second", "random"].map((choice) => {
      const label = game === "go" ? (choice === "first" ? "Black" : choice === "second" ? "White" : "Surprise me")
        : choice === "first" ? (game === "chess" ? "White" : "Red") : choice === "second" ? "Black" : "Surprise me";
      const icon = choice === "random"
        ? h("span", { class: "chip-emoji" }, "🎲")
        : game === "go"
          ? stoneIcon(choice === "first" ? 1 : 2, "icon chip-icon")
        : game === "chess"
          ? pieceIcon(choice === "first" ? KING : -KING, "icon chip-icon")
          : checkerIcon(choice === "first" ? Checker.RED : Checker.BLACK, "icon chip-icon");
      return h("button", {
        class: `chip${choice === color ? " selected" : ""}`, type: "button", role: "radio", "aria-checked": String(choice === color),
        onclick: () => { color = choice; render(); },
      }, icon, h("span", null, label));
    });

    // Chess can also start from a practice position. Those always have you playing White, so the colour choice goes away.
    const positions = game !== "chess" ? [] : [
      sectionLabel("What do you want to play?"),
      h("div", { class: "grid positions" },
        positionCard({ emoji: "♟️", title: "A normal game", blurb: "Start from the usual opening", wins: 0, selected: positionId === null, onClick: () => { positionId = null; render(); } })),
      PRACTICE_GROUPS.map((group) => [
        h("div", { class: "pos-group" }, h("span", { "aria-hidden": "true" }, group.emoji), h("span", null, group.title)),
        h("div", { class: "grid positions" }, group.items.map((it) => positionCard({
          emoji: it.emoji, title: it.title, blurb: it.blurb, wins: progress.positionWins(it.id), selected: positionId === it.id,
          onClick: () => { positionId = it.id; render(); },
        }))),
      ]),
    ];
    const sizeChips = [[5, "Tiny 5×5"], [7, "Small 7×7"], [9, "Big 9×9"]].map(([n, label]) => h("button", {
      class: `chip${n === size ? " selected" : ""}`, type: "button", role: "radio", "aria-checked": String(n === size),
      onclick: () => { size = n; render(); },
    }, h("span", null, label)));
    const positionPicked = game === "chess" && positionId !== null;
    root.replaceChildren(
      topBar(`${GAMES[game].title} Practice`, back),
      h("div", { class: "scroll pad" },
        sectionLabel("Choose your opponent"),
        h("div", { class: "grid bots" }, botCards),
        positions,
        positionPicked ? h("p", { class: "fine pos-note" }, "In a practice position you always play White and move first.") : [
          sectionLabel(game === "chess" ? "Choose your pieces" : game === "go" ? "Choose your stones" : "Choose your checkers"),
          h("div", { class: "chips" }, chips),
        ],
        game === "go" ? [sectionLabel("Choose the board"), h("div", { class: "chips" }, sizeChips)] : null,
        kidButton({
          text: `Play ${bot.displayName.split(" ")[0]}!`, emoji: game === "chess" ? "♟️" : game === "go" ? "⚫" : "🔴", color: "green", wide: true,
          onClick: () => navigate({
            name: "match", game, botId: bot.id, positionId: positionPicked ? positionId : null, goSetup: game === "go" ? { size } : null,
            playerFirst: positionPicked || color === "first" ? true : color === "second" ? false : Math.random() < 0.5,
          }),
        })));
  };
  render();
  return { el: root, destroy() {} };
}

// ---------- Go with a friend: pick the board and the game ----------

/** The two choices a Go game needs when there is no animal to decide: the board, and Capture Go or a full game. */
export function goFriendSetupScreen(ctx) {
  const { navigate, back } = ctx;
  const root = h("div", { class: "screen" });
  let size = 7;
  let mode = "full";
  const chip = (label, selected, onClick) => h("button", {
    class: `chip${selected ? " selected" : ""}`, type: "button", role: "radio", "aria-checked": String(selected), onclick: onClick,
  }, h("span", null, label));
  const render = () => {
    root.replaceChildren(
      topBar("Go with a Friend", back),
      h("div", { class: "scroll pad narrow-col" },
        h("p", { class: "fine pos-note" }, "Two players, one screen. Black goes first, then you take turns."),
        sectionLabel("Choose the board"),
        h("div", { class: "chips" }, [[5, "Tiny 5×5"], [7, "Small 7×7"], [9, "Big 9×9"]].map(([n, label]) => chip(label, size === n, () => { size = n; render(); }))),
        sectionLabel("How to play"),
        h("div", { class: "chips" },
          chip("Capture Go", mode === "capture", () => { mode = "capture"; render(); }),
          chip("Full game", mode === "full", () => { mode = "full"; render(); })),
        h("p", { class: "fine pos-note" }, mode === "capture"
          ? "The first to capture 3 stones wins. Easy to learn!"
          : "Surround space and capture stones. Pass when nothing is left, and the points are counted."),
        kidButton({
          text: "Start playing!", emoji: "⚫", color: "green", wide: true,
          onClick: () => navigate({ name: "match", game: "go", botId: null, playerFirst: true, goSetup: { size, mode, target: 3 } }),
        })));
  };
  render();
  return { el: root, destroy() {} };
}

// ---------- Settings ----------

function toggleRow(emoji, title, subtitle, checked, onChange) {
  return h("button", { class: "toggle-row", type: "button", role: "switch", "aria-checked": String(checked), onclick: () => onChange(!checked) },
    h("span", { class: "toggle-emoji" }, emoji),
    h("span", { class: "toggle-text" }, h("span", { class: "toggle-title" }, title), h("span", { class: "toggle-sub" }, subtitle)),
    h("span", { class: `switch${checked ? " on" : ""}` }, h("span", { class: "knob" })));
}

function themeChoice(theme, selected, onClick) {
  const squares = [];
  for (let r = 0; r < 4; r++) for (let f = 0; f < 4; f++) squares.push(h("span", { style: { background: (r + f) % 2 === 0 ? theme.light : theme.dark } }));
  return h("button", { class: `theme-choice${selected ? " selected" : ""}`, type: "button", role: "radio", "aria-checked": String(selected), onclick: onClick },
    h("div", { class: "theme-preview" }, squares), h("span", null, theme.label));
}

export function settingsScreen(ctx) {
  const { progress, back } = ctx;
  const root = h("div", { class: "screen" });
  const render = () => {
    root.replaceChildren(
      topBar("Settings", back),
      h("div", { class: "scroll pad narrow-col" },
        sectionLabel("Helpers"),
        card(h("div", { class: "toggles" },
          toggleRow("🔊", "Sounds", "Clicks, dings and happy tunes", progress.soundOn, (v) => { progress.soundOn = v; }),
          toggleRow("🗣️", "Read lessons aloud", "Sir Hops says each instruction out loud", progress.readAloud, (v) => { progress.readAloud = v; }),
          toggleRow("🟢", "Show possible moves", "Dots show where a piece can go", progress.showLegalMoves, (v) => { progress.showLegalMoves = v; }),
          toggleRow("🧑‍🏫", "Coach tips", "Warnings about risky moves, plus helpful tips", progress.coachTips, (v) => { progress.coachTips = v; }),
          toggleRow("🚨", "Danger alerts", "Red circles on your pieces that can be captured", progress.dangerAlerts, (v) => { progress.dangerAlerts = v; }),
          toggleRow("🔤", "Board letters and numbers", "Show a-h and 1-8 around the board", progress.showCoordinates, (v) => { progress.showCoordinates = v; }))),
        sectionLabel("Board colors"),
        h("div", { class: "themes" }, THEMES.map((t) => themeChoice(t, t.id === progress.boardTheme, () => { progress.boardTheme = t.id; }))),
        sectionLabel("For grown-ups"),
        card(h("div", { class: "grownups" },
          h("p", null, `Progress is saved in this browser: ${progress.allStars()} stars and ${progress.allWins()} practice wins. It never leaves this device.`),
          kidButton({
            text: "Reset progress", emoji: "🗑️", color: "red", small: true,
            onClick: () => confirmDialog({
              title: "Reset all progress?", message: "This clears every lesson star and practice win. It can't be undone.",
              confirmText: "Reset", onConfirm: () => progress.resetProgress(),
            }),
          }))),
        h("p", { class: "fine" }, h("a", { href: "../" }, "Download the Android app"))));
  };
  render();
  const unsub = progress.subscribe(render);
  return { el: root, destroy: unsub };
}
