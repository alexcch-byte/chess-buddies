package com.example.chess.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.chess.checkers.Checker

/**
 * Glossy 3D checkers drawn in a normalized radius-40 space with physical edge thickness,
 * carved concentric tournament ridges, lacquer specular highlights, and sculpted gold king crowns.
 */
object CheckerArt {
    private const val R = 40f
    private const val TOP_Y = -R * 0.055f
    private const val EDGE_Y = R * 0.07f

    // Red checker 3D lacquer gradients
    private val RedDark = Color(0xFF6D120C)
    private val RedSide = Brush.linearGradient(
        0.00f to Color(0xFF7D140D),
        0.35f to Color(0xFFB8261B),
        0.70f to Color(0xFF961B12),
        1.00f to Color(0xFF68100A),
        start = Offset(-R, 0f),
        end = Offset(R, 0f),
    )
    private val RedRim = Brush.linearGradient(
        0.00f to Color(0xFFFF9183),
        0.48f to Color(0xFFDE3B2E),
        1.00f to Color(0xFF8A1911),
        start = Offset(-30f, -36f),
        end = Offset(30f, 34f),
    )
    private val RedFace = Brush.radialGradient(
        0.00f to Color(0xFFFA695B),
        0.48f to Color(0xFFE33E30),
        1.00f to Color(0xFFA81F15),
        center = Offset(-12f, -16f),
        radius = 54f,
    )
    private val RedInner = Brush.linearGradient(
        0.00f to Color(0xFFB62218),
        0.55f to Color(0xFFD93629),
        1.00f to Color(0xFFF25A4B),
        start = Offset(-22f, -24f),
        end = Offset(22f, 22f),
    )
    private val RedGrooveDark = Color(0x945C0E09)
    private val RedGrooveLight = Color(0x73FFA89C)
    private val RedSpec = Color(0xADFFDED8)

    // Black checker 3D lacquer gradients
    private val BlackDark = Color(0xFF0D0B14)
    private val BlackSide = Brush.linearGradient(
        0.00f to Color(0xFF12101A),
        0.35f to Color(0xFF353147),
        0.70f to Color(0xFF1E1B2B),
        1.00f to Color(0xFF0E0C15),
        start = Offset(-R, 0f),
        end = Offset(R, 0f),
    )
    private val BlackRim = Brush.linearGradient(
        0.00f to Color(0xFF847DA1),
        0.48f to Color(0xFF3C3750),
        1.00f to Color(0xFF171422),
        start = Offset(-30f, -36f),
        end = Offset(30f, 34f),
    )
    private val BlackFace = Brush.radialGradient(
        0.00f to Color(0xFF5E5875),
        0.48f to Color(0xFF363248),
        1.00f to Color(0xFF1A1726),
        center = Offset(-12f, -16f),
        radius = 54f,
    )
    private val BlackInner = Brush.linearGradient(
        0.00f to Color(0xFF1B1828),
        0.55f to Color(0xFF2F2B40),
        1.00f to Color(0xFF4B4662),
        start = Offset(-22f, -24f),
        end = Offset(22f, 22f),
    )
    private val BlackGrooveDark = Color(0xAD06050C)
    private val BlackGrooveLight = Color(0x57B6AFD6)
    private val BlackSpec = Color(0x73DAD4F6)

    // Shadows & royal crown palette
    private val AmbientShadow = Color(0x29000000)
    private val ContactShadow = Color(0x47000000)
    private val CrownShadow = Color(0x57000000)

    private const val CROWN_S = R * 0.56f
    private const val CROWN_CY = TOP_Y + R * 0.03f

    private val GoldGradient = Brush.linearGradient(
        0.00f to Color(0xFFFFF4B5),
        0.45f to Color(0xFFFFCA38),
        1.00f to Color(0xFFCE8000),
        start = Offset(-CROWN_S * 0.76f, CROWN_CY - CROWN_S * 0.56f),
        end = Offset(CROWN_S * 0.76f, CROWN_CY + CROWN_S * 0.50f),
    )
    private val GoldLine = Color(0xFF754700)
    private val GoldBandLine = Color(0xFF9E6200)
    private val RedKingJewel = Color(0xFFFFF5CC)
    private val BlackKingJewel = Color(0xFFFF5A5F)

