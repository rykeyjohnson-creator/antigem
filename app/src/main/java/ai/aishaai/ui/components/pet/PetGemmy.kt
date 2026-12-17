package ai.aishaai.ui.components.pet

import androidx.compose.ui.geometry.CornerRadius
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
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Nia (slot: gemmy): stylish chibi companion girl with pastel hoodie, bouncy hair bun, bangs & side locks,
 * over-ear glowing Pop headphones with star emblem, and chunky sneakers.
 * Signature move: "Idol Pop" (idol wave, star glow flare, and sparkle shower).
 */
internal class GemmyArt(d: Float, palette: Int) : PetArt(d) {
    private val hoodie: List<Color>
    private val hair: List<Color>
    private val skin: Color
    private val skinShadow: Color
    private val headphoneCup: Color
    private val glow: Color
    private val sneaker: Color
    private val ink: Color

    init {
        when (palette) {
            1 -> {
                // Mint Pastel
                hoodie = listOf(Color(0xFFD6FFF0), Color(0xFF7BE8C4), Color(0xFF36B892))
                hair = listOf(Color(0xFF6B5372), Color(0xFF4C3952), Color(0xFF35263B))
                skin = Color(0xFFFFE6D8); skinShadow = Color(0xFFF0C4B0)
                headphoneCup = Color(0xFFFFFBF7); glow = Color(0xFF5CF5C8)
                sneaker = Color(0xFF38B894); ink = Color(0xFF1F3E37)
            }
            2 -> {
                // Sunset Coral
                hoodie = listOf(Color(0xFFFFDFD3), Color(0xFFFF9B84), Color(0xFFE85E6E))
                hair = listOf(Color(0xFF8C484A), Color(0xFF632F32), Color(0xFF441E22))
                skin = Color(0xFFFFE0C8); skinShadow = Color(0xFFEBBCA0)
                headphoneCup = Color(0xFFFFF9F2); glow = Color(0xFFFFDE6A)
                sneaker = Color(0xFFE85E6E); ink = Color(0xFF4D202C)
            }
            3 -> {
                // Midnight Neon
                hoodie = listOf(Color(0xFF4E558A), Color(0xFF30345E), Color(0xFF1D1F3D))
                hair = listOf(Color(0xFF38427D), Color(0xFF232954), Color(0xFF151836))
                skin = Color(0xFFFFE6DB); skinShadow = Color(0xFFEAC2B4)
                headphoneCup = Color(0xFF24284A); glow = Color(0xFF5FF5FF)
                sneaker = Color(0xFF30345E); ink = Color(0xFF12142B)
            }
            else -> {
                // Lavender Pop (Classic)
                hoodie = listOf(Color(0xFFD9CFFF), Color(0xFFA690FF), Color(0xFF745CE3))
                hair = listOf(Color(0xFF5D468C), Color(0xFF412F66), Color(0xFF2B1E47))
                skin = Color(0xFFFFE4D6); skinShadow = Color(0xFFF2C6B4)
                headphoneCup = Color(0xFFFFFFFF); glow = Color(0xFFFFD45E)
                sneaker = Color(0xFF745CE3); ink = Color(0xFF2A2254)
            }
        }
    }

    override val face = FaceSpec(
        eyeY = -0.20f, eyeDX = 0.31f, eyeW = 0.165f, eyeH = 0.195f,
        mouthY = 0.13f, mouthScale = 0.82f,
        cheekY = -0.01f, cheekDX = 0.50f, headTop = -0.95f, ink = ink
    )
    override val starColor = glow
    override val sparkleColor = glow

