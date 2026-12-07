package com.example.murekkep.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private data class SubjectColors(val light: Color, val dark: Color)

private val subjectPalette = mapOf(
    1 to SubjectColors(light = Color(0xFF244B7A), dark = Color(0xFF304C72)),
    2 to SubjectColors(light = Color(0xFF9B85D6), dark = Color(0xFF49425E)),
    3 to SubjectColors(light = Color(0xFF5BA8E0), dark = Color(0xFF405D73)),
    4 to SubjectColors(light = Color(0xFFB878CC), dark = Color(0xFF504057)),
    5 to SubjectColors(light = Color(0xFF6FB578), dark = Color(0xFF354D39)),
    6 to SubjectColors(light = Color(0xFFD97C6C), dark = Color(0xFF583E3B)),
    7 to SubjectColors(light = Color(0xFFC99A6B), dark = Color(0xFF514337)),
    8 to SubjectColors(light = Color(0xFF5BB0A6), dark = Color(0xFF304D4B)),
    9 to SubjectColors(light = Color(0xFFD4B455), dark = Color(0xFF534D32)),
    10 to SubjectColors(light = Color(0xFF65AD8B), dark = Color(0xFF354A40)),
    11 to SubjectColors(light = Color(0xFFCC78A3), dark = Color(0xFF573D4D)),
    12 to SubjectColors(light = Color(0xFF9E9689), dark = Color(0xFF45433F))
)

internal val subjectColorKeys: Set<Int> get() = subjectPalette.keys

@Composable
internal fun subjectColor(colorKey: Int): Color {
    val colors = subjectPalette[colorKey] ?: return MaterialTheme.colorScheme.outline
    return if (LocalMurekkepDarkTheme.current) colors.dark else colors.light
}
