// The Go board for lessons: a wooden board with a grid, stones on the crossings, and a tap on a crossing places a stone.
// Everything is SVG on an 800 x 800 box. Port of ui/board/GoBoard.kt.
import { h, fromMarkup } from "./dom.js";
import { stoneUse, STAR_POINTS } from "./art.js";
import { BLACK, WHITE } from "../go/go.js";

const BOX = 800;
const WOOD_EDGE = "#AA7730";
const LINE = "#523512";
const HINT = "#00B894";
const DANGER = "#FF4D4D";
const MARK = "#00B894";
const KO = "#E54848";

// Delicate flowing Kaya-wood grain lines & warm timber bands across the 800 x 800 goban.
const WOOD_GRAIN = [
  // Broad subtle plank tone variations
  `<path d="M0,78 Q260,64 520,82 T800,72 L800,136 Q540,148 270,128 T0,140 Z" fill="rgba(148,92,24,0.055)"/>`,
  `<path d="M0,256 Q290,270 550,248 T800,262 L800,322 Q520,308 250,330 T0,316 Z" fill="rgba(255,246,216,0.11)"/>`,
  `<path d="M0,454 Q240,440 500,462 T800,448 L800,520 Q530,534 260,510 T0,524 Z" fill="rgba(148,92,24,0.05)"/>`,
  `<path d="M0,644 Q280,658 560,636 T800,650 L800,716 Q540,702 250,724 T0,710 Z" fill="rgba(255,246,216,0.09)"/>`,
  // Fine flowing wood grain fibers
  `<path d="M0,46 Q210,36 420,48 T800,42" fill="none" stroke="rgba(138,84,22,0.09)" stroke-width="2.6"/>`,
  `<path d="M0,108 Q250,120 490,104 T800,114" fill="none" stroke="rgba(138,84,22,0.08)" stroke-width="2.0"/>`,
  `<path d="M0,174 Q230,162 470,176 T800,168" fill="none" stroke="rgba(255,246,214,0.18)" stroke-width="2.4"/>`,
  `<path d="M0,224 Q270,236 520,218 T800,228" fill="none" stroke="rgba(138,84,22,0.09)" stroke-width="2.2"/>`,
  `<path d="M0,294 Q200,282 430,298 T800,288" fill="none" stroke="rgba(138,84,22,0.075)" stroke-width="1.8"/>`,
  `<path d="M0,358 Q260,372 510,352 T800,364" fill="none" stroke="rgba(138,84,22,0.095)" stroke-width="2.5"/>`,
  `<path d="M0,418 Q220,406 460,422 T800,412" fill="none" stroke="rgba(255,246,214,0.16)" stroke-width="2.2"/>`,
  `<path d="M0,486 Q280,498 540,480 T800,492" fill="none" stroke="rgba(138,84,22,0.085)" stroke-width="2.0"/>`,
  `<path d="M0,552 Q210,540 440,558 T800,546" fill="none" stroke="rgba(138,84,22,0.09)" stroke-width="2.4"/>`,
  `<path d="M0,612 Q250,624 500,606 T800,618" fill="none" stroke="rgba(255,246,214,0.15)" stroke-width="2.0"/>`,
  `<path d="M0,680 Q230,668 470,684 T800,674" fill="none" stroke="rgba(138,84,22,0.085)" stroke-width="2.2"/>`,
  `<path d="M0,746 Q270,758 530,740 T800,752" fill="none" stroke="rgba(138,84,22,0.095)" stroke-width="2.6"/>`,
].join("");

/** The dots printed on a Go board, for small boards: the corners and the middle. */
export function starPoints(size) {
  if (size < 5) return [];
  if (size === 5) return [[2, 2]];
  const edge = size >= 13 ? 3 : 2;
  const far = size - 1 - edge;
  const mid = (size - 1) / 2;
  const out = [[edge, edge], [far, edge], [edge, far], [far, far]];
  if (Number.isInteger(mid)) out.push([mid, mid]);
  return out;
}

export class GoBoard {
  /** handlers: { onPoint(index) }. */
  constructor(handlers) {
    this.handlers = handlers;
    this.props = null;
    this.svg = fromMarkup(`<svg class="board-svg" viewBox="0 0 ${BOX} ${BOX}" role="img" aria-label="Go board" style="touch-action:manipulation"></svg>`);
    this.el = h("div", { class: "board" }, this.svg);
    this.svg.addEventListener("click", (e) => this.#click(e));
  }

  /**
   * props: { position, interactive, decor } where decor has lastMove, stars, marks, hint, wrongPoint and dots, and, for a
   * counted game, dead (a set of stones that couldn't live, drawn faded) and owner (who owns each point, drawn as little squares).
   */
  update(props) {
    this.props = props;
    this.#render();
  }

  #click(e) {
    const p = this.props;
    if (!p || !p.interactive) return;
    const r = this.svg.getBoundingClientRect();
    const size = p.position.size;
    const col = Math.floor(((e.clientX - r.left) / r.width) * size);
    const row = Math.floor(((e.clientY - r.top) / r.height) * size);
    if (col < 0 || row < 0 || col >= size || row >= size) return;
    this.handlers.onPoint(row * size + col);
  }

