package com.tkofficial.videodownloder.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tkofficial.videodownloder.core.DeveloperIdentity
import java.security.MessageDigest
import java.util.Locale

/**
 * Exact pure Jetpack Compose circular vector recreation of the official "TK OFFICIAL" brand logo
 * (pure #000000 circular background, pure #FFFFFF monogram emblem and wordmark, soft horizontal
 * sheen, and mirrored fade reflection). Zero bitmap/PNG dependency.
 * Integrity-locked via [DeveloperIdentity.verifyIdentityIntegrity] and SHA-256 path digest check.
 */
@Composable
fun VdProfileLogo(
    modifier: Modifier = Modifier,
    size: Dp = 80.dp,
    contentDescriptionText: String = DeveloperIdentity.DEVELOPER_NAME
) {
    val integrityOk = remember {
        DeveloperIdentity.verifyIdentityIntegrity() && verifyLogoDigest()
    }
    val emblemCoords = remember { EMBLEM_POLYS.map(::parseCoords) }
    val wordmarkCoords = remember { WORDMARK_POLYS.map(::parseCoords) }

    Canvas(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .semantics { contentDescription = contentDescriptionText }
    ) {
        val w = this.size.width
        val h = this.size.height
        val s = minOf(w, h) / 1000f
        val ox = (w - 1000f * s) / 2f
        val oy = (h - 1000f * s) / 2f

        // 1. Exact pure #000000 circular brand background
        drawCircle(
            color = Color.Black,
            radius = minOf(w, h) / 2f,
            center = Offset(w / 2f, h / 2f)
        )

        if (!integrityOk) return@Canvas

        // 2. Exact pure #FFFFFF TK monogram emblem
        val emblemPath = buildScaledPath(emblemCoords, s, ox, oy)
        drawPath(path = emblemPath, color = Color.White)

        // 3. Exact pure #FFFFFF "TK OFFICIAL" wordmark
        val wordmarkPath = buildScaledPath(wordmarkCoords, s, ox, oy)
        drawPath(path = wordmarkPath, color = Color.White)

        // 4. Subtle horizontal reflection sheen right below the wordmark baseline
        val sheenTop = oy + 819.5f * s
        val sheenHeight = (8.0f * s).coerceAtLeast(1f)
        drawRect(
            brush = Brush.horizontalGradient(
                0.00f to Color.Transparent,
                0.075f to Color.Transparent,
                0.195f to Color.White.copy(alpha = 0.22f),
                0.805f to Color.White.copy(alpha = 0.22f),
                0.925f to Color.Transparent,
                1.00f to Color.Transparent,
                startX = ox,
                endX = ox + 1000f * s
            ),
            topLeft = Offset(ox, sheenTop),
            size = Size(1000f * s, sheenHeight)
        )

        // 5. Soft vertically-mirrored "TK OFFICIAL" reflection with exact linear fade
        val reflectPath = buildMirroredPath(
            polys = wordmarkCoords,
            textBotNorm = WORDMARK_BOT_NORM,
            reflectTopNorm = REFLECT_TOP_NORM,
            scale = s,
            ox = ox,
            oy = oy
        )
        drawPath(
            path = reflectPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.537f), Color.Transparent),
                startY = oy + REFLECT_TOP_NORM * s,
                endY = oy + REFLECT_FADE_END_NORM * s
            )
        )
    }
}

private const val WORDMARK_BOT_NORM = 823.86f
private const val REFLECT_TOP_NORM = 828.74f
private const val REFLECT_FADE_END_NORM = 882.35f
private const val LOGO_CANONICAL_SHA256 =
    "b198e882bb0af008c478f35462f5b7f4b32f03f0b1ba99b38ee248d413b3d559"

private fun verifyLogoDigest(): Boolean = runCatching {
    val payload = (EMBLEM_POLYS + WORDMARK_POLYS).joinToString("|")
    val hex = MessageDigest.getInstance("SHA-256")
        .digest(payload.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(Locale.US, it) }
    MessageDigest.isEqual(
        hex.toByteArray(Charsets.UTF_8),
        LOGO_CANONICAL_SHA256.toByteArray(Charsets.UTF_8)
    )
}.getOrDefault(false)

private fun parseCoords(csv: String): FloatArray {
    val parts = csv.split(',')
    val arr = FloatArray(parts.size)
    for (i in parts.indices) {
        arr[i] = parts[i].toFloat()
    }
    return arr
}

