package io.github.fralaltro_ai.appieno.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/**
 * FOSS-safe geometric monogram badge for fuel station brands.
 * Uses zero copyrighted/trademarked logos.
 */
@Composable
fun BrandBadge(
    brand: String,
    isWhitePump: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val (bg, fg, label, needsBorder) = brandStyle(brand, isWhitePump)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .then(
                if (needsBorder) {
                    Modifier.border(1.dp, Color(0xFFBDC2C7), RoundedCornerShape(8.dp))
                } else {
                    Modifier
                }
            )
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = if (label.length >= 3) 10.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

private data class BrandBadgeStyle(
    val background: Color,
    val foreground: Color,
    val monogram: String,
    val hasBorder: Boolean = false
)

private fun brandStyle(brand: String, isWhitePump: Boolean): BrandBadgeStyle {
    if (isWhitePump) {
        return BrandBadgeStyle(
            background = Color(0xFFF3F4F6),
            foreground = Color(0xFF374151),
            monogram = "PB",
            hasBorder = true
        )
    }
    val key = brand.trim().lowercase(Locale.ROOT)
    return when {
        key.contains("eni") || key.contains("agip") ->
            BrandBadgeStyle(Color(0xFF1F2937), Color(0xFFFACC15), "EN")
        key.contains("q8") ->
            BrandBadgeStyle(Color(0xFF0B4F6C), Color(0xFFFFFFFF), "Q8")
        key.contains("ip") || key.contains("api") ->
            BrandBadgeStyle(Color(0xFFE07A00), Color(0xFFFFFFFF), "IP")
        key.contains("esso") ->
            BrandBadgeStyle(Color(0xFF1D4ED8), Color(0xFFFFFFFF), "ES")
        key.contains("tamoil") ->
            BrandBadgeStyle(Color(0xFF991B1B), Color(0xFFFFFFFF), "TM")
        key.contains("total") || key.contains("erg") ->
            BrandBadgeStyle(Color(0xFFB91C1C), Color(0xFFFFFFFF), "TE")
        key.contains("shell") ->
            BrandBadgeStyle(Color(0xFFCA8A04), Color(0xFF111827), "SH")
        key.contains("rep") ->
            BrandBadgeStyle(Color(0xFFEA580C), Color(0xFFFFFFFF), "RP")
        key.contains("beyfin") ->
            BrandBadgeStyle(Color(0xFF1E3A8A), Color(0xFFFFFFFF), "BF")
        key.contains("enercoop") || key.contains("conad") || key.contains("coop") ->
            BrandBadgeStyle(Color(0xFF15803D), Color(0xFFFFFFFF), "CO")
        key.contains("retitalia") ->
            BrandBadgeStyle(Color(0xFF0F766E), Color(0xFFFFFFFF), "RI")
        else -> {
            val letters = brand.trim()
                .split(Regex("\\s+"))
                .filter { it.isNotEmpty() }
                .take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }
                .ifBlank { "PB" }
            BrandBadgeStyle(Color(0xFF475569), Color(0xFFFFFFFF), letters)
        }
    }
}
