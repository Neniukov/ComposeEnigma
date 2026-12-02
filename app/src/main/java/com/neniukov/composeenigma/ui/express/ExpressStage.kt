package com.neniukov.composeenigma.ui.express

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.components.Glyph
import com.neniukov.composeenigma.ui.components.GlyphView
import com.neniukov.composeenigma.ui.theme.ExpressColors as C

@Composable
internal fun ExpressStage(draft: ExpressDraft, onChoose: (Int) -> Unit, onCoach: (Int) -> Unit) {
    val opened = draft.step == BookingStep.Coach
    val reveal = remember { Animatable(if (opened) 1f else 0f) }
    val progress = reveal.asState()
    var replayRequest by remember { mutableIntStateOf(0) }
    var playedRequest by remember { mutableIntStateOf(0) }
    val guide = remember { Animatable(if (draft.seats.isEmpty()) 0f else 1f) }
    val guideProgress = guide.asState()
    val selected = remember(draft.seats, draft.coachNumber) {
        draft.assignments.filter { it.coach == draft.coachNumber }
    }
    LaunchedEffect(selected) {
        guide.snapTo(0f)
        if (selected.isNotEmpty()) guide.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(opened, replayRequest) {
        if (opened && playedRequest != replayRequest) {
            playedRequest = replayRequest
            reveal.snapTo(0f)
        }
        reveal.animateTo(
            if (opened) 1f else 0f,
            if (opened) coachOpening else tween(460, easing = FastOutSlowInEasing),
        )
    }
    val carriage = remember { Animatable(draft.coachNumber.toFloat()) }
    val dragOffset = remember { mutableFloatStateOf(0f) }
    val released = remember { mutableIntStateOf(0) }
    val carriagePosition = remember { derivedStateOf { carriage.value + dragOffset.floatValue } }
    LaunchedEffect(draft.coachNumber, released.intValue) {
        if (dragOffset.floatValue != 0f) {
            carriage.snapTo(carriage.value + dragOffset.floatValue)
            dragOffset.floatValue = 0f
        }
        carriage.animateTo(draft.coachNumber.toFloat(), tween(460, easing = FastOutSlowInEasing))
    }
    val focus = draft.assignments.firstOrNull { it.coach == draft.coachNumber }?.cabin
        ?: draft.coach.group(draft.travelers, draft.lowerMinimum)?.first()?.cabin
        ?: 2
    val shape = RoundedCornerShape(23.dp)
    val stageHeight = 414.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.4f)
    Box(
        Modifier.fillMaxWidth().height(stageHeight).clip(shape).border(1.dp, C.Line, shape)
            .pointerInput(opened, draft.coachNumber) {
                if (opened) return@pointerInput
                var horizontal = 0f
                detectHorizontalDragGestures(
                    onDragStart = { horizontal = 0f },
                    onDragEnd = {
                        val offset = when {
                            horizontal > 36.dp.toPx() -> -1
                            horizontal < -36.dp.toPx() -> 1
                            else -> 0
                        }
                        val index = expressCoaches.indexOf(draft.coach)
                        val next = expressCoaches[(index + offset).coerceIn(expressCoaches.indices)].number
                        if (next != draft.coachNumber) onCoach(next)
                        released.intValue++
                    },
                    onDragCancel = { released.intValue++ },
                ) { change, amount ->
                    change.consume()
                    horizontal += amount
                    val position = draft.coachNumber - horizontal / (size.width * 0.84f)
                    val first = expressCoaches.first().number.toFloat()
                    val last = expressCoaches.last().number.toFloat()
                    val bounded = position.coerceIn(first, last)
                    dragOffset.floatValue = bounded - draft.coachNumber + (position - bounded) * 0.18f
                }
            },
    ) {
        ExpressArtwork(
            progress, draft.coach, focus, Modifier.fillMaxSize(), carriagePosition,
            selected, guideProgress,
        )
        StageOverlay(
            progress, opened, draft, focus, onChoose,
            onReplay = { replayRequest++ },
        )
    }
}

private val coachOpening = tween<Float>(1540, easing = LinearEasing)

@Composable
private fun StageOverlay(
    progress: State<Float>,
    opened: Boolean,
    draft: ExpressDraft,
    focus: Int,
    onChoose: (Int) -> Unit,
    onReplay: () -> Unit,
) {
    val profileVisible by remember(progress) { derivedStateOf { progress.value < 0.32f } }
    val planReady by remember(progress) { derivedStateOf { progress.value >= 0.997f } }
    BerthPlan(draft, focus, progress, interactive = opened && planReady, onChoose = onChoose)
    if (profileVisible) {
        BoxWithConstraints(Modifier.fillMaxSize().graphicsLayer {
            alpha = (1f - progress.value / 0.32f).coerceIn(0f, 1f)
        }) {
            Column(
                Modifier.align(Alignment.TopStart).padding(horizontal = 19.dp, vertical = 24.dp)
                    .widthIn(max = maxWidth * 0.67f),
            ) {
                ExpressLabel(stringResource(R.string.express_origin_time))
                Text(
                    stringResource(R.string.express_destination),
                    color = C.Ink, fontFamily = FontFamily.Serif, fontSize = 44.sp, lineHeight = 48.sp,
                )
            }
            Text(
                stringResource(R.string.express_coach_number, draft.coachNumber),
                Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp),
                color = C.Brass, fontFamily = FontFamily.Monospace, fontSize = 11.sp, letterSpacing = 1.sp,
            )
        }
    }
    if (opened && planReady) {
        val replayLabel = stringResource(R.string.express_replay)
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(5.dp).size(48.dp).clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = replayLabel,
                        onClick = onReplay,
                    ).semantics { contentDescription = replayLabel },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(33.dp).clip(CircleShape).background(C.Deep)
                        .border(1.dp, C.Patina, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    GlyphView(Glyph.Play, C.Brass, Modifier.size(15.dp))
                }
            }
        }
    }
}
