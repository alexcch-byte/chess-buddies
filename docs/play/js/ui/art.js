// Vector art: chess pieces, checkers, the animal opponents and Sir Hops. Ported from the Android app's
// PieceArt.kt, CheckerArt.kt and CartoonCharacters.kt, which are all hand-drawn paths, so they carry over exactly.
import { fromMarkup } from "./dom.js";
import { PAWN, KNIGHT, BISHOP, ROOK, QUEEN, KING } from "../chess/position.js";
import { Checker } from "../checkers/checkers.js";

// ---------- Chess pieces (100 x 100 grid) ----------
// Sculpted, studio-lit Staunton pieces with cylindrical 3-point gradients,
// ambient occlusion shadows, carved bevels, gold royal accents, and an expressive Sir Hops.

const ellipsePath = (cx, cy, rx, ry) =>
  `M${cx - rx},${cy} a${rx},${ry} 0 1,0 ${2 * rx},0 a${rx},${ry} 0 1,0 ${-2 * rx},0 Z`;

function baseParts(hw) {
  const l = 50 - hw, r = 50 + hw;
  const uL = +(50 - hw * 0.86).toFixed(1), uR = +(50 + hw * 0.86).toFixed(1);
  const shL = +(50 + hw * 0.16).toFixed(1), shB = +(50 + hw * 0.24).toFixed(1);
  const hlR = +(50 - hw * 0.08).toFixed(1);
  const lower = `M${l},90 C${l},86 ${l + 3.5},83.5 ${l + 7},83.5 L${r - 7},83.5 C${r - 3.5},83.5 ${r},86 ${r},90 C${r},91.6 ${r - 2.5},92.2 ${r - 6},92.2 L${l + 6},92.2 C${l + 2.5},92.2 ${l},91.6 ${l},90 Z`;
  const upper = `M${uL + 3},77.5 L${uR - 3},77.5 C${uR},77.5 ${uR + 1.5},79.2 ${uR + 1.5},81.5 C${uR + 1.5},83 ${uR},83.8 ${uR - 2},83.8 L${uL + 2},83.8 C${uL},83.8 ${uL - 1.5},83 ${uL - 1.5},81.5 C${uL - 1.5},79.2 ${uL},77.5 ${uL + 3},77.5 Z`;
  return [
    ["ashadow", ellipsePath(50, 94.2, hw + 4.5, 4.4)],
    ["cshadow", ellipsePath(50, 93.0, hw + 1.0, 2.9)],
    ["fill", lower],
    ["shade", `M${shL},83.5 L${r - 7},83.5 C${r - 3.5},83.5 ${r},86 ${r},90 C${r},91.6 ${r - 2.5},92.2 ${r - 6},92.2 L${shB},92.2 C${shB - 0.5},88.5 ${shL + 0.8},85.5 ${shL},83.5 Z`],
    ["deep", `M${l + 3},90.0 Q50,91.4 ${r - 3},90.0 C${r - 3},91.4 ${r - 4.8},92.0 ${r - 6},92.0 L${l + 6},92.0 C${l + 4.8},92.0 ${l + 3},91.4 ${l + 3},90.0 Z`],
    ["deep", `M${uL},83.8 L${uR},83.8 L${uR + 1.2},86.0 Q50,86.8 ${uL - 1.2},86.0 Z`],
    ["rim", `M${l + 5.5},86.2 L${hlR},86.2`],
    ["line", lower],
    ["fill", upper],
    ["shade", `M${shL},77.5 L${uR - 3},77.5 C${uR},77.5 ${uR + 1.5},79.2 ${uR + 1.5},81.5 C${uR + 1.5},83 ${uR},83.8 ${uR - 2},83.8 L${shB - 1},83.8 Z`],
    ["rim", `M${uL + 3.5},79.8 L${hlR},79.8`],
    ["line", upper],
    ["inner", `M${uL + 2.5},83.8 L${uR - 2.5},83.8`],
  ];
}

const PAWN_STEM = "M30,78 C33,69 38.5,63 41,54.5 L59,54.5 C61.5,63 67,69 70,78 Z";
const PAWN_COLLAR = "M33.5,53.5 C33.5,50.5 37.5,49.5 50,49.5 C62.5,49.5 66.5,50.5 66.5,53.5 C66.5,56.2 62,57 50,57 C38,57 33.5,56.2 33.5,53.5 Z";
const PAWN_HEAD = ellipsePath(50, 37.5, 13.5, 13.5);

const ROOK_BODY = "M27.5,78 C30,71 31.5,58 32.5,40 L67.5,40 C68.5,58 70,71 72.5,78 Z";
const ROOK_CORNICE = "M24,33.5 L76,33.5 L74.5,38 C74,39.8 72,40.5 69.5,40.5 L30.5,40.5 C28,40.5 26,39.8 25.5,38 Z";
const ROOK_CROWN = "M22,33.5 L21.5,18.5 C21.5,17.3 22.4,16.8 23.6,16.8 L34,16.8 L34,24.5 L43.2,24.5 L43.2,16.8 L56.8,16.8 L56.8,24.5 L66,24.5 L66,16.8 L76.4,16.8 C77.6,16.8 78.5,17.3 78.5,18.5 L78,33.5 Z";
const ROOK_WINDOW = "M45.5,63 L45.5,53.5 C45.5,48.5 54.5,48.5 54.5,53.5 L54.5,63 Z";

const BISHOP_STEM = "M29.5,78 C33,68.5 38.5,63 41,55 L59,55 C61.5,63 67,68.5 70.5,78 Z";
const BISHOP_COLLAR = "M33,53.8 C33,50.8 38,49.8 50,49.8 C62,49.8 67,50.8 67,53.8 C67,56.4 62,57.2 50,57.2 C38,57.2 33,56.4 33,53.8 Z";
const BISHOP_MITRE = "M50,16.5 C57.2,20.5 62.8,25.5 65.8,31.2 L51.8,40.4 L54.2,43.0 L67.6,35.4 C68.6,40.8 67.2,45.6 63.8,48.8 C61,50.4 56,50.6 50,50.6 C44,50.6 39,50.4 36.2,48.8 C31.4,44.0 31.4,34.8 35.5,27.4 C39,21.4 44.5,18.4 50,16.5 Z";
const BISHOP_BAND = "M37.4,45.6 Q50,48.4 62.6,45.6 L61.6,49.4 Q50,51.6 38.4,49.4 Z";
const BISHOP_FINIAL = ellipsePath(50, 12.8, 4.4, 4.4);

const KNIGHT_BODY = "M27,78 C26.5,67 30,58.5 38.5,52.5 C32,56.5 23.5,57.5 18.5,52.5 C14.5,48.5 15.5,42.5 21,38.5 C25.5,35.2 29,30.5 32.5,23.5 C34.5,19.5 36.5,16.5 39,14.5 L39.5,8.5 C42.5,9.5 45.5,12 47,14.5 C49.5,11.5 52.5,9.5 55.5,8.5 L56.5,15.5 C66.5,18.5 74.5,27 76.5,38.5 C77.5,44 76,49 74.5,52 C76.5,57 75.5,63.5 73.5,68.5 C74,72.5 73.5,75.5 73,78 Z";

const QUEEN_STEM = "M27.5,78 C31,67.5 36.5,60 38,51.5 L62,51.5 C63.5,60 69,67.5 72.5,78 Z";
const QUEEN_COLLAR = "M30.5,50.4 C30.5,47.4 36,46.4 50,46.4 C64,46.4 69.5,47.4 69.5,50.4 C69.5,53.2 64,54.2 50,54.2 C36,54.2 30.5,53.2 30.5,50.4 Z";
const QUEEN_CROWN = "M31,46.8 L20,25.2 C25.5,29.2 30,33.2 34,36.2 C34.5,29.8 35.5,23.2 36.5,18.2 C40,24.2 42.5,29.2 45,33.2 C46.8,26.2 48.3,19.8 50,14.8 C51.7,19.8 53.2,26.2 55,33.2 C57.5,29.2 60,24.2 63.5,18.2 C64.5,23.2 65.5,29.8 66,36.2 C70,33.2 74.5,29.2 80,25.2 L69,46.8 Z";
const QUEEN_BAND = "M30.8,41.6 Q50,45.2 69.2,41.6 L68.2,46.0 Q50,49.4 31.8,46.0 Z";

