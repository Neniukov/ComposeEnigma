package com.neniukov.composeenigma.ui.express

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.components.Glyph
import com.neniukov.composeenigma.ui.components.GlyphView
import com.neniukov.composeenigma.ui.theme.ExpressColors as C

@Composable
internal fun ReviewTicket(
    assignments: List<Berth>,
    confirmed: Boolean,
    canChange: Boolean,
    onReplace: (Int) -> Unit,
) {
    val entrance = remember { Animatable(0f) }
    LaunchedEffect(entrance) { entrance.animateTo(1f, tween(460, easing = FastOutSlowInEasing)) }
    Column(
        Modifier.fillMaxWidth().graphicsLayer {
            alpha = entrance.value
            translationY = (1f - entrance.value) * 20.dp.toPx()
        },
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val heading = if (confirmed) R.string.express_booking_complete else R.string.express_your_trip
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (confirmed) {
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(C.Brass),
                    contentAlignment = Alignment.Center,
                ) {
                    GlyphView(Glyph.Check, C.Deep, Modifier.size(22.dp))
                }
            }
            ExpressTitle(stringResource(heading))
        }
        if (confirmed) {
            Text(stringResource(R.string.express_demo_confirmation), color = C.Muted, fontSize = 14.sp, lineHeight = 21.sp)
        }
        val shape = RoundedCornerShape(21.dp)
        Column(
            Modifier.fillMaxWidth().clip(shape).background(Brush.verticalGradient(listOf(C.Raised, C.Panel)))
                .border(1.dp, C.Line, shape),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 17.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Station(R.string.express_origin_name, R.string.express_departure, Modifier.weight(1f))
                GlyphView(Glyph.Arrow, C.Brass, Modifier.size(26.dp))
                Station(R.string.express_destination_name, R.string.express_arrival, Modifier.weight(1f), end = true)
            }
            TicketPerforation()
            assignments.forEachIndexed { index, berth ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(C.DarkTeal)
                            .border(1.dp, C.Patina, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(berth.number.toString(), color = C.Brass, fontFamily = FontFamily.Monospace, fontSize = 17.sp)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            stringResource(R.string.express_traveler, index + 1),
                            color = C.Ink, fontSize = 15.sp, lineHeight = 18.sp,
                        )
                        Text(
                            stringResource(
                                R.string.express_assignment, berth.coach,
                                stringResource(if (berth.lower) R.string.express_lower else R.string.express_upper),
                            ),
                            color = C.Muted, fontSize = 12.sp, lineHeight = 16.sp,
                        )
                    }
                    Text(expressMoney(berth.fare), color = C.Ink, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                    if (!confirmed) {
                        val changeLabel = stringResource(R.string.express_change_traveler_berth, index + 1)
                        TextButton(
                            onClick = { onReplace(index) },
                            enabled = canChange,
                            modifier = Modifier.semantics { contentDescription = changeLabel },
                            colors = ButtonDefaults.textButtonColors(contentColor = C.Brass),
                        ) {
                            Text(stringResource(R.string.express_change), fontSize = 12.sp)
                        }
                    }
                }
            }
            TicketPerforation()
            Text(
                stringResource(R.string.express_train_route),
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                color = C.Patina, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 16.sp,
            )
        }
        JourneySchedule()
    }
}

@Composable
private fun JourneySchedule() {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(C.Panel).border(1.dp, C.Line, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ExpressTitle(stringResource(R.string.express_schedule), Modifier.weight(1f))
            ExpressLabel(stringResource(R.string.express_overnight))
        }
        ScheduleStop(R.string.express_departure_short, R.string.express_origin_name, first = true)
        ScheduleStop(R.string.express_linz_time, R.string.express_linz)
        ScheduleStop(R.string.express_salzburg_time, R.string.express_salzburg)
        ScheduleStop(R.string.express_arrival_short, R.string.express_destination_name, last = true)
    }
}

@Composable
private fun ScheduleStop(time: Int, station: Int, first: Boolean = false, last: Boolean = false) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(width = 12.dp, height = 20.dp)) {
            if (!first) drawLine(C.Line, Offset(center.x, -4.dp.toPx()), center, 1.2.dp.toPx())
            if (!last) drawLine(C.Line, center, Offset(center.x, size.height + 4.dp.toPx()), 1.2.dp.toPx())
            drawCircle(if (first || last) C.Brass else C.Patina, 2.8.dp.toPx())
        }
        Text(stringResource(station), Modifier.weight(1f), color = C.Ink, fontSize = 13.sp, lineHeight = 20.sp)
        Text(
            stringResource(time), color = C.Muted, fontFamily = FontFamily.Monospace,
            fontSize = 12.sp, lineHeight = 20.sp,
        )
    }
}

@Composable
private fun Station(name: Int, time: Int, modifier: Modifier, end: Boolean = false) {
    val alignment = if (end) Alignment.End else Alignment.Start
    Column(modifier, horizontalAlignment = alignment, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ExpressLabel(stringResource(time))
        Text(
            stringResource(name), color = C.Ink, fontFamily = FontFamily.Serif, fontSize = 25.sp,
            lineHeight = 28.sp, textAlign = if (end) TextAlign.End else TextAlign.Start,
        )
    }
}

@Composable
private fun TicketPerforation() {
    Canvas(Modifier.fillMaxWidth().height(12.dp)) {
        val radius = 6.dp.toPx()
        drawCircle(C.Night, radius, Offset(0f, center.y))
        drawCircle(C.Night, radius, Offset(size.width, center.y))
        drawLine(
            C.Line, Offset(radius * 1.6f, center.y), Offset(size.width - radius * 1.6f, center.y),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
        )
    }
}