private fun buildScaledPath(
    polys: List<FloatArray>,
    scale: Float,
    ox: Float,
    oy: Float
): Path = Path().apply {
    fillType = PathFillType.EvenOdd
    for (coords in polys) {
        if (coords.size < 6) continue
        moveTo(ox + coords[0] * scale, oy + coords[1] * scale)
        var i = 2
        while (i + 1 < coords.size) {
            lineTo(ox + coords[i] * scale, oy + coords[i + 1] * scale)
            i += 2
        }
        close()
    }
}

private fun buildMirroredPath(
    polys: List<FloatArray>,
    textBotNorm: Float,
    reflectTopNorm: Float,
    scale: Float,
    ox: Float,
    oy: Float
): Path = Path().apply {
    fillType = PathFillType.EvenOdd
    for (coords in polys) {
        if (coords.size < 6) continue
        val y0 = reflectTopNorm + (textBotNorm - coords[1])
        moveTo(ox + coords[0] * scale, oy + y0 * scale)
        var i = 2
        while (i + 1 < coords.size) {
            val yi = reflectTopNorm + (textBotNorm - coords[i + 1])
            lineTo(ox + coords[i] * scale, oy + yi * scale)
            i += 2
        }
        close()
    }
}

// Normalized [0..1000] sub-pixel vector contours traced directly from the official brand logo
private val EMBLEM_POLYS = arrayOf(
    "251.2,241.5,251.4,242.6,328.4,319.5,459.6,319.9,672.2,319.5,749.6,242.0,748.8,241.5",
    "458.9,340.3,458.9,445.5,548.4,508.2,550.9,508.6,552.5,511.0,576.5,571.1,586.4,593.5,599.1,617.0,604.2,623.9,609.1,628.4,614.0,631.5,620.7,634.3,628.1,635.5,636.6,635.5,645.8,633.7,655.0,630.0,672.8,618.9,684.4,608.7,698.1,593.8,712.1,575.4,719.9,563.1,701.0,542.8,683.8,564.1,671.6,576.2,661.2,582.5,655.6,583.6,651.9,582.1,645.2,573.5,638.8,561.3,597.8,463.8,658.7,417.2,678.9,402.9,702.2,390.8,720.6,385.4,693.6,359.0,615.1,359.1,603.3,384.2,624.4,385.9,632.4,387.4,633.9,389.1,632.1,393.4,624.4,402.0,612.1,412.5,546.8,461.4,541.1,464.0,540.4,340.5",
    "300.2,363.3,273.5,389.7,283.6,391.5,292.9,394.4,313.1,404.3,314.0,407.5,315.6,409.0,373.8,451.3,374.5,449.8,375.6,449.9,397.7,466.7,399.5,469.4,406.2,474.5,421.6,484.8,433.8,491.9,457.9,509.8,458.2,710.8,499.4,734.3,539.8,711.0,540.6,708.9,540.4,527.6,458.3,469.9,451.0,466.3,390.3,421.1,375.2,408.7,374.5,406.9,374.6,390.3,393.6,388.5,381.9,363.4",
    "314.3,432.3,313.8,581.5,313.2,583.3,299.0,600.6,290.5,614.0,435.7,697.6,435.8,508.6,433.8,508.4,426.5,510.6,404.4,518.3,375.0,533.0,374.0,475.5",
)