const KING_STEM = "M26.5,78 C30.5,67 36,59.5 37.5,51 L62.5,51 C64,59.5 69.5,67 73.5,78 Z";
const KING_COLLAR = "M29.5,49.8 C29.5,46.6 35.5,45.6 50,45.6 C64.5,45.6 70.5,46.6 70.5,49.8 C70.5,52.8 64.5,53.8 50,53.8 C35.5,53.8 29.5,52.8 29.5,49.8 Z";
const KING_DOME = "M38.5,30.5 C39.5,21.2 60.5,21.2 61.5,30.5 Z";
const KING_CROWN = "M28.5,45.8 C21,38.5 20.5,27.0 29.5,23.5 C35.5,21.2 43.5,23.5 50,27.0 C56.5,23.5 64.5,21.2 70.5,23.5 C79.5,27.0 79,38.5 71.5,45.8 Z";
const KING_BAND = "M28.8,40.8 Q50,44.8 71.2,40.8 L70.0,45.4 Q50,49.0 30.0,45.4 Z";
const KING_CROSS = "M45.8,4.8 L54.2,4.8 L52.7,11.2 L59.8,10.2 L59.8,17.0 L52.7,16.0 L53.4,22.4 L46.6,22.4 L47.3,16.0 L40.2,17.0 L40.2,10.2 L47.3,11.2 Z";

