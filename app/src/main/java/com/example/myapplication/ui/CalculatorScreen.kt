package com.example.myapplication.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.calculator.CalculatorKey
import com.example.myapplication.calculator.CalculatorState
import com.example.myapplication.calculator.HistoryEntry
import com.example.myapplication.ui.theme.CalcTheme
import com.example.myapplication.ui.theme.CalculatorTheme

/**
 * Главный экран калькулятора. Адаптируется к портретной и ландшафтной
 * ориентации, поддерживает светлую и тёмную темы.
 */
@Composable
fun CalculatorScreen(
    state: CalculatorState,
    darkTheme: Boolean,
    onKey: (CalculatorKey) -> Unit,
    onHistoryEntry: (HistoryEntry) -> Unit,
    onClearHistory: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CalcTheme.colors
    var showHistory by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = showHistory) {
        showHistory = false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(colors.backgroundTop, colors.backgroundBottom)
                )
            )
    ) {
        BackgroundGlow()

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
        ) {
            val landscape = maxWidth > maxHeight

            if (landscape) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 920.dp)
                        .fillMaxSize()
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                ) {
                    TopBar(
                        historyCount = state.history.size,
                        darkTheme = darkTheme,
                        onHistoryClick = { showHistory = true },
                        onToggleTheme = onToggleTheme,
                        compact = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        CalculatorDisplay(
                            state = state,
                            onBackspace = { onKey(CalculatorKey.Backspace) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        CalculatorKeypad(
                            onKey = onKey,
                            compact = true,
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight()
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxSize()
                        .align(Alignment.Center)
                        .padding(horizontal = 18.dp)
                ) {
                    TopBar(
                        historyCount = state.history.size,
                        darkTheme = darkTheme,
                        onHistoryClick = { showHistory = true },
                        onToggleTheme = onToggleTheme,
                        compact = false
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    CalculatorDisplay(
                        state = state,
                        onBackspace = { onKey(CalculatorKey.Backspace) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.95f)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    CalculatorKeypad(
                        onKey = onKey,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.5f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }

        // Затемнение под панелью истории.
        AnimatedVisibility(
            visible = showHistory,
            enter = fadeIn(animationSpec = tween(220)),
            exit = fadeOut(animationSpec = tween(180)),
            modifier = Modifier.matchParentSize()
        ) {
            val closeLabel = stringResource(R.string.action_close)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.scrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = closeLabel,
                        onClick = { showHistory = false }
                    )
            )
        }

        // Панель истории выезжает снизу.
        AnimatedVisibility(
            visible = showHistory,
            enter = slideInVertically(animationSpec = tween(320)) { it } +
                fadeIn(animationSpec = tween(200)),
            exit = slideOutVertically(animationSpec = tween(260)) { it } +
                fadeOut(animationSpec = tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            HistorySheet(
                history = state.history,
                onClose = { showHistory = false },
                onClear = onClearHistory,
                onSelect = { entry ->
                    onHistoryEntry(entry)
                    showHistory = false
                },
                modifier = Modifier.widthIn(max = 560.dp)
            )
        }
    }
}

@Composable
private fun BackgroundGlow() {
    val colors = CalcTheme.colors
    val primaryAlpha = if (colors.isDark) 0.42f else 0.30f
    val secondaryAlpha = if (colors.isDark) 0.26f else 0.22f
    val tertiaryAlpha = if (colors.isDark) 0.16f else 0.20f

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 120.dp, y = (-150).dp)
                .size(370.dp)
                .clip(CircleShape)
                .background(glowBrush(colors.glowPrimary, primaryAlpha))
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-160).dp, y = 140.dp)
                .size(350.dp)
                .clip(CircleShape)
                .background(glowBrush(colors.glowSecondary, secondaryAlpha))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-110).dp, y = 130.dp)
                .size(370.dp)
                .clip(CircleShape)
                .background(glowBrush(colors.glowTertiary, tertiaryAlpha))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 140.dp, y = 110.dp)
                .size(310.dp)
                .clip(CircleShape)
                .background(glowBrush(colors.glowPrimary, primaryAlpha * 0.7f))
        )
    }
}

private fun glowBrush(color: Color, alpha: Float): Brush =
    Brush.radialGradient(
        colors = listOf(
            color.copy(alpha = alpha),
            color.copy(alpha = alpha * 0.35f),
            Color.Transparent
        )
    )

@Composable
private fun TopBar(
    historyCount: Int,
    darkTheme: Boolean,
    onHistoryClick: () -> Unit,
    onToggleTheme: () -> Unit,
    compact: Boolean
) {
    val colors = CalcTheme.colors
    val historyDescription = if (historyCount > 0) {
        stringResource(R.string.action_history) + ", " +
            stringResource(R.string.history_count, historyCount)
    } else {
        stringResource(R.string.action_history)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compact) 46.dp else 56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BrandMark()
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.app_name),
            color = colors.textPrimary,
            fontSize = if (compact) 19.sp else 21.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp
        )
        Spacer(modifier = Modifier.weight(1f))

        RoundIconButton(
            iconRes = if (darkTheme) R.drawable.ic_light_mode else R.drawable.ic_dark_mode,
            contentDescription = stringResource(R.string.action_toggle_theme),
            onClick = onToggleTheme,
            size = if (compact) 40.dp else 44.dp
        )
        Spacer(modifier = Modifier.width(10.dp))
        RoundIconButton(
            iconRes = R.drawable.ic_history,
            contentDescription = historyDescription,
            onClick = onHistoryClick,
            badgeCount = historyCount,
            size = if (compact) 40.dp else 44.dp
        )
    }
}

@Preview(name = "Тёмная тема", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun CalculatorDarkPreview() {
    CalculatorTheme(darkTheme = true) {
        CalculatorScreen(
            state = CalculatorState(
                expression = "1250×12",
                resultDisplay = "15\u00A0000",
                rawResult = "15000",
                history = listOf(
                    HistoryEntry("1250×12", "15\u00A0000", "15000"),
                    HistoryEntry("200+10%", "220", "220")
                )
            ),
            darkTheme = true,
            onKey = {},
            onHistoryEntry = {},
            onClearHistory = {},
            onToggleTheme = {}
        )
    }
}

@Preview(name = "Светлая тема", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun CalculatorLightPreview() {
    CalculatorTheme(darkTheme = false) {
        CalculatorScreen(
            state = CalculatorState(),
            darkTheme = false,
            onKey = {},
            onHistoryEntry = {},
            onClearHistory = {},
            onToggleTheme = {}
        )
    }
}
