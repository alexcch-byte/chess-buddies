package com.example.chess.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import com.example.chess.engine.Piece
import kotlin.math.abs

/**
 * Sculpted, studio-lit vector piece graphics on a 100 x 100 grid.
 * Built with 3-point cylindrical gradients, ambient occlusion shadows, carved bevels,
 * subtle gold royal accents, and an expressive Sir Hops knight.
 */
object PieceArt {
    private enum class Kind {
        AMBIENT_SHADOW,
        CONTACT_SHADOW,
        FILL,
        ORB,
        SHADE,
        DEEP_SHADE,
        SPEC,
        ACCENT,
        EYE,
        GLINT,
        GOLD,
        LINE,
        LINE_THIN,
        INNER_LINE,
        RIM_LINE,
    }

    private class Part(val path: Path, val kind: Kind)

    private fun parse(d: String): Path = PathParser().parsePathString(d).toPath()

    private fun part(kind: Kind, d: String) = Part(parse(d), kind)
    private fun ashadow(d: String) = part(Kind.AMBIENT_SHADOW, d)
    private fun cshadow(d: String) = part(Kind.CONTACT_SHADOW, d)
    private fun fill(d: String) = part(Kind.FILL, d)
    private fun orb(d: String) = part(Kind.ORB, d)
    private fun shade(d: String) = part(Kind.SHADE, d)
    private fun deep(d: String) = part(Kind.DEEP_SHADE, d)
    private fun spec(d: String) = part(Kind.SPEC, d)
    private fun accent(d: String) = part(Kind.ACCENT, d)
    private fun eye(d: String) = part(Kind.EYE, d)
    private fun glint(d: String) = part(Kind.GLINT, d)
    private fun gold(d: String) = part(Kind.GOLD, d)
    private fun line(d: String) = part(Kind.LINE, d)
    private fun lineThin(d: String) = part(Kind.LINE_THIN, d)
    private fun inner(d: String) = part(Kind.INNER_LINE, d)
    private fun rim(d: String) = part(Kind.RIM_LINE, d)

    private fun ellipse(cx: Float, cy: Float, rx: Float, ry: Float): String =
        "M${cx - rx},$cy a$rx,$ry 0 1,0 ${2 * rx},0 a$rx,$ry 0 1,0 ${-2 * rx},0 Z"

    /** Sculpted 2-tier turned pedestal scaled cleanly to each piece's Staunton width. */
    private fun baseParts(hw: Float): List<Part> {
        val l = 50f - hw
        val r = 50f + hw
        val uL = 50f - hw * 0.86f
        val uR = 50f + hw * 0.86f
        val shL = 50f + hw * 0.16f
        val shB = 50f + hw * 0.24f
        val hlR = 50f - hw * 0.08f
        val lower =
            "M$l,90 C$l,86 ${l + 3.5f},83.5 ${l + 7f},83.5 L${r - 7f},83.5 C${r - 3.5f},83.5 $r,86 $r,90 " +
                "C$r,91.6 ${r - 2.5f},92.2 ${r - 6f},92.2 L${l + 6f},92.2 C${l + 2.5f},92.2 $l,91.6 $l,90 Z"
        val upper =
            "M${uL + 3f},77.5 L${uR - 3f},77.5 C$uR,77.5 ${uR + 1.5f},79.2 ${uR + 1.5f},81.5 " +
                "C${uR + 1.5f},83 $uR,83.8 ${uR - 2f},83.8 L${uL + 2f},83.8 C$uL,83.8 ${uL - 1.5f},83 ${uL - 1.5f},81.5 " +
                "C${uL - 1.5f},79.2 $uL,77.5 ${uL + 3f},77.5 Z"
        val lowerPath = parse(lower)
        val upperPath = parse(upper)
        return listOf(
            ashadow(ellipse(50f, 94.2f, hw + 4.5f, 4.4f)),
            cshadow(ellipse(50f, 93.0f, hw + 1.0f, 2.9f)),
            Part(lowerPath, Kind.FILL),
            shade(
                "M$shL,83.5 L${r - 7f},83.5 C${r - 3.5f},83.5 $r,86 $r,90 " +
                    "C$r,91.6 ${r - 2.5f},92.2 ${r - 6f},92.2 L$shB,92.2 C${shB - 0.5f},88.5 ${shL + 0.8f},85.5 $shL,83.5 Z"
            ),
            deep(
                "M${l + 3f},90.0 Q50,91.4 ${r - 3f},90.0 C${r - 3f},91.4 ${r - 4.8f},92.0 ${r - 6f},92.0 " +
                    "L${l + 6f},92.0 C${l + 4.8f},92.0 ${l + 3f},91.4 ${l + 3f},90.0 Z"
            ),
            deep("M$uL,83.8 L$uR,83.8 L${uR + 1.2f},86.0 Q50,86.8 ${uL - 1.2f},86.0 Z"),
            rim("M${l + 5.5f},86.2 L$hlR,86.2"),
            Part(lowerPath, Kind.LINE),
            Part(upperPath, Kind.FILL),
            shade(
                "M$shL,77.5 L${uR - 3f},77.5 C$uR,77.5 ${uR + 1.5f},79.2 ${uR + 1.5f},81.5 " +
                    "C${uR + 1.5f},83 $uR,83.8 ${uR - 2f},83.8 L${shB - 1f},83.8 Z"
            ),
            rim("M${uL + 3.5f},79.8 L$hlR,79.8"),
            Part(upperPath, Kind.LINE),
            inner("M${uL + 2.5f},83.8 L${uR - 2.5f},83.8"),
        )
    }

