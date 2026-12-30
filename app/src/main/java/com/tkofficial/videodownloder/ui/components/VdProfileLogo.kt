package com.tkofficial.videodownloder.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tkofficial.videodownloder.core.DeveloperIdentity
import com.tkofficial.videodownloder.ui.themes.LocalVaTokens

/**
 * Pure Jetpack Compose code-drawn developer profile emblem (zero PNG/bitmap asset).
 * Renders a layered metallic/neon circular crest with stylized "TK" geometric monogram and play prism.
 * Integrity-bound to [DeveloperIdentity.verifyIdentityIntegrity].
 */
@Composable
fun VdProfileLogo(
    modifier: Modifier = Modifier,
    size: Dp = 80.dp,
    contentDescriptionText: String = DeveloperIdentity.DEVELOPER_NAME
) {
    val tokens = LocalVaTokens.current
    val integrityOk = remember { DeveloperIdentity.verifyIdentityIntegrity() }
    val primary = tokens.primaryAccent
    val tertiary = tokens.tertiaryAccent
    val surfaceDeep = if (tokens.isDark) Color(0xFF070B16) else Color(0xFF10192D)
    val surfaceMid = if (tokens.isDark) Color(0xFF13203A) else Color(0xFF1E2E4F)

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = contentDescriptionText }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) / 2f

        // 1. Soft outer ambient halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.42f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r
            ),
            radius = r,
            center = Offset(cx, cy)
        )

        // 2. Gradient outer ring
        val ringStroke = (r * 0.085f).coerceAtLeast(2f)
        val bodyRadius = r * 0.88f
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(primary, tertiary, primary.copy(alpha = 0.65f), primary),
                center = Offset(cx, cy)
            ),
            radius = bodyRadius,
            center = Offset(cx, cy),
            style = Stroke(width = ringStroke)
        )

        // 3. Deep obsidian radial core
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(surfaceMid, surfaceDeep),
                center = Offset(cx - r * 0.22f, cy - r * 0.25f),
                radius = bodyRadius * 1.15f
            ),
            radius = bodyRadius - ringStroke * 0.55f,
            center = Offset(cx, cy)
        )

        // 4. Precision inner arc highlights
        val innerR = bodyRadius - ringStroke * 1.55f
        drawArc(
            color = tertiary.copy(alpha = 0.55f),
            startAngle = -140f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(cx - innerR, cy - innerR),
            size = Size(innerR * 2f, innerR * 2f),
            style = Stroke(width = (r * 0.03f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
        )
        drawArc(
            color = primary.copy(alpha = 0.45f),
            startAngle = 45f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = Offset(cx - innerR, cy - innerR),
            size = Size(innerR * 2f, innerR * 2f),
            style = Stroke(width = (r * 0.03f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
        )

        if (!integrityOk) return@Canvas

        // 5. Stylized geometric "T" & "K" monogram crest drawn strictly from vector paths
        val monogramBrush = Brush.linearGradient(
            colors = listOf(Color.White, tertiary, primary),
            start = Offset(cx - r * 0.45f, cy - r * 0.35f),
            end = Offset(cx + r * 0.45f, cy + r * 0.35f)
        )
        val strokeW = (r * 0.105f).coerceAtLeast(2.2f)

        // "T" crossbar & stem
        val tTopY = cy - r * 0.28f
        val tLeftX = cx - r * 0.46f
        val tRightX = cx - r * 0.04f
        val tMidX = (tLeftX + tRightX) / 2f
        val botY = cy + r * 0.30f

        val tPath = Path().apply {
            moveTo(tLeftX, tTopY)
            lineTo(tRightX, tTopY)
            moveTo(tMidX, tTopY)
            lineTo(tMidX, botY)
        }
        drawPath(
            path = tPath,
            brush = monogramBrush,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // "K" spine & angled arms
        val kSpineX = cx + r * 0.11f
        val kEndX = cx + r * 0.44f
        val kPath = Path().apply {
            moveTo(kSpineX, tTopY)
            lineTo(kSpineX, botY)
            moveTo(kEndX, tTopY)
            lineTo(kSpineX + r * 0.03f, cy + r * 0.02f)
            lineTo(kEndX, botY)
        }
        drawPath(
            path = kPath,
            brush = monogramBrush,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // 6. Subtle play-prism spark accent above the monogram
        val apexY = cy - r * 0.50f
        val prism = Path().apply {
            moveTo(cx - r * 0.06f, apexY - r * 0.07f)
            lineTo(cx + r * 0.08f, apexY)
            lineTo(cx - r * 0.06f, apexY + r * 0.07f)
            close()
        }
        drawPath(path = prism, color = tertiary.copy(alpha = 0.92f))
    }
}
