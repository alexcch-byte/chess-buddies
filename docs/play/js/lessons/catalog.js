// The games the app teaches. Port of data/GameKind.kt.
import { CHESS_UNITS, CHESS_LESSONS } from "./chess-lessons.js";
import { CHECKERS_UNITS, CHECKERS_LESSONS } from "./checkers-lessons.js";
import { PUZZLE_UNITS, PUZZLE_SETS } from "./puzzles.js";
import { GO_UNITS, GO_LESSONS } from "./go-lessons.js";
import { GO_PUZZLE_UNITS, GO_PUZZLE_SETS } from "./go-puzzles.js";

export const GAMES = {
  chess: { id: "chess", title: "Chess", units: CHESS_UNITS, lessons: CHESS_LESSONS },
  checkers: { id: "checkers", title: "Checkers", units: CHECKERS_UNITS, lessons: CHECKERS_LESSONS },
  go: { id: "go", title: "Go", units: GO_UNITS, lessons: GO_LESSONS },
};

/** The chess puzzle ladder. Its sets run like lessons, but they live apart from the lesson list and its star count. */
export const PUZZLES = { id: "puzzles", title: "Chess Puzzles", units: PUZZLE_UNITS, lessons: PUZZLE_SETS };

/** The Go puzzle ladder, set up like the chess one. */
export const GO_PUZZLES = { id: "go-puzzles", title: "Go Puzzles", units: GO_PUZZLE_UNITS, lessons: GO_PUZZLE_SETS };

/** The puzzle ladder of a game: chess and Go have one. */
export const puzzlesFor = (game) => (game === "go" ? GO_PUZZLES : PUZZLES);

export const gameById = (id) => GAMES[id] ?? GAMES.chess;

export const lessonById = (id) =>
  CHESS_LESSONS.find((l) => l.id === id) ?? CHECKERS_LESSONS.find((l) => l.id === id) ?? GO_LESSONS.find((l) => l.id === id)
  ?? PUZZLE_SETS.find((l) => l.id === id) ?? GO_PUZZLE_SETS.find((l) => l.id === id) ?? null;

export function nextLessonAfter(game, id) {
  const list = id.startsWith("puz_") ? PUZZLES.lessons : id.startsWith("gp_") ? GO_PUZZLES.lessons : gameById(game).lessons;
  const i = list.findIndex((l) => l.id === id);
  return list[i + 1] ?? null;
}