    private val hoodieMid = hoodie[1]
    private val hoodieDark = hoodie[2]
    private val hairMid = hair[1]
    private val hairDark = hair[2]
    private val hoodieBrush = Brush.verticalGradient(colors = hoodie, startY = 0.22f * r, endY = 0.92f * r)
    private val hairBrush = Brush.verticalGradient(colors = hair, startY = -0.92f * r, endY = 0.35f * r)
    private val bandStroke = Stroke(width = 0.13f * r, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val bandInkStroke = Stroke(width = 0.17f * r, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val stringStroke = Stroke(width = 0.055f * r, cap = StrokeCap.Round)

    private val hoodiePath = Path().apply {
        moveTo(-0.36f * r, 0.24f * r)
        lineTo(0.36f * r, 0.24f * r)
        cubicTo(0.56f * r, 0.28f * r, 0.64f * r, 0.52f * r, 0.60f * r, 0.86f * r)
        quadraticTo(0f, 0.94f * r, -0.60f * r, 0.86f * r)
        cubicTo(-0.64f * r, 0.52f * r, -0.56f * r, 0.28f * r, -0.36f * r, 0.24f * r)
        close()
    }
    private val pocketPath = Path().apply {
        moveTo(-0.34f * r, 0.58f * r)
        lineTo(0.34f * r, 0.58f * r)
        lineTo(0.38f * r, 0.82f * r)
        quadraticTo(0f, 0.86f * r, -0.38f * r, 0.82f * r)
        close()
    }
    private val headPath = Path().apply {
        moveTo(0f, -0.82f * r)
        cubicTo(0.56f * r, -0.82f * r, 0.78f * r, -0.52f * r, 0.78f * r, -0.14f * r)
        cubicTo(0.78f * r, 0.20f * r, 0.44f * r, 0.34f * r, 0f, 0.34f * r)
        cubicTo(-0.44f * r, 0.34f * r, -0.78f * r, 0.20f * r, -0.78f * r, -0.14f * r)
        cubicTo(-0.78f * r, -0.52f * r, -0.56f * r, -0.82f * r, 0f, -0.82f * r)
        close()
    }
    private val backHairPath = Path().apply {
        moveTo(0f, -0.88f * r)
        cubicTo(0.66f * r, -0.88f * r, 0.88f * r, -0.44f * r, 0.84f * r, 0.16f * r)
        quadraticTo(0.74f * r, 0.40f * r, 0.52f * r, 0.36f * r)
        lineTo(-0.52f * r, 0.36f * r)
        quadraticTo(-0.74f * r, 0.40f * r, -0.84f * r, 0.16f * r)
        cubicTo(-0.88f * r, -0.44f * r, -0.66f * r, -0.88f * r, 0f, -0.88f * r)
        close()
    }
    private val bangsPath = Path().apply {
        moveTo(-0.78f * r, -0.22f * r)
        cubicTo(-0.80f * r, -0.60f * r, -0.48f * r, -0.86f * r, 0f, -0.86f * r)
        cubicTo(0.48f * r, -0.86f * r, 0.80f * r, -0.60f * r, 0.78f * r, -0.22f * r)
        // right side lock framing cheek
        quadraticTo(0.76f * r, 0.18f * r, 0.62f * r, 0.28f * r)
        quadraticTo(0.60f * r, -0.14f * r, 0.52f * r, -0.44f * r)
        // cute parted bangs above eye level (-0.42f * r)
        quadraticTo(0.28f * r, -0.40f * r, 0.14f * r, -0.52f * r)
        quadraticTo(0.04f * r, -0.38f * r, -0.05f * r, -0.46f * r)
        quadraticTo(-0.18f * r, -0.38f * r, -0.34f * r, -0.50f * r)
        quadraticTo(-0.46f * r, -0.38f * r, -0.54f * r, -0.42f * r)
        // left side lock framing cheek
        quadraticTo(-0.60f * r, -0.14f * r, -0.62f * r, 0.28f * r)
        quadraticTo(-0.76f * r, 0.18f * r, -0.78f * r, -0.22f * r)
        close()
    }
    private val headbandPath = Path().apply {
        moveTo(-0.82f * r, -0.22f * r)
        cubicTo(-0.84f * r, -0.78f * r, -0.46f * r, -0.96f * r, 0f, -0.96f * r)
        cubicTo(0.46f * r, -0.96f * r, 0.84f * r, -0.78f * r, 0.82f * r, -0.22f * r)
    }
    private val stringPath = Path()

    // ---- behaviour ----

    override val specialDur = 1.8f

    override fun specialStart(s: PetSim) {
        s.say(s.lines.special(), 1.8f)
        s.jump(240f)
    }

    override fun specialTick(s: PetSim, prev: Float, t: Float) {
        if (crossed(prev, t, 0.35f)) {
            s.light()
            for (i in 0 until 8) {
                val a = i * PI_F / 4f
                s.fx(FX_GLINT, s.x, s.y - s.r * 0.5f + s.hop, cos(a) * 170f, sin(a) * 170f, 0.8f, 5f, drag = 2.5f, spin = 240f)
            }
        }
        if (crossed(prev, t, 0.95f)) {
            s.burst(P_SPARKLE, 6)
            s.burst(P_HEART, 2)
        }
    }

    override fun celebrate(s: PetSim) {
        s.burst(P_SPARKLE, 5)
    }

    override fun crumbs(s: PetSim) {
        s.fxBurst(FX_GLINT, 4, s.x, s.y + s.hop, 90f, 0.5f, 3f)
    }

    override fun DrawScope.drawTreat() {
        // Star Macaron / Cookie
        drawPath(star, Color(0xFFFFC966))
        drawPath(star, ink, style = unitOutline)
        drawCircle(Color(0xFFFFE7A6), radius = 0.24f, center = Offset.Zero)
        drawCircle(Color(0xFF9A5A1E), radius = 0.08f, center = Offset(-0.16f, -0.06f))
        drawCircle(Color(0xFF9A5A1E), radius = 0.07f, center = Offset(0.18f, 0.14f))
        drawCircle(Color(0xFFFF7AA8), radius = 0.07f, center = Offset(0.06f, -0.18f))
    }

    // ---- drawing ----

    override fun DrawScope.drawCharacter(s: PetSim, mood: Mood) {
        val t = s.animT
        drawBun(s, t)
        drawPath(backHairPath, hairDark)
        drawPath(backHairPath, ink, style = outlineStroke)
        drawSneakers(s)
        drawSleeves(s, mood)
        drawHoodie(s, mood, t)
        drawHead(s, mood)
        drawHeadphones(s, mood, t)
    }

    private fun DrawScope.drawBun(s: PetSim, t: Float) {
        val sway = s.antenna.v * 0.35f + sin(t * 2.1f) * 3f
        withTransform({
            translate(0.50f * r, -0.78f * r)
            rotate(sway, Offset.Zero)
        }) {
            drawCircle(hairMid, radius = 0.27f * r, center = Offset(0.06f * r, -0.14f * r))
            drawCircle(ink, radius = 0.27f * r, center = Offset(0.06f * r, -0.14f * r), style = outlineStroke)
            drawCircle(Color.White.copy(alpha = 0.28f), radius = 0.09f * r, center = Offset(-0.02f * r, -0.24f * r))
            // cute scrunchie ribbon
            drawOval(hoodieMid, topLeft = Offset(-0.16f * r, -0.04f * r), size = Size(0.32f * r, 0.12f * r))
            drawOval(ink, topLeft = Offset(-0.16f * r, -0.04f * r), size = Size(0.32f * r, 0.12f * r), style = thinStroke)
        }
    }

    private fun DrawScope.drawSneakers(s: PetSim) {
        val t = s.animT
        for (side in 0..1) {
            val sgn = if (side == 0) -1f else 1f
            val lift = if (s.trick == Trick.WANDER) max(0f, sin(t * 11f + side * PI_F)) * 0.12f * r else 0f
            val dangle = if (s.held) 0.10f * r else 0f
            val swing = s.legs.v + if (s.held) sin(t * 9f + side * PI_F) * 6f else 0f
            withTransform({
                translate(sgn * 0.28f * r, 0.90f * r + dangle - lift)
                rotate(swing, Offset(0f, -0.35f * r))
            }) {
                drawRoundRect(sneaker, topLeft = Offset(-0.17f * r, -0.10f * r), size = Size(0.34f * r, 0.21f * r), cornerRadius = CornerRadius(0.10f * r))
                // white sole stripe
                drawRoundRect(Color.White, topLeft = Offset(-0.17f * r, 0.04f * r), size = Size(0.34f * r, 0.07f * r), cornerRadius = CornerRadius(0.04f * r))
                drawRoundRect(ink, topLeft = Offset(-0.17f * r, -0.10f * r), size = Size(0.34f * r, 0.21f * r), cornerRadius = CornerRadius(0.10f * r), style = thinStroke)
            }
        }
    }

    private fun DrawScope.drawSleeves(s: PetSim, mood: Mood) {
        val idolExtra = if (s.trick == Trick.SPECIAL) -75f * sin(s.trickP() * PI_F) else 0f
        for (side in 0..1) {
            val sgn = if (side == 0) -1f else 1f
            val ang = armAngle(s, mood, side) + (if (side == 1) idolExtra else idolExtra * 0.4f)
            withTransform({
                translate(sgn * 0.56f * r, 0.36f * r)
                scale(sgn, 1f, Offset.Zero)
                rotate(ang, Offset.Zero)
            }) {
                // hoodie sleeve
                drawRoundRect(hoodieMid, topLeft = Offset(-0.04f * r, -0.12f * r), size = Size(0.36f * r, 0.24f * r), cornerRadius = CornerRadius(0.11f * r))
                drawRoundRect(ink, topLeft = Offset(-0.04f * r, -0.12f * r), size = Size(0.36f * r, 0.24f * r), cornerRadius = CornerRadius(0.11f * r), style = thinStroke)
                // cute peach hand at cuff
                drawCircle(skin, radius = 0.095f * r, center = Offset(0.33f * r, 0f))
                drawCircle(ink, radius = 0.095f * r, center = Offset(0.33f * r, 0f), style = thinStroke)
            }
        }
    }

    private fun DrawScope.drawHoodie(s: PetSim, mood: Mood, t: Float) {
        drawPath(hoodiePath, hoodieBrush)
        if (mood == Mood.ANGRY) drawPath(hoodiePath, Color(0xFFFF3B3B).copy(alpha = 0.22f))
        drawPath(pocketPath, hoodieDark.copy(alpha = 0.35f))
        drawPath(pocketPath, ink.copy(alpha = 0.45f), style = thinStroke)
        drawPath(hoodiePath, ink, style = outlineStroke)
        // collar rim
        drawOval(hoodie[0], topLeft = Offset(-0.34f * r, 0.22f * r), size = Size(0.68f * r, 0.16f * r))
        drawOval(ink, topLeft = Offset(-0.34f * r, 0.22f * r), size = Size(0.68f * r, 0.16f * r), style = thinStroke)
        // bouncy hoodie drawstrings
        val sway = s.antenna.v * 0.005f * r + sin(t * 2.3f) * 0.02f * r
        for (sgn in SIDES) {
            stringPath.reset()
            stringPath.moveTo(sgn * 0.14f * r, 0.34f * r)
            stringPath.quadraticTo(sgn * 0.16f * r + sway * 0.5f, 0.47f * r, sgn * 0.15f * r + sway, 0.57f * r)
            drawPath(stringPath, Color.White, style = stringStroke)
            drawCircle(glow, radius = 0.038f * r, center = Offset(sgn * 0.15f * r + sway, 0.58f * r))
        }
    }

    private fun DrawScope.drawHead(s: PetSim, mood: Mood) {
        drawPath(headPath, skin)
        drawOval(skinShadow.copy(alpha = 0.45f), topLeft = Offset(-0.46f * r, 0.14f * r), size = Size(0.92f * r, 0.18f * r))
        if (mood == Mood.ANGRY) drawPath(headPath, Color(0xFFFF3B3B).copy(alpha = 0.16f))
        drawPath(headPath, ink, style = outlineStroke)
        drawFace(s, this@GemmyArt, mood)
        drawPath(bangsPath, hairBrush)
        drawPath(bangsPath, ink, style = outlineStroke)
        // hair gloss highlight
        drawArc(
            Color.White.copy(alpha = 0.35f), startAngle = 210f, sweepAngle = 60f, useCenter = false,
            topLeft = Offset(-0.56f * r, -0.78f * r), size = Size(1.12f * r, 0.45f * r), style = thinStroke
        )
    }

    private fun DrawScope.drawHeadphones(s: PetSim, mood: Mood, t: Float) {
        drawPath(headbandPath, ink, style = bandInkStroke)
        drawPath(headbandPath, headphoneCup, style = bandStroke)
        val flare = if (s.trick == Trick.SPECIAL) sin(s.trickP() * PI_F) else 0f
        val pulse = when (mood) {
            Mood.THINKING -> 0.55f + 0.45f * sin(t * 7f)
            Mood.SLEEP -> 0.2f
            else -> 0.45f + 0.12f * sin(t * 2.2f)
        } + flare * 0.55f
        for (sgn in SIDES) {
            val cx = sgn * 0.80f * r
            val cy = -0.20f * r
            // glowing halo when active/special
            drawCircle(glow.copy(alpha = (0.35f * pulse).coerceAtMost(0.7f)), radius = 0.32f * r * (0.9f + flare * 0.35f), center = Offset(cx, cy))
            // cushion & outer cup
            drawOval(hoodieDark, topLeft = Offset(cx - 0.16f * r, cy - 0.24f * r), size = Size(0.32f * r, 0.48f * r))
            drawOval(headphoneCup, topLeft = Offset(cx - 0.14f * r, cy - 0.21f * r), size = Size(0.28f * r, 0.42f * r))
            drawOval(ink, topLeft = Offset(cx - 0.14f * r, cy - 0.21f * r), size = Size(0.28f * r, 0.42f * r), style = thinStroke)
            // star emblem on ear cup
            unit(cx + sgn * 0.02f * r, cy, 0.11f * r * (1f + flare * 0.25f), rot = flare * 180f) {
                drawPath(star, glow)
                drawPath(star, ink, style = unitOutline)
            }
        }
    }

    private companion object {
        val SIDES = floatArrayOf(-1f, 1f)
    }
}
