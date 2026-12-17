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
 * Rohan (slot: frost): chibi coder boy with knit beanie (cuff & pom-pom), cozy scarf & hoodie, and an optional
 * steaming coffee cup (toggled via [axe]). Code sparks float while the agent works.
 * Signature move: "Sip & Spark" (sips coffee & bursts code sparks) or, without cup, "Code Spark" (cheer & spark burst).
 */
internal class FrostArt(d: Float, palette: Int, private val axe: Boolean) : PetArt(d) {
    private val hoodie: List<Color>
    private val beanie: Color
    private val beanieCuff: Color
    private val hair: Color
    private val skin: Color
    private val skinShadow: Color
    private val scarf: Color
    private val spark: Color
    private val mug: Color
    private val ink: Color

    init {
        when (palette) {
            1 -> {
                // Arctic Mint & Coral Beanie
                hoodie = listOf(Color(0xFF565E73), Color(0xFF394052), Color(0xFF232836))
                beanie = Color(0xFFFF7E5F); beanieCuff = Color(0xFFE05A40)
                hair = Color(0xFF222634); skin = Color(0xFFEAC09A); skinShadow = Color(0xFFCE9E78)
                scarf = Color(0xFF4BE0B8); spark = Color(0xFF7FFFD8); mug = Color(0xFFE8FFF7); ink = Color(0xFF1C2330)
            }
            2 -> {
                // Honey Mustard & Oat
                hoodie = listOf(Color(0xFFF7F0E3), Color(0xFFE0D5C2), Color(0xFFBEB09A))
                beanie = Color(0xFFFFB838); beanieCuff = Color(0xFFE09618)
                hair = Color(0xFF241916); skin = Color(0xFFC48860); skinShadow = Color(0xFFA26A46)
                scarf = Color(0xFF3DAA5C); spark = Color(0xFFFFD86B); mug = Color(0xFFFFF8EA); ink = Color(0xFF3A2A1A)
            }
            3 -> {
                // Cocoa & Burgundy
                hoodie = listOf(Color(0xFF735547), Color(0xFF523A30), Color(0xFF38261F))
                beanie = Color(0xFFD94B64); beanieCuff = Color(0xFFB33249)
                hair = Color(0xFF4E3124); skin = Color(0xFFFFE0CC); skinShadow = Color(0xFFE8BEA6)
                scarf = Color(0xFFFFD166); spark = Color(0xFFFFDC7A); mug = Color(0xFFFFF6EB); ink = Color(0xFF2E1B14)
            }
            else -> {
                // Polar Slate & Glacier Blue
                hoodie = listOf(Color(0xFF506082), Color(0xFF37435E), Color(0xFF242D42))
                beanie = Color(0xFF5BB2FF); beanieCuff = Color(0xFF358BE0)
                hair = Color(0xFF2A1E1B); skin = Color(0xFFE4B48C); skinShadow = Color(0xFFC8946C)
                scarf = Color(0xFF6FE8FF); spark = Color(0xFF7FF0FF); mug = Color(0xFFFFFFFF); ink = Color(0xFF1E283B)
            }
        }
    }

    override val face = FaceSpec(
        eyeY = -0.18f, eyeDX = 0.30f, eyeW = 0.155f, eyeH = 0.19f,
        mouthY = 0.13f, mouthScale = 0.84f,
        cheekY = 0.0f, cheekDX = 0.49f, headTop = -1.0f, ink = ink
    )
    override val sparkleColor = spark
    override val zColor = Color(0xFF9FD4FF)

    private val hoodieMid = hoodie[1]
    private val hoodieDark = hoodie[2]
    private val bodyBrush = Brush.verticalGradient(colors = hoodie, startY = 0.22f * r, endY = 0.92f * r)
    private val coffee = Color(0xFF5C3317)
    private val steamColor = Color(0xFFFFFFFF)
    private val croissantMain = Color(0xFFE8A44C)
    private val croissantLight = Color(0xFFFFD085)

