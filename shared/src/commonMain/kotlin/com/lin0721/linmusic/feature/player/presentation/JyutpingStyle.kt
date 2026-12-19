package com.lin0721.linmusic.feature.player.presentation

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

// 闭口 -m 与入声 -p/-t/-k 尾字母淡色高亮色：
// 深色底亮字叠加柔和暖金，浅色底深字叠加柔和琥珀棕，保持与当前行层级一致
fun jyutpingTailHighlightColor(baseColor: Color): Color {
    val isLightInk = baseColor.luminance() >= 0.45f
    val accent = if (isLightInk) Color(0xFFFFCC66) else Color(0xFFB45309)
    val mixFraction = if (isLightInk) 0.58f else 0.68f
    val targetAlpha = (baseColor.alpha * 1.15f).coerceIn(0.35f, 1f)
    return lerp(baseColor.copy(alpha = 1f), accent, mixFraction).copy(alpha = targetAlpha)
}