    private val EdgeStroke = Stroke(width = 2.2f)
    private val RimStroke = Stroke(width = 2.0f)
    private val OuterGrooveLightStroke = Stroke(width = R * 0.055f)
    private val OuterGrooveDarkStroke = Stroke(width = R * 0.065f)
    private val InnerLipStroke = Stroke(width = R * 0.045f)
    private val InnerMedallionStroke = Stroke(width = R * 0.05f)
    private val InnerRingStroke = Stroke(width = R * 0.035f)
    private val SpecArcStroke = Stroke(width = R * 0.085f, cap = StrokeCap.Round)
    private val InnerSpecArcStroke = Stroke(width = R * 0.055f, cap = StrokeCap.Round)

    private val CrownOutline = Stroke(width = CROWN_S * 0.10f, join = StrokeJoin.Round, cap = StrokeCap.Round)
    private val CrownBandStroke = Stroke(width = CROWN_S * 0.07f, cap = StrokeCap.Round)
    private val TipStroke = Stroke(width = CROWN_S * 0.055f)
    private val CenterJewelStroke = Stroke(width = CROWN_S * 0.04f)
    private val SideJewelStroke = Stroke(width = CROWN_S * 0.035f)

    private fun buildCrownPath(dy: Float): Path = Path().apply {
        val s = CROWN_S
        val cy = CROWN_CY + dy
        moveTo(-0.62f * s, cy + 0.36f * s)
        cubicTo(-0.66f * s, cy + 0.05f * s, -0.74f * s, cy - 0.16f * s, -0.76f * s, cy - 0.34f * s)
        cubicTo(-0.56f * s, cy - 0.14f * s, -0.42f * s, cy - 0.02f * s, -0.30f * s, cy - 0.04f * s)
        cubicTo(-0.20f * s, cy - 0.22f * s, -0.10f * s, cy - 0.40f * s, 0f, cy - 0.56f * s)
        cubicTo(0.10f * s, cy - 0.40f * s, 0.20f * s, cy - 0.22f * s, 0.30f * s, cy - 0.04f * s)
        cubicTo(0.42f * s, cy - 0.02f * s, 0.56f * s, cy - 0.14f * s, 0.76f * s, cy - 0.34f * s)
        cubicTo(0.74f * s, cy - 0.16f * s, 0.66f * s, cy + 0.05f * s, 0.62f * s, cy + 0.36f * s)
        quadraticTo(0f, cy + 0.50f * s, -0.62f * s, cy + 0.36f * s)
        close()
    }

    private val CrownPath: Path by lazy { buildCrownPath(0f) }
    private val CrownShadowPath: Path by lazy { buildCrownPath(CROWN_S * 0.11f) }
    private val CrownBandPath: Path by lazy {
        val bandY = CROWN_CY + 0.25f * CROWN_S
        Path().apply {
            moveTo(-0.56f * CROWN_S, bandY)
            quadraticTo(0f, bandY + 0.14f * CROWN_S, 0.56f * CROWN_S, bandY)
        }
    }

    private val CrownTips = floatArrayOf(
        -0.76f * CROWN_S, CROWN_CY - 0.35f * CROWN_S,
        0f, CROWN_CY - 0.57f * CROWN_S,
        0.76f * CROWN_S, CROWN_CY - 0.35f * CROWN_S,
    )