const PIECE_PARTS = {
  [PAWN]: [
    ...baseParts(27.5),
    ["fill", PAWN_STEM],
    ["shade", "M54,55 L59,55 C61.5,63 67,69 70,78 L58,78 C56.5,69 55,62 54,55 Z"],
    ["deep", "M40.5,54.5 L59.5,54.5 L61.5,60.5 Q50,62.5 38.5,60.5 Z"],
    ["spec", "M33.5,76 C36,68 40.5,62.5 42.5,56.5 L45.5,56.5 C43.5,62.5 40,68.5 38,76 Z"],
    ["line", PAWN_STEM],
    ["fill", PAWN_COLLAR],
    ["shade", "M54,49.8 C62.5,50 66.5,51 66.5,53.5 C66.5,56 62,56.8 54,56.8 Z"],
    ["deep", "M39,50.2 Q50,52.2 61,50.2 L59.5,53.4 Q50,55.2 40.5,53.4 Z"],
    ["rim", "M37,52.2 Q43.5,51.2 49,51.5"],
    ["line", PAWN_COLLAR],
    ["orb", PAWN_HEAD],
    ["shade", "M58.8,27.6 C63.6,32.5 64,41 58.6,46.4 C53.2,51.4 44.2,51.8 39.2,47.4 C45.2,49.4 52,47.4 56.5,42.8 C60.5,38.4 61.2,32.4 58.8,27.6 Z"],
    ["spec", "M40.2,36.2 C39.4,32.0 42.2,27.6 47.0,26.8 C48.8,26.5 49.6,28.0 48.2,29.1 C45.0,30.6 43.2,33.2 42.4,36.4 C42.0,37.6 40.6,37.4 40.2,36.2 Z"],
    ["glint", ellipsePath(49.5, 28.2, 1.3, 1.1)],
    ["line", PAWN_HEAD],
  ],
  [ROOK]: [
    ...baseParts(30.5),
    ["fill", ROOK_BODY],
    ["shade", "M55,40 L67.5,40 C68.5,58 70,71 72.5,78 L58,78 C57,66 56,53 55,40 Z"],
    ["deep", "M32.3,40 L67.7,40 L68.1,46.2 L31.9,46.2 Z"],
    ["spec", "M32,76 C33.5,67 34.5,56 35.5,43 L40,43 C39.5,56 38.5,67 37.5,76 Z"],
    ["inner", "M33.5,54.5 L40.5,54.5"],
    ["inner", "M59.5,65.5 L66.5,65.5"],
    ["accent", ROOK_WINDOW],
    ["inner", ROOK_WINDOW],
    ["rim", "M45,64.8 L55,64.8"],
    ["line", ROOK_BODY],
    ["fill", ROOK_CORNICE],
    ["shade", "M56,33.5 L76,33.5 L74.5,38 C74,39.8 72,40.5 69.5,40.5 L57,40.5 Z"],
    ["rim", "M27,36.2 L47,36.2"],
    ["line", ROOK_CORNICE],
    ["fill", ROOK_CROWN],
    ["shade", "M66,16.8 L76.4,16.8 C77.6,16.8 78.5,17.3 78.5,18.5 L78,33.5 L60,33.5 L60,24.5 L66,24.5 Z"],
    ["shade", "M51.5,16.8 L56.8,16.8 L56.8,24.5 L51.5,24.5 Z"],
    ["deep", "M34,24.5 L43.2,24.5 L43.2,27.5 L34,27.5 Z"],
    ["deep", "M56.8,24.5 L66,24.5 L66,27.5 L56.8,27.5 Z"],
    ["rim", "M24.2,19.4 L31.5,19.4"],
    ["rim", "M45.5,19.4 L53,19.4"],
    ["rim", "M24.5,21.5 L24.5,31"],
    ["line", ROOK_CROWN],
    ["inner", "M24,33.5 L76,33.5"],
  ],
  [BISHOP]: [
    ...baseParts(29.5),
    ["fill", BISHOP_STEM],
    ["shade", "M54.5,55 L59,55 C61.5,63 67,68.5 70.5,78 L58,78 C56.5,69 55.5,62 54.5,55 Z"],
    ["deep", "M40.5,55 L59.5,55 L61.5,61 Q50,63 38.5,61 Z"],
    ["spec", "M33,76 C36,68.5 40.5,63 42.8,56.5 L45.8,56.5 C43.8,63 39.8,69 37.5,76 Z"],
    ["line", BISHOP_STEM],
    ["fill", BISHOP_COLLAR],
    ["shade", "M54,50.0 C62,50.2 67,51.2 67,53.8 C67,56.2 62,57.0 54,57.0 Z"],
    ["rim", "M36.5,52.0 Q43,51.2 49,51.4"],
    ["line", BISHOP_COLLAR],
    ["inner", "M37,54.2 Q50,55.8 63,54.2"],
    ["fill", BISHOP_MITRE],
    ["shade", "M52,18 C58,22 62.6,26.6 65.4,31.2 L51.8,40.4 L54.2,43.0 L67.3,35.6 C68.2,40.8 66.8,45.6 63.6,48.6 C60.8,50.2 56,50.6 53,50.6 C58,46.5 60.4,42.5 59.4,38.8 L51.0,42.8 L49.0,39.8 L59,31.8 C58,26.4 55.5,21.8 52,18 Z"],
    ["spec", "M37.4,43.8 C34.5,38.4 35.5,30.6 39.5,25.2 C42,21.8 45.5,19.8 47.5,19.4 C44,23.2 41,27.8 39.8,33.6 C38.8,38.4 39.5,42.4 40.5,44.8 C39.5,45.2 38.1,44.8 37.4,43.8 Z"],
    ["line", BISHOP_MITRE],
    ["gold", BISHOP_BAND],
    ["glint", ellipsePath(50, 48.6, 1.4, 1.1)],
    ["fill", BISHOP_FINIAL],
    ["shade", "M52.3,9.2 C54.8,10.8 55.0,14.6 52.3,16.4 C50.4,17.4 48.0,17.2 46.8,16.0 C49.4,16.2 51.8,14.6 52.6,12.4 C53.0,11.0 52.8,9.8 52.3,9.2 Z"],
    ["glint", ellipsePath(48.3, 11.4, 1.35, 1.15)],
    ["line", BISHOP_FINIAL],
  ],
  [KNIGHT]: [
    ...baseParts(30.5),
    ["fill", KNIGHT_BODY],
    // Sculpted layered mane shadow mass along arched back
    ["shade", "M55.5,15.5 C66.5,18.5 74.5,27 76.5,38.5 C77.5,44 76,49 74.5,52 C76.5,57 75.5,63.5 73.5,68.5 C74,72.5 73.5,75.5 73,78 L64.5,78 C64,69 66,60 66.5,48 C67,34 63,23 54.5,16.5 Z"],
    // Under-jaw & throat occlusion shadow
    ["deep", "M38.5,52.5 C34.8,56.5 34.2,62 36.2,68 C31.8,64.8 29.8,59.5 32.8,54.8 Z"],
    // Soft cheek/snout underside shade
    ["shade", "M18.5,52.5 C23.5,57.5 32,56.5 38.5,52.5 C34,53.5 25.5,53.5 20.5,49.5 Z"],
    // Proud chest & muzzle highlights
    ["spec", "M30.5,75.5 C30,67 33,60 39,55 L41.5,56.5 C36.5,61.5 34,67.5 34.5,75.5 Z"],
    ["spec", "M21.5,42.5 C25.5,38.8 29,34 32,27.5 L34.2,29 C31.2,35.5 27.8,40.2 23.2,43.8 Z"],
    ["rim", "M71.2,31.5 C73.6,38.5 73.2,45.5 71.5,50.5"],
    ["rim", "M71,56.5 C72,61.5 70.8,66.5 69.5,71.5"],
    ["line", KNIGHT_BODY],
    // Mane parting & flowing hair locks
    ["inner", "M54.5,16.5 C63.5,23 67.5,34 67,48 C66.5,60 64.5,69 65,77.5"],
    ["inner", "M61.5,25.5 C67,29.5 70,35.5 70.5,43.5"],
    ["inner", "M66.8,45.5 C70.5,50.5 71,57.5 69.5,65.5"],
    // Ear crease & cheek contour
    ["inner", "M42,12.5 L44.5,16.5"],
    ["inner", "M39.5,51.5 C36.5,46.5 38,40.5 43,38.5"],
    // Friendly expressive eye with rim & dual catchlights (reads clearly on both White & Black!)
    ["inner", "M32.8,24.0 Q36.5,22.0 40.4,24.0"],
    ["eye", ellipsePath(36.5, 29.5, 3.7, 4.4)],
    ["glint", ellipsePath(35.2, 27.8, 1.6, 1.7)],
    ["glint", ellipsePath(37.8, 31.4, 0.85, 0.85)],
    // Cute nostril & warm smile
    ["accent", ellipsePath(21.2, 45.2, 1.8, 1.3)],
    ["inner", "M20.5,50.5 Q25,53.2 29.5,50.2"],
  ],
  [QUEEN]: [
    ...baseParts(32.5),
    ["fill", QUEEN_STEM],
    ["shade", "M55,51.5 L62,51.5 C63.5,60 69,67.5 72.5,78 L59.5,78 C58,68.5 56.5,60 55,51.5 Z"],
    ["deep", "M37.5,51.5 L62.5,51.5 L64,57.8 Q50,60.2 36,57.8 Z"],
    ["spec", "M31.5,76 C34.5,67 38.5,60.5 40.5,53.8 L44,53.8 C42,60.8 38.5,67.5 36,76 Z"],
    ["inner", "M50,56.5 L50,75.5"],
    ["inner", "M41.5,58 C40,64.2 38.5,70 37.5,75.5"],
    ["inner", "M58.5,58 C60,64.2 61.5,70 62.5,75.5"],
    ["line", QUEEN_STEM],
    ["fill", QUEEN_COLLAR],
    ["shade", "M54,46.6 C64,46.8 69.5,47.8 69.5,50.4 C69.5,53.0 64,54.0 54,54.0 Z"],
    ["rim", "M34.5,48.8 Q42,48.0 49,48.2"],
    ["line", QUEEN_COLLAR],
    ["fill", QUEEN_CROWN],
    ["shade", "M54,33.2 C57.5,29.2 60,24.2 63.5,18.2 C64.5,23.2 65.5,29.8 66,36.2 C70,33.2 74.5,29.2 80,25.2 L69,46.8 L53,46.8 Z"],
    ["spec", "M24.5,29.2 C27.5,33.2 30.5,37.8 33.5,42.6 L36.5,42.6 C34,37.6 31.5,33.6 28,30.6 Z"],
    ["inner", "M50,19.2 L50,42.0"],
    ["inner", "M37.5,23.2 L41.5,42.0"],
    ["inner", "M62.5,23.2 L58.5,42.0"],
    ["line", QUEEN_CROWN],
    ["gold", QUEEN_BAND],
    ["glint", ellipsePath(50, 45.2, 1.6, 1.25)],
    ["glint", ellipsePath(39.2, 44.2, 1.2, 0.95)],
    ["glint", ellipsePath(60.8, 44.2, 1.2, 0.95)],
    // 5 Luminous Shaded Crown Pearls
    ...[
      [19.8, 24.6, 3.8],
      [36.5, 17.5, 4.0],
      [50, 13.8, 4.4],
      [63.5, 17.5, 4.0],
      [80.2, 24.6, 3.8],
    ].flatMap(([cx, cy, r]) => [
      ["fill", ellipsePath(cx, cy, r, r)],
      ["shade", `M${(cx + r * 0.45).toFixed(1)},${(cy - r * 0.7).toFixed(1)} A${r},${r} 0 0,1 ${(cx - r * 0.55).toFixed(1)},${(cy + r * 0.72).toFixed(1)} C${(cx + r * 0.15).toFixed(1)},${(cy + r * 0.65).toFixed(1)} ${(cx + r * 0.65).toFixed(1)},${(cy + r * 0.1).toFixed(1)} ${(cx + r * 0.45).toFixed(1)},${(cy - r * 0.7).toFixed(1)} Z`],
      ["glint", ellipsePath(cx - r * 0.30, cy - r * 0.30, r * 0.32, r * 0.28)],
      ["line", ellipsePath(cx, cy, r, r)],
    ]),
  ],
  [KING]: [
    ...baseParts(33.5),
    ["fill", KING_STEM],
    ["shade", "M55,51 L62.5,51 C64,59.5 69.5,67 73.5,78 L59.5,78 C58,68 56.5,59 55,51 Z"],
    ["deep", "M37,51 L63,51 L64.5,57.5 Q50,60 35.5,57.5 Z"],
    ["spec", "M30.5,76 C33.5,67 38,60 40.2,53.5 L43.8,53.5 C41.8,60.5 38,67.5 35.5,76 Z"],
    ["inner", "M50,56 L50,75.5"],
    ["line", KING_STEM],
    ["fill", KING_COLLAR],
    ["shade", "M54,45.8 C64.5,46.0 70.5,47.0 70.5,49.8 C70.5,52.6 64.5,53.6 54,53.6 Z"],
    ["rim", "M33.5,48.1 Q42,47.3 49,47.6"],
    ["line", KING_COLLAR],
    // Central imperial dome behind side arches
    ["fill", KING_DOME],
    ["shade", "M50,22.0 C56.5,22.0 60.5,25.0 61.5,30.5 L50,30.5 Z"],
    ["line", KING_DOME],
    // Billowing imperial crown lobes
    ["fill", KING_CROWN],
    ["shade", "M52,26.5 C57.5,23.0 65,21.5 70.5,23.5 C79.5,27.0 79,38.5 71.5,45.8 L52,45.8 Z"],
    ["spec", "M27.5,39.0 C24.5,34.5 25,28.4 30.5,26.2 C34,25.0 37.5,25.6 39,26.6 C34.5,27.4 31,29.4 29.8,33.4 C29,36.4 29.5,38.8 30.5,40.8 C29.5,41.1 28.2,40.4 27.5,39.0 Z"],
    ["line", KING_CROWN],
    ["inner", "M50,23.5 L50,41.8"],
    ["inner", "M35.5,25.5 C31.5,30.5 32,36.8 35,41.8"],
    ["inner", "M64.5,25.5 C68.5,30.5 68,36.8 65,41.8"],
    ["gold", KING_BAND],
    ["glint", ellipsePath(50, 44.6, 1.7, 1.3)],
    ["glint", ellipsePath(38, 43.6, 1.2, 1.0)],
    ["glint", ellipsePath(62, 43.6, 1.2, 1.0)],
    // Flared Cross Pattée
    ["fill", KING_CROSS],
    ["shade", "M50,4.8 L54.2,4.8 L52.7,11.2 L59.8,10.2 L59.8,17.0 L52.7,16.0 L53.4,22.4 L50,22.4 Z"],
    ["line-thin", KING_CROSS],
    ["gold", ellipsePath(50, 13.6, 2.8, 2.8)],
    ["glint", ellipsePath(49.0, 12.6, 0.95, 0.95)],
  ],
};