    private fun crownPearl(cx: Float, cy: Float, r: Float): List<Part> {
        val pearlPath = parse(ellipse(cx, cy, r, r))
        val shadePath =
            "M${cx + r * 0.45f},${cy - r * 0.7f} A$r,$r 0 0,1 ${cx - r * 0.55f},${cy + r * 0.72f} " +
                "C${cx + r * 0.15f},${cy + r * 0.65f} ${cx + r * 0.65f},${cy + r * 0.1f} ${cx + r * 0.45f},${cy - r * 0.7f} Z"
        return listOf(
            Part(pearlPath, Kind.FILL),
            shade(shadePath),
            glint(ellipse(cx - r * 0.30f, cy - r * 0.30f, r * 0.32f, r * 0.28f)),
            Part(pearlPath, Kind.LINE),
        )
    }

    private const val PAWN_STEM = "M30,78 C33,69 38.5,63 41,54.5 L59,54.5 C61.5,63 67,69 70,78 Z"
    private const val PAWN_COLLAR =
        "M33.5,53.5 C33.5,50.5 37.5,49.5 50,49.5 C62.5,49.5 66.5,50.5 66.5,53.5 C66.5,56.2 62,57 50,57 C38,57 33.5,56.2 33.5,53.5 Z"
    private val PAWN_HEAD = ellipse(50f, 37.5f, 13.5f, 13.5f)

    private const val ROOK_BODY = "M27.5,78 C30,71 31.5,58 32.5,40 L67.5,40 C68.5,58 70,71 72.5,78 Z"
    private const val ROOK_CORNICE =
        "M24,33.5 L76,33.5 L74.5,38 C74,39.8 72,40.5 69.5,40.5 L30.5,40.5 C28,40.5 26,39.8 25.5,38 Z"
    private const val ROOK_CROWN =
        "M22,33.5 L21.5,18.5 C21.5,17.3 22.4,16.8 23.6,16.8 L34,16.8 L34,24.5 L43.2,24.5 L43.2,16.8 L56.8,16.8 L56.8,24.5 L66,24.5 L66,16.8 L76.4,16.8 C77.6,16.8 78.5,17.3 78.5,18.5 L78,33.5 Z"
    private const val ROOK_WINDOW = "M45.5,63 L45.5,53.5 C45.5,48.5 54.5,48.5 54.5,53.5 L54.5,63 Z"