private val WORDMARK_POLYS = arrayOf(
    "385.4,770.2,378.1,771.2,372.5,773.1,367.6,776.3,363.8,780.6,361.9,784.3,360.1,791.1,360.0,802.1,360.8,806.4,362.6,811.3,364.9,815.0,368.3,818.2,373.2,821.3,379.3,823.2,384.2,823.9,394.0,823.8,400.7,822.6,406.2,820.1,409.9,817.5,413.3,813.7,415.0,810.7,416.8,805.1,417.6,800.2,417.5,793.5,416.3,786.8,413.1,780.0,406.9,774.3,403.2,772.4,396.4,770.6",
    "610.3,770.8,602.9,771.8,598.0,773.7,594.4,776.1,589.8,781.2,587.4,786.8,586.2,794.7,586.8,804.5,588.7,810.7,591.9,815.6,595.6,818.9,598.7,820.7,604.2,822.6,609.7,823.3,624.4,823.3,631.7,821.4,637.0,818.0,640.6,813.7,641.7,811.3,642.4,807.0,641.8,804.5,640.9,803.4,637.9,802.0,633.6,801.9,631.1,802.5,628.7,804.8,625.6,809.4,623.8,810.7,621.3,811.3,611.5,811.3,606.0,810.2,604.2,808.9,602.7,807.0,601.5,802.1,601.4,792.3,602.1,788.6,603.3,786.2,606.6,783.5,609.1,782.9,621.9,782.9,625.3,784.9,627.9,789.2,629.9,791.2,631.7,791.9,637.9,792.0,640.5,790.4,641.5,788.0,641.2,783.7,640.4,781.2,636.6,776.3,633.0,773.7,628.7,771.9,621.9,770.7",
    "196.7,771.2,194.8,772.7,193.9,774.5,194.0,780.0,195.5,782.1,197.3,782.8,212.3,783.1,212.4,818.6,212.9,820.5,213.8,821.9,216.3,823.1,223.7,823.1,225.5,822.5,226.9,821.1,227.6,819.2,227.7,783.1,243.9,782.5,245.9,780.6,246.3,778.8,245.7,773.3,244.5,771.9,242.6,771.2",
    "263.5,771.2,261.6,772.7,260.6,775.1,260.6,818.6,261.6,821.5,262.9,822.6,265.3,823.2,272.1,823.1,274.4,821.7,275.4,820.5,275.7,818.6,275.7,803.3,281.9,803.0,285.5,803.7,288.1,805.8,296.9,819.2,299.6,822.0,303.3,823.2,311.3,823.1,313.1,822.3,314.0,820.5,313.2,818.0,304.8,804.5,298.9,796.6,301.2,794.7,303.5,791.7,312.0,776.3,312.8,773.3,311.9,771.7,310.7,771.2,301.5,771.2,299.0,771.9,296.4,774.5,289.9,786.2,287.2,789.2,284.3,790.8,276.3,791.0,275.7,790.4,275.7,775.7,274.7,772.7,272.7,771.2",
    "435.0,771.2,432.4,773.3,431.7,775.1,431.8,819.2,433.2,821.9,435.7,823.1,443.0,823.1,445.5,822.0,446.9,819.9,447.3,805.0,471.2,805.0,473.0,804.2,474.6,802.1,474.5,796.0,471.8,793.4,447.3,793.2,447.1,783.1,477.3,782.8,479.2,781.6,480.1,780.0,480.1,773.9,478.6,771.9,476.7,771.2",
    "497.5,771.2,494.9,773.3,494.3,775.1,494.3,819.2,495.7,821.8,498.2,823.1,505.5,823.1,508.0,822.0,509.4,819.9,509.8,805.0,533.7,805.0,535.5,804.2,537.1,802.1,537.0,796.0,534.3,793.4,509.8,793.2,509.6,783.1,539.8,782.8,542.4,780.6,542.9,775.7,541.9,772.7,539.8,771.2",
    "559.4,771.3,557.6,772.8,556.7,774.5,556.7,819.9,558.2,822.0,560.0,823.0,568.0,823.1,570.5,821.6,571.8,818.6,571.7,775.1,570.7,772.7,568.6,771.2",
    "659.9,771.3,658.1,772.8,657.2,774.5,657.2,819.9,658.7,822.0,660.5,823.0,668.5,823.1,671.0,821.7,672.3,818.6,672.3,775.1,671.2,772.7,669.1,771.2",
    "712.6,771.3,707.1,772.5,702.8,774.3,699.1,777.2,696.1,781.3,694.1,786.8,686.2,816.8,686.0,821.1,687.5,822.6,689.3,823.2,696.1,823.2,698.5,822.4,701.1,819.2,703.4,811.0,725.5,811.0,725.9,811.3,726.0,819.2,727.3,821.8,730.4,823.2,737.1,823.1,739.0,822.5,740.5,821.1,741.1,819.2,740.9,773.9,738.4,771.2",
    "762.3,771.2,759.7,773.3,759.1,775.7,759.1,818.6,760.4,821.7,763.5,823.2,800.2,823.2,803.9,823.1,806.4,821.7,807.7,818.6,807.6,815.0,806.5,812.5,804.5,811.2,774.5,810.9,774.0,773.9,771.4,771.3",
    "390.9,781.6,395.8,782.9,399.8,786.2,401.6,789.8,402.3,797.2,402.2,801.5,401.5,804.5,399.1,808.8,395.2,811.4,388.5,812.3,382.4,811.5,378.7,809.2,376.0,805.1,374.8,797.2,375.9,789.2,377.9,785.5,379.3,784.2,383.0,782.3",
    "715.9,783.1,725.8,783.1,725.9,798.4,725.5,799.0,707.1,799.0,706.7,798.4,710.1,786.8,712.6,784.2",
)
