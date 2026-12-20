package ai.aishaai.ui.components.pet

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.sin
import kotlin.random.Random

/**
 * Poppy (slot: mist): glossy kawaii Boba Milk-Tea Pop cup with sloshing milk-tea fill, gently bobbing chewy
 * tapioca pearls, whipped cream dome cap, striped straw, and pastel feet/arms.
 * Signature move: "Pop Fizz!" (shakes with fizz, then pops out pastel bubbles and boba sparkles).
 */
internal class MistArt(d: Float, palette: Int) : PetArt(d) {
    private val tea: List<Color>
    private val pearl: Color
    private val straw: Color
    private val cream: Color
    private val ink: Color
    private val glow: Color

    init {
        when (palette) {
            1 -> {
                // Mint Matcha Latte
                tea = listOf(Color(0xFFDCFFE8), Color(0xFF9BE8B8), Color(0xFF56C284))
                pearl = Color(0xFF28332B); straw = Color(0xFFFF85A6); cream = Color(0xFFFFFFFF)
                ink = Color(0xFF215239); glow = Color(0xFFA8FFE0)
            }
            2 -> {
                // Lilac Taro Milk Tea
                tea = listOf(Color(0xFFF3E4FF), Color(0xFFD5B4FF), Color(0xFFAD82F0))
                pearl = Color(0xFF33234D); straw = Color(0xFFFFD45E); cream = Color(0xFFFFF8FF)
                ink = Color(0xFF472F6E); glow = Color(0xFFE6D0FF)
            }
            3 -> {
                // Pumpkin / Thai Mango Tea
                tea = listOf(Color(0xFFFFE6C4), Color(0xFFFFB670), Color(0xFFF0803E))
                pearl = Color(0xFF3D2215); straw = Color(0xFF4AD9C8); cream = Color(0xFFFFFAF2)
                ink = Color(0xFF6B3214); glow = Color(0xFFFFD49E)
            }
            else -> {
                // Classic Brown Sugar Milk Tea
                tea = listOf(Color(0xFFFFF0DC), Color(0xFFEBC092), Color(0xFFC98B56))
                pearl = Color(0xFF2D1E22); straw = Color(0xFFFF7A9E); cream = Color(0xFFFFFFFF)
                ink = Color(0xFF593424); glow = Color(0xFFFFE2B8)
            }
        }
    }

    override val face = FaceSpec(
        eyeY = -0.06f, eyeDX = 0.29f, eyeW = 0.125f, eyeH = 0.155f,
        mouthY = 0.22f, mouthScale = 0.88f,
        cheekY = 0.10f, cheekDX = 0.49f, plainEyes = true, headTop = -1.05f,
        pupil = Color(0xFF261C24), ink = ink
    )
    override val bobScale = 1.25f
    override val sparkleColor get() = glow

    private val teaMid = tea[1]
    private val teaBrush = Brush.verticalGradient(colors = tea, startY = -0.35f * r, endY = 0.88f * r)
    private val cupColor = Color(0xFFFFFEFC).copy(alpha = 0.92f)

    private val cupPath = Path().apply {
        moveTo(-0.76f * r, -0.52f * r)
        lineTo(0.76f * r, -0.52f * r)
        lineTo(0.60f * r, 0.78f * r)
        quadraticTo(0.56f * r, 0.90f * r, 0f, 0.90f * r)
        quadraticTo(-0.56f * r, 0.90f * r, -0.60f * r, 0.78f * r)
        close()
    }
    private val creamPath = Path().apply {
        moveTo(-0.78f * r, -0.48f * r)
        cubicTo(-0.84f * r, -0.70f * r, -0.58f * r, -0.82f * r, -0.42f * r, -0.76f * r)
        cubicTo(-0.32f * r, -0.96f * r, -0.04f * r, -1.02f * r, 0.12f * r, -0.94f * r)
        cubicTo(0.32f * r, -0.98f * r, 0.56f * r, -0.84f * r, 0.56f * r, -0.72f * r)
        cubicTo(0.74f * r, -0.74f * r, 0.84f * r, -0.60f * r, 0.78f * r, -0.48f * r)
        quadraticTo(0f, -0.38f * r, -0.78f * r, -0.48f * r)
        close()
    }
    private val teaPath = Path()
    private val strawberry = Path().apply {
        moveTo(0f, -0.55f)
        cubicTo(0.72f, -0.55f, 0.82f, 0.15f, 0f, 0.88f)
        cubicTo(-0.82f, 0.15f, -0.72f, -0.55f, 0f, -0.55f)
        close()
    }