const PALETTE = {
  w: {
    fill: "url(#grad-w)",
    orb: "url(#orb-w)",
    line: "#2D2335",
    inner: "#7A6A7D",
    shade: "rgba(138,110,82,0.22)",
    deep: "rgba(86,62,44,0.30)",
    spec: "rgba(255,255,255,0.86)",
    rim: "rgba(255,255,255,0.88)",
    accent: "#3A2E44",
    eyeStroke: "#2D2335",
    goldStroke: "#6B4200",
  },
  b: {
    fill: "url(#grad-b)",
    orb: "url(#orb-b)",
    line: "#100D19",
    inner: "rgba(166,158,208,0.58)",
    shade: "rgba(10,8,18,0.40)",
    deep: "rgba(6,4,12,0.52)",
    spec: "rgba(198,191,232,0.34)",
    rim: "rgba(206,199,238,0.58)",
    accent: "#0D0B14",
    eyeStroke: "rgba(196,188,232,0.65)",
    goldStroke: "#181422",
  },
};

function pieceGroup(type, side) {
  const c = PALETTE[side];
  const parts = PIECE_PARTS[type].map(([kind, d]) => {
    switch (kind) {
      case "ashadow": return `<path d="${d}" fill="rgba(0,0,0,0.13)"/>`;
      case "cshadow": return `<path d="${d}" fill="rgba(0,0,0,0.26)"/>`;
      case "fill": return `<path d="${d}" fill="${c.fill}"/>`;
      case "orb": return `<path d="${d}" fill="${c.orb}"/>`;
      case "shade": return `<path d="${d}" fill="${c.shade}"/>`;
      case "deep": return `<path d="${d}" fill="${c.deep}"/>`;
      case "spec": return `<path d="${d}" fill="${c.spec}"/>`;
      case "accent": return `<path d="${d}" fill="${c.accent}"/>`;
      case "eye": return `<path d="${d}" fill="${c.accent}" stroke="${c.eyeStroke}" stroke-width="1.2"/>`;
      case "glint": return `<path d="${d}" fill="#FFFFFF"/>`;
      case "gold": return `<path d="${d}" fill="url(#grad-gold)" stroke="${c.goldStroke}" stroke-width="1.8" stroke-linejoin="round" stroke-linecap="round"/>`;
      case "line": return `<path d="${d}" fill="none" stroke="${c.line}" stroke-width="2.75" stroke-linejoin="round" stroke-linecap="round"/>`;
      case "line-thin": return `<path d="${d}" fill="none" stroke="${c.line}" stroke-width="2.3" stroke-linejoin="round" stroke-linecap="round"/>`;
      case "inner": return `<path d="${d}" fill="none" stroke="${c.inner}" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"/>`;
      case "rim": return `<path d="${d}" fill="none" stroke="${c.rim}" stroke-width="2.0" stroke-linecap="round"/>`;
      default: return "";
    }
  });
  return `<g id="p${type}${side}">${parts.join("")}</g>`;
}

// ---------- Checkers (radius 40, centred on 0,0) ----------

