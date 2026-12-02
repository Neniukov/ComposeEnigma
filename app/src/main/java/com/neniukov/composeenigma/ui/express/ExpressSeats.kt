package com.neniukov.composeenigma.ui.express

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.components.Glyph
import com.neniukov.composeenigma.ui.components.GlyphView
import com.neniukov.composeenigma.ui.theme.ExpressColors as C

@Composable
internal fun CoachStrip(draft: ExpressDraft, onCoach: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        for (coach in expressCoaches) {
            val matches = coach.group(draft.travelers, draft.lowerMinimum) != null
            val selected = coach.number == draft.coachNumber
            val color = animateColorAsState(if (selected) C.Brass else C.Line, label = "Coach outline")
            val background = animateColorAsState(if (selected) C.DarkTeal else C.Panel, label = "Coach surface")
            val shape = RoundedCornerShape(13.dp)
            val description = stringResource(
                R.string.express_coach_label,
                coach.number,
                stringResource(coach.type.title()),
                coach.berths.count { !it.occupied },
            )
            Column(
                Modifier.weight(1f).clip(shape).background(background.value).border(1.dp, color.value, shape)
                    .selectable(selected, role = Role.RadioButton) {
                        onCoach(coach.number)
                    }.semantics { contentDescription = description }
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CoachSilhouette(coach.type, selected, Modifier.fillMaxWidth().height(18.dp))
                Text(
                    stringResource(R.string.express_coach_number, coach.number),
                    color = if (selected) C.Brass else C.Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                )
                Text(
                    stringResource(coach.type.title()),
                    color = C.Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (matches) stringResource(R.string.express_fits, coach.berths.count { !it.occupied })
                    else stringResource(R.string.express_open_count, coach.berths.count { !it.occupied }),
                    color = if (matches) C.Patina else C.Muted,
                    fontSize = 10.sp, lineHeight = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CoachSilhouette(type: CoachClass, selected: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        val left = size.width * 0.12f
        val width = size.width * 0.76f
        val radius = CornerRadius(size.height * 0.19f)
        val light = if (selected) C.Brass else C.Patina
        drawRoundRect(C.CoachRoof, Offset(left, size.height * 0.16f), Size(width, size.height * 0.62f), radius)
        drawLine(light.copy(alpha = 0.56f), Offset(left + 3f, size.height * 0.62f),
            Offset(left + width - 3f, size.height * 0.62f), 1.dp.toPx())
        val windows = if (type == CoachClass.Private) 3 else 5
        val cell = width * 0.7f / windows
        repeat(windows) { index ->
            drawRoundRect(light.copy(alpha = 0.85f), Offset(left + width * 0.15f + index * cell, size.height * 0.31f),
                Size(cell * 0.67f, size.height * 0.22f), CornerRadius(2f))
        }
        for (fraction in listOf(0.18f, 0.82f)) {
            drawCircle(C.Line, size.height * 0.13f, Offset(left + width * fraction, size.height * 0.79f))
        }
    }
}

@Composable
internal fun BerthPlan(
    draft: ExpressDraft,
    focus: Int,
    progress: State<Float>,
    interactive: Boolean,
    onChoose: (Int) -> Unit,
) {
    val semantics = if (interactive) Modifier else Modifier.clearAndSetSemantics { }
    BoxWithConstraints(Modifier.fillMaxSize().then(semantics)) {
        val edge = maxWidth * 0.153f
        val corridor = maxWidth * 0.105f
        val head = maxHeight * 0.132f
        val tail = maxHeight * 0.124f
        Column(Modifier.fillMaxSize().padding(start = edge, end = edge, top = head, bottom = tail)) {
            for (cabin in draft.coach.cabins) {
                val cabinNumber = cabin.first().cabin
                Row(
                    Modifier.fillMaxWidth().weight(1f).padding(vertical = 2.dp).graphicsLayer {
                        val lit = cabinReveal(progress.value, cabinNumber)
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                        alpha = lit
                        translationY = (1f - lit) * 9.dp.toPx()
                        scaleX = 0.955f + 0.045f * lit
                    },
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val split = cabin.size / 2
                    for (side in 0..1) {
                        if (side == 1) {
                            Box(Modifier.width(corridor).fillMaxHeight(), contentAlignment = Alignment.Center) {
                                Text(
                                    stringResource(R.string.express_cabin_number, cabinNumber),
                                    color = if (cabinNumber == focus) C.Brass else C.Muted,
                                    fontFamily = FontFamily.Monospace, fontSize = 11.sp,
                                )
                            }
                        }
                        Column(
                            Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                        ) {
                            for (berth in cabin.subList(side * split, (side + 1) * split)) {
                                val selected = berth.id in draft.seats
                                val enabled = interactive && draft.canChoose(berth)
                                BerthButton(
                                    berth, selected, enabled, replacing = draft.replacing != null,
                                    modifier = Modifier.fillMaxWidth().weight(1f, fill = split > 1),
                                    onClick = { onChoose(berth.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BerthButton(
    berth: Berth,
    selected: Boolean,
    enabled: Boolean,
    replacing: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val scale = animateFloatAsState(
        if (selected) 1f else 0.955f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 290f),
        label = "Berth selection",
    )
    val fill = animateColorAsState(
        when {
            selected -> C.Brass
            berth.occupied -> C.Occupied
            else -> C.DarkTeal
        },
        label = "Berth availability",
    )
    val edge = when {
        selected -> C.Brass
        berth.occupied -> C.Line
        else -> C.Patina
    }
    val label = stringResource(if (berth.lower) R.string.express_lower else R.string.express_upper)
    val availability = stringResource(
        when {
            selected -> R.string.express_chosen
            berth.occupied -> R.string.express_occupied
            else -> R.string.express_available
        },
    )
    val description = stringResource(
        R.string.express_berth_label, berth.number, label, availability, expressMoney(berth.fare),
    )
    val shape = if (berth.lower) RoundedCornerShape(10.dp) else RoundedCornerShape(5.dp)
    val contentColor = if (selected) C.Deep else if (berth.occupied) C.OccupiedInk else C.Ink
    val action = if (replacing) {
        Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    } else {
        Modifier.toggleable(value = selected, enabled = enabled, role = Role.Checkbox) { onClick() }
    }
    val showIcons = LocalDensity.current.fontScale <= 1.3f
    Box(
        modifier.height(48.dp).graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }.clip(shape).background(fill.value).border(1.dp, edge, shape)
            .then(action)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showIcons) {
                Box(
                    Modifier.size(width = 9.dp, height = if (berth.lower) 11.dp else 7.dp)
                        .border(1.dp, if (selected) C.Curtain else edge, RoundedCornerShape(2.dp)),
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(berth.number.toString().padStart(2, '0'), color = contentColor, fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
            Spacer(Modifier.width(3.dp))
            Text(stringResource(if (berth.lower) R.string.express_lower_short else R.string.express_upper_short),
                color = contentColor, fontSize = 10.sp, maxLines = 1)
            if (selected && showIcons) {
                Spacer(Modifier.width(3.dp))
                GlyphView(Glyph.Check, contentColor, Modifier.size(12.dp))
            }
        }
    }
}
