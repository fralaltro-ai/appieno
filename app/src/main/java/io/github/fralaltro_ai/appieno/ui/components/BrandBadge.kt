package io.github.fralaltro_ai.appieno.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import io.github.fralaltro_ai.appieno.ui.theme.Ink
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
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .then(
                if (needsBorder) {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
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
            background = Color(0xFFFFFFFF),
            foreground = Ink,
            monogram = "PB",
            hasBorder = true
        )
    }
    // Whole words only: "ip" or "erg" also hide inside unrelated names.
    val words = brand.lowercase(Locale.ROOT).split(NON_WORD).filter { it.isNotEmpty() }
    fun named(vararg names: String) = names.any { it in words }
    return when {
        named("eni", "agip") -> BrandBadgeStyle(Color(0xFF1F2937), Color(0xFFFACC15), "EN")
        named("q8", "q8easy") -> BrandBadgeStyle(Color(0xFF0B4F6C), Color.White, "Q8")
        named("totalerg", "total", "erg") -> BrandBadgeStyle(Color(0xFFB91C1C), Color.White, "TE")
        named("ip", "api") -> BrandBadgeStyle(Color(0xFFF59E0B), Ink, "IP")
        named("esso") -> BrandBadgeStyle(Color(0xFF1D4ED8), Color.White, "ES")
        named("tamoil") -> BrandBadgeStyle(Color(0xFF991B1B), Color.White, "TM")
        named("shell") -> BrandBadgeStyle(Color(0xFFFACC15), Ink, "SH")
        named("repsol") -> BrandBadgeStyle(Color(0xFFC2410C), Color.White, "RP")
        named("beyfin") -> BrandBadgeStyle(Color(0xFF1E3A8A), Color.White, "BF")
        named("enercoop", "conad", "coop") -> BrandBadgeStyle(Color(0xFF15803D), Color.White, "CO")
        named("retitalia") -> BrandBadgeStyle(Color(0xFF0F766E), Color.White, "RI")
        else -> BrandBadgeStyle(
            Color(0xFF57534E),
            Color.White,
            words.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }
        )
    }
}

private val NON_WORD = Regex("[^\\p{L}\\p{N}]+")
