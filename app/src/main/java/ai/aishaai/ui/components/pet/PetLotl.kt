package ai.aishaai.ui.components.pet

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Beat (slot: lotl): Retro-Pop vinyl DJ designer toy with glossy rounded body, bouncy synth-bunny antennae,
 * pastel pop stripes, side DJ speaker cups, glowing cheek dots, and floating music notes.
 * Signature move: "Bass Drop" (crouches, drops the beat with a spin/jump, sonic bubble ring, and music note burst).
 */
internal class LotlArt(d: Float, palette: Int) : PetArt(d) {
    private val vinyl: List<Color>
    private val accent: Color
    private val stripeA: Color
    private val stripeB: Color
    private val noteColor: Color
    private val ink: Color

    init {
        when (palette) {
            1 -> {
                // Wild Neon Mint Pop
                vinyl = listOf(Color(0xFFF4FFF7), Color(0xFFC8F7D4), Color(0xFF7CE09E))
                accent = Color(0xFF14B896); stripeA = Color(0xFFFF7A6B); stripeB = Color(0xFFFFE259)
                noteColor = Color(0xFF34E0A8); ink = Color(0xFF1A4731)
            }
            2 -> {
                // Gold Retro Sunset
                vinyl = listOf(Color(0xFFFFFBF0), Color(0xFFFFE4A0), Color(0xFFF5B642))
                accent = Color(0xFFFF6E3A); stripeA = Color(0xFF56C8FF); stripeB = Color(0xFFFF62A8)
                noteColor = Color(0xFFFFAD3B); ink = Color(0xFF57300E)
            }
            3 -> {
                // Cyber Blue Pop
                vinyl = listOf(Color(0xFFF2F8FF), Color(0xFFC6E0FF), Color(0xFF82B6FF))
                accent = Color(0xFF4760FF); stripeA = Color(0xFF5CF5FF); stripeB = Color(0xFFFF7EB8)
                noteColor = Color(0xFF5CF5FF); ink = Color(0xFF19295C)
            }
            else -> {
                // Pink Bubblegum Pop
                vinyl = listOf(Color(0xFFFFF5F9), Color(0xFFFFD4E6), Color(0xFFFF98C2))
                accent = Color(0xFFFF4788); stripeA = Color(0xFF5CF2C8); stripeB = Color(0xFFFFE066)
                noteColor = Color(0xFFFF5C9B); ink = Color(0xFF4A1836)
            }
        }
    }

    override val face = FaceSpec(
        eyeY = -0.14f, eyeDX = 0.34f, eyeW = 0.145f, eyeH = 0.175f,
        mouthY = 0.16f, mouthScale = 1.0f,
        cheekY = 0.04f, cheekDX = 0.54f, plainEyes = true, headTop = -0.95f,
        pupil = Color(0xFF20162B), cheek = accent, ink = ink
    )
    override val sparkleColor = noteColor

    private val vinylMid = vinyl[1]
    private val vinylDark = vinyl[2]
    private val bodyBrush = Brush.verticalGradient(colors = vinyl, startY = -0.86f * r, endY = 0.94f * r)

    private val bodyPath = Path().apply {
        moveTo(0f, -0.82f * r)
        cubicTo(0.68f * r, -0.82f * r, 0.98f * r, -0.46f * r, 0.98f * r, 0.12f * r)
        cubicTo(0.98f * r, 0.70f * r, 0.62f * r, 0.94f * r, 0f, 0.94f * r)
        cubicTo(-0.62f * r, 0.94f * r, -0.98f * r, 0.70f * r, -0.98f * r, 0.12f * r)
        cubicTo(-0.98f * r, -0.46f * r, -0.68f * r, -0.82f * r, 0f, -0.82f * r)
        close()
    }
    /** Vinyl synth-bunny ear antenna around its base (0, 0). */
    private val earPath = Path().apply {
        moveTo(-0.15f * r, 0.04f * r)
        cubicTo(-0.18f * r, -0.35f * r, -0.06f * r, -0.66f * r, 0.06f * r, -0.66f * r)
        cubicTo(0.18f * r, -0.66f * r, 0.22f * r, -0.32f * r, 0.15f * r, 0.04f * r)
        close()
    }
    private val earPad = Path().apply {
        moveTo(-0.06f * r, -0.06f * r)
        cubicTo(-0.08f * r, -0.30f * r, -0.02f * r, -0.50f * r, 0.05f * r, -0.50f * r)
        cubicTo(0.10f * r, -0.50f * r, 0.12f * r, -0.28f * r, 0.07f * r, -0.06f * r)
        close()
    }
    private val note = Path().apply {
        addOval(Rect(-0.75f, 0.2f, 0.05f, 0.85f))
        moveTo(-0.05f, 0.5f)
        lineTo(-0.05f, -0.9f)
        lineTo(0.62f, -0.6f)
        lineTo(0.62f, -0.32f)
        lineTo(0.05f, -0.58f)
        lineTo(0.05f, 0.5f)
        close()
    }