    // ---- behaviour ----

    override val specialDur = 1.9f

    override fun specialMood(s: PetSim): Mood = if (s.trickT < 1.05f) Mood.SURPRISED else Mood.HAPPY

    override fun specialStart(s: PetSim) {
        s.say(s.lines.special(), 1.2f)
    }

    override fun specialTick(s: PetSim, prev: Float, t: Float) {
        if (t < 1.05f) {
            s.tilt.vel += sin(t * 55f) * 38f
        }
        if (crossed(prev, t, 0.4f) || crossed(prev, t, 0.8f)) {
            s.fxBurst(FX_FIZZ, 3, s.x, s.y - 0.6f * s.r + s.hop, 70f, 0.8f, 4f, upBias = 60f)
        }
        if (crossed(prev, t, 1.05f)) {
            s.say(s.lines.special2(), 1.4f)
            s.jump(260f)
            s.squash.vel -= 7f
            s.light()
            s.fxBurst(FX_FIZZ, 8, s.x, s.y - 0.6f * s.r + s.hop, 170f, 1.0f, 5f, upBias = 90f)
            s.fxBurst(FX_PEARL, 4, s.x, s.y - 0.5f * s.r + s.hop, 140f, 0.9f, 4f, gravity = 320f, upBias = 110f)
            s.burst(P_SPARKLE, 5)
        }
    }

    override fun workTick(s: PetSim) {
        s.fx(FX_FIZZ, s.x + (Random.nextFloat() - 0.5f) * s.r * 0.9f, s.y - s.r * 0.9f, 0f, -34f, 1.5f, 4f, wobble = 16f, slow = true)
    }

    override fun celebrate(s: PetSim) {
        s.fxBurst(FX_FIZZ, 7, s.x, s.y - s.r * 0.4f, 150f, 1.0f, 4.5f, upBias = 70f)
        s.burst(P_SPARKLE, 4)
    }

    override fun crumbs(s: PetSim) {
        s.fxBurst(FX_FIZZ, 4, s.x, s.y + s.hop, 80f, 0.6f, 3.5f, upBias = 40f)
    }

    override fun angryTick(s: PetSim) {
        s.fxBurst(FX_FIZZ, 4, s.x, s.y - s.r * 0.8f, 120f, 0.8f, 4f, upBias = 70f)
    }

    // ---- drawing ----

    override fun DrawScope.drawFx(variant: Int, alpha: Float) {
        when (variant) {
            FX_FIZZ -> {
                drawCircle(glow.copy(alpha = alpha * 0.25f), radius = 1f, center = Offset.Zero)
                drawCircle(ink.copy(alpha = alpha * 0.6f), radius = 1f, center = Offset.Zero, style = unitThin)
                drawCircle(Color.White.copy(alpha = alpha * 0.85f), radius = 0.28f, center = Offset(-0.34f, -0.34f))
            }
            FX_PEARL -> {
                drawCircle(pearl.copy(alpha = alpha), radius = 0.85f, center = Offset.Zero)
                drawCircle(Color.White.copy(alpha = alpha * 0.7f), radius = 0.24f, center = Offset(-0.28f, -0.28f))
            }
            else -> drawPath(sparkle, sparkleColor.copy(alpha = alpha))
        }
    }

    override fun DrawScope.drawTreat() {
        // Glossy sugar-glazed strawberry
        drawPath(strawberry, Color(0xFFFF5C7C))
        drawOval(Color(0xFFFFF5F8).copy(alpha = 0.85f), topLeft = Offset(-0.46f, -0.48f), size = Size(0.92f, 0.42f))
        drawPath(strawberry, ink, style = unitOutline)
        drawOval(Color(0xFF45B864), topLeft = Offset(-0.42f, -0.78f), size = Size(0.45f, 0.30f))
        drawOval(Color(0xFF45B864), topLeft = Offset(-0.03f, -0.78f), size = Size(0.45f, 0.30f))
        drawCircle(Color(0xFFFFE58F), radius = 0.06f, center = Offset(-0.20f, 0.14f))
        drawCircle(Color(0xFFFFE58F), radius = 0.06f, center = Offset(0.18f, 0.22f))
        drawCircle(Color(0xFFFFE58F), radius = 0.06f, center = Offset(0f, 0.48f))
    }