function checkerGroup(id, variant, king) {
  const r = 40;
  const red = variant === "r";
  const topY = -r * 0.055;
  const edgeY = r * 0.07;
  const dark = red ? "#6D120C" : "#0D0B14";
  const grooveDark = red ? "rgba(92,14,9,0.58)" : "rgba(6,5,12,0.68)";
  const grooveLight = red ? "rgba(255,168,156,0.45)" : "rgba(182,175,214,0.34)";
  const specColor = red ? "rgba(255,222,216,0.68)" : "rgba(218,212,246,0.45)";

  // Sculpted royal crown for King checkers
  let crown = "";
  if (king) {
    const s = r * 0.56;
    const cy = topY + r * 0.03;
    const crownPath = (dy) =>
      `M${(-0.62 * s).toFixed(2)},${(cy + 0.36 * s + dy).toFixed(2)} ` +
      `C${(-0.66 * s).toFixed(2)},${(cy + 0.05 * s + dy).toFixed(2)} ${(-0.74 * s).toFixed(2)},${(cy - 0.16 * s + dy).toFixed(2)} ${(-0.76 * s).toFixed(2)},${(cy - 0.34 * s + dy).toFixed(2)} ` +
      `C${(-0.56 * s).toFixed(2)},${(cy - 0.14 * s + dy).toFixed(2)} ${(-0.42 * s).toFixed(2)},${(cy - 0.02 * s + dy).toFixed(2)} ${(-0.30 * s).toFixed(2)},${(cy - 0.04 * s + dy).toFixed(2)} ` +
      `C${(-0.20 * s).toFixed(2)},${(cy - 0.22 * s + dy).toFixed(2)} ${(-0.10 * s).toFixed(2)},${(cy - 0.40 * s + dy).toFixed(2)} 0,${(cy - 0.56 * s + dy).toFixed(2)} ` +
      `C${(0.10 * s).toFixed(2)},${(cy - 0.40 * s + dy).toFixed(2)} ${(0.20 * s).toFixed(2)},${(cy - 0.22 * s + dy).toFixed(2)} ${(0.30 * s).toFixed(2)},${(cy - 0.04 * s + dy).toFixed(2)} ` +
      `C${(0.42 * s).toFixed(2)},${(cy - 0.02 * s + dy).toFixed(2)} ${(0.56 * s).toFixed(2)},${(cy - 0.14 * s + dy).toFixed(2)} ${(0.76 * s).toFixed(2)},${(cy - 0.34 * s + dy).toFixed(2)} ` +
      `C${(0.74 * s).toFixed(2)},${(cy - 0.16 * s + dy).toFixed(2)} ${(0.66 * s).toFixed(2)},${(cy + 0.05 * s + dy).toFixed(2)} ${(0.62 * s).toFixed(2)},${(cy + 0.36 * s + dy).toFixed(2)} ` +
      `Q0,${(cy + 0.50 * s + dy).toFixed(2)} ${(-0.62 * s).toFixed(2)},${(cy + 0.36 * s + dy).toFixed(2)} Z`;
    const bandY = cy + 0.25 * s;
    const jewelColor = red ? "#FFF5CC" : "#FF5A5F";
    const tips = [[-0.76, -0.35], [0, -0.57], [0.76, -0.35]];
    crown =
      `<path d="${crownPath(s * 0.11)}" fill="rgba(0,0,0,0.34)"/>` +
      `<path d="${crownPath(0)}" fill="url(#grad-gold)" stroke="#754700" stroke-width="${(0.10 * s).toFixed(2)}" stroke-linejoin="round" stroke-linecap="round"/>` +
      `<path d="M${(-0.56 * s).toFixed(2)},${bandY.toFixed(2)} Q0,${(bandY + 0.14 * s).toFixed(2)} ${(0.56 * s).toFixed(2)},${bandY.toFixed(2)}" fill="none" stroke="#9E6200" stroke-width="${(0.07 * s).toFixed(2)}" stroke-linecap="round"/>` +
      `<circle cx="0" cy="${(cy + 0.14 * s).toFixed(2)}" r="${(0.095 * s).toFixed(2)}" fill="${jewelColor}" stroke="#754700" stroke-width="${(0.04 * s).toFixed(2)}"/>` +
      `<circle cx="${(-0.34 * s).toFixed(2)}" cy="${(cy + 0.16 * s).toFixed(2)}" r="${(0.075 * s).toFixed(2)}" fill="${jewelColor}" stroke="#754700" stroke-width="${(0.035 * s).toFixed(2)}"/>` +
      `<circle cx="${(0.34 * s).toFixed(2)}" cy="${(cy + 0.16 * s).toFixed(2)}" r="${(0.075 * s).toFixed(2)}" fill="${jewelColor}" stroke="#754700" stroke-width="${(0.035 * s).toFixed(2)}"/>` +
      tips.map(([tx, ty]) => {
        const cx = tx * s, py = cy + ty * s;
        return `<circle cx="${cx.toFixed(2)}" cy="${py.toFixed(2)}" r="${(s * 0.13).toFixed(2)}" fill="url(#grad-gold)" stroke="#754700" stroke-width="${(s * 0.055).toFixed(2)}"/>` +
          `<circle cx="${(cx - s * 0.038).toFixed(2)}" cy="${(py - s * 0.038).toFixed(2)}" r="${(s * 0.046).toFixed(2)}" fill="#FFFFFF"/>`;
      }).join("");
  }

  // Curved glossy specular arc along upper-left bevel
  const specArc = `M${(-r * 0.66).toFixed(2)},${(topY - r * 0.36).toFixed(2)} A${(r * 0.75).toFixed(2)},${(r * 0.75).toFixed(2)} 0 0,1 ${(r * 0.12).toFixed(2)},${(topY - r * 0.74).toFixed(2)}`;
  const innerSpecArc = `M${(-r * 0.44).toFixed(2)},${(topY - r * 0.24).toFixed(2)} A${(r * 0.50).toFixed(2)},${(r * 0.50).toFixed(2)} 0 0,1 ${(r * 0.12).toFixed(2)},${(topY - r * 0.48).toFixed(2)}`;

  return `<g id="${id}">` +
    // Grounding drop shadow
    `<ellipse cx="0" cy="${(r * 0.17).toFixed(2)}" rx="${(r * 1.04).toFixed(2)}" ry="${(r * 0.96).toFixed(2)}" fill="rgba(0,0,0,0.16)"/>` +
    `<ellipse cx="0" cy="${(r * 0.10).toFixed(2)}" rx="${(r * 0.99).toFixed(2)}" ry="${(r * 0.94).toFixed(2)}" fill="rgba(0,0,0,0.28)"/>` +
    // 3D physical thickness cylinder edge
    `<circle cx="0" cy="${edgeY.toFixed(2)}" r="${(r * 0.96).toFixed(2)}" fill="url(#ck-side-${variant})" stroke="${dark}" stroke-width="2.2"/>` +
    // Top beveled rim & main face
    `<circle cx="0" cy="${topY.toFixed(2)}" r="${(r * 0.95).toFixed(2)}" fill="url(#ck-rim-${variant})" stroke="${dark}" stroke-width="2.0"/>` +
    `<circle cx="0" cy="${topY.toFixed(2)}" r="${(r * 0.85).toFixed(2)}" fill="url(#ck-face-${variant})"/>` +
    // Sculpted concentric tournament ridges (paired dark groove + bright catchlight)
    `<circle cx="0" cy="${(topY + r * 0.02).toFixed(2)}" r="${(r * 0.70).toFixed(2)}" fill="none" stroke="${grooveLight}" stroke-width="${(r * 0.055).toFixed(2)}"/>` +
    `<circle cx="0" cy="${topY.toFixed(2)}" r="${(r * 0.70).toFixed(2)}" fill="none" stroke="${grooveDark}" stroke-width="${(r * 0.065).toFixed(2)}"/>` +
    // Recessed inner medallion
    `<circle cx="0" cy="${(topY + r * 0.02).toFixed(2)}" r="${(r * 0.54).toFixed(2)}" fill="none" stroke="${grooveLight}" stroke-width="${(r * 0.045).toFixed(2)}"/>` +
    `<circle cx="0" cy="${topY.toFixed(2)}" r="${(r * 0.53).toFixed(2)}" fill="url(#ck-inner-${variant})" stroke="${grooveDark}" stroke-width="${(r * 0.05).toFixed(2)}"/>` +
    `<circle cx="0" cy="${topY.toFixed(2)}" r="${(r * 0.40).toFixed(2)}" fill="none" stroke="${grooveDark}" stroke-opacity="0.55" stroke-width="${(r * 0.035).toFixed(2)}"/>` +
    // Crisp curved lacquer specular highlights
    `<path d="${specArc}" fill="none" stroke="${specColor}" stroke-width="${(r * 0.085).toFixed(2)}" stroke-linecap="round"/>` +
    `<path d="${innerSpecArc}" fill="none" stroke="${specColor}" stroke-opacity="${king ? "0.35" : "0.55"}" stroke-width="${(r * 0.055).toFixed(2)}" stroke-linecap="round"/>` +
    crown + `</g>`;
}

const CHECKER_IDS = { [Checker.RED]: "ckr", [Checker.RED_KING]: "ckrk", [Checker.BLACK]: "ckb", [Checker.BLACK_KING]: "ckbk" };
export const checkerId = (piece) => CHECKER_IDS[piece];

// ---------- Characters (100 x 100) ----------

const P = (d, fill, stroke, sw = 2.8) =>
  `<path d="${d}" fill="${fill}"${stroke ? ` stroke="${stroke}" stroke-width="${sw}" stroke-linejoin="round" stroke-linecap="round"` : ""}/>`;
// Filled ellipse (EF) and its outline (ES) are separate elements, matching how the app fills then strokes.
const EF = (x, y, w, h, fill, op = 1) => `<ellipse cx="${x + w / 2}" cy="${y + h / 2}" rx="${w / 2}" ry="${h / 2}" fill="${fill}"${op !== 1 ? ` fill-opacity="${op}"` : ""}/>`;
const ES = (x, y, w, h, stroke, sw) => `<ellipse cx="${x + w / 2}" cy="${y + h / 2}" rx="${w / 2}" ry="${h / 2}" fill="none" stroke="${stroke}" stroke-width="${sw}"/>`;
const C = (cx, cy, r, fill) => `<circle cx="${cx}" cy="${cy}" r="${r}" fill="${fill}"/>`;
const CS = (cx, cy, r, stroke, sw) => `<circle cx="${cx}" cy="${cy}" r="${r}" fill="none" stroke="${stroke}" stroke-width="${sw}"/>`;
const L = (x1, y1, x2, y2, color, sw) => `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="${color}" stroke-width="${sw}" stroke-linecap="round"/>`;
const Q = (x1, y1, cx, cy, x2, y2, color, sw) => `<path d="M${x1},${y1} Q${cx},${cy} ${x2},${y2}" fill="none" stroke="${color}" stroke-width="${sw}" stroke-linecap="round"/>`;