    // ---- behaviour ----

    override val specialDur = 2.0f

    override fun poseTarget(s: PetSim, mood: Mood): Float = when (mood) {
        Mood.HAPPY, Mood.LOVE -> 1f
        Mood.ANGRY, Mood.SURPRISED -> 0.7f
        Mood.SLEEP -> -0.6f
        else -> 0f
    }

    override fun specialMood(s: PetSim): Mood = if (s.trickT < 0.55f) Mood.SURPRISED else Mood.HAPPY

    override fun specialStart(s: PetSim) {
        s.say(s.lines.special(), 1.3f)
        s.squash.vel += 5f
    }

    override fun specialTick(s: PetSim, prev: Float, t: Float) {
        if (t in 0.55f..1.45f) {
            val p = smooth(0.55f, 1.45f, t)
            s.spin = 360f * p
        } else {
            s.spin = 0f
        }
        if (crossed(prev, t, 0.55f)) {
            s.say(s.lines.special2(), 1.3f)
            s.jump(270f)
            s.squash.vel -= 7f
            s.light()
            for (i in 0 until 6) {
                val a = i * 2f * PI_F / 6f
                s.fx(FX_NOTE, s.x, s.y + s.hop, cos(a) * 140f, sin(a) * 140f - 40f, 1.1f, 5f, drag = 1.8f, wobble = 14f, rot = (Random.nextFloat() - 0.5f) * 30f)
            }
            s.fxBurst(FX_RING, 4, s.x, s.y + s.hop, 150f, 0.9f, 4.5f)
            s.burst(P_SPARKLE, 5)
        }
    }

    override fun workTick(s: PetSim) {
        s.fx(FX_NOTE, s.x + (Random.nextFloat() - 0.5f) * s.r * 1.4f, s.y - s.r * 0.9f, (Random.nextFloat() - 0.5f) * 20f, -38f, 1.6f, 4.5f, wobble = 18f, slow = true)
    }

    override fun celebrate(s: PetSim) {
        s.fxBurst(FX_NOTE, 6, s.x, s.y - s.r * 0.4f, 160f, 1.1f, 5f, upBias = 70f)
    }

    override fun crumbs(s: PetSim) {
        s.fxBurst(FX_RING, 3, s.x, s.y + s.hop, 70f, 0.6f, 3.5f, upBias = 30f)
    }

    override fun angryTick(s: PetSim) {
        s.fxBurst(FX_RING, 4, s.x, s.y - s.r * 0.5f, 130f, 0.7f, 4f)
    }

    // ---- drawing ----

    override fun DrawScope.drawFx(variant: Int, alpha: Float) {
        when (variant) {
            FX_NOTE -> drawPath(note, noteColor.copy(alpha = alpha))
            FX_RING -> {
                drawCircle(stripeA.copy(alpha = alpha * 0.2f), radius = 1f, center = Offset.Zero)
                drawCircle(noteColor.copy(alpha = alpha * 0.9f), radius = 1f, center = Offset.Zero, style = unitThin)
                drawCircle(Color.White.copy(alpha = alpha * 0.85f), radius = 0.24f, center = Offset(-0.36f, -0.36f))
            }
            else -> drawPath(sparkle, sparkleColor.copy(alpha = alpha))
        }
    }

