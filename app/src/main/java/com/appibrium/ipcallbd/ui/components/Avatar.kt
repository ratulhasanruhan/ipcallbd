package com.appibrium.ipcallbd.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.absoluteValue

private val darkPairs = listOf(
    Color(0xFF3D2410) to Color(0xFFFF8B3D),
    Color(0xFF1E2B31) to Color(0xFF8EC9DD),
    Color(0xFF2B2135) to Color(0xFFC5AAE0),
    Color(0xFF1E2B1C) to Color(0xFFA8D5A2),
    Color(0xFF332A1A) to Color(0xFFD8C07A),
)
private val lightPairs = listOf(
    Color(0xFFFFE3CD) to Color(0xFFA34000),
    Color(0xFFDCEEF5) to Color(0xFF1D5A6B),
    Color(0xFFEEE2F8) to Color(0xFF5E3A86),
    Color(0xFFE0F0DD) to Color(0xFF2E6B2A),
    Color(0xFFF3E8C8) to Color(0xFF7A611C),
)

@Composable
fun Avatar(initials: String, seed: String, size: Dp = 44.dp, dark: Boolean = MaterialTheme.colorScheme.background.luminanceIsDark()) {
    val pairs = if (dark) darkPairs else lightPairs
    val (bg, fg) = pairs[(seed.hashCode().absoluteValue) % pairs.size]
    Box(
        modifier = Modifier.size(size).background(bg, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(initials, color = fg, fontSize = (size.value * 0.38f).sp, fontWeight = FontWeight.Medium)
    }
}

private fun Color.luminanceIsDark(): Boolean = (red * 0.299f + green * 0.587f + blue * 0.114f) < 0.5f