    private const val BISHOP_STEM = "M29.5,78 C33,68.5 38.5,63 41,55 L59,55 C61.5,63 67,68.5 70.5,78 Z"
    private const val BISHOP_COLLAR =
        "M33,53.8 C33,50.8 38,49.8 50,49.8 C62,49.8 67,50.8 67,53.8 C67,56.4 62,57.2 50,57.2 C38,57.2 33,56.4 33,53.8 Z"
    private const val BISHOP_MITRE =
        "M50,16.5 C57.2,20.5 62.8,25.5 65.8,31.2 L51.8,40.4 L54.2,43.0 L67.6,35.4 C68.6,40.8 67.2,45.6 63.8,48.8 C61,50.4 56,50.6 50,50.6 C44,50.6 39,50.4 36.2,48.8 C31.4,44.0 31.4,34.8 35.5,27.4 C39,21.4 44.5,18.4 50,16.5 Z"
    private const val BISHOP_BAND = "M37.4,45.6 Q50,48.4 62.6,45.6 L61.6,49.4 Q50,51.6 38.4,49.4 Z"
    private val BISHOP_FINIAL = ellipse(50f, 12.8f, 4.4f, 4.4f)

    private const val KNIGHT_BODY =
        "M27,78 C26.5,67 30,58.5 38.5,52.5 C32,56.5 23.5,57.5 18.5,52.5 C14.5,48.5 15.5,42.5 21,38.5 C25.5,35.2 29,30.5 32.5,23.5 C34.5,19.5 36.5,16.5 39,14.5 L39.5,8.5 C42.5,9.5 45.5,12 47,14.5 C49.5,11.5 52.5,9.5 55.5,8.5 L56.5,15.5 C66.5,18.5 74.5,27 76.5,38.5 C77.5,44 76,49 74.5,52 C76.5,57 75.5,63.5 73.5,68.5 C74,72.5 73.5,75.5 73,78 Z"

    private const val QUEEN_STEM = "M27.5,78 C31,67.5 36.5,60 38,51.5 L62,51.5 C63.5,60 69,67.5 72.5,78 Z"
    private const val QUEEN_COLLAR =
        "M30.5,50.4 C30.5,47.4 36,46.4 50,46.4 C64,46.4 69.5,47.4 69.5,50.4 C69.5,53.2 64,54.2 50,54.2 C36,54.2 30.5,53.2 30.5,50.4 Z"
    private const val QUEEN_CROWN =
        "M31,46.8 L20,25.2 C25.5,29.2 30,33.2 34,36.2 C34.5,29.8 35.5,23.2 36.5,18.2 C40,24.2 42.5,29.2 45,33.2 C46.8,26.2 48.3,19.8 50,14.8 C51.7,19.8 53.2,26.2 55,33.2 C57.5,29.2 60,24.2 63.5,18.2 C64.5,23.2 65.5,29.8 66,36.2 C70,33.2 74.5,29.2 80,25.2 L69,46.8 Z"
    private const val QUEEN_BAND = "M30.8,41.6 Q50,45.2 69.2,41.6 L68.2,46.0 Q50,49.4 31.8,46.0 Z"

    private const val KING_STEM = "M26.5,78 C30.5,67 36,59.5 37.5,51 L62.5,51 C64,59.5 69.5,67 73.5,78 Z"
    private const val KING_COLLAR =
        "M29.5,49.8 C29.5,46.6 35.5,45.6 50,45.6 C64.5,45.6 70.5,46.6 70.5,49.8 C70.5,52.8 64.5,53.8 50,53.8 C35.5,53.8 29.5,52.8 29.5,49.8 Z"
    private const val KING_DOME = "M38.5,30.5 C39.5,21.2 60.5,21.2 61.5,30.5 Z"
    private const val KING_CROWN =
        "M28.5,45.8 C21,38.5 20.5,27.0 29.5,23.5 C35.5,21.2 43.5,23.5 50,27.0 C56.5,23.5 64.5,21.2 70.5,23.5 C79.5,27.0 79,38.5 71.5,45.8 Z"
    private const val KING_BAND = "M28.8,40.8 Q50,44.8 71.2,40.8 L70.0,45.4 Q50,49.0 30.0,45.4 Z"
    private const val KING_CROSS =
        "M45.8,4.8 L54.2,4.8 L52.7,11.2 L59.8,10.2 L59.8,17.0 L52.7,16.0 L53.4,22.4 L46.6,22.4 L47.3,16.0 L40.2,17.0 L40.2,10.2 L47.3,11.2 Z"