    fun DrawScope.drawChecker(piece: Int, center: Offset, radius: Float, alpha: Float = 1f) {
        if (piece == 0) return
        val red = Checker.isRed(piece)
        val king = Checker.isKing(piece)
        val dark = if (red) RedDark else BlackDark
        val sideBrush = if (red) RedSide else BlackSide
        val rimBrush = if (red) RedRim else BlackRim
        val faceBrush = if (red) RedFace else BlackFace
        val innerBrush = if (red) RedInner else BlackInner
        val grooveDark = if (red) RedGrooveDark else BlackGrooveDark
        val grooveLight = if (red) RedGrooveLight else BlackGrooveLight
        val specColor = if (red) RedSpec else BlackSpec

        withTransform({
            translate(center.x, center.y)
            scale(radius / R, radius / R, pivot = Offset.Zero)
        }) {
            // 1. Grounding drop shadow
            drawOval(
                AmbientShadow,
                topLeft = Offset(-R * 1.04f, R * 0.17f - R * 0.96f),
                size = Size(R * 2.08f, R * 1.92f),
                alpha = alpha,
            )
            drawOval(
                ContactShadow,
                topLeft = Offset(-R * 0.99f, R * 0.10f - R * 0.94f),
                size = Size(R * 1.98f, R * 1.88f),
                alpha = alpha,
            )

            // 2. 3D physical thickness cylinder edge
            drawCircle(sideBrush, R * 0.96f, Offset(0f, EDGE_Y), alpha = alpha)
            drawCircle(dark, R * 0.96f, Offset(0f, EDGE_Y), alpha = alpha, style = EdgeStroke)

            // 3. Top beveled rim & main lacquered face
            val topCenter = Offset(0f, TOP_Y)
            drawCircle(rimBrush, R * 0.95f, topCenter, alpha = alpha)
            drawCircle(dark, R * 0.95f, topCenter, alpha = alpha, style = RimStroke)
            drawCircle(faceBrush, R * 0.85f, topCenter, alpha = alpha)

            // 4. Sculpted concentric tournament grooves (paired shadow + catchlight)
            val grooveCatchlightCenter = Offset(0f, TOP_Y + R * 0.02f)
            drawCircle(grooveLight, R * 0.70f, grooveCatchlightCenter, alpha = alpha, style = OuterGrooveLightStroke)
            drawCircle(grooveDark, R * 0.70f, topCenter, alpha = alpha, style = OuterGrooveDarkStroke)

            // 5. Recessed inner medallion
            drawCircle(grooveLight, R * 0.54f, grooveCatchlightCenter, alpha = alpha, style = InnerLipStroke)
            drawCircle(innerBrush, R * 0.53f, topCenter, alpha = alpha)
            drawCircle(grooveDark, R * 0.53f, topCenter, alpha = alpha, style = InnerMedallionStroke)
            drawCircle(grooveDark.copy(alpha = grooveDark.alpha * 0.55f), R * 0.40f, topCenter, alpha = alpha, style = InnerRingStroke)

            // 6. Curved lacquer specular highlights
            drawArc(
                color = specColor,
                startAngle = 208.5f,
                sweepAngle = 71f,
                useCenter = false,
                topLeft = Offset(-R * 0.75f, TOP_Y - R * 0.75f),
                size = Size(R * 1.50f, R * 1.50f),
                alpha = alpha,
                style = SpecArcStroke,
            )
            drawArc(
                color = specColor,
                startAngle = 208.5f,
                sweepAngle = 75.5f,
                useCenter = false,
                topLeft = Offset(-R * 0.50f, TOP_Y - R * 0.50f),
                size = Size(R * 1.00f, R * 1.00f),
                alpha = alpha * if (king) 0.35f else 0.55f,
                style = InnerSpecArcStroke,
            )

            // 7. Sculpted 3D Royal Crown for Kings
            if (king) drawCrown(red, alpha)
        }
    }

    private fun DrawScope.drawCrown(red: Boolean, alpha: Float) {
        drawPath(CrownShadowPath, CrownShadow, alpha = alpha)
        drawPath(CrownPath, GoldGradient, alpha = alpha)
        drawPath(CrownPath, GoldLine, alpha = alpha, style = CrownOutline)
        drawPath(CrownBandPath, GoldBandLine, alpha = alpha, style = CrownBandStroke)

        val jewelColor = if (red) RedKingJewel else BlackKingJewel
        val centerJewel = Offset(0f, CROWN_CY + 0.14f * CROWN_S)
        drawCircle(jewelColor, 0.095f * CROWN_S, centerJewel, alpha = alpha)
        drawCircle(GoldLine, 0.095f * CROWN_S, centerJewel, alpha = alpha, style = CenterJewelStroke)

        val leftJewel = Offset(-0.34f * CROWN_S, CROWN_CY + 0.16f * CROWN_S)
        drawCircle(jewelColor, 0.075f * CROWN_S, leftJewel, alpha = alpha)
        drawCircle(GoldLine, 0.075f * CROWN_S, leftJewel, alpha = alpha, style = SideJewelStroke)

        val rightJewel = Offset(0.34f * CROWN_S, CROWN_CY + 0.16f * CROWN_S)
        drawCircle(jewelColor, 0.075f * CROWN_S, rightJewel, alpha = alpha)
        drawCircle(GoldLine, 0.075f * CROWN_S, rightJewel, alpha = alpha, style = SideJewelStroke)

        var i = 0
        while (i < CrownTips.size) {
            val tipPos = Offset(CrownTips[i++], CrownTips[i++])
            drawCircle(GoldGradient, CROWN_S * 0.13f, tipPos, alpha = alpha)
            drawCircle(GoldLine, CROWN_S * 0.13f, tipPos, alpha = alpha, style = TipStroke)
            drawCircle(Color.White, CROWN_S * 0.046f, tipPos - Offset(CROWN_S * 0.038f, CROWN_S * 0.038f), alpha = alpha)
        }
    }
}

/** A single checker as a picture, for menus and lesson cards. */
@Composable
fun CheckerIcon(piece: Int, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        with(CheckerArt) { drawChecker(piece, Offset(size.width / 2, size.height / 2), minOf(size.width, size.height) * 0.44f) }
    }
}