  #render() {
    const { position, decor = {} } = this.props;
    const size = position.size;
    const cell = BOX / size;
    const c = (i) => [(position.x(i) + 0.5) * cell, (position.y(i) + 0.5) * cell];
    const radius = cell * 0.46;
    let s =
      `<defs>` +
        `<linearGradient id="go-wood" x1="0" y1="0" x2="1" y2="1">` +
          `<stop offset="0" stop-color="#F6D896"/><stop offset="0.48" stop-color="#E9BE6E"/><stop offset="1" stop-color="#D49E48"/>` +
        `</linearGradient>` +
        `<linearGradient id="go-mark-grad" x1="0" y1="0" x2="0" y2="1">` +
          `<stop offset="0" stop-color="#22D3A8"/><stop offset="1" stop-color="#009E7E"/>` +
        `</linearGradient>` +
      `</defs>` +
      `<rect width="${BOX}" height="${BOX}" fill="url(#go-wood)"/>` +
      WOOD_GRAIN +
      // Soft beveled wooden frame (sunlit top/left inner highlight, shaded bottom/right bevel, rich outer edge)
      `<polyline points="10,${BOX - 10} 10,10 ${BOX - 10},10" fill="none" stroke="rgba(255,248,224,0.55)" stroke-width="5" stroke-linecap="square"/>` +
      `<polyline points="10,${BOX - 10} ${BOX - 10},${BOX - 10} ${BOX - 10},10" fill="none" stroke="rgba(116,68,14,0.34)" stroke-width="5" stroke-linecap="square"/>` +
      `<rect x="4" y="4" width="${BOX - 8}" height="${BOX - 8}" fill="none" stroke="${WOOD_EDGE}" stroke-width="8"/>`;

    // The grid: lines run from the first crossing to the last, with a slightly bolder outer border like a real goban.
    const first = cell / 2, last = BOX - cell / 2;
    const baseWidth = size > 9 ? 2.2 : 3.2;
    const edgeWidth = baseWidth * 1.45;
    for (let i = 0; i < size; i++) {
      const at = (i + 0.5) * cell;
      const sw = (i === 0 || i === size - 1) ? edgeWidth : baseWidth;
      s += `<line x1="${first}" y1="${at}" x2="${last}" y2="${at}" stroke="${LINE}" stroke-width="${sw}" stroke-linecap="square"/>`;
      s += `<line x1="${at}" y1="${first}" x2="${at}" y2="${last}" stroke="${LINE}" stroke-width="${sw}" stroke-linecap="square"/>`;
    }
    for (const [x, y] of starPoints(size)) {
      const sx = (x + 0.5) * cell, sy = (y + 0.5) * cell;
      const sr = Math.max(5.5, cell * 0.08);
      s += `<circle cx="${sx}" cy="${sy + 1}" r="${sr + 1.2}" fill="rgba(255,244,212,0.35)"/>`;
      s += `<circle cx="${sx}" cy="${sy}" r="${sr}" fill="${LINE}"/>`;
    }

    // Points the lesson wants to point out (like liberties during an intro).
    for (const i of decor.dots ?? []) {
      const [cx, cy] = c(i);
      const r = cell * 0.165;
      s += `<g class="hint-pulse">` +
        `<circle cx="${cx}" cy="${cy + r * 0.18}" r="${r * 1.05}" fill="rgba(0,0,0,0.18)"/>` +
        `<circle cx="${cx}" cy="${cy}" r="${r}" fill="#00C49A" stroke="#FFFFFF" stroke-width="${Math.max(2.5, cell * 0.04)}"/>` +
        `<circle cx="${cx - r * 0.25}" cy="${cy - r * 0.25}" r="${r * 0.26}" fill="rgba(255,255,255,0.65)"/>` +
      `</g>`;
    }
    // The ko rule: the point nobody may play right now.
    if (position.ko >= 0) {
      const [cx, cy] = c(position.ko);
      const half = cell * 0.21;
      s += `<rect x="${cx - half}" y="${cy - half}" width="${half * 2}" height="${half * 2}" rx="${cell * 0.05}" fill="rgba(229,72,72,0.16)" stroke="${KO}" stroke-width="5" stroke-dasharray="9 6"/>`;
    }
    for (const i of decor.stars ?? []) {
      const [cx, cy] = c(i);
      s += `<g transform="translate(${cx} ${cy})"><g class="star-pulse">` +
        `<polygon points="${STAR_POINTS}" transform="translate(0 ${cell * 0.04}) scale(${cell * 0.34})" fill="rgba(68,36,4,0.22)"/>` +
        `<polygon points="${STAR_POINTS}" transform="scale(${cell * 0.34})" fill="#FFC93C" stroke="#C97A00" stroke-width="0.111" stroke-linejoin="round"/>` +
      `</g></g>`;
    }