const CHARACTERS = {
  bunny() {
    const dark = "#3A2D32";
    return [
      P("M34,42 C26,26 22,6 34,4 C44,2 45,22 41,42 Z", "#FFF9F5", dark),
      P("M33,38 C29,26 26,11 34,9 C41,8 41,23 38,38 Z", "#FFBCCB"),
      P("M64,42 C72,26 76,6 64,4 C54,2 53,22 57,42 Z", "#FFF9F5", dark),
      P("M65,38 C69,26 72,11 64,9 C57,8 57,23 60,38 Z", "#FFBCCB"),
      EF(14, 32, 72, 60, "#FFF9F5"), ES(14, 32, 72, 60, dark, 2.8),
      EF(21, 62, 14, 10, "#FFB4C4", 0.65), EF(65, 62, 14, 10, "#FFB4C4", 0.65),
      EF(31.5, 49, 11, 14, dark), C(35, 53, 2.8, "#fff"), C(39, 58, 1.4, "#fff"),
      EF(57.5, 49, 11, 14, dark), C(61, 53, 2.8, "#fff"), C(65, 58, 1.4, "#fff"),
      P("M50,65 L46,61 L54,61 Z", "#FF7B9B"),
      Q(46, 65, 41, 72, 36, 69, dark, 2.2), Q(54, 65, 59, 72, 64, 69, dark, 2.2),
      `<rect x="47" y="66" width="6" height="5" rx="1.5" fill="#fff" stroke="${dark}" stroke-width="1.8"/>`,
      L(50, 66, 50, 71, dark, 1.4),
      P("M50,91 L40,84 L40,98 Z", "#58C6FF", dark, 2), P("M50,91 L60,84 L60,98 Z", "#58C6FF", dark, 2),
      C(50, 91, 3.5, "#FFDD44"), CS(50, 91, 3.5, dark, 1.8),
    ].join("");
  },
  kitten() {
    const dark = "#38241C", ginger = "#FFA54A", stripe = "#D96E14";
    return [
      P("M20,48 L26,16 L46,38 Z", ginger, dark), P("M26,42 L30,22 L42,36 Z", "#FFB7B2"),
      P("M80,48 L74,16 L54,38 Z", ginger, dark), P("M74,42 L70,22 L58,36 Z", "#FFB7B2"),
      EF(15, 32, 70, 56, ginger), ES(15, 32, 70, 56, dark, 2.8),
      L(50, 33, 50, 43, stripe, 2.8), L(43, 36, 45, 44, stripe, 2.4), L(57, 36, 55, 44, stripe, 2.4),
      EF(33, 55, 34, 26, "#FFF7EE"),
      EF(19.5, 60.5, 13, 9, "#FF7B9B", 0.5), EF(67.5, 60.5, 13, 9, "#FF7B9B", 0.5),
      EF(29.5, 46.5, 13, 15, "#2ECC71"), ES(29.5, 46.5, 13, 15, dark, 2), EF(31.5, 47.5, 9, 13, "#1B4D3E"), C(34, 51, 2.8, "#fff"), C(38, 56, 1.3, "#fff"),
      EF(57.5, 46.5, 13, 15, "#2ECC71"), ES(57.5, 46.5, 13, 15, dark, 2), EF(59.5, 47.5, 9, 13, "#1B4D3E"), C(62, 51, 2.8, "#fff"), C(66, 56, 1.3, "#fff"),
      P("M50,65 L46,61 L54,61 Z", "#FF758F"),
      Q(46, 65, 42, 72, 38, 70, dark, 2.2), Q(54, 65, 58, 72, 62, 70, dark, 2.2),
      L(27, 62, 11, 59, dark, 1.8), L(27, 66, 10, 67, dark, 1.8), L(73, 62, 89, 59, dark, 1.8), L(73, 66, 90, 67, dark, 1.8),
      Q(33, 84, 50, 92, 67, 84, "#FF4757", 4.5),
      C(50, 89, 4.5, "#FFD32A"), CS(50, 89, 4.5, "#B38F00", 1.5),
    ].join("");
  },
  fox() {
    const dark = "#261C14", orange = "#E65100";
    return [
      P("M16,42 L22,8 L48,32 Z", orange, dark), P("M20,15 L22,8 L28,12 Z", dark),
      P("M84,42 L78,8 L52,32 Z", orange, dark), P("M80,15 L78,8 L72,12 Z", dark),
      P("M18,50 C14,70 34,84 50,86 C66,84 86,70 82,50 C80,36 20,36 18,50 Z", orange, dark),
      P("M18,50 C18,72 36,83 50,86 C38,76 26,64 24,50 Z", "#fff"), P("M82,50 C82,72 64,83 50,86 C62,76 74,64 76,50 Z", "#fff"),
      EF(28.5, 43.5, 11, 13, "#FFB300"), ES(28.5, 43.5, 11, 13, dark, 2), EF(30.5, 44.5, 7, 11, dark), C(32, 48, 2.2, "#fff"), C(36, 52, 1.1, "#fff"),
      Q(60, 52, 66, 44, 72, 52, dark, 2.8),
      EF(45.5, 70.5, 9, 7, dark),
      Q(46, 78, 50, 82, 54, 78, dark, 2.2),
      L(22, 64, 10, 63, dark, 1.8), L(78, 64, 90, 63, dark, 1.8),
    ].join("");
  },
  owl() {
    const dark = "#3E2723";
    return [
      P("M26,38 L20,16 L38,28 Z", "#8D6E63", dark, 2.4), P("M74,38 L80,16 L62,28 Z", "#8D6E63", dark, 2.4),
      EF(15, 28, 70, 60, "#A1887F"), ES(15, 28, 70, 60, dark, 2.8),
      C(35, 56, 17, "#D7CCC8"), C(65, 56, 17, "#D7CCC8"),
      C(35, 56, 14, "#fff"), CS(35, 56, 14, "#FFB300", 3), C(65, 56, 14, "#fff"), CS(65, 56, 14, "#FFB300", 3),
      L(48, 56, 52, 56, "#FFB300", 3.5),
      C(35, 56, 8.5, "#FFC107"), C(35, 56, 5.5, "#212121"), C(33, 53, 2.5, "#fff"),
      C(65, 56, 8.5, "#FFC107"), C(65, 56, 5.5, "#212121"), C(63, 53, 2.5, "#fff"),
      P("M50,56 L46,65 L54,65 Z", "#FF9800", "#E65100", 1.6),
      P("M50,14 L74,22 L50,30 L26,22 Z", "#1A237E", "#0D47A1", 1.8),
      C(50, 22, 2.2, "#FFD54F"),
      Q(50, 22, 62, 24, 66, 34, "#FFD54F", 1.8), C(66, 34, 1.8, "#FFD54F"),
    ].join("");
  },
  dragon() {
    const dark = "#0077B6", ink = "#264653";
    return [
      P("M50,10 L44,22 L56,22 Z", "#FF7043", ink, 2), P("M62,15 L57,26 L69,26 Z", "#FF7043", ink, 2),
      P("M28,34 C18,24 16,12 24,10 C28,14 31,24 33,35 Z", "#FFCA28", ink, 2.2), P("M72,34 C82,24 84,12 76,10 C72,14 69,24 67,35 Z", "#FFCA28", ink, 2.2),
      EF(17, 30, 66, 56, "#48CAE4"), ES(17, 30, 66, 56, dark, 2.8),
      EF(28, 52, 44, 32, "#90E0EF"), ES(28, 52, 44, 32, dark, 2.2),
      EF(20, 59, 12, 8, "#FF85A1", 0.6), EF(68, 59, 12, 8, "#FF85A1", 0.6),
      EF(30.5, 43.5, 13, 15, "#7209B7"), C(35, 48, 3, "#fff"), C(39, 53, 1.3, "#fff"),
      EF(56.5, 43.5, 13, 15, "#7209B7"), C(61, 48, 3, "#fff"), C(65, 53, 1.3, "#fff"),
      EF(43, 63.5, 4, 5, dark), EF(53, 63.5, 4, 5, dark),
      Q(44, 74, 50, 78, 56, 74, dark, 2.4),
      P("M64,68 L66,64 L68,68 L72,70 L68,72 L66,76 L64,72 L60,70 Z", "#FFD166"),
    ].join("");
  },
};

