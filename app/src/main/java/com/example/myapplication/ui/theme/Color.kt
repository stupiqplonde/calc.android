package com.example.myapplication.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Собственная палитра приложения. Не зависит от обоев и dynamic color,
 * чтобы калькулятор выглядел одинаково аккуратно на любом устройстве.
 */
@Immutable
data class CalculatorColors(
    val isDark: Boolean,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val glowTertiary: Color,
    val panelTop: Color,
    val panelBottom: Color,
    val panelBorderTop: Color,
    val panelBorderBottom: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val numberButton: Color,
    val functionButton: Color,
    val operatorButton: Color,
    val operatorText: Color,
    val accentStart: Color,
    val accentEnd: Color,
    val accentText: Color,
    val accentTint: Color,
    val accentSoft: Color,
    val error: Color,
    val errorSoft: Color,
    val scrim: Color,
    val sheet: Color,
    val sheetItem: Color,
    val divider: Color,
    val buttonBorder: Color
)

val DarkCalculatorColors = CalculatorColors(
    isDark = true,
    backgroundTop = Color(0xFF080A14),
    backgroundBottom = Color(0xFF0D1020),
    glowPrimary = Color(0xFF6C5CE7),
    glowSecondary = Color(0xFF2E7CF6),
    glowTertiary = Color(0xFF1FB8A6),
    panelTop = Color(0xCC14192B),
    panelBottom = Color(0x991B2038),
    panelBorderTop = Color(0x33FFFFFF),
    panelBorderBottom = Color(0x0AFFFFFF),
    textPrimary = Color(0xFFF4F6FF),
    textSecondary = Color(0xFFA9B2D0),
    textMuted = Color(0xFF6F7999),
    numberButton = Color(0xFF191F33),
    functionButton = Color(0xFF242B44),
    operatorButton = Color(0xFF2B2856),
    operatorText = Color(0xFFC7B8FF),
    accentStart = Color(0xFF8F7BFF),
    accentEnd = Color(0xFF5B8CFF),
    accentText = Color(0xFFFFFFFF),
    accentTint = Color(0xFFBDB1FF),
    accentSoft = Color(0x268F7BFF),
    error = Color(0xFFFF7387),
    errorSoft = Color(0x26FF7387),
    scrim = Color(0xB8050710),
    sheet = Color(0xFF12172A),
    sheetItem = Color(0xFF1B2239),
    divider = Color(0x14FFFFFF),
    buttonBorder = Color(0x12FFFFFF)
)

val LightCalculatorColors = CalculatorColors(
    isDark = false,
    backgroundTop = Color(0xFFF7F8FE),
    backgroundBottom = Color(0xFFECEFFA),
    glowPrimary = Color(0xFFA78BFA),
    glowSecondary = Color(0xFF60A5FA),
    glowTertiary = Color(0xFFF0ABFC),
    panelTop = Color(0xE6FFFFFF),
    panelBottom = Color(0xBFFFFFFF),
    panelBorderTop = Color(0xFFFFFFFF),
    panelBorderBottom = Color(0x140F172A),
    textPrimary = Color(0xFF11162B),
    textSecondary = Color(0xFF5C6785),
    textMuted = Color(0xFF8E97B0),
    numberButton = Color(0xFFFFFFFF),
    functionButton = Color(0xFFE8ECF7),
    operatorButton = Color(0xFFE9E4FF),
    operatorText = Color(0xFF5043C8),
    accentStart = Color(0xFF6F5CF6),
    accentEnd = Color(0xFF4F82F7),
    accentText = Color(0xFFFFFFFF),
    accentTint = Color(0xFF5647D9),
    accentSoft = Color(0x1F6F5CF6),
    error = Color(0xFFD93B59),
    errorSoft = Color(0x1FD93B59),
    scrim = Color(0x73101729),
    sheet = Color(0xFFFFFFFF),
    sheetItem = Color(0xFFF4F6FC),
    divider = Color(0x140F172A),
    buttonBorder = Color(0x120F172A)
)

val LocalCalculatorColors = staticCompositionLocalOf { DarkCalculatorColors }