    private val hoodiePath = Path().apply {
        moveTo(-0.36f * r, 0.24f * r)
        lineTo(0.36f * r, 0.24f * r)
        cubicTo(0.56f * r, 0.28f * r, 0.64f * r, 0.52f * r, 0.60f * r, 0.86f * r)
        quadraticTo(0f, 0.94f * r, -0.60f * r, 0.86f * r)
        cubicTo(-0.64f * r, 0.52f * r, -0.56f * r, 0.28f * r, -0.36f * r, 0.24f * r)
        close()
    }
    private val headPath = Path().apply {
        moveTo(0f, -0.78f * r)
        cubicTo(0.55f * r, -0.78f * r, 0.77f * r, -0.48f * r, 0.77f * r, -0.12f * r)
        cubicTo(0.77f * r, 0.21f * r, 0.44f * r, 0.34f * r, 0f, 0.34f * r)
        cubicTo(-0.44f * r, 0.34f * r, -0.77f * r, 0.21f * r, -0.77f * r, -0.12f * r)
        cubicTo(-0.77f * r, -0.48f * r, -0.55f * r, -0.78f * r, 0f, -0.78f * r)
        close()
    }
    private val bangsPath = Path().apply {
        moveTo(-0.76f * r, -0.42f * r)
        lineTo(0.76f * r, -0.42f * r)
        lineTo(0.77f * r, -0.06f * r)
        quadraticTo(0.68f * r, -0.10f * r, 0.62f * r, -0.32f * r)
        lineTo(0.46f * r, -0.40f * r)
        lineTo(0.32f * r, -0.34f * r)
        lineTo(0.16f * r, -0.44f * r)
        lineTo(-0.02f * r, -0.34f * r)
        lineTo(-0.20f * r, -0.44f * r)
        lineTo(-0.38f * r, -0.34f * r)
        lineTo(-0.60f * r, -0.32f * r)
        quadraticTo(-0.68f * r, -0.10f * r, -0.77f * r, -0.06f * r)
        close()
    }
    private val beanieDome = Path().apply {
        moveTo(-0.77f * r, -0.44f * r)
        cubicTo(-0.76f * r, -0.84f * r, -0.42f * r, -1.00f * r, 0f, -1.00f * r)
        cubicTo(0.42f * r, -1.00f * r, 0.76f * r, -0.84f * r, 0.77f * r, -0.44f * r)
        close()
    }
    private val scarfBand = Path().apply {
        moveTo(-0.48f * r, 0.24f * r)
        quadraticTo(0f, 0.36f * r, 0.48f * r, 0.24f * r)
        lineTo(0.50f * r, 0.42f * r)
        quadraticTo(0f, 0.54f * r, -0.50f * r, 0.42f * r)
        close()
    }
    private val scarfEnd = Path().apply {
        moveTo(-0.10f * r, 0f)
        lineTo(0.10f * r, 0f)
        lineTo(0.13f * r, 0.36f * r)
        lineTo(-0.09f * r, 0.38f * r)
        close()
    }
    private val croissant = Path().apply {
        moveTo(-0.92f, 0.28f)
        cubicTo(-0.75f, -0.65f, 0.75f, -0.65f, 0.92f, 0.28f)
        cubicTo(0.55f, 0.52f, 0.32f, 0.14f, 0f, 0.16f)
        cubicTo(-0.32f, 0.14f, -0.55f, 0.52f, -0.92f, 0.28f)
        close()
    }
    private val codeBracket = Path().apply {
        // stylized "<>" code spark
        moveTo(-0.35f, -0.55f); lineTo(-0.85f, 0f); lineTo(-0.35f, 0.55f)
        moveTo(0.35f, -0.55f); lineTo(0.85f, 0f); lineTo(0.35f, 0.55f)
    }
    private val codeStroke = Stroke(width = 0.26f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val steamPath = Path()

    // ---- behaviour ----

    override val specialDur get() = if (axe) 1.9f else 1.65f

    override fun specialMood(s: PetSim): Mood = if (s.trickT > 0.7f) Mood.HAPPY else Mood.NORMAL

    override fun specialStart(s: PetSim) {
        s.say(s.lines.special(), 1.8f)
        if (!axe) s.jump(240f)
    }

    override fun specialTick(s: PetSim, prev: Float, t: Float) {
        if (axe) {
            if (crossed(prev, t, 0.45f)) {
                s.light()
                s.fxBurst(FX_STEAM, 3, s.x, s.y - 0.1f * s.r + s.hop, 50f, 0.9f, 4f, upBias = 60f)
            }
            if (crossed(prev, t, 1.0f)) {
                s.jump(230f)
                s.squash.vel += 5f
                s.light()
                s.fxBurst(FX_CODE, 6, s.x, s.y - 0.4f * s.r + s.hop, 150f, 0.9f, 5f, upBias = 70f)
                s.burst(P_SPARKLE, 4)
            }
        } else {
            if (crossed(prev, t, 0.55f) || crossed(prev, t, 1.15f)) {
                s.light()
                s.squash.vel += 5f
                s.fxBurst(FX_CODE, 6, s.x, s.y - 0.5f * s.r + s.hop, 150f, 0.9f, 5f, upBias = 80f)
            }
            if (crossed(prev, t, 0.85f)) s.jump(240f)
        }
    }

    override fun workTick(s: PetSim) {
        s.fx(
            if (axe && Random.nextInt(3) == 0) FX_STEAM else FX_CODE,
            s.x + (Random.nextFloat() - 0.5f) * s.r * 1.8f,
            s.y - s.r * 1.2f,
            (Random.nextFloat() - 0.5f) * 20f, -34f, 1.6f, 4.5f, wobble = 14f, spin = 30f, slow = true
        )
    }

    override fun celebrate(s: PetSim) {
        s.fxBurst(FX_CODE, 7, s.x, s.y - s.r * 0.5f, 170f, 1.1f, 5.5f, upBias = 80f)
    }

    override fun crumbs(s: PetSim) {
        s.fxBurst(FX_GLINT, 4, s.x, s.y + s.hop, 80f, 0.5f, 3f)
    }

    override fun angryTick(s: PetSim) {
        s.fxBurst(FX_STEAM, 4, s.x, s.y - s.r, 110f, 0.8f, 4f, upBias = 70f)
    }

    // ---- drawing ----

    override fun DrawScope.drawFx(variant: Int, alpha: Float) {
        when (variant) {
            FX_CODE -> drawPath(codeBracket, spark.copy(alpha = alpha), style = codeStroke)
            FX_STEAM -> drawCircle(steamColor.copy(alpha = alpha * 0.55f), radius = 0.75f, center = Offset.Zero)
            else -> drawPath(sparkle, sparkleColor.copy(alpha = alpha))
        }
    }

    override fun DrawScope.drawTreat() {
        drawPath(croissant, croissantMain)
        drawOval(croissantLight, topLeft = Offset(-0.38f, -0.34f), size = Size(0.76f, 0.34f))
        drawLine(ink, Offset(-0.35f, -0.34f), Offset(-0.22f, 0.14f), strokeWidth = 0.11f, cap = StrokeCap.Round)
        drawLine(ink, Offset(0.35f, -0.34f), Offset(0.22f, 0.14f), strokeWidth = 0.11f, cap = StrokeCap.Round)
        drawPath(croissant, ink, style = unitOutline)
    }

    override fun DrawScope.drawCharacter(s: PetSim, mood: Mood) {
        val t = s.animT
        drawSneakers(s)
        withTransform({ scale(s.facing(), 1f, Offset.Zero) }) { drawLeftArm(s, mood) }
        drawHoodie(s, mood)
        drawHead(s, mood)
        drawBeanie(s, t)
        drawScarf(s)
        withTransform({ scale(s.facing(), 1f, Offset.Zero) }) { drawRightArm(s, mood, t) }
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
                drawRoundRect(hoodieDark, topLeft = Offset(-0.17f * r, -0.10f * r), size = Size(0.34f * r, 0.21f * r), cornerRadius = CornerRadius(0.10f * r))
                drawRoundRect(Color.White, topLeft = Offset(-0.17f * r, 0.04f * r), size = Size(0.34f * r, 0.07f * r), cornerRadius = CornerRadius(0.04f * r))
                drawRoundRect(ink, topLeft = Offset(-0.17f * r, -0.10f * r), size = Size(0.34f * r, 0.21f * r), cornerRadius = CornerRadius(0.10f * r), style = thinStroke)
            }
        }
    }

    private fun DrawScope.drawHoodie(s: PetSim, mood: Mood) {
        drawPath(hoodiePath, bodyBrush)
        if (mood == Mood.ANGRY) drawPath(hoodiePath, Color(0xFFFF3B3B).copy(alpha = 0.22f))
        // center zip line
        drawLine(ink.copy(alpha = 0.4f), Offset(0f, 0.40f * r), Offset(0f, 0.89f * r), strokeWidth = 1.4f * d, cap = StrokeCap.Round)
        drawPath(hoodiePath, ink, style = outlineStroke)
    }

    private fun DrawScope.drawHead(s: PetSim, mood: Mood) {
        drawPath(headPath, skin)
        drawOval(skinShadow.copy(alpha = 0.42f), topLeft = Offset(-0.44f * r, 0.14f * r), size = Size(0.88f * r, 0.18f * r))
        if (mood == Mood.ANGRY) drawPath(headPath, Color(0xFFFF3B3B).copy(alpha = 0.16f))
        drawPath(headPath, ink, style = outlineStroke)
        drawFace(s, this@FrostArt, mood)
        drawPath(bangsPath, hair)
        drawPath(bangsPath, ink, style = thinStroke)
    }

    private fun DrawScope.drawBeanie(s: PetSim, t: Float) {
        val bob = s.antenna.v * 0.004f * r + sin(t * 2.2f) * 0.015f * r
        // pom-pom on top
        drawCircle(beanieCuff, radius = 0.16f * r, center = Offset(bob, -1.07f * r))
        drawCircle(ink, radius = 0.16f * r, center = Offset(bob, -1.07f * r), style = outlineStroke)
        drawCircle(Color.White.copy(alpha = 0.3f), radius = 0.05f * r, center = Offset(bob - 0.05f * r, -1.12f * r))
        // dome
        drawPath(beanieDome, beanie)
        drawArc(
            Color.White.copy(alpha = 0.28f), startAngle = 205f, sweepAngle = 60f, useCenter = false,
            topLeft = Offset(-0.54f * r, -0.92f * r), size = Size(1.08f * r, 0.44f * r), style = thinStroke
        )
        drawPath(beanieDome, ink, style = outlineStroke)
        // ribbed cuff
        drawRoundRect(beanieCuff, topLeft = Offset(-0.80f * r, -0.54f * r), size = Size(1.60f * r, 0.22f * r), cornerRadius = CornerRadius(0.11f * r))
        for (k in -2..2) {
            val lx = k * 0.28f * r
            drawLine(ink.copy(alpha = 0.25f), Offset(lx, -0.51f * r), Offset(lx, -0.35f * r), strokeWidth = 1.2f * d, cap = StrokeCap.Round)
        }
        drawRoundRect(ink, topLeft = Offset(-0.80f * r, -0.54f * r), size = Size(1.60f * r, 0.22f * r), cornerRadius = CornerRadius(0.11f * r), style = outlineStroke)
    }

    private fun DrawScope.drawScarf(s: PetSim) {
        val swing = (s.antenna.v * 0.8f + s.legs.v * 0.4f + sin(s.animT * 2.1f) * 4f).coerceIn(-55f, 55f)
        withTransform({
            translate(0.26f * r, 0.40f * r)
            rotate(swing, Offset.Zero)
        }) {
            drawPath(scarfEnd, scarf)
            drawPath(scarfEnd, ink, style = thinStroke)
        }
        drawPath(scarfBand, scarf)
        drawPath(scarfBand, ink, style = thinStroke)
    }

    private fun DrawScope.drawLeftArm(s: PetSim, mood: Mood) {
        val ang = armAngle(s, mood, 0) + if (s.trick == Trick.SPECIAL && !axe) -75f * sin(s.trickP() * PI_F) else 0f
        withTransform({
            translate(-0.56f * r, 0.38f * r)
            scale(-1f, 1f, Offset.Zero)
            rotate(ang, Offset.Zero)
        }) {
            drawRoundRect(hoodieMid, topLeft = Offset(-0.04f * r, -0.11f * r), size = Size(0.35f * r, 0.22f * r), cornerRadius = CornerRadius(0.10f * r))
            drawRoundRect(ink, topLeft = Offset(-0.04f * r, -0.11f * r), size = Size(0.35f * r, 0.22f * r), cornerRadius = CornerRadius(0.10f * r), style = thinStroke)
            drawCircle(skin, radius = 0.09f * r, center = Offset(0.32f * r, 0f))
            drawCircle(ink, radius = 0.09f * r, center = Offset(0.32f * r, 0f), style = thinStroke)
        }
    }

    private fun DrawScope.drawRightArm(s: PetSim, mood: Mood, t: Float) {
        var ang = armAngle(s, mood, 1)
        if (axe) {
            ang = when {
                s.trick == Trick.SPECIAL -> sipAngle(s.trickT)
                s.held -> -45f + sin(t * 16f) * 12f
                mood == Mood.ANGRY -> -70f + sin(t * 24f) * 6f
                mood == Mood.HAPPY || mood == Mood.LOVE -> -55f + sin(t * 10f) * 10f
                s.wave > 0f -> ang
                else -> -25f + sin(t * 2.1f) * 3f
            }
        } else if (s.trick == Trick.SPECIAL) {
            ang += -75f * sin(s.trickP() * PI_F)
        }
        withTransform({
            translate(0.56f * r, 0.38f * r)
            rotate(ang, Offset.Zero)
        }) {
            drawRoundRect(hoodieMid, topLeft = Offset(-0.04f * r, -0.11f * r), size = Size(0.35f * r, 0.22f * r), cornerRadius = CornerRadius(0.10f * r))
            drawRoundRect(ink, topLeft = Offset(-0.04f * r, -0.11f * r), size = Size(0.35f * r, 0.22f * r), cornerRadius = CornerRadius(0.10f * r), style = thinStroke)
            drawCircle(skin, radius = 0.09f * r, center = Offset(0.32f * r, 0f))
            drawCircle(ink, radius = 0.09f * r, center = Offset(0.32f * r, 0f), style = thinStroke)
            if (axe) drawCoffeeCup(t, ang)
        }
    }

    private fun DrawScope.drawCoffeeCup(t: Float, armAng: Float) {
        // Keep the mug mostly upright in hand
        withTransform({
            translate(0.38f * r, -0.02f * r)
            rotate(-armAng, Offset.Zero)
        }) {
            // mug handle
            drawCircle(ink, radius = 0.08f * r, center = Offset(0.15f * r, 0.02f * r), style = thinStroke)
            // mug body
            drawRoundRect(mug, topLeft = Offset(-0.15f * r, -0.15f * r), size = Size(0.30f * r, 0.30f * r), cornerRadius = CornerRadius(0.06f * r))
            drawOval(coffee, topLeft = Offset(-0.12f * r, -0.14f * r), size = Size(0.24f * r, 0.08f * r))
            drawRoundRect(ink, topLeft = Offset(-0.15f * r, -0.15f * r), size = Size(0.30f * r, 0.30f * r), cornerRadius = CornerRadius(0.06f * r), style = thinStroke)
            // gentle steam curl
            val w = sin(t * 3.5f) * 0.03f * r
            steamPath.reset()
            steamPath.moveTo(-0.03f * r, -0.20f * r)
            steamPath.quadraticTo(0.04f * r + w, -0.28f * r, -0.02f * r - w, -0.36f * r)
            drawPath(steamPath, steamColor.copy(alpha = 0.65f), style = thinStroke)
        }
    }

    private fun sipAngle(t: Float): Float = when {
        t < 0.35f -> -25f + (-95f + 25f) * smooth(0f, 0.35f, t)
        t < 0.85f -> -95f
        t < 1.25f -> -95f + (-50f + 95f) * smooth(0.85f, 1.25f, t)
        else -> -50f + (-25f + 50f) * smooth(1.25f, 1.9f, t)
    }

    private companion object {
        const val FX_CODE = 1
        const val FX_STEAM = 2
    }
}