    private val parts: Map<Int, List<Part>> by lazy {
        mapOf(
            Piece.PAWN to baseParts(27.5f) + listOf(
                fill(PAWN_STEM),
                shade("M54,55 L59,55 C61.5,63 67,69 70,78 L58,78 C56.5,69 55,62 54,55 Z"),
                deep("M40.5,54.5 L59.5,54.5 L61.5,60.5 Q50,62.5 38.5,60.5 Z"),
                spec("M33.5,76 C36,68 40.5,62.5 42.5,56.5 L45.5,56.5 C43.5,62.5 40,68.5 38,76 Z"),
                line(PAWN_STEM),
                fill(PAWN_COLLAR),
                shade("M54,49.8 C62.5,50 66.5,51 66.5,53.5 C66.5,56 62,56.8 54,56.8 Z"),
                deep("M39,50.2 Q50,52.2 61,50.2 L59.5,53.4 Q50,55.2 40.5,53.4 Z"),
                rim("M37,52.2 Q43.5,51.2 49,51.5"),
                line(PAWN_COLLAR),
                orb(PAWN_HEAD),
                shade("M58.8,27.6 C63.6,32.5 64,41 58.6,46.4 C53.2,51.4 44.2,51.8 39.2,47.4 C45.2,49.4 52,47.4 56.5,42.8 C60.5,38.4 61.2,32.4 58.8,27.6 Z"),
                spec("M40.2,36.2 C39.4,32.0 42.2,27.6 47.0,26.8 C48.8,26.5 49.6,28.0 48.2,29.1 C45.0,30.6 43.2,33.2 42.4,36.4 C42.0,37.6 40.6,37.4 40.2,36.2 Z"),
                glint(ellipse(49.5f, 28.2f, 1.3f, 1.1f)),
                line(PAWN_HEAD),
            ),
            Piece.ROOK to baseParts(30.5f) + listOf(
                fill(ROOK_BODY),
                shade("M55,40 L67.5,40 C68.5,58 70,71 72.5,78 L58,78 C57,66 56,53 55,40 Z"),
                deep("M32.3,40 L67.7,40 L68.1,46.2 L31.9,46.2 Z"),
                spec("M32,76 C33.5,67 34.5,56 35.5,43 L40,43 C39.5,56 38.5,67 37.5,76 Z"),
                inner("M33.5,54.5 L40.5,54.5"),
                inner("M59.5,65.5 L66.5,65.5"),
                accent(ROOK_WINDOW),
                inner(ROOK_WINDOW),
                rim("M45,64.8 L55,64.8"),
                line(ROOK_BODY),
                fill(ROOK_CORNICE),
                shade("M56,33.5 L76,33.5 L74.5,38 C74,39.8 72,40.5 69.5,40.5 L57,40.5 Z"),
                rim("M27,36.2 L47,36.2"),
                line(ROOK_CORNICE),
                fill(ROOK_CROWN),
                shade("M66,16.8 L76.4,16.8 C77.6,16.8 78.5,17.3 78.5,18.5 L78,33.5 L60,33.5 L60,24.5 L66,24.5 Z"),
                shade("M51.5,16.8 L56.8,16.8 L56.8,24.5 L51.5,24.5 Z"),
                deep("M34,24.5 L43.2,24.5 L43.2,27.5 L34,27.5 Z"),
                deep("M56.8,24.5 L66,24.5 L66,27.5 L56.8,27.5 Z"),
                rim("M24.2,19.4 L31.5,19.4"),
                rim("M45.5,19.4 L53,19.4"),
                rim("M24.5,21.5 L24.5,31"),
                line(ROOK_CROWN),
                inner("M24,33.5 L76,33.5"),
            ),
            Piece.BISHOP to baseParts(29.5f) + listOf(
                fill(BISHOP_STEM),
                shade("M54.5,55 L59,55 C61.5,63 67,68.5 70.5,78 L58,78 C56.5,69 55.5,62 54.5,55 Z"),
                deep("M40.5,55 L59.5,55 L61.5,61 Q50,63 38.5,61 Z"),
                spec("M33,76 C36,68.5 40.5,63 42.8,56.5 L45.8,56.5 C43.8,63 39.8,69 37.5,76 Z"),
                line(BISHOP_STEM),
                fill(BISHOP_COLLAR),
                shade("M54,50.0 C62,50.2 67,51.2 67,53.8 C67,56.2 62,57.0 54,57.0 Z"),
                rim("M36.5,52.0 Q43,51.2 49,51.4"),
                line(BISHOP_COLLAR),
                inner("M37,54.2 Q50,55.8 63,54.2"),
                fill(BISHOP_MITRE),
                shade("M52,18 C58,22 62.6,26.6 65.4,31.2 L51.8,40.4 L54.2,43.0 L67.3,35.6 C68.2,40.8 66.8,45.6 63.6,48.6 C60.8,50.2 56,50.6 53,50.6 C58,46.5 60.4,42.5 59.4,38.8 L51.0,42.8 L49.0,39.8 L59,31.8 C58,26.4 55.5,21.8 52,18 Z"),
                spec("M37.4,43.8 C34.5,38.4 35.5,30.6 39.5,25.2 C42,21.8 45.5,19.8 47.5,19.4 C44,23.2 41,27.8 39.8,33.6 C38.8,38.4 39.5,42.4 40.5,44.8 C39.5,45.2 38.1,44.8 37.4,43.8 Z"),
                line(BISHOP_MITRE),
                gold(BISHOP_BAND),
                glint(ellipse(50f, 48.6f, 1.4f, 1.1f)),
                fill(BISHOP_FINIAL),
                shade("M52.3,9.2 C54.8,10.8 55.0,14.6 52.3,16.4 C50.4,17.4 48.0,17.2 46.8,16.0 C49.4,16.2 51.8,14.6 52.6,12.4 C53.0,11.0 52.8,9.8 52.3,9.2 Z"),
                glint(ellipse(48.3f, 11.4f, 1.35f, 1.15f)),
                line(BISHOP_FINIAL),
            ),
            Piece.KNIGHT to baseParts(30.5f) + listOf(
                fill(KNIGHT_BODY),
                shade("M55.5,15.5 C66.5,18.5 74.5,27 76.5,38.5 C77.5,44 76,49 74.5,52 C76.5,57 75.5,63.5 73.5,68.5 C74,72.5 73.5,75.5 73,78 L64.5,78 C64,69 66,60 66.5,48 C67,34 63,23 54.5,16.5 Z"),
                deep("M38.5,52.5 C34.8,56.5 34.2,62 36.2,68 C31.8,64.8 29.8,59.5 32.8,54.8 Z"),
                shade("M18.5,52.5 C23.5,57.5 32,56.5 38.5,52.5 C34,53.5 25.5,53.5 20.5,49.5 Z"),
                spec("M30.5,75.5 C30,67 33,60 39,55 L41.5,56.5 C36.5,61.5 34,67.5 34.5,75.5 Z"),
                spec("M21.5,42.5 C25.5,38.8 29,34 32,27.5 L34.2,29 C31.2,35.5 27.8,40.2 23.2,43.8 Z"),
                rim("M71.2,31.5 C73.6,38.5 73.2,45.5 71.5,50.5"),
                rim("M71,56.5 C72,61.5 70.8,66.5 69.5,71.5"),
                line(KNIGHT_BODY),
                inner("M54.5,16.5 C63.5,23 67.5,34 67,48 C66.5,60 64.5,69 65,77.5"),
                inner("M61.5,25.5 C67,29.5 70,35.5 70.5,43.5"),
                inner("M66.8,45.5 C70.5,50.5 71,57.5 69.5,65.5"),
                inner("M42,12.5 L44.5,16.5"),
                inner("M39.5,51.5 C36.5,46.5 38,40.5 43,38.5"),
                inner("M32.8,24.0 Q36.5,22.0 40.4,24.0"),
                eye(ellipse(36.5f, 29.5f, 3.7f, 4.4f)),
                glint(ellipse(35.2f, 27.8f, 1.6f, 1.7f)),
                glint(ellipse(37.8f, 31.4f, 0.85f, 0.85f)),
                accent(ellipse(21.2f, 45.2f, 1.8f, 1.3f)),
                inner("M20.5,50.5 Q25,53.2 29.5,50.2"),
            ),
            Piece.QUEEN to baseParts(32.5f) + listOf(
                fill(QUEEN_STEM),
                shade("M55,51.5 L62,51.5 C63.5,60 69,67.5 72.5,78 L59.5,78 C58,68.5 56.5,60 55,51.5 Z"),
                deep("M37.5,51.5 L62.5,51.5 L64,57.8 Q50,60.2 36,57.8 Z"),
                spec("M31.5,76 C34.5,67 38.5,60.5 40.5,53.8 L44,53.8 C42,60.8 38.5,67.5 36,76 Z"),
                inner("M50,56.5 L50,75.5"),
                inner("M41.5,58 C40,64.2 38.5,70 37.5,75.5"),
                inner("M58.5,58 C60,64.2 61.5,70 62.5,75.5"),
                line(QUEEN_STEM),
                fill(QUEEN_COLLAR),
                shade("M54,46.6 C64,46.8 69.5,47.8 69.5,50.4 C69.5,53.0 64,54.0 54,54.0 Z"),
                rim("M34.5,48.8 Q42,48.0 49,48.2"),
                line(QUEEN_COLLAR),
                fill(QUEEN_CROWN),
                shade("M54,33.2 C57.5,29.2 60,24.2 63.5,18.2 C64.5,23.2 65.5,29.8 66,36.2 C70,33.2 74.5,29.2 80,25.2 L69,46.8 L53,46.8 Z"),
                spec("M24.5,29.2 C27.5,33.2 30.5,37.8 33.5,42.6 L36.5,42.6 C34,37.6 31.5,33.6 28,30.6 Z"),
                inner("M50,19.2 L50,42.0"),
                inner("M37.5,23.2 L41.5,42.0"),
                inner("M62.5,23.2 L58.5,42.0"),
                line(QUEEN_CROWN),
                gold(QUEEN_BAND),
                glint(ellipse(50f, 45.2f, 1.6f, 1.25f)),
                glint(ellipse(39.2f, 44.2f, 1.2f, 0.95f)),
                glint(ellipse(60.8f, 44.2f, 1.2f, 0.95f)),
            ) + crownPearl(19.8f, 24.6f, 3.8f) +
                crownPearl(36.5f, 17.5f, 4.0f) +
                crownPearl(50f, 13.8f, 4.4f) +
                crownPearl(63.5f, 17.5f, 4.0f) +
                crownPearl(80.2f, 24.6f, 3.8f),
            Piece.KING to baseParts(33.5f) + listOf(
                fill(KING_STEM),
                shade("M55,51 L62.5,51 C64,59.5 69.5,67 73.5,78 L59.5,78 C58,68 56.5,59 55,51 Z"),
                deep("M37,51 L63,51 L64.5,57.5 Q50,60 35.5,57.5 Z"),
                spec("M30.5,76 C33.5,67 38,60 40.2,53.5 L43.8,53.5 C41.8,60.5 38,67.5 35.5,76 Z"),
                inner("M50,56 L50,75.5"),
                line(KING_STEM),
                fill(KING_COLLAR),
                shade("M54,45.8 C64.5,46.0 70.5,47.0 70.5,49.8 C70.5,52.6 64.5,53.6 54,53.6 Z"),
                rim("M33.5,48.1 Q42,47.3 49,47.6"),
                line(KING_COLLAR),
                fill(KING_DOME),
                shade("M50,22.0 C56.5,22.0 60.5,25.0 61.5,30.5 L50,30.5 Z"),
                line(KING_DOME),
                fill(KING_CROWN),
                shade("M52,26.5 C57.5,23.0 65,21.5 70.5,23.5 C79.5,27.0 79,38.5 71.5,45.8 L52,45.8 Z"),
                spec("M27.5,39.0 C24.5,34.5 25,28.4 30.5,26.2 C34,25.0 37.5,25.6 39,26.6 C34.5,27.4 31,29.4 29.8,33.4 C29,36.4 29.5,38.8 30.5,40.8 C29.5,41.1 28.2,40.4 27.5,39.0 Z"),
                line(KING_CROWN),
                inner("M50,23.5 L50,41.8"),
                inner("M35.5,25.5 C31.5,30.5 32,36.8 35,41.8"),
                inner("M64.5,25.5 C68.5,30.5 68,36.8 65,41.8"),
                gold(KING_BAND),
                glint(ellipse(50f, 44.6f, 1.7f, 1.3f)),
                glint(ellipse(38f, 43.6f, 1.2f, 1.0f)),
                glint(ellipse(62f, 43.6f, 1.2f, 1.0f)),
                fill(KING_CROSS),
                shade("M50,4.8 L54.2,4.8 L52.7,11.2 L59.8,10.2 L59.8,17.0 L52.7,16.0 L53.4,22.4 L50,22.4 Z"),
                lineThin(KING_CROSS),
                gold(ellipse(50f, 13.6f, 2.8f, 2.8f)),
                glint(ellipse(49.0f, 12.6f, 0.95f, 0.95f)),
            ),
        )
    }

