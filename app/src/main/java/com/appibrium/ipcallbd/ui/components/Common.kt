package com.appibrium.ipcallbd.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appibrium.ipcallbd.ui.theme.LocalCallColors

private val avatarPalette = listOf(
    Color(0xFF3D2410) to Color(0xFFFF8B3D),
    Color(0xFF1E2B31) to Color(0xFF8EC9DD),
    Color(0xFF2B2135) to Color(0xFFC5AAE0),
    Color(0xFF1E2B1C) to Color(0xFFA8D5A2),
    Color(0xFF332A1A) to Color(0xFFD8C07A),
)

@Composable
fun Avatar(initials: String, size: Int = 44, seed: Int = initials.hashCode()) {
    val (bg, fg) = avatarPalette[Math.floorMod(seed, avatarPalette.size)]
    Box(
        modifier = Modifier.size(size.dp).clip(CircleShape).background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(initials, color = fg, fontSize = (size * 0.38f).sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun CircleAction(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    size: Int = 64,
    onClick: () -> Unit,
) {
    val extras = LocalCallColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(size.dp)
                .clip(CircleShape)
                .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon, contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(label, color = extras.textMuted, fontSize = 12.sp)
    }
}

@Composable
fun SectionLabel(text: String, accent: Boolean = false) {
    val extras = LocalCallColors.current
    Text(
        text,
        color = if (accent) extras.accent else extras.textMuted,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
    )
}

@Composable
fun StatusPill(text: String, dotColor: Color) {
    val extras = LocalCallColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor))
        Spacer(Modifier.size(8.dp))
        Text(text, color = extras.textMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
