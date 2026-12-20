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
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Nova (slot: beep): slick glossy Astro Pop chibi vinyl astronaut figure with curved glass helmet visor,
 * pastel space suit chest badge, glowing antenna star, and expressive LED visor eyes.
 * Signature move: "Zero-G Orbit" (floats up in a 360° zero-G spin with cosmic star bursts and orbit rings).
 */
internal class BeepArt(d: Float, palette: Int) : PetArt(d) {
    private val suit: List<Color>
    private val ink: Color
    private val visor: Color
    private val glow: Color
    private val starLed: Color
    private val suitTrim: Color

    init {
        when (palette) {
            1 -> {
                // Retro Mint Space Cadet
                suit = listOf(Color(0xFFF0FFF8), Color(0xFFC4F5DF), Color(0xFF88D4B2))
                ink = Color(0xFF1F4E3C); visor = Color(0xFF102820); glow = Color(0xFF8AFF80)
                starLed = Color(0xFFFFB84D); suitTrim = Color(0xFF38B88A)
            }
            2 -> {
                // Stardust Rose
                suit = listOf(Color(0xFFFFF0F6), Color(0xFFFFCCE0), Color(0xFFED98BC))
                ink = Color(0xFF5E2240); visor = Color(0xFF281226); glow = Color(0xFFFF9EE0)
                starLed = Color(0xFF7AF0FF); suitTrim = Color(0xFFE0609A)
            }
            3 -> {
                // Solar Gold Explorer
                suit = listOf(Color(0xFFFFF9DC), Color(0xFFFFE494), Color(0xFFDFB244))
                ink = Color(0xFF563E10); visor = Color(0xFF241B0A); glow = Color(0xFFFFD24D)
                starLed = Color(0xFF7AF0FF); suitTrim = Color(0xFFC98C1E)
            }
            else -> {
                // Lunar Silver & Cyan
                suit = listOf(Color(0xFFFFFFFF), Color(0xFFE0E6F4), Color(0xFFB5C1D9))
                ink = Color(0xFF2C3652); visor = Color(0xFF161D36); glow = Color(0xFF5CF5FF)
                starLed = Color(0xFFFFD84D); suitTrim = Color(0xFF6B7FB8)
            }
        }
    }

    override val face = FaceSpec(mouthY = 0.12f, headTop = -1.1f, ink = ink)
    override val sparkleColor get() = glow
    override val starColor get() = starLed
    override val bobScale = 1.2f