    // 3-point cylindrical studio lighting (key left, warm/cool core shadow right, soft bounce rim)
    private val WhiteGradient = Brush.linearGradient(
        0.00f to Color(0xFFFFFDF8),
        0.24f to Color(0xFFFFFFFF),
        0.56f to Color(0xFFFAF0DD),
        0.84f to Color(0xFFDECBB0),
        1.00f to Color(0xFFEADBC4),
        start = Offset(16f, 16f),
        end = Offset(84f, 42f),
    )
    private val WhiteOrbGradient = Brush.radialGradient(
        0.00f to Color(0xFFFFFFFF),
        0.45f to Color(0xFFFFF7E8),
        0.82f to Color(0xFFE5D3B8),
        1.00f to Color(0xFFD4BE9E),
        center = Offset(44f, 31.5f),
        radius = 20f,
    )
    private val WhiteLine = Color(0xFF2D2335)
    private val WhiteInner = Color(0xFF7A6A7D)
    private val WhiteShade = Color(0x388A6E52)
    private val WhiteDeep = Color(0x4D563E2C)
    private val WhiteSpec = Color(0xDBFFFFFF)
    private val WhiteRim = Color(0xE0FFFFFF)
    private val WhiteAccent = Color(0xFF3A2E44)
    private val WhiteEyeStroke = Color(0xFF2D2335)
    private val WhiteGoldStroke = Color(0xFF6B4200)

