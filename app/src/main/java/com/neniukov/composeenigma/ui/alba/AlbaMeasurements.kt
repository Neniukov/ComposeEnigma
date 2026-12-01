package com.neniukov.composeenigma.ui.alba

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.theme.AlbaColors as C

@Composable
internal fun AlbaMeasurementToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val description = stringResource(R.string.alba_show_dimensions)
    val foreground = if (checked) C.Paper else C.Ink
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (checked) C.Moss else C.Paper)
            .border(1.dp, if (checked) C.Moss else C.Line, CircleShape)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(21.dp)) {
            val unit = size.width / 22f
            val stroke = 1.25f * unit
            rotate(-35f) {
                drawRect(
                    foreground,
                    topLeft = Offset(2f * unit, 7f * unit),
                    size = Size(18f * unit, 8f * unit),
                    style = Stroke(stroke),
                )
                for (mark in 1..4) {
                    val x = (2f + 3.6f * mark) * unit
                    drawLine(foreground, Offset(x, 7f * unit), Offset(x, 10f * unit), stroke)
                }
            }
        }
    }
}

@Composable
internal fun AlbaMeasurementOverlay(
    visible: Boolean,
    selectedSize: AlbaSize,
    compactHeight: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = EnterTransition.None,
        exit = fadeOut(tween(180)),
    ) {
        val progress = transition.animateFloat(
            transitionSpec = { tween(durationMillis = 460, easing = FastOutSlowInEasing) },
            label = "Measurement lines",
        ) { state -> if (state == EnterExitState.Visible) 1f else 0f }
        Box(Modifier.fillMaxSize()) {
            Canvas(Modifier.fillMaxSize()) {
                val amount = progress.value
                val widthY = size.height * (if (compactHeight) 0.145f else 0.19f)
                val widthMid = size.width * 0.5f
                val widthHalf = size.width * 0.37f * amount
                val heightInset = 27.dp.toPx()
                val heightX = if (layoutDirection == LayoutDirection.Ltr) size.width - heightInset else heightInset
                val heightMid = size.height * 0.55f
                val heightHalf = size.height * (if (compactHeight) 0.22f else 0.28f) * amount
                val tick = 5.dp.toPx() * amount
                val left = widthMid - widthHalf
                val right = widthMid + widthHalf
                val top = heightMid - heightHalf
                val bottom = heightMid + heightHalf
                measurementStroke(Offset(left, widthY), Offset(right, widthY), amount)
                measurementStroke(Offset(left, widthY - tick), Offset(left, widthY + tick), amount)
                measurementStroke(Offset(right, widthY - tick), Offset(right, widthY + tick), amount)
                measurementStroke(Offset(heightX, top), Offset(heightX, bottom), amount)
                measurementStroke(Offset(heightX - tick, top), Offset(heightX + tick, top), amount)
                measurementStroke(Offset(heightX - tick, bottom), Offset(heightX + tick, bottom), amount)
            }
            MeasurementLabel(
                centimeters = selectedSize.width,
                description = stringResource(R.string.alba_width_description, selectedSize.width),
                modifier = Modifier
                    .align(BiasAlignment(0f, if (compactHeight) -0.82f else -0.67f))
                    .graphicsLayer { alpha = ((progress.value - 0.3f) / 0.7f).coerceIn(0f, 1f) },
            )
            MeasurementLabel(
                centimeters = selectedSize.height,
                description = stringResource(R.string.alba_height_description, selectedSize.height),
                modifier = Modifier
                    .align(BiasAlignment(1f, 0.11f))
                    .padding(end = 7.dp)
                    .graphicsLayer { alpha = ((progress.value - 0.3f) / 0.7f).coerceIn(0f, 1f) },
            )
        }
    }
}

private fun DrawScope.measurementStroke(start: Offset, end: Offset, alpha: Float) {
    drawLine(C.Paper, start, end, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round, alpha = alpha * 0.85f)
    drawLine(C.Moss, start, end, strokeWidth = 1.15.dp.toPx(), cap = StrokeCap.Round, alpha = alpha)
}

@Composable
private fun MeasurementLabel(centimeters: Int, description: String, modifier: Modifier) {
    Text(
        stringResource(R.string.alba_dimension_cm, centimeters),
        modifier
            .background(C.Moss, CircleShape)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clearAndSetSemantics { contentDescription = description },
        color = C.Paper,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold,
    )
}