const PARTY = [
  P("M44,2 L32,24 L56,20 Z", "#FF4757", "#28232F", 2.2),
  L(36, 17, 50, 15, "#FFD32A", 2.5), L(39, 10, 47, 9, "#58C6FF", 2.5),
  C(44, 2, 3.5, "#FFD32A"), CS(44, 2, 3.5, "#28232F", 1.8),
  P("M18,24 L20,20 L22,24 L26,26 L22,28 L20,32 L18,28 L14,26 Z", "#FFD700"),
  P("M78,36 L80,32 L82,36 L86,38 L82,40 L80,44 L78,40 L74,38 Z", "#FFD700"),
].join("");

// ---------- Public API ----------

let installed = false;
/** Adds the shared gradients and symbols once; every icon then references them with <use>. */
export function installDefs() {
  if (installed) return;
  installed = true;
  const pieces = [PAWN, KNIGHT, BISHOP, ROOK, QUEEN, KING].flatMap((t) => [pieceGroup(t, "w"), pieceGroup(t, "b")]).join("");
  const checkers = [
    checkerGroup("ckr", "r", false),
    checkerGroup("ckrk", "r", true),
    checkerGroup("ckb", "b", false),
    checkerGroup("ckbk", "b", true),
  ].join("");
  const grads =
    // Chess pieces: 3-point cylindrical studio lighting (key left, warm/cool core shadow right, soft bounce rim)
    `<linearGradient id="grad-w" gradientUnits="userSpaceOnUse" x1="16" y1="16" x2="84" y2="42">` +
      `<stop offset="0" stop-color="#FFFDF8"/><stop offset="0.24" stop-color="#FFFFFF"/>` +
      `<stop offset="0.56" stop-color="#FAF0DD"/><stop offset="0.84" stop-color="#DECBB0"/><stop offset="1" stop-color="#EADBC4"/>` +
    `</linearGradient>` +
    `<linearGradient id="grad-b" gradientUnits="userSpaceOnUse" x1="16" y1="16" x2="84" y2="42">` +
      `<stop offset="0" stop-color="#6B6485"/><stop offset="0.24" stop-color="#564F6E"/>` +
      `<stop offset="0.56" stop-color="#332E45"/><stop offset="0.85" stop-color="#1A1727"/><stop offset="1" stop-color="#332E49"/>` +
    `</linearGradient>` +
    // Spherical pawn head radial gradients
    `<radialGradient id="orb-w" gradientUnits="userSpaceOnUse" cx="44" cy="31.5" r="20">` +
      `<stop offset="0" stop-color="#FFFFFF"/><stop offset="0.45" stop-color="#FFF7E8"/><stop offset="0.82" stop-color="#E5D3B8"/><stop offset="1" stop-color="#D4BE9E"/>` +
    `</radialGradient>` +
    `<radialGradient id="orb-b" gradientUnits="userSpaceOnUse" cx="44" cy="31.5" r="20">` +
      `<stop offset="0" stop-color="#766E94"/><stop offset="0.42" stop-color="#48425E"/><stop offset="0.80" stop-color="#252134"/><stop offset="1" stop-color="#171422"/>` +
    `</radialGradient>` +
    // Royal metallic gold gradient (objectBoundingBox works on both chess crowns & checker crowns)
    `<linearGradient id="grad-gold" x1="0" y1="0" x2="1" y2="1">` +
      `<stop offset="0" stop-color="#FFF4B5"/><stop offset="0.45" stop-color="#FFCA38"/><stop offset="1" stop-color="#CE8000"/>` +
    `</linearGradient>` +
    // Red checker 3D lacquer gradients (r=40 space)
    `<linearGradient id="ck-side-r" gradientUnits="userSpaceOnUse" x1="-40" y1="0" x2="40" y2="0">` +
      `<stop offset="0" stop-color="#7D140D"/><stop offset="0.35" stop-color="#B8261B"/><stop offset="0.7" stop-color="#961B12"/><stop offset="1" stop-color="#68100A"/>` +
    `</linearGradient>` +
    `<linearGradient id="ck-rim-r" gradientUnits="userSpaceOnUse" x1="-30" y1="-36" x2="30" y2="34">` +
      `<stop offset="0" stop-color="#FF9183"/><stop offset="0.48" stop-color="#DE3B2E"/><stop offset="1" stop-color="#8A1911"/>` +
    `</linearGradient>` +
    `<radialGradient id="ck-face-r" gradientUnits="userSpaceOnUse" cx="-12" cy="-16" r="54">` +
      `<stop offset="0" stop-color="#FA695B"/><stop offset="0.48" stop-color="#E33E30"/><stop offset="1" stop-color="#A81F15"/>` +
    `</radialGradient>` +
    `<linearGradient id="ck-inner-r" gradientUnits="userSpaceOnUse" x1="-22" y1="-24" x2="22" y2="22">` +
      `<stop offset="0" stop-color="#B62218"/><stop offset="0.55" stop-color="#D93629"/><stop offset="1" stop-color="#F25A4B"/>` +
    `</linearGradient>` +
    // Black checker 3D lacquer gradients (r=40 space)
    `<linearGradient id="ck-side-b" gradientUnits="userSpaceOnUse" x1="-40" y1="0" x2="40" y2="0">` +
      `<stop offset="0" stop-color="#12101A"/><stop offset="0.35" stop-color="#353147"/><stop offset="0.7" stop-color="#1E1B2B"/><stop offset="1" stop-color="#0E0C15"/>` +
    `</linearGradient>` +
    `<linearGradient id="ck-rim-b" gradientUnits="userSpaceOnUse" x1="-30" y1="-36" x2="30" y2="34">` +
      `<stop offset="0" stop-color="#847DA1"/><stop offset="0.48" stop-color="#3C3750"/><stop offset="1" stop-color="#171422"/>` +
    `</linearGradient>` +
    `<radialGradient id="ck-face-b" gradientUnits="userSpaceOnUse" cx="-12" cy="-16" r="54">` +
      `<stop offset="0" stop-color="#5E5875"/><stop offset="0.48" stop-color="#363248"/><stop offset="1" stop-color="#1A1726"/>` +
    `</radialGradient>` +
    `<linearGradient id="ck-inner-b" gradientUnits="userSpaceOnUse" x1="-22" y1="-24" x2="22" y2="22">` +
      `<stop offset="0" stop-color="#1B1828"/><stop offset="0.55" stop-color="#2F2B40"/><stop offset="1" stop-color="#4B4662"/>` +
    `</linearGradient>`;
  // Go stones: sculpted Nachi-guro slate & Hamaguri clamshell stones on a radius-45 grid centred on 0,0.
  const goSpecCrescent =
    "M-28.5,-9.5 C-26.2,-22.0 -16.2,-30.4 -4.0,-31.2 C-1.4,-31.3 -0.6,-28.2 -3.2,-26.8 C-12.4,-24.0 -19.2,-17.8 -22.8,-9.0 C-24.0,-6.4 -28.8,-6.8 -28.5,-9.5 Z";
  const goStones =
    `<radialGradient id="go-grad-b" gradientUnits="userSpaceOnUse" cx="-15" cy="-17" r="66">` +
      `<stop offset="0" stop-color="#767094"/><stop offset="0.24" stop-color="#47425E"/>` +
      `<stop offset="0.58" stop-color="#211E30"/><stop offset="0.86" stop-color="#0D0B15"/><stop offset="1" stop-color="#232036"/>` +
    `</radialGradient>` +
    `<radialGradient id="go-grad-w" gradientUnits="userSpaceOnUse" cx="-15" cy="-17" r="68">` +
      `<stop offset="0" stop-color="#FFFFFF"/><stop offset="0.38" stop-color="#FFFDF8"/>` +
      `<stop offset="0.72" stop-color="#EFE6D8"/><stop offset="0.92" stop-color="#D2C5B0"/><stop offset="1" stop-color="#E0D3BC"/>` +
    `</radialGradient>` +
    `<g id="go-b">` +
      `<ellipse cx="4.5" cy="7.5" rx="45.5" ry="43.5" fill="rgba(42,22,4,0.16)"/>` +
      `<ellipse cx="2.0" cy="4.2" rx="44.2" ry="42.5" fill="rgba(22,11,2,0.34)"/>` +
      `<circle r="45" fill="url(#go-grad-b)" stroke="#090710" stroke-width="1.6"/>` +
      `<path d="M38.06,13.85 A40.5,40.5 0 0,1 8.42,39.61" fill="none" stroke="rgba(235,192,128,0.20)" stroke-width="3.4" stroke-linecap="round"/>` +
      `<path d="M-38.25,-17.83 A42.2,42.2 0 0,1 -1.47,-42.17" fill="none" stroke="rgba(205,198,240,0.26)" stroke-width="1.8" stroke-linecap="round"/>` +
      `<path d="${goSpecCrescent}" fill="rgba(255,255,255,0.32)"/>` +
      `<circle cx="-1.5" cy="-29.8" r="2.2" fill="rgba(255,255,255,0.45)"/>` +
    `</g>` +
    `<g id="go-w">` +
      `<ellipse cx="4.5" cy="7.5" rx="45.5" ry="43.5" fill="rgba(42,22,4,0.16)"/>` +
      `<ellipse cx="2.0" cy="4.2" rx="44.2" ry="42.5" fill="rgba(22,11,2,0.32)"/>` +
      `<circle r="45" fill="url(#go-grad-w)"/>` +
      // Delicate curved Japanese hamaguri clamshell pearl striations (edge-to-edge organic grain)
      `<path d="M-40,-8 Q-8,-22 25,-34" fill="none" stroke="rgba(164,146,120,0.09)" stroke-width="1.5" stroke-linecap="round"/>` +
      `<path d="M-42,6 Q-6,-10 35,-24" fill="none" stroke="rgba(164,146,120,0.11)" stroke-width="1.7" stroke-linecap="round"/>` +
      `<path d="M-37,19 Q-1,3 41,-12" fill="none" stroke="rgba(164,146,120,0.12)" stroke-width="1.8" stroke-linecap="round"/>` +
      `<path d="M-28,31 Q7,16 42,2" fill="none" stroke="rgba(164,146,120,0.11)" stroke-width="1.7" stroke-linecap="round"/>` +
      `<path d="M-14,40 Q17,28 38,16" fill="none" stroke="rgba(164,146,120,0.09)" stroke-width="1.5" stroke-linecap="round"/>` +
      `<path d="M-40,12 Q-4,-4 38,-18" fill="none" stroke="rgba(255,255,255,0.42)" stroke-width="1.5" stroke-linecap="round"/>` +
      `<path d="M-33,25 Q3,9 41,-5" fill="none" stroke="rgba(255,255,255,0.38)" stroke-width="1.5" stroke-linecap="round"/>` +
      `<path d="M38.52,12.52 A40.5,40.5 0 0,1 5.64,40.11" fill="none" stroke="rgba(232,186,108,0.26)" stroke-width="3.6" stroke-linecap="round"/>` +
      `<path d="${goSpecCrescent}" fill="rgba(255,255,255,0.88)"/>` +
      `<circle cx="-1.5" cy="-29.8" r="2.2" fill="#FFFFFF"/>` +
      `<circle r="45" fill="none" stroke="#9A8A74" stroke-width="1.8"/>` +
    `</g>`;
  const svg = fromMarkup(
    `<svg width="0" height="0" style="position:absolute" aria-hidden="true"><defs>${grads}${goStones}${pieces}${checkers}</defs></svg>`);
  document.body.prepend(svg);
}