    private val BlackGradient = Brush.linearGradient(
        0.00f to Color(0xFF6B6485),
        0.24f to Color(0xFF564F6E),
        0.56f to Color(0xFF332E45),
        0.85f to Color(0xFF1A1727),
        1.00f to Color(0xFF332E49),
        start = Offset(16f, 16f),
        end = Offset(84f, 42f),
    )
    private val BlackOrbGradient = Brush.radialGradient(
        0.00f to Color(0xFF766E94),
        0.42f to Color(0xFF48425E),
        0.80f to Color(0xFF252134),
        1.00f to Color(0xFF171422),
        center = Offset(44f, 31.5f),
        radius = 20f,
    )
    private val BlackLine = Color(0xFF100D19)
    private val BlackInner = Color(0x94A69ED0)
    private val BlackShade = Color(0x660A0812)
    private val BlackDeep = Color(0x8506040C)
    private val BlackSpec = Color(0x57C6BFE8)
    private val BlackRim = Color(0x94CEC7EE)
    private val BlackAccent = Color(0xFF0D0B14)
    private val BlackEyeStroke = Color(0xA6C4BCE8)
    private val BlackGoldStroke = Color(0xFF181422)

    private val GoldGradient = Brush.linearGradient(
        0.00f to Color(0xFFFFF4B5),
        0.45f to Color(0xFFFFCA38),
        1.00f to Color(0xFFCE8000),
        start = Offset(30f, 14f),
        end = Offset(70f, 52f),
    )

