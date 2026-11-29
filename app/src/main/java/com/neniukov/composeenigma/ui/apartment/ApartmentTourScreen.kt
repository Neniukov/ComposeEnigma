package com.neniukov.composeenigma.ui.apartment

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.components.Glyph
import com.neniukov.composeenigma.ui.components.GlyphView
import kotlinx.coroutines.currentCoroutineContext
import com.neniukov.composeenigma.ui.theme.ApartmentTourColors as C

@Composable
internal fun ApartmentTourRoute(isActive: Boolean, onBack: () -> Unit) {
    val session = rememberSaveable(saver = ApartmentSession.Saver) { ApartmentSession() }
    val context = LocalContext.current
    val supported = remember(context) { ApartmentSurface.supported(context) }
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    var reducedMotion by remember { mutableStateOf(false) }
    var attempt by remember { mutableStateOf(0) }
    val state = if (supported) session.presentation else TourPresentation(ApartmentStop.Entrance, render = TourRenderStatus.Unsupported)

    LaunchedEffect(Unit) {
        val durationScale = currentCoroutineContext()[MotionDurationScale]
        snapshotFlow { durationScale?.scaleFactor == 0f }.collect { reducedMotion = it }
    }

    Box(Modifier.fillMaxSize().background(C.Night)) {
        if (supported) key(attempt) {
            AndroidView(
                factory = {
                    ApartmentSurface(it, session).also { view -> session.attach(view) }
                },
                modifier = Modifier.fillMaxSize(),
                update = {
                    it.setRunning(isActive && lifecycleState.isAtLeast(Lifecycle.State.STARTED))
                    it.setReducedMotion(reducedMotion)
                },
                onRelease = {
                    it.setRunning(false)
                    session.release(it)
                },
            )
        }
        ApartmentTourScreen(
            state = state,
            onBack = onBack,
            onLook = { dx, dy -> session.surface?.look(dx, dy) },
            onMove = { x, z -> session.surface?.move(x, z) },
            onGuide = { stop -> session.surface?.guide(stop) },
            onRetry = {
                session.setStatus(TourRenderStatus.Loading)
                attempt++
            },
        )
    }
}

