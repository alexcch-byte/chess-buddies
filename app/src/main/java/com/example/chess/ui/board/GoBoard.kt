package com.example.chess.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import com.example.chess.go.GoPosition
import com.example.chess.go.Stone
import com.example.chess.ui.board.GoArt.drawStone

/** What a Go lesson shows on the board besides the stones. */
data class GoDecor(
    val lastMove: Int? = null,
    /** Gold stars: points to place a stone on. */
    val stars: Set<Int> = emptySet(),
    /** Green badges on the points the child has tapped. */
    val marks: Set<Int> = emptySet(),
    val hint: Int? = null,
    val wrongPoint: Int? = null,
    /** Small green dots, for pointing things out (like liberties during an intro). */
    val dots: Set<Int> = emptySet(),
    /** After a counted game: stones that couldn't live, drawn faded. */
    val dead: Set<Int> = emptySet(),
    /** After a counted game: who owns each point (Stone.BLACK or Stone.WHITE), drawn as little squares on empty points and dead stones. */
    val owner: IntArray? = null,
)

private const val GOBAN_BOX = 800f
private val WoodGradient = Brush.linearGradient(
    0.00f to Color(0xFFF6D896),
    0.48f to Color(0xFFE9BE6E),
    1.00f to Color(0xFFD49E48),
    start = Offset.Zero,
    end = Offset(GOBAN_BOX, GOBAN_BOX),
)
private val WoodEdge = Color(0xFFAA7730)
private val WoodBevelLight = Color(0x8CFFF8E0)
private val WoodBevelDark = Color(0x5774440E)
private val GridLine = Color(0xFF523512)
private val HoshiHalo = Color(0x59FFF4D4)
private val KoColor = Color(0xFFE54848)
private val KoFill = Color(0x29E54848)
private val DotFill = Color(0xFF00C49A)
private val StarShadow = Color(0x38442404)

private object GobanWood {
    class Band(val path: Path, val color: Color)
    class Fiber(val path: Path, val color: Color, val stroke: Stroke)

    private fun parse(d: String): Path = PathParser().parsePathString(d).toPath()

    val bands: List<Band> by lazy {
        listOf(
            Band(parse("M0,78 Q260,64 520,82 T800,72 L800,136 Q540,148 270,128 T0,140 Z"), Color(0x0E945C18)),
            Band(parse("M0,256 Q290,270 550,248 T800,262 L800,322 Q520,308 250,330 T0,316 Z"), Color(0x1CFFF6D8)),
            Band(parse("M0,454 Q240,440 500,462 T800,448 L800,520 Q530,534 260,510 T0,524 Z"), Color(0x0D945C18)),
            Band(parse("M0,644 Q280,658 560,636 T800,650 L800,716 Q540,702 250,724 T0,710 Z"), Color(0x17FFF6D8)),
        )
    }

    val fibers: List<Fiber> by lazy {
        listOf(
            Fiber(parse("M0,46 Q210,36 420,48 T800,42"), Color(0x178A5416), Stroke(2.6f)),
            Fiber(parse("M0,108 Q250,120 490,104 T800,114"), Color(0x148A5416), Stroke(2.0f)),
            Fiber(parse("M0,174 Q230,162 470,176 T800,168"), Color(0x2EFFF6D6), Stroke(2.4f)),
            Fiber(parse("M0,224 Q270,236 520,218 T800,228"), Color(0x178A5416), Stroke(2.2f)),
            Fiber(parse("M0,294 Q200,282 430,298 T800,288"), Color(0x138A5416), Stroke(1.8f)),
            Fiber(parse("M0,358 Q260,372 510,352 T800,364"), Color(0x188A5416), Stroke(2.5f)),
            Fiber(parse("M0,418 Q220,406 460,422 T800,412"), Color(0x29FFF6D6), Stroke(2.2f)),
            Fiber(parse("M0,486 Q280,498 540,480 T800,492"), Color(0x168A5416), Stroke(2.0f)),
            Fiber(parse("M0,552 Q210,540 440,558 T800,546"), Color(0x178A5416), Stroke(2.4f)),
            Fiber(parse("M0,612 Q250,624 500,606 T800,618"), Color(0x26FFF6D6), Stroke(2.0f)),
            Fiber(parse("M0,680 Q230,668 470,684 T800,674"), Color(0x168A5416), Stroke(2.2f)),
            Fiber(parse("M0,746 Q270,758 530,740 T800,752"), Color(0x188A5416), Stroke(2.6f)),
        )
    }

    val topLeftBevel: Path by lazy {
        Path().apply {
            moveTo(10f, GOBAN_BOX - 10f)
            lineTo(10f, 10f)
            lineTo(GOBAN_BOX - 10f, 10f)
        }
    }