    override fun DrawScope.drawCharacter(s: PetSim, mood: Mood) {
        val t = s.animT
        drawFeet(s, this@MistArt, teaMid, ink, dx = 0.32f, y = 0.90f, w = 0.30f, h = 0.20f)
        drawArms(s, this@MistArt, mood, teaMid, ink, ax = 0.68f, ay = 0.26f, len = 0.28f, thick = 0.18f)
        drawStraw(s)
        // translucent cup backing
        drawPath(cupPath, cupColor)
        // milk-tea sloshing fill
        buildTeaFill(s, t)
        drawPath(teaPath, teaBrush)
        // bobbing boba pearls at the bottom
        drawBobaPearls(t)
        if (mood == Mood.ANGRY) drawPath(cupPath, Color(0xFFFF3B3B).copy(alpha = 0.18f))
        // glossy glass highlight + rim + outline
        drawLine(Color.White.copy(alpha = 0.55f), Offset(-0.56f * r, -0.34f * r), Offset(-0.46f * r, 0.68f * r), strokeWidth = 0.10f * r, cap = StrokeCap.Round)
        drawPath(cupPath, ink, style = outlineStroke)
        // whipped cream dome cap
        drawPath(creamPath, cream)
        drawPath(creamPath, ink, style = outlineStroke)
        drawOval(Color.White.copy(alpha = 0.9f), topLeft = Offset(-0.36f * r, -0.84f * r), size = Size(0.28f * r, 0.14f * r))
        // cute mini boba garnish / sparkle on cream
        drawCircle(straw, radius = 0.07f * r, center = Offset(-0.28f * r, -0.62f * r))
        drawFace(s, this@MistArt, mood)
    }

    private fun DrawScope.drawStraw(s: PetSim) {
        val tilt = 14f + s.antenna.v * 0.28f
        withTransform({
            translate(0.18f * r, -0.78f * r)
            rotate(tilt, Offset.Zero)
        }) {
            drawRoundRect(straw, topLeft = Offset(-0.10f * r, -0.66f * r), size = Size(0.20f * r, 0.72f * r), cornerRadius = CornerRadius(0.06f * r))
            drawLine(Color.White.copy(alpha = 0.75f), Offset(-0.08f * r, -0.48f * r), Offset(0.08f * r, -0.38f * r), strokeWidth = 0.06f * r)
            drawLine(Color.White.copy(alpha = 0.75f), Offset(-0.08f * r, -0.26f * r), Offset(0.08f * r, -0.16f * r), strokeWidth = 0.06f * r)
            drawRoundRect(ink, topLeft = Offset(-0.10f * r, -0.66f * r), size = Size(0.20f * r, 0.72f * r), cornerRadius = CornerRadius(0.06f * r), style = thinStroke)
        }
    }

    private fun buildTeaFill(s: PetSim, t: Float) {
        val slosh = (s.antenna.v * 0.004f + sin(t * 2.8f) * 0.04f).coerceIn(-0.12f, 0.12f) * r
        teaPath.reset()
        teaPath.moveTo(-0.70f * r, -0.32f * r - slosh)
        teaPath.quadraticTo(0f, -0.25f * r + slosh * 0.4f, 0.70f * r, -0.32f * r + slosh)
        teaPath.lineTo(0.58f * r, 0.76f * r)
        teaPath.quadraticTo(0.54f * r, 0.87f * r, 0f, 0.87f * r)
        teaPath.quadraticTo(-0.54f * r, 0.87f * r, -0.58f * r, 0.76f * r)
        teaPath.close()
    }

    private fun DrawScope.drawBobaPearls(t: Float) {
        for (i in 0 until 5) {
            val px = (-0.38f + i * 0.19f) * r
            val row = if (i % 2 == 0) 0.72f else 0.62f
            val py = row * r + sin(t * 2.4f + i * 1.4f) * 0.035f * r
            drawCircle(pearl, radius = 0.095f * r, center = Offset(px, py))
            drawCircle(Color.White.copy(alpha = 0.55f), radius = 0.025f * r, center = Offset(px - 0.03f * r, py - 0.03f * r))
        }
    }

    private companion object {
        const val FX_FIZZ = 1
        const val FX_PEARL = 2
    }
}