    // Stones.
    for (let i = 0; i < position.board.length; i++) {
      const color = position.board[i];
      if (color !== BLACK && color !== WHITE) continue;
      const [cx, cy] = c(i);
      const faded = decor.dead?.has(i) ? ` opacity="0.4"` : "";
      s += `<g transform="translate(${cx} ${cy}) scale(${radius / 45})"${faded}>${stoneUse(color)}</g>`;
    }
    // After a counted game: a small square on every point that belongs to one side (empty points and dead stones).
    if (decor.owner) {
      const half = cell * 0.11;
      for (let i = 0; i < position.board.length; i++) {
        const side = decor.owner[i];
        if ((side !== BLACK && side !== WHITE) || (position.board[i] && !decor.dead?.has(i))) continue;
        const [cx, cy] = c(i);
        const black = side === BLACK;
        s += `<rect x="${cx - half}" y="${cy - half}" width="${half * 2}" height="${half * 2}" rx="${half * 0.25}" fill="${black ? "#2A2640" : "#FFFFFF"}" stroke="${black ? "#FFFFFF" : "#2A2640"}" stroke-width="${Math.max(2.5, cell * 0.03)}"/>`;
      }
    }
    // The last stone placed gets a crisp high-contrast ring.
    if (decor.lastMove !== null && decor.lastMove !== undefined && position.board[decor.lastMove]) {
      const [cx, cy] = c(decor.lastMove);
      const onBlack = position.board[decor.lastMove] === BLACK;
      const lr = cell * 0.175;
      s += `<circle cx="${cx}" cy="${cy + 1.5}" r="${lr}" fill="none" stroke="rgba(0,0,0,0.28)" stroke-width="${Math.max(4, cell * 0.055)}"/>`;
      s += `<circle cx="${cx}" cy="${cy}" r="${lr}" fill="none" stroke="${onBlack ? "#FFFDF8" : "#252134"}" stroke-width="${Math.max(4, cell * 0.052)}" stroke-opacity="0.92"/>`;
    }
    // Points the child has tapped: a sculpted emerald badge with a checkmark.
    for (const i of decor.marks ?? []) {
      const [cx, cy] = c(i);
      const r = cell * 0.21;
      s += `<circle cx="${cx}" cy="${cy + r * 0.2}" r="${r * 1.02}" fill="rgba(0,0,0,0.22)"/>`;
      s += `<circle cx="${cx}" cy="${cy}" r="${r}" fill="url(#go-mark-grad)" stroke="#FFFFFF" stroke-width="4"/>`;
      s += `<path d="M ${cx - cell * 0.09} ${cy} l ${cell * 0.06} ${cell * 0.07} l ${cell * 0.12} ${-cell * 0.14}" fill="none" stroke="#FFFFFF" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/>`;
    }
    if (decor.wrongPoint !== null && decor.wrongPoint !== undefined) {
      const [cx, cy] = c(decor.wrongPoint);
      s += `<circle cx="${cx}" cy="${cy}" r="${cell * 0.41}" fill="${DANGER}" fill-opacity="0.22" stroke="${DANGER}" stroke-width="5.5"/>`;
    }
    if (decor.hint !== null && decor.hint !== undefined) {
      const [cx, cy] = c(decor.hint);
      s += `<g class="hint-pulse">` +
        `<circle cx="${cx}" cy="${cy}" r="${cell * 0.42}" fill="${HINT}" fill-opacity="0.24" stroke="${HINT}" stroke-width="6.5"/>` +
        `<circle cx="${cx}" cy="${cy}" r="${cell * 0.45}" fill="none" stroke="rgba(255,255,255,0.6)" stroke-width="2"/>` +
      `</g>`;
    }
    this.svg.innerHTML = s;
  }

  destroy() {}
}
