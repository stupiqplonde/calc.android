package com.example.myapplication.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.calculator.CalculatorEvaluator
import com.example.myapplication.calculator.CalculatorState
import com.example.myapplication.ui.theme.CalcTheme

private data class StatusInfo(
    val label: String,
    val dotColor: Color,
    val containerColor: Color
)

@Composable
fun CalculatorDisplay(
    state: CalculatorState,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CalcTheme.colors
    val formattedExpression = remember(state.expression) {
        CalculatorEvaluator.formatExpression(state.expression)
    }
    val expressionHint = stringResource(R.string.expression_hint)

    val status = when {
        state.errorMessage != null -> StatusInfo(
            label = stringResource(R.string.status_error),
            dotColor = colors.error,
            containerColor = colors.errorSoft
        )
        state.isEvaluated -> StatusInfo(
            label = stringResource(R.string.status_result),
            dotColor = colors.accentTint,
            containerColor = colors.accentSoft
        )
        state.expression.isNotEmpty() -> StatusInfo(
            label = stringResource(R.string.status_expression),
            dotColor = colors.accentTint,
            containerColor = colors.accentSoft
        )
        else -> StatusInfo(
            label = stringResource(R.string.status_ready),
            dotColor = colors.textMuted,
            containerColor = colors.functionButton.copy(alpha = 0.6f)
        )
    }

    val shape = RoundedCornerShape(30.dp)
    val shadowColor = if (colors.isDark) {
        Color.Black.copy(alpha = 0.55f)
    } else {
        colors.accentStart.copy(alpha = 0.22f)
    }
    val hasError = state.errorMessage != null

    Box(
        modifier = modifier
            .shadow(
                elevation = if (colors.isDark) 18.dp else 14.dp,
                shape = shape,
                clip = false,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(colors.panelTop, colors.panelBottom)))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(colors.panelBorderTop, colors.panelBorderBottom)
                ),
                shape = shape
            )
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val compactHeight = maxHeight < 190.dp
            val resultFontSize = resultFontSize(state.resultDisplay, hasError, compactHeight)
            val buttonSize = if (compactHeight) 32.dp else 36.dp

            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatusChip(info = status, compact = compactHeight)
                    if (state.expression.isNotEmpty()) {
                        RoundIconButton(
                            iconRes = R.drawable.ic_backspace,
                            contentDescription = stringResource(R.string.action_backspace),
                            onClick = onBackspace,
                            size = buttonSize,
                            iconSize = if (compactHeight) 17.dp else 19.dp,
                            containerColor = Color.Transparent,
                            tint = if (hasError) colors.error else colors.textSecondary,
                            showBorder = false
                        )
                    } else {
                        Spacer(modifier = Modifier.size(buttonSize))
                    }
                }

                Spacer(modifier = Modifier.height(if (compactHeight) 4.dp else 8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.8f),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    val isHint = formattedExpression.isEmpty()
                    Text(
                        text = if (isHint) expressionHint else formattedExpression,
                        modifier = Modifier.fillMaxWidth(),
                        color = if (isHint) colors.textMuted.copy(alpha = 0.85f) else colors.textSecondary,
                        fontSize = when {
                            isHint && compactHeight -> 15.sp
                            isHint -> 17.sp
                            compactHeight -> 20.sp
                            else -> 23.sp
                        },
                        lineHeight = when {
                            isHint && compactHeight -> 20.sp
                            isHint -> 24.sp
                            compactHeight -> 26.sp
                            else -> 30.sp
                        },
                        fontWeight = if (isHint) FontWeight.Normal else FontWeight.Medium,
                        textAlign = TextAlign.End,
                        maxLines = if (compactHeight) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.35f),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = state.resultDisplay,
                        modifier = Modifier.fillMaxWidth(),
                        color = if (hasError) colors.error else colors.textPrimary,
                        fontSize = resultFontSize,
                        lineHeight = resultFontSize * 1.06f,
                        fontWeight = if (hasError) FontWeight.SemiBold else FontWeight.Medium,
                        letterSpacing = if (hasError) 0.sp else (-1).sp,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusChip(info: StatusInfo, compact: Boolean) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(info.containerColor)
            .padding(
                horizontal = if (compact) 9.dp else 11.dp,
                vertical = if (compact) 5.dp else 7.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(info.dotColor)
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = info.label.uppercase(),
            color = info.dotColor,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp,
            maxLines = 1
        )
    }
}

private fun resultFontSize(text: String, isError: Boolean, compact: Boolean): TextUnit {
    val length = text.length
    return if (isError) {
        when {
            compact -> if (length <= 13) 28.sp else 22.sp
            length <= 13 -> 32.sp
            length <= 18 -> 27.sp
            else -> 23.sp
        }
    } else if (compact) {
        when {
            length <= 7 -> 54.sp
            length <= 9 -> 46.sp
            length <= 11 -> 40.sp
            length <= 14 -> 34.sp
            length <= 18 -> 28.sp
            else -> 24.sp
        }
    } else {
        when {
            length <= 7 -> 68.sp
            length <= 9 -> 58.sp
            length <= 11 -> 48.sp
            length <= 14 -> 40.sp
            length <= 18 -> 33.sp
            else -> 27.sp
        }
    }
}