    private val AmbientShadowColor = Color(0x21000000)
    private val ContactShadowColor = Color(0x42000000)

    private val outline = Stroke(width = 2.75f, join = StrokeJoin.Round, cap = StrokeCap.Round)
    private val thinOutline = Stroke(width = 2.3f, join = StrokeJoin.Round, cap = StrokeCap.Round)
    private val innerStroke = Stroke(width = 1.75f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val rimStroke = Stroke(width = 2.0f, cap = StrokeCap.Round)
    private val goldStrokeStyle = Stroke(width = 1.8f, join = StrokeJoin.Round, cap = StrokeCap.Round)
    private val eyeStrokeStyle = Stroke(width = 1.2f)

    /** Draws [piece] (signed code) inside the square at [topLeft] with side [size]. */
    fun DrawScope.drawPiece(piece: Int, topLeft: Offset, size: Float, alpha: Float = 1f) {
        if (piece == 0) return
        val list = parts[abs(piece)] ?: return
        val white = piece > 0
        val fillBrush = if (white) WhiteGradient else BlackGradient
        val orbBrush = if (white) WhiteOrbGradient else BlackOrbGradient
        val lineColor = if (white) WhiteLine else BlackLine
        val innerColor = if (white) WhiteInner else BlackInner
        val shadeColor = if (white) WhiteShade else BlackShade
        val deepColor = if (white) WhiteDeep else BlackDeep
        val specColor = if (white) WhiteSpec else BlackSpec
        val rimColor = if (white) WhiteRim else BlackRim
        val accentColor = if (white) WhiteAccent else BlackAccent
        val eyeStrokeColor = if (white) WhiteEyeStroke else BlackEyeStroke
        val goldStrokeColor = if (white) WhiteGoldStroke else BlackGoldStroke

        withTransform({
            translate(topLeft.x, topLeft.y)
            scale(size / 100f, size / 100f, pivot = Offset.Zero)
        }) {
            for (part in list) {
                when (part.kind) {
                    Kind.AMBIENT_SHADOW -> drawPath(part.path, AmbientShadowColor, alpha = alpha)
                    Kind.CONTACT_SHADOW -> drawPath(part.path, ContactShadowColor, alpha = alpha)
                    Kind.FILL -> drawPath(part.path, fillBrush, alpha = alpha)
                    Kind.ORB -> drawPath(part.path, orbBrush, alpha = alpha)
                    Kind.SHADE -> drawPath(part.path, shadeColor, alpha = alpha)
                    Kind.DEEP_SHADE -> drawPath(part.path, deepColor, alpha = alpha)
                    Kind.SPEC -> drawPath(part.path, specColor, alpha = alpha)
                    Kind.ACCENT -> drawPath(part.path, accentColor, alpha = alpha)
                    Kind.EYE -> {
                        drawPath(part.path, accentColor, alpha = alpha)
                        drawPath(part.path, eyeStrokeColor, alpha = alpha, style = eyeStrokeStyle)
                    }
                    Kind.GLINT -> drawPath(part.path, Color.White, alpha = alpha)
                    Kind.GOLD -> {
                        drawPath(part.path, GoldGradient, alpha = alpha)
                        drawPath(part.path, goldStrokeColor, alpha = alpha, style = goldStrokeStyle)
                    }
                    Kind.LINE -> drawPath(part.path, lineColor, alpha = alpha, style = outline)
                    Kind.LINE_THIN -> drawPath(part.path, lineColor, alpha = alpha, style = thinOutline)
                    Kind.INNER_LINE -> drawPath(part.path, innerColor, alpha = alpha, style = innerStroke)
                    Kind.RIM_LINE -> drawPath(part.path, rimColor, alpha = alpha, style = rimStroke)
                }
            }
        }
    }
}

/** A single piece as a standalone picture, for menus and lesson cards. */
@Composable
fun PieceIcon(piece: Int, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = minOf(size.width, size.height)
        with(PieceArt) { drawPiece(piece, Offset((size.width - s) / 2, (size.height - s) / 2), s) }
    }
}