    override fun DrawScope.drawTreat() {
        // Retro Pop Vinyl Disc / Candy
        drawCircle(Color(0xFF2B2440), radius = 0.88f, center = Offset.Zero)
        drawCircle(accent, radius = 0.36f, center = Offset.Zero)
        drawCircle(Color.White, radius = 0.12f, center = Offset.Zero)
        drawArc(Color.White.copy(alpha = 0.45f), startAngle = 200f, sweepAngle = 55f, useCenter = false, topLeft = Offset(-0.68f, -0.68f), size = Size(1.36f, 1.36f), style = unitThin)
        drawCircle(ink, radius = 0.88f, center = Offset.Zero, style = unitOutline)
    }

    override fun DrawScope.drawCharacter(s: PetSim, mood: Mood) {
        val t = s.animT
        drawFeet(s, this@LotlArt, vinylDark, ink, dx = 0.40f, y = 0.88f, w = 0.36f, h = 0.24f)
        drawEars(s, mood, t)
        drawPath(bodyPath, bodyBrush)
        // colorful Pop racing stripes on torso bottom
        drawRoundRect(stripeA, topLeft = Offset(-0.56f * r, 0.56f * r), size = Size(1.12f * r, 0.11f * r), cornerRadius = CornerRadius(0.05f * r))
        drawRoundRect(stripeB, topLeft = Offset(-0.46f * r, 0.72f * r), size = Size(0.92f * r, 0.10f * r), cornerRadius = CornerRadius(0.05f * r))
        if (mood == Mood.ANGRY) drawPath(bodyPath, Color(0xFFFF3B3B).copy(alpha = 0.2f))
        drawPath(bodyPath, ink, style = outlineStroke)
        // vinyl gloss
        drawOval(Color.White.copy(alpha = 0.65f), topLeft = Offset(-0.66f * r, -0.68f * r), size = Size(0.36f * r, 0.16f * r))
        // DJ speaker cups on sides
        drawSpeakers(s, mood, t)
        drawArms(s, this@LotlArt, mood, vinylMid, ink, ax = 0.88f, ay = 0.28f, len = 0.32f, thick = 0.20f)
        drawFace(s, this@LotlArt, mood)
        // cute glowing cheek dots
        for (sgn in SIDES) {
            drawCircle(Color.White.copy(alpha = 0.75f), radius = 0.035f * r, center = Offset(sgn * 0.56f * r, 0.08f * r))
        }
        // floating mini music note while happy / dancing / thinking
        if (mood == Mood.THINKING || mood == Mood.HAPPY || s.trick == Trick.DANCE) {
            val bob = sin(t * 4f) * 0.08f * r
            unit(0.95f * r, -0.78f * r + bob, 0.17f * r, rot = sin(t * 3f) * 12f) {
                drawPath(note, noteColor)
                drawPath(note, ink, style = unitOutline)
            }
        }
    }

    private fun DrawScope.drawEars(s: PetSim, mood: Mood, t: Float) {
        val bounce = sin(t * 3.4f) * 5f + s.pose.v * 6f
        val droop = if (mood == Mood.SLEEP) 20f else if (mood == Mood.ANGRY) 14f else 0f
        for (side in 0..1) {
            val sgn = if (side == 0) -1f else 1f
            val ang = 12f + droop + bounce * (if (side == 0) 1f else -0.8f) + s.antenna.v * 0.45f * sgn
            withTransform({
                translate(sgn * 0.42f * r, -0.74f * r)
                scale(sgn, 1f, Offset.Zero)
                rotate(ang, Offset.Zero)
            }) {
                drawPath(earPath, vinylMid)
                drawPath(earPad, if (side == 0) stripeA else stripeB)
                drawPath(earPath, ink, style = outlineStroke)
            }
        }
    }

    private fun DrawScope.drawSpeakers(s: PetSim, mood: Mood, t: Float) {
        val bass = if (s.trick == Trick.DANCE || s.trick == Trick.SPECIAL || mood == Mood.HAPPY) 1f + 0.12f * sin(t * 14f) else 1f
        for (sgn in SIDES) {
            val cx = sgn * 0.96f * r
            val cy = -0.10f * r
            drawCircle(accent, radius = 0.22f * r * bass, center = Offset(cx, cy))
            drawCircle(stripeA, radius = 0.11f * r * bass, center = Offset(cx, cy))
            drawCircle(ink, radius = 0.22f * r * bass, center = Offset(cx, cy), style = thinStroke)
        }
    }

    private companion object {
        const val FX_NOTE = 1
        const val FX_RING = 2
        val SIDES = floatArrayOf(-1f, 1f)
    }
}