@Composable
private fun ApartmentTourScreen(
    state: TourPresentation,
    onBack: () -> Unit,
    onLook: (Float, Float) -> Unit,
    onMove: (Float, Float) -> Unit,
    onGuide: (ApartmentStop) -> Unit,
    onRetry: () -> Unit,
) {
    val ready = state.render == TourRenderStatus.Ready
    Box(Modifier.fillMaxSize()) {
        if (ready) {
            LookArea(onLook, Modifier.fillMaxSize())
            Box(
                Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth().height(190.dp)
                    .background(Brush.verticalGradient(listOf(C.Night.copy(alpha = 0f), C.Night.copy(alpha = .76f)))),
            )
        }
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth().align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TourBackButton(onBack)
                if (ready) {
                    Text(
                        stringResource(state.stop.label),
                        Modifier.clip(RoundedCornerShape(50)).background(C.Panel)
                            .border(1.dp, C.Line, RoundedCornerShape(50))
                            .padding(horizontal = 16.dp, vertical = 11.dp)
                            .semantics { heading() },
                        color = C.Paper,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            if (ready) {
                Column(
                    Modifier.align(Alignment.BottomCenter).widthIn(max = 625.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (state.stop == ApartmentStop.Entrance) {
                        Text(
                            stringResource(R.string.apartment_controls),
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(C.Panel)
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            color = C.Muted,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(15.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        WalkPad(onMove)
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                            val label = if (state.guiding) R.string.apartment_guiding else state.stop.action
                            TourButton(
                                stringResource(label),
                                enabled = !state.guiding,
                                onClick = { onGuide(state.stop.next ?: ApartmentStop.Entrance) },
                            )
                        }
                    }
                }
            } else {
                TourStatus(state.render, onRetry, Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
private fun LookArea(onLook: (Float, Float) -> Unit, modifier: Modifier = Modifier) {
    val look by rememberUpdatedState(onLook)
    val lookDescription = stringResource(R.string.apartment_look)
    val left = stringResource(R.string.apartment_look_left)
    val right = stringResource(R.string.apartment_look_right)
    Box(
        modifier.semantics {
            contentDescription = lookDescription
            customActions = listOf(
                CustomAccessibilityAction(left) { look(.55f, 0f); true },
                CustomAccessibilityAction(right) { look(-.55f, 0f); true },
            )
        }.pointerInput(Unit) {
            detectDragGestures { change, delta ->
                change.consume()
                val gain = 2.7f / size.width.coerceAtLeast(1)
                look(delta.x * gain, delta.y * gain)
            }
        },
    )
}

@Composable
internal fun WalkPad(onMove: (Float, Float) -> Unit) {
    var direction by remember { mutableStateOf(Offset.Zero) }
    val move by rememberUpdatedState(onMove)
    val description = stringResource(R.string.apartment_walk)
    Canvas(
        Modifier.size(91.dp).semantics { contentDescription = description }.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.width * .33f

                fun steer(position: Offset) {
                    val raw = (position - center) / radius
                    val normalized = raw / raw.getDistance().coerceAtLeast(1f)
                    direction = if (normalized.getDistance() < .11f) Offset.Zero else normalized
                    move(direction.x, -direction.y)
                }

                down.consume()
                try {
                    steer(down.position)
                    do {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed || change.isConsumed) break
                        steer(change.position)
                        change.consume()
                    } while (true)
                } finally {
                    direction = Offset.Zero
                    move(0f, 0f)
                }
            }
        },
    ) {
        val radius = size.minDimension / 2f - 1.dp.toPx()
        drawCircle(C.Panel, radius)
        drawCircle(C.Line, radius, style = Stroke(1.dp.toPx()))
        val grip = center + direction * size.minDimension * .27f
        val chevron = size.minDimension * .07f
        val top = center.y - radius * .75f
        drawLine(C.Muted, Offset(center.x - chevron, top + chevron), Offset(center.x, top), 1.4.dp.toPx(), StrokeCap.Round)
        drawLine(C.Muted, Offset(center.x, top), Offset(center.x + chevron, top + chevron), 1.4.dp.toPx(), StrokeCap.Round)
        drawCircle(C.Paper, radius * .33f, grip)
    }
}

@Composable
internal fun TourButton(label: String, enabled: Boolean, onClick: () -> Unit, showArrow: Boolean = true) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.heightIn(min = 52.dp).clip(shape)
            .background(if (enabled) C.Paper else C.Panel)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f, fill = false),
            color = if (enabled) C.Night else C.Paper,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
        if (enabled && showArrow) GlyphView(Glyph.Arrow, C.Night, Modifier.size(20.dp))
    }
}

@Composable
internal fun TourBackButton(onBack: () -> Unit) {
    val label = stringResource(R.string.apartment_back)
    Box(
        Modifier.size(49.dp).clip(CircleShape)
            .background(C.Panel).border(1.dp, C.Line, CircleShape)
            .clickable(role = Role.Button, onClick = onBack)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        GlyphView(Glyph.Back, C.Paper, Modifier.size(23.dp))
    }
}

@Composable
private fun TourStatus(status: TourRenderStatus, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.padding(26.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (status == TourRenderStatus.Loading) CircularProgressIndicator(color = C.Paper)
        val message = when (status) {
            TourRenderStatus.Loading -> R.string.apartment_loading
            TourRenderStatus.Unsupported -> R.string.apartment_unsupported
            TourRenderStatus.Failed -> R.string.apartment_failed
            TourRenderStatus.Ready -> return
        }
        Text(stringResource(message), color = C.Paper, textAlign = TextAlign.Center)
        if (status == TourRenderStatus.Failed) {
            TourButton(stringResource(R.string.apartment_retry), enabled = true, onClick = onRetry)
        }
    }
}

private val ApartmentStop.label: Int
    get() = when (this) {
        ApartmentStop.Entrance -> R.string.apartment_entrance
        ApartmentStop.Hall -> R.string.apartment_hall
        ApartmentStop.Living -> R.string.apartment_living
        ApartmentStop.Window -> R.string.apartment_window
        ApartmentStop.Balcony -> R.string.apartment_balcony
    }

private val ApartmentStop.action: Int
    get() = when (this) {
        ApartmentStop.Entrance -> R.string.apartment_enter
        ApartmentStop.Hall -> R.string.apartment_to_living
        ApartmentStop.Living -> R.string.apartment_to_window
        ApartmentStop.Window -> R.string.apartment_to_balcony
        ApartmentStop.Balcony -> R.string.apartment_to_entrance
    }