/** The <use> markup for a chess piece (signed code) on the 100 x 100 grid. */
export const pieceUse = (piece, extra = "") => `<use href="#p${Math.abs(piece)}${piece > 0 ? "w" : "b"}" ${extra}/>`;
export const checkerUse = (piece, extra = "") => `<use href="#${CHECKER_IDS[piece]}" ${extra}/>`;

/** A single chess piece as a standalone picture. */
export function pieceIcon(piece, cls = "icon") {
  return fromMarkup(`<svg class="${cls}" viewBox="0 0 100 100" aria-hidden="true">${pieceUse(piece)}</svg>`);
}

/** A single checker as a picture (radius 44 of 100, like the app). */
export function checkerIcon(piece, cls = "icon") {
  return fromMarkup(`<svg class="${cls}" viewBox="-50 -50 100 100" aria-hidden="true">${checkerUse(piece, 'transform="scale(1.1)"')}</svg>`);
}

/** The <use> markup for a Go stone (1 Black, 2 White), centred on 0,0 with a radius of 45. */
export const stoneUse = (color, extra = "") => `<use href="#${color === 1 ? "go-b" : "go-w"}" ${extra}/>`;

/** A single Go stone as a picture. */
export function stoneIcon(color, cls = "icon") {
  return fromMarkup(`<svg class="${cls}" viewBox="-50 -50 100 100" aria-hidden="true">${stoneUse(color)}</svg>`);
}

/** Picture for a lesson card: a piece, a checker or a Go stone. */
export const lessonIcon = (lesson, cls) =>
  lesson.game === "checkers" ? checkerIcon(lesson.icon, cls) : lesson.game === "go" ? stoneIcon(lesson.icon, cls) : pieceIcon(lesson.icon, cls);

/** Cartoon avatar for an opponent. thinking / celebrating add a gentle bounce. */
export function animalAvatar(bot, { thinking = false, celebrating = false, cls = "avatar" } = {}) {
  const motion = celebrating ? " celebrating" : thinking ? " thinking" : "";
  return fromMarkup(`<svg class="${cls}${motion}" viewBox="0 0 100 100" aria-hidden="true">${CHARACTERS[bot.id]()}</svg>`);
}

/** Sir Hops, the knight coach. Wears a party hat when happy. */
export function sirHops({ happy = false, cls = "avatar" } = {}) {
  return fromMarkup(`<svg class="${cls}${happy ? " celebrating" : ""}" viewBox="0 0 100 100" aria-hidden="true">${pieceUse(KNIGHT)}${happy ? PARTY : ""}</svg>`);
}

/** A star, filled gold or empty grey. */
export function starShape(filled, cls = "star") {
  const pts = [];
  for (let i = 0; i < 10; i++) {
    const r = i % 2 === 0 ? 50 : 23.5;
    const a = -Math.PI / 2 + (i * Math.PI) / 5;
    pts.push(`${(50 + r * Math.cos(a)).toFixed(2)},${(50 + r * Math.sin(a)).toFixed(2)}`);
  }
  return fromMarkup(
    `<svg class="${cls}" viewBox="0 0 100 100" aria-hidden="true"><polygon points="${pts.join(" ")}" fill="${filled ? "#FFC93C" : "#E4E0EE"}" stroke="${filled ? "#E09A00" : "#CFCADC"}" stroke-width="7" stroke-linejoin="round"/></svg>`);
}

export const STAR_POINTS = (() => {
  const pts = [];
  for (let i = 0; i < 10; i++) {
    const r = i % 2 === 0 ? 1 : 0.45;
    const a = -Math.PI / 2 + (i * Math.PI) / 5;
    pts.push(`${(r * Math.cos(a)).toFixed(4)},${(r * Math.sin(a)).toFixed(4)}`);
  }
  return pts.join(" ");
})();
