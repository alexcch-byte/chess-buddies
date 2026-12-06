package com.example.chess.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import com.example.chess.go.Stone

/**
 * Sculpted Nachi-guro slate (Black) and Hamaguri clamshell (White) Go stones,
 * drawn in a normalized radius-45 space so all brushes and paths are allocated once.
 */
object GoArt {
    private const val R = 45f

    private val AmbientShadow = Color(0x292A1604)
    private val BlackContactShadow = Color(0x57160B02)
    private val WhiteContactShadow = Color(0x52160B02)

    private val BlackGradient = Brush.radialGradient(
        0.00f to Color(0xFF767094),
        0.24f to Color(0xFF47425E),
        0.58f to Color(0xFF211E30),
        0.86f to Color(0xFF0D0B15),
        1.00f to Color(0xFF232036),
        center = Offset(-15f, -17f),
        radius = 66f,
    )
    private val WhiteGradient = Brush.radialGradient(
        0.00f to Color(0xFFFFFFFF),
        0.38f to Color(0xFFFFFDF8),
        0.72f to Color(0xFFEFE6D8),
        0.92f to Color(0xFFD2C5B0),
        1.00f to Color(0xFFE0D3BC),
        center = Offset(-15f, -17f),
        radius = 68f,
    )

    private val BlackEdge = Color(0xFF090710)
    private val WhiteEdge = Color(0xFF9A8A74)

    private val BlackBounce = Color(0x33EBC080)
    private val BlackRimCatch = Color(0x42CDC6F0)
    private val BlackCrescent = Color(0x52FFFFFF)
    private val BlackDot = Color(0x73FFFFFF)

    private val WhiteBounce = Color(0x42E8BA6C)
    private val WhiteCrescent = Color(0xE0FFFFFF)

    private val BlackEdgeStroke = Stroke(width = 1.6f)
    private val WhiteEdgeStroke = Stroke(width = 1.8f)
    private val BlackBounceStroke = Stroke(width = 3.4f, cap = StrokeCap.Round)
    private val BlackRimStroke = Stroke(width = 1.8f, cap = StrokeCap.Round)
    private val WhiteBounceStroke = Stroke(width = 3.6f, cap = StrokeCap.Round)

    private fun parse(d: String): Path = PathParser().parsePathString(d).toPath()

    private val SpecCrescent: Path by lazy {
        parse("M-28.5,-9.5 C-26.2,-22.0 -16.2,-30.4 -4.0,-31.2 C-1.4,-31.3 -0.6,-28.2 -3.2,-26.8 C-12.4,-24.0 -19.2,-17.8 -22.8,-9.0 C-24.0,-6.4 -28.8,-6.8 -28.5,-9.5 Z")
    }

    private class GrainLine(val path: Path, val color: Color, val stroke: Stroke)

    // Delicate curved Japanese hamaguri clamshell pearl striations
    private val ClamshellGrain: List<GrainLine> by lazy {
        listOf(
            GrainLine(parse("M-40,-8 Q-8,-22 25,-34"), Color(0x17A49278), Stroke(width = 1.5f, cap = StrokeCap.Round)),
            GrainLine(parse("M-42,6 Q-6,-10 35,-24"), Color(0x1CA49278), Stroke(width = 1.7f, cap = StrokeCap.Round)),
            GrainLine(parse("M-37,19 Q-1,3 41,-12"), Color(0x1FA49278), Stroke(width = 1.8f, cap = StrokeCap.Round)),
            GrainLine(parse("M-28,31 Q7,16 42,2"), Color(0x1CA49278), Stroke(width = 1.7f, cap = StrokeCap.Round)),
            GrainLine(parse("M-14,40 Q17,28 38,16"), Color(0x17A49278), Stroke(width = 1.5f, cap = StrokeCap.Round)),
            GrainLine(parse("M-40,12 Q-4,-4 38,-18"), Color(0x6BFFFFFF), Stroke(width = 1.5f, cap = StrokeCap.Round)),
            GrainLine(parse("M-33,25 Q3,9 41,-5"), Color(0x61FFFFFF), Stroke(width = 1.5f, cap = StrokeCap.Round)),
        )
    }

    /** A stone of [color] ([Stone.BLACK] or [Stone.WHITE]) centred on [center]. */
    fun DrawScope.drawStone(color: Int, center: Offset, radius: Float, alpha: Float = 1f) {
        val black = color == Stone.BLACK
        withTransform({
            translate(center.x, center.y)
            scale(radius / R, radius / R, pivot = Offset.Zero)
        }) {
            // Dual-layer warm wood-tinted grounding shadows
            drawOval(
                AmbientShadow,
                topLeft = Offset(4.5f - 45.5f, 7.5f - 43.5f),
                size = Size(91.0f, 87.0f),
                alpha = alpha,
            )
            drawOval(
                if (black) BlackContactShadow else WhiteContactShadow,
                topLeft = Offset(2.0f - 44.2f, 4.2f - 42.5f),
                size = Size(88.4f, 85.0f),
                alpha = alpha,
            )

            if (black) {
                drawCircle(BlackGradient, R, Offset.Zero, alpha = alpha)
                drawCircle(BlackEdge, R, Offset.Zero, alpha = alpha, style = BlackEdgeStroke)
                // Warm wood bounce on lower-right + subtle cool upper-left rim catchlight
                drawArc(
                    color = BlackBounce,
                    startAngle = 20f,
                    sweepAngle = 58f,
                    useCenter = false,
                    topLeft = Offset(-40.5f, -40.5f),
                    size = Size(81f, 81f),
                    alpha = alpha,
                    style = BlackBounceStroke,
                )
                drawArc(
                    color = BlackRimCatch,
                    startAngle = 205f,
                    sweepAngle = 63f,
                    useCenter = false,
                    topLeft = Offset(-42.2f, -42.2f),
                    size = Size(84.4f, 84.4f),
                    alpha = alpha,
                    style = BlackRimStroke,
                )
                drawPath(SpecCrescent, BlackCrescent, alpha = alpha)
                drawCircle(BlackDot, 2.2f, Offset(-1.5f, -29.8f), alpha = alpha)
            } else {
                drawCircle(WhiteGradient, R, Offset.Zero, alpha = alpha)
                for (g in ClamshellGrain) {
                    drawPath(g.path, g.color, alpha = alpha, style = g.stroke)
                }
                drawArc(
                    color = WhiteBounce,
                    startAngle = 18f,
                    sweepAngle = 64f,
                    useCenter = false,
                    topLeft = Offset(-40.5f, -40.5f),
                    size = Size(81f, 81f),
                    alpha = alpha,
                    style = WhiteBounceStroke,
                )
                drawPath(SpecCrescent, WhiteCrescent, alpha = alpha)
                drawCircle(Color.White, 2.2f, Offset(-1.5f, -29.8f), alpha = alpha)
                drawCircle(WhiteEdge, R, Offset.Zero, alpha = alpha, style = WhiteEdgeStroke)
            }
        }
    }
}

/** A single Go stone as a picture, for lesson cards and tabs. */
@Composable
fun StoneIcon(color: Int, modifier: Modifier = Modifier, size: Dp? = null) {
    Canvas(if (size != null) modifier.size(size) else modifier) {
        with(GoArt) { drawStone(color, center, this@Canvas.size.minDimension * 0.46f) }
    }
}
