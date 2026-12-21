package com.example.myapplication.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.theme.CalcTheme

/** Фирменный знак приложения: градиентный квадрат со знаком «равно». */
@Composable
fun BrandMark(modifier: Modifier = Modifier) {
    val colors = CalcTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .size(44.dp)
            .shadow(
                elevation = 10.dp,
                shape = shape,
                clip = false,
                ambientColor = colors.accentStart.copy(alpha = 0.55f),
                spotColor = colors.accentStart.copy(alpha = 0.55f)
            )
            .background(
                Brush.linearGradient(listOf(colors.accentStart, colors.accentEnd)),
                shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            val stroke = size.height * 0.13f
            val startX = size.width * 0.12f
            val endX = size.width * 0.88f
            drawLine(
                color = Color.White,
                start = Offset(startX, size.height * 0.34f),
                end = Offset(endX, size.height * 0.34f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(startX, size.height * 0.68f),
                end = Offset(endX, size.height * 0.68f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

/** Круглая/скруглённая иконка-кнопка с необязательным счётчиком. */
@Composable
fun RoundIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    size: Dp = 44.dp,
    iconSize: Dp = 21.dp,
    containerColor: Color? = null,
    tint: Color? = null,
    showBorder: Boolean = true
) {
    val colors = CalcTheme.colors
    val resolvedContainer = containerColor ?: colors.panelTop
    val resolvedTint = tint ?: colors.textPrimary
    val shape = RoundedCornerShape(15.dp)
    val interactionSource = remember { MutableInteractionSource() }

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .background(resolvedContainer)
                .then(
                    if (showBorder) Modifier.border(1.dp, colors.buttonBorder, shape) else Modifier
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = rememberRipple(bounded = true, color = resolvedTint.copy(alpha = 0.2f)),
                    role = Role.Button,
                    onClick = onClick
                )
                .semantics { this.contentDescription = contentDescription },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = resolvedTint,
                modifier = Modifier.size(iconSize)
            )
        }

        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 5.dp, y = (-5).dp)
                    .widthIn(min = 18.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(colors.accentStart, colors.accentEnd)))
                    .padding(horizontal = 5.dp, vertical = 3.dp)
                    .clearAndSetSemantics { },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    color = Color.White,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