    val bottomRightBevel: Path by lazy {
        Path().apply {
            moveTo(10f, GOBAN_BOX - 10f)
            lineTo(GOBAN_BOX - 10f, GOBAN_BOX - 10f)
            lineTo(GOBAN_BOX - 10f, 10f)
        }
    }

    val bevelStroke = Stroke(width = 5f, cap = StrokeCap.Square)
    val frameStroke = Stroke(width = 8f)
}

/** The dots printed on a Go board, for small boards: the corners and the middle. */
internal fun goStarPoints(size: Int): List<Pair<Int, Int>> {
    if (size < 5) return emptyList()
    if (size == 5) return listOf(2 to 2)
    val edge = if (size >= 13) 3 else 2
    val far = size - 1 - edge
    val out = mutableListOf(edge to edge, far to edge, edge to far, far to far)
    if (size % 2 == 1) out.add(size / 2 to size / 2)
    return out
}

/** A Go board for lessons. Tap a crossing to place a stone (or mark it). */
@Composable
fun GoBoard(
    position: GoPosition,
    onPoint: (Int) -> Unit,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    decor: GoDecor = GoDecor(),
) {
    val pulse by rememberPulse()
    val currentInteractive by rememberUpdatedState(interactive)
    val currentOnPoint by rememberUpdatedState(onPoint)
    val currentSize by rememberUpdatedState(position.size)

    Canvas(
        modifier
            .boardFrame()
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (!currentInteractive) return@detectTapGestures
                    val n = currentSize
                    val cell = size.width / n.toFloat()
                    val col = (offset.x / cell).toInt()
                    val row = (offset.y / cell).toInt()
                    if (offset.x >= 0 && offset.y >= 0 && col in 0 until n && row in 0 until n) currentOnPoint(row * n + col)
                }
            }
    ) {
        val n = position.size
        val cell = size.width / n
        fun center(i: Int) = Offset((position.x(i) + 0.5f) * cell, (position.y(i) + 0.5f) * cell)
        val radius = cell * 0.46f

        // Kaya-wood goban surface, grain and beveled frame in normalized 800 x 800 space.
        withTransform({
            scale(size.width / GOBAN_BOX, size.height / GOBAN_BOX, pivot = Offset.Zero)
        }) {
            drawRect(WoodGradient, size = Size(GOBAN_BOX, GOBAN_BOX))
            for (b in GobanWood.bands) drawPath(b.path, b.color)
            for (f in GobanWood.fibers) drawPath(f.path, f.color, style = f.stroke)
            drawPath(GobanWood.topLeftBevel, WoodBevelLight, style = GobanWood.bevelStroke)
            drawPath(GobanWood.bottomRightBevel, WoodBevelDark, style = GobanWood.bevelStroke)
            drawRect(WoodEdge, topLeft = Offset(4f, 4f), size = Size(GOBAN_BOX - 8f, GOBAN_BOX - 8f), style = GobanWood.frameStroke)
        }

        // Crisp urushi grid with a slightly bolder traditional outer perimeter.
        val baseWidth = if (n > 9) size.width * 0.00275f else cell * 0.036f
        val edgeWidth = baseWidth * 1.45f
        for (i in 0 until n) {
            val at = (i + 0.5f) * cell
            val sw = if (i == 0 || i == n - 1) edgeWidth else baseWidth
            drawLine(GridLine, Offset(cell / 2, at), Offset(size.width - cell / 2, at), strokeWidth = sw, cap = StrokeCap.Square)
            drawLine(GridLine, Offset(at, cell / 2), Offset(at, size.height - cell / 2), strokeWidth = sw, cap = StrokeCap.Square)
        }
        for ((x, y) in goStarPoints(n)) {
            val c = Offset((x + 0.5f) * cell, (y + 0.5f) * cell)
            val sr = maxOf(cell * 0.08f, 3.2f)
            drawCircle(HoshiHalo, radius = sr + size.width * 0.0015f, center = c + Offset(0f, size.width * 0.0012f))
            drawCircle(GridLine, radius = sr, center = c)
        }

        // Luminous emerald liberty dots with crisp white border & gleam.
        for (i in decor.dots) {
            val c = center(i)
            val r = cell * 0.165f
            val dotAlpha = 0.65f + 0.35f * pulse
            drawCircle(Color(0x2E000000), r * 1.05f, c + Offset(0f, r * 0.18f), alpha = dotAlpha)
            drawCircle(DotFill, r, c, alpha = dotAlpha)
            drawCircle(Color.White, r, c, alpha = dotAlpha, style = Stroke(width = maxOf(2f, cell * 0.04f)))
            drawCircle(Color.White.copy(alpha = 0.65f), r * 0.26f, c - Offset(r * 0.25f, r * 0.25f), alpha = dotAlpha)
        }

        // The ko rule: the point nobody may play right now.
        if (position.ko >= 0) {
            val c = center(position.ko)
            val half = cell * 0.21f
            val corner = CornerRadius(cell * 0.05f, cell * 0.05f)
            drawRoundRect(KoFill, topLeft = c - Offset(half, half), size = Size(half * 2, half * 2), cornerRadius = corner)
            drawRoundRect(
                KoColor,
                topLeft = c - Offset(half, half),
                size = Size(half * 2, half * 2),
                cornerRadius = corner,
                style = Stroke(width = cell * 0.058f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(cell * 0.10f, cell * 0.07f))),
            )
        }

        // Gold lesson stars with subtle grounding shadow.
        for (i in decor.stars) {
            val c = center(i)
            val scale = 0.92f + 0.1f * pulse
            drawCircle(StarShadow, cell * 0.22f * scale, c + Offset(0f, cell * 0.05f))
            drawStarAt(c, cell * 0.34f, scale)
        }

        // Stones.
        for (i in 0 until position.pointCount) {
            val color = position[i]
            if (color == Stone.BLACK || color == Stone.WHITE) drawStone(color, center(i), radius, alpha = if (i in decor.dead) 0.4f else 1f)
        }
        // After a counted game: a small square on every point that belongs to one side.
        decor.owner?.let { owner ->
            val half = cell * 0.11f
            for (i in owner.indices) {
                val side = owner[i]
                if ((side != Stone.BLACK && side != Stone.WHITE) || (position[i] != Stone.EMPTY && i !in decor.dead)) continue
                val c = center(i)
                val black = side == Stone.BLACK
                val corner = CornerRadius(half * 0.25f, half * 0.25f)
                drawRoundRect(if (black) Color(0xFF2A2640) else Color.White, topLeft = c - Offset(half, half), size = Size(half * 2, half * 2), cornerRadius = corner)
                drawRoundRect(
                    if (black) Color.White else Color(0xFF2A2640),
                    topLeft = c - Offset(half, half),
                    size = Size(half * 2, half * 2),
                    cornerRadius = corner,
                    style = Stroke(width = maxOf(2.5f, cell * 0.03f)),
                )
            }
        }

        // High-contrast last-move ring.
        decor.lastMove?.let { i ->
            if (position[i] != Stone.EMPTY) {
                val c = center(i)
                val lr = cell * 0.175f
                val sw = maxOf(3f, cell * 0.052f)
                val ring = if (position[i] == Stone.BLACK) Color(0xFFFFFDF8) else Color(0xFF252134)
                drawCircle(Color(0x47000000), lr, c + Offset(0f, size.width * 0.002f), style = Stroke(width = sw * 1.05f))
                drawCircle(ring.copy(alpha = 0.92f), lr, c, style = Stroke(width = sw))
            }
        }

        for (i in decor.marks) drawMark(center(i), cell)
        decor.wrongPoint?.let { i ->
            drawCircle(DangerColor.copy(alpha = 0.22f), cell * 0.41f, center(i))
            drawCircle(DangerColor, cell * 0.41f, center(i), style = Stroke(width = cell * 0.062f))
        }
        decor.hint?.let { i ->
            val c = center(i)
            drawCircle(HintColor.copy(alpha = 0.18f + 0.2f * pulse), cell * 0.42f, c)
            drawCircle(HintColor, cell * 0.42f, c, style = Stroke(width = cell * 0.072f))
            drawCircle(Color.White.copy(alpha = 0.45f + 0.25f * pulse), cell * 0.45f, c, style = Stroke(width = cell * 0.022f))
        }
    }
}

/** A sculpted emerald badge with a tick: "you found this one". */
private fun DrawScope.drawMark(c: Offset, cell: Float) {
    val r = cell * 0.21f
    drawCircle(Color(0x38000000), r * 1.02f, c + Offset(0f, r * 0.2f))
    drawCircle(
        Brush.verticalGradient(
            listOf(Color(0xFF22D3A8), Color(0xFF009E7E)),
            startY = c.y - r,
            endY = c.y + r,
        ),
        r,
        c,
    )
    drawCircle(Color.White, r, c, style = Stroke(width = cell * 0.045f))
    val tick = Path().apply {
        moveTo(c.x - cell * 0.09f, c.y)
        lineTo(c.x - cell * 0.03f, c.y + cell * 0.07f)
        lineTo(c.x + cell * 0.09f, c.y - cell * 0.07f)
    }
    drawPath(tick, Color.White, style = Stroke(width = cell * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}