    private val suitMid = suit[1]
    private val suitDark = suit[2]
    private val helmetBrush = Brush.verticalGradient(colors = suit, startY = -0.88f * r, endY = 0.44f * r)
    private val suitBrush = Brush.verticalGradient(colors = suit, startY = 0.28f * r, endY = 0.92f * r)
    private val glowStroke = Stroke(width = 0.085f * 24f * d, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val glowThin = Stroke(width = 0.055f * 24f * d, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val ringStroke = Stroke(width = 2.0f * d, cap = StrokeCap.Round)

    private val suitPath = Path().apply {
        moveTo(-0.46f * r, 0.30f * r)
        lineTo(0.46f * r, 0.30f * r)
        cubicTo(0.64f * r, 0.34f * r, 0.70f * r, 0.56f * r, 0.64f * r, 0.86f * r)
        quadraticTo(0f, 0.94f * r, -0.64f * r, 0.86f * r)
        cubicTo(-0.70f * r, 0.56f * r, -0.64f * r, 0.34f * r, -0.46f * r, 0.30f * r)
        close()
    }
    private val helmetTL = Offset(-0.92f * r, -0.86f * r)
    private val helmetSize = Size(1.84f * r, 1.28f * r)
    private val helmetCorner = CornerRadius(0.62f * r)
    private val visorTL = Offset(-0.68f * r, -0.64f * r)
    private val visorSize = Size(1.36f * r, 0.86f * r)
    private val visorCorner = CornerRadius(0.38f * r)

    private val zig = Path()

    // ---- behaviour ----

    override val specialDur = 2.1f

    override fun specialStart(s: PetSim) {
        s.say(s.lines.special(), 1.8f)
        s.jump(250f)
    }

    override fun specialTick(s: PetSim, prev: Float, t: Float) {
        s.spin = if (t in 0.15f..1.45f) 360f * smooth(0.15f, 1.45f, t) else 0f
        if (crossed(prev, t, 0.35f) || crossed(prev, t, 0.95f)) {
            s.light()
            s.fxBurst(FX_STAR, 4, s.x, s.y - 0.5f * s.r + s.hop, 160f, 0.85f, 5f)
        }
        if (crossed(prev, t, 1.45f)) {
            s.light()
            s.squash.vel -= 5f
            s.fxBurst(FX_PIXEL, 6, s.x, s.y + s.hop, 150f, 0.8f, 3.2f)
            s.burst(P_SPARKLE, 5)
        }
    }

    override fun specialMood(s: PetSim): Mood = if (s.trickT > 1.35f) Mood.HAPPY else Mood.SURPRISED

    override fun workTick(s: PetSim) {
        s.fx(FX_STAR, s.x + (Random.nextFloat() - 0.5f) * s.r * 1.2f, s.y - s.r * 1.3f, (Random.nextFloat() - 0.5f) * 24f, -34f, 1.4f, 4f, spin = 120f, slow = true)
    }

    override fun celebrate(s: PetSim) {
        s.fxBurst(FX_STAR, 5, s.x, s.y - s.r * 0.4f, 180f, 0.9f, 5.5f)
        s.fxBurst(FX_PIXEL, 6, s.x, s.y - s.r * 0.4f, 150f, 0.8f, 3f)
    }

    override fun crumbs(s: PetSim) {
        s.fxBurst(FX_STAR, 4, s.x, s.y + s.hop, 110f, 0.55f, 3.5f)
    }

    override fun angryTick(s: PetSim) {
        s.fxBurst(FX_PIXEL, 5, s.x, s.y - s.r * 1.1f, 130f, 0.6f, 3.5f)
    }

    // ---- drawing ----

    override fun DrawScope.drawFx(variant: Int, alpha: Float) {
        when (variant) {
            FX_STAR -> {
                drawPath(star, starLed.copy(alpha = alpha))
                drawPath(star, ink.copy(alpha = alpha), style = unitOutline)
            }
            FX_PIXEL -> drawCircle(glow.copy(alpha = alpha), radius = 0.7f, center = Offset.Zero)
            else -> drawPath(sparkle, glow.copy(alpha = alpha))
        }
    }

    override fun DrawScope.drawTreat() {
        // Cosmic Star Candy
        drawPath(star, starLed)
        drawPath(star, ink, style = unitOutline)
        drawCircle(Color.White.copy(alpha = 0.75f), radius = 0.22f, center = Offset(-0.12f, -0.12f))
    }

    override fun DrawScope.drawCharacter(s: PetSim, mood: Mood) {
        val t = s.animT
        drawFeet(s, this@BeepArt, suitDark, ink, dx = 0.34f, y = 0.90f, w = 0.36f, h = 0.22f)
        drawArms(s, this@BeepArt, mood, suitMid, ink, ax = 0.64f, ay = 0.44f, len = 0.36f, thick = 0.22f)
        drawSuit(s, mood, t)
        drawAntenna(s, mood, t)
        drawHelmet(s, mood, t)
    }

    private fun DrawScope.drawSuit(s: PetSim, mood: Mood, t: Float) {
        drawPath(suitPath, suitBrush)
        if (mood == Mood.ANGRY) drawPath(suitPath, Color(0xFFFF3B3B).copy(alpha = 0.2f))
        // pastel space belt & chest control badge
        drawRoundRect(suitTrim, topLeft = Offset(-0.56f * r, 0.66f * r), size = Size(1.12f * r, 0.12f * r), cornerRadius = CornerRadius(0.05f * r))
        drawRoundRect(Color.White.copy(alpha = 0.85f), topLeft = Offset(-0.26f * r, 0.43f * r), size = Size(0.52f * r, 0.20f * r), cornerRadius = CornerRadius(0.07f * r))
        drawRoundRect(ink, topLeft = Offset(-0.26f * r, 0.43f * r), size = Size(0.52f * r, 0.20f * r), cornerRadius = CornerRadius(0.07f * r), style = thinStroke)
        val badgeLit = if (s.agentWorking && sin(t * 8f) > 0f) starLed else glow
        drawCircle(badgeLit, radius = 0.055f * r, center = Offset(-0.12f * r, 0.53f * r))
        drawCircle(suitTrim, radius = 0.04f * r, center = Offset(0.05f * r, 0.53f * r))
        drawCircle(suitTrim, radius = 0.04f * r, center = Offset(0.16f * r, 0.53f * r))
        drawPath(suitPath, ink, style = outlineStroke)
    }

    private fun DrawScope.drawHelmet(s: PetSim, mood: Mood, t: Float) {
        // side helmet comms pods
        for (sgn in SIDES) {
            drawCircle(suitTrim, radius = 0.16f * r, center = Offset(sgn * 0.92f * r, -0.20f * r))
            drawCircle(ink, radius = 0.16f * r, center = Offset(sgn * 0.92f * r, -0.20f * r), style = thinStroke)
        }
        drawRoundRect(brush = helmetBrush, topLeft = helmetTL, size = helmetSize, cornerRadius = helmetCorner)
        drawRoundRect(ink, topLeft = helmetTL, size = helmetSize, cornerRadius = helmetCorner, style = outlineStroke)
        // helmet gloss
        drawOval(Color.White.copy(alpha = 0.6f), topLeft = Offset(-0.68f * r, -0.80f * r), size = Size(0.42f * r, 0.14f * r))

        // curved glass visor
        drawRoundRect(visor, topLeft = visorTL, size = visorSize, cornerRadius = visorCorner)
        if (mood == Mood.ANGRY) drawRoundRect(Color(0xFFFF3B3B).copy(alpha = 0.28f), topLeft = visorTL, size = visorSize, cornerRadius = visorCorner)
        drawScreenFace(s, mood, t)
        drawRoundRect(ink, topLeft = visorTL, size = visorSize, cornerRadius = visorCorner, style = thinStroke)
        // curved visor glass glare
        drawArc(
            Color.White.copy(alpha = 0.22f), startAngle = 200f, sweepAngle = 55f, useCenter = false,
            topLeft = Offset(-0.60f * r, -0.58f * r), size = Size(1.20f * r, 0.66f * r), style = thinStroke
        )
    }

    private fun DrawScope.drawAntenna(s: PetSim, mood: Mood, t: Float) {
        val ang = s.antenna.v
        withTransform({
            translate(0f, -0.86f * r)
            rotate(ang * 0.8f, Offset.Zero)
        }) {
            drawLine(ink, Offset.Zero, Offset(0f, -0.34f * r), strokeWidth = 0.08f * r, cap = StrokeCap.Round)
            val on = mood != Mood.SLEEP && (mood != Mood.THINKING || sin(t * 9f) > 0f)
            val flare = if (s.trick == Trick.SPECIAL) sin(s.trickP() * PI_F) else 0f
            if (on) drawCircle(starLed.copy(alpha = 0.35f + flare * 0.3f), radius = 0.24f * r, center = Offset(0f, -0.42f * r))
            unit(0f, -0.42f * r, 0.17f * r * (1f + flare * 0.4f), rot = t * 30f + flare * 180f) {
                drawPath(star, if (on) starLed else starLed.copy(alpha = 0.4f))
                drawPath(star, ink, style = unitOutline)
            }
            if (s.trick == Trick.SPECIAL && s.trickT < 1.5f) {
                val ph = (s.trickT * 1.4f).let { it - it.toInt() }
                val rr = (0.28f + ph * 0.75f) * r
                drawArc(glow.copy(alpha = 1f - ph), startAngle = 210f, sweepAngle = 120f, useCenter = false, topLeft = Offset(-rr, -0.42f * r - rr), size = Size(2f * rr, 2f * rr), style = ringStroke)
            }
        }
    }

    private fun DrawScope.drawScreenFace(s: PetSim, mood: Mood, t: Float) {
        val g = if (mood == Mood.SLEEP) glow.copy(alpha = 0.45f) else glow
        val ex = 0.28f * r
        val ey = -0.22f * r
        val lx = s.lookX * 0.08f * r
        val ly = s.lookY * 0.05f * r
        when {
            mood == Mood.HAPPY -> for (sgn in SIDES) {
                drawArc(g, startAngle = 180f, sweepAngle = 180f, useCenter = false, topLeft = Offset(sgn * ex - 0.13f * r, ey - 0.06f * r), size = Size(0.26f * r, 0.20f * r), style = glowStroke)
            }
            mood == Mood.LOVE -> for (sgn in SIDES) {
                val hs = 0.15f * r * (1f + 0.12f * sin(t * 10f))
                unit(sgn * ex, ey, hs) { drawPath(heart, heartColor) }
            }
            mood == Mood.DIZZY -> for (sgn in SIDES) {
                val c = Offset(sgn * ex, ey)
                drawLine(g, c + Offset(-0.10f * r, -0.10f * r), c + Offset(0.10f * r, 0.10f * r), strokeWidth = 0.075f * r, cap = StrokeCap.Round)
                drawLine(g, c + Offset(0.10f * r, -0.10f * r), c + Offset(-0.10f * r, 0.10f * r), strokeWidth = 0.075f * r, cap = StrokeCap.Round)
            }
            mood == Mood.SLEEP -> for (sgn in SIDES) {
                drawLine(g, Offset(sgn * ex - 0.11f * r, ey), Offset(sgn * ex + 0.11f * r, ey), strokeWidth = 0.075f * r, cap = StrokeCap.Round)
            }
            mood == Mood.SURPRISED -> for (sgn in SIDES) {
                drawCircle(g, radius = 0.12f * r, center = Offset(sgn * ex + lx, ey + ly), style = glowThin)
                drawCircle(g, radius = 0.04f * r, center = Offset(sgn * ex + lx, ey + ly))
            }
            mood == Mood.ANGRY -> for (sgn in SIDES) {
                withTransform({ translate(sgn * ex, ey); rotate(-sgn * 20f, Offset.Zero) }) {
                    drawRoundRect(g, topLeft = Offset(-0.14f * r, -0.05f * r), size = Size(0.28f * r, 0.11f * r), cornerRadius = CornerRadius(0.05f * r))
                }
            }
            else -> {
                val open = max(0.12f, (1f - s.blink) * (1f - s.yawn * 0.6f))
                val h = 0.26f * r * open
                for (sgn in SIDES) {
                    drawRoundRect(g.copy(alpha = 0.22f), topLeft = Offset(sgn * ex + lx - 0.12f * r, ey + ly - h / 2f - 0.03f * r), size = Size(0.24f * r, h + 0.06f * r), cornerRadius = CornerRadius(0.07f * r))
                    drawRoundRect(g, topLeft = Offset(sgn * ex + lx - 0.08f * r, ey + ly - h / 2f), size = Size(0.16f * r, h), cornerRadius = CornerRadius(0.06f * r))
                }
            }
        }

        // mouth row inside visor
        val my = 0.06f * r
        val open = max(s.yawn, s.mouthOpen)
        when {
            mood == Mood.THINKING -> {
                drawRoundRect(g.copy(alpha = 0.28f), topLeft = Offset(-0.34f * r, my - 0.045f * r), size = Size(0.68f * r, 0.09f * r), cornerRadius = CornerRadius(0.045f * r))
                val p = (t * 0.9f).let { it - it.toInt() }
                drawRoundRect(g, topLeft = Offset(-0.34f * r + p * 0.46f * r, my - 0.045f * r), size = Size(0.22f * r, 0.09f * r), cornerRadius = CornerRadius(0.045f * r))
            }
            open > 0.05f -> drawRoundRect(g, topLeft = Offset(-0.11f * r, my - 0.04f * r), size = Size(0.22f * r, (0.05f + 0.15f * open) * r), cornerRadius = CornerRadius(0.05f * r))
            mood == Mood.HAPPY || mood == Mood.LOVE -> drawArc(g, startAngle = 0f, sweepAngle = 180f, useCenter = true, topLeft = Offset(-0.16f * r, my - 0.10f * r), size = Size(0.32f * r, 0.22f * r))
            mood == Mood.SURPRISED -> drawCircle(g, radius = 0.06f * r, center = Offset(0f, my + 0.01f * r), style = glowThin)
            mood == Mood.DIZZY || mood == Mood.ANGRY -> {
                zig.reset()
                zig.moveTo(-0.18f * r, my)
                for (k in 1..4) zig.lineTo(-0.18f * r + k * 0.09f * r, my + (if (k % 2 == 1) -0.045f else 0.045f) * r)
                drawPath(zig, g, style = glowThin)
            }
            mood == Mood.SLEEP -> drawCircle(g, radius = 0.035f * r, center = Offset(0f, my))
            else -> drawArc(g, startAngle = 20f, sweepAngle = 140f, useCenter = false, topLeft = Offset(-0.14f * r, my - 0.11f * r), size = Size(0.28f * r, 0.18f * r), style = glowThin)
        }
        if (mood == Mood.SLEEP) unit(0.46f * r, -0.44f * r, 0.075f * r) { drawPath(zPath, g, style = zStroke) }
    }

    private companion object {
        const val FX_STAR = 1
        const val FX_PIXEL = 2
        val SIDES = floatArrayOf(-1f, 1f)
    }
}
