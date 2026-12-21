package com.example.myapplication.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.calculator.CalculatorKey
import com.example.myapplication.calculator.CalculatorSymbols
import com.example.myapplication.ui.theme.CalcTheme

private enum class KeyStyle { Number, Function, FunctionAccent, Operator, Equals }

private data class KeySpec(
    val key: CalculatorKey,
    val label: String,
    val style: KeyStyle,
    val fontSize: TextUnit,
    val descriptionRes: Int,
    val descriptionArg: Int? = null,
    val fontWeight: FontWeight = FontWeight.Medium
)

private val keyRows: List<List<KeySpec>> = listOf(
    listOf(
        KeySpec(CalculatorKey.Clear, "AC", KeyStyle.FunctionAccent, 21.sp, R.string.key_clear, fontWeight = FontWeight.SemiBold),
        KeySpec(CalculatorKey.Parenthesis, "( )", KeyStyle.Function, 22.sp, R.string.key_parenthesis),
        KeySpec(CalculatorKey.Percent, "%", KeyStyle.Function, 24.sp, R.string.key_percent),
        KeySpec(CalculatorKey.Operator(CalculatorSymbols.DIVIDE), "÷", KeyStyle.Operator, 32.sp, R.string.key_divide)
    ),
    listOf(
        KeySpec(CalculatorKey.Digit(7), "7", KeyStyle.Number, 28.sp, R.string.key_digit, 7),
        KeySpec(CalculatorKey.Digit(8), "8", KeyStyle.Number, 28.sp, R.string.key_digit, 8),
        KeySpec(CalculatorKey.Digit(9), "9", KeyStyle.Number, 28.sp, R.string.key_digit, 9),
        KeySpec(CalculatorKey.Operator(CalculatorSymbols.TIMES), "×", KeyStyle.Operator, 30.sp, R.string.key_multiply)
    ),
    listOf(
        KeySpec(CalculatorKey.Digit(4), "4", KeyStyle.Number, 28.sp, R.string.key_digit, 4),
        KeySpec(CalculatorKey.Digit(5), "5", KeyStyle.Number, 28.sp, R.string.key_digit, 5),
        KeySpec(CalculatorKey.Digit(6), "6", KeyStyle.Number, 28.sp, R.string.key_digit, 6),
        KeySpec(CalculatorKey.Operator(CalculatorSymbols.MINUS), "−", KeyStyle.Operator, 32.sp, R.string.key_minus)
    ),
    listOf(
        KeySpec(CalculatorKey.Digit(1), "1", KeyStyle.Number, 28.sp, R.string.key_digit, 1),
        KeySpec(CalculatorKey.Digit(2), "2", KeyStyle.Number, 28.sp, R.string.key_digit, 2),
        KeySpec(CalculatorKey.Digit(3), "3", KeyStyle.Number, 28.sp, R.string.key_digit, 3),
        KeySpec(CalculatorKey.Operator('+'), "+", KeyStyle.Operator, 32.sp, R.string.key_plus)
    ),
    listOf(
        KeySpec(CalculatorKey.ToggleSign, "±", KeyStyle.Function, 26.sp, R.string.key_toggle_sign),
        KeySpec(CalculatorKey.Digit(0), "0", KeyStyle.Number, 28.sp, R.string.key_digit, 0),
        KeySpec(CalculatorKey.Decimal, ",", KeyStyle.Number, 32.sp, R.string.key_decimal),
        KeySpec(CalculatorKey.Equals, "=", KeyStyle.Equals, 32.sp, R.string.key_equals, fontWeight = FontWeight.SemiBold)
    )
)

@Composable
fun CalculatorKeypad(
    onKey: (CalculatorKey) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val gap = if (compact) 8.dp else 11.dp
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        for (row in keyRows) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                for (spec in row) {
                    CalculatorButton(
                        spec = spec,
                        onClick = { onKey(spec.key) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun CalculatorButton(
    spec: KeySpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CalcTheme.colors
    val shape = RoundedCornerShape(26.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    )
    val view = LocalView.current
    val description = spec.descriptionArg?.let { arg ->
        stringResource(spec.descriptionRes, arg)
    } ?: stringResource(spec.descriptionRes)

    val backgroundColor: Color
    val backgroundBrush: Brush?
    val contentColor: Color
    val elevation: Dp
    val shadowColor: Color
    val rippleColor: Color
    var borderColor: Color = colors.buttonBorder

    when (spec.style) {
        KeyStyle.Number -> {
            backgroundColor = colors.numberButton
            backgroundBrush = null
            contentColor = colors.textPrimary
            elevation = if (colors.isDark) 0.dp else 4.dp
            shadowColor = Color(0x260F172A)
            rippleColor = colors.textPrimary.copy(alpha = 0.16f)
        }
        KeyStyle.Function -> {
            backgroundColor = colors.functionButton
            backgroundBrush = null
            contentColor = colors.textPrimary
            elevation = 0.dp
            shadowColor = Color.Transparent
            rippleColor = colors.textPrimary.copy(alpha = 0.16f)
        }
        KeyStyle.FunctionAccent -> {
            backgroundColor = colors.functionButton
            backgroundBrush = null
            contentColor = colors.accentTint
            elevation = 0.dp
            shadowColor = Color.Transparent
            rippleColor = colors.accentTint.copy(alpha = 0.2f)
        }
        KeyStyle.Operator -> {
            backgroundColor = colors.operatorButton
            backgroundBrush = null
            contentColor = colors.operatorText
            elevation = 0.dp
            shadowColor = Color.Transparent
            rippleColor = colors.operatorText.copy(alpha = 0.2f)
        }
        KeyStyle.Equals -> {
            backgroundColor = colors.accentStart
            backgroundBrush = Brush.linearGradient(listOf(colors.accentStart, colors.accentEnd))
            contentColor = colors.accentText
            elevation = 14.dp
            shadowColor = colors.accentStart.copy(alpha = if (colors.isDark) 0.55f else 0.42f)
            rippleColor = Color.White.copy(alpha = 0.32f)
            borderColor = Color.White.copy(alpha = 0.22f)
        }
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (elevation > 0.dp) {
                    Modifier.shadow(
                        elevation = elevation,
                        shape = shape,
                        clip = false,
                        ambientColor = shadowColor,
                        spotColor = shadowColor
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .then(
                if (backgroundBrush != null) {
                    Modifier.background(backgroundBrush, shape)
                } else {
                    Modifier.background(backgroundColor, shape)
                }
            )
            .border(width = 1.dp, color = borderColor, shape = shape)
            .semantics { contentDescription = description }
            .clickable(
                interactionSource = interactionSource,
                indication = rememberRipple(bounded = true, color = rippleColor),
                role = Role.Button,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = spec.label,
            color = contentColor,
            fontSize = spec.fontSize,
            lineHeight = spec.fontSize * 1.1f,
            fontWeight = spec.fontWeight,
            maxLines = 1,
            softWrap = false,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
        )
    }
}
