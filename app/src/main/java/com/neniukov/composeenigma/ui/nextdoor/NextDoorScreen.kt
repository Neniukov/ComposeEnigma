package com.neniukov.composeenigma.ui.nextdoor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.components.Glyph
import com.neniukov.composeenigma.ui.components.GlyphView
import com.neniukov.composeenigma.ui.theme.MotionStudiesTheme
import kotlin.math.min
import com.neniukov.composeenigma.ui.theme.NextDoorColors as C

@Composable
internal fun NextDoorRoute(isActive: Boolean, onBack: () -> Unit) {
    val motion = remember { NextDoorMotion() }
    var playing by remember { mutableStateOf(true) }
    var roleExpanded by remember(motion.selected, motion.chapter) { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(motion, lifecycle, isActive, playing) {
        if (!isActive || !playing) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var previous = 0L
            try {
                while (true) {
                    withFrameNanos { now ->
                        if (previous != 0L) motion.step((now - previous) / 1_000_000_000f)
                        previous = now
                    }
                }
            } finally {
                motion.release()
            }
        }
    }
    NextDoorScreen(
        motion = motion,
        playing = playing,
        interactive = isActive && playing,
        roleExpanded = roleExpanded,
        onRoleExpandedChange = {
            if (it) motion.viewRole()
            roleExpanded = it
        },
        onBack = onBack,
        onToggle = { playing = !playing },
        onChoose = {
            playing = true
            motion.choose(it)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        },
        onSend = {
            playing = true
            if (motion.chapter == DoorChapter.Welcomed) motion.reset() else motion.send()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        },
    )
}

@Preview(name = "Next Door", widthDp = 393, heightDp = 852, apiLevel = 36)
@Preview(name = "Next Door short", widthDp = 360, heightDp = 640, apiLevel = 36)
@Preview(name = "Next Door wide", widthDp = 900, heightDp = 420, apiLevel = 36)
@Composable
private fun NextDoorPreview() {
    MotionStudiesTheme {
        NextDoorScreen(remember { NextDoorMotion() }, true, false, false, {}, {}, {}, {}, {})
    }
}

@Composable
private fun NextDoorScreen(
    motion: NextDoorMotion,
    playing: Boolean,
    interactive: Boolean,
    roleExpanded: Boolean,
    onRoleExpandedChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onToggle: () -> Unit,
    onChoose: (Int) -> Unit,
    onSend: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(C.Background).windowInsetsPadding(WindowInsets.safeDrawing)) {
        // Keep the illustration large on short and landscape windows; chrome can scroll.
        val short = maxHeight < 650.dp || LocalDensity.current.fontScale > 1.3f
        val content = Modifier.widthIn(max = 600.dp).fillMaxWidth().align(Alignment.Center)
        Column(if (short) content.verticalScroll(rememberScrollState()) else content.fillMaxSize()) {
            DoorHeader(playing, onBack, onToggle)
            Column(Modifier.padding(horizontal = 28.dp).padding(top = if (short) 12.dp else 16.dp)) {
                Row(
                    Modifier.clip(CircleShape).background(C.Electric.copy(alpha = 0.09f))
                        .border(1.dp, C.Electric.copy(alpha = 0.35f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(6.dp).background(C.Electric, CircleShape))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.nextdoor_eyebrow), color = C.Electric, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.7.sp)
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.nextdoor_headline),
                    color = C.White,
                    fontFamily = FontFamily.Serif,
                    fontSize = if (short) 36.sp else 39.sp,
                    lineHeight = if (short) 39.sp else 42.sp,
                    letterSpacing = (-1.6).sp,
                )
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.nextdoor_subtitle), color = C.Muted, fontSize = 12.sp, lineHeight = 18.sp)
            }
            StreetInteraction(motion, interactive, if (short) Modifier.fillMaxWidth().height(385.dp) else Modifier.fillMaxWidth().weight(1f))
            if (short) {
                RoleFooter(motion, onChoose, onSend, 560.dp, roleExpanded, onRoleExpandedChange)
            } else {
                Spacer(Modifier.height(264.dp))
            }
        }
        if (!short) {
            val closeLabel = stringResource(R.string.nextdoor_close_role)
            AnimatedVisibility(
                visible = roleExpanded,
                enter = fadeIn(tween(260)),
                exit = fadeOut(tween(240)),
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(
                    Modifier.fillMaxSize().background(C.Background.copy(alpha = 0.72f))
                        .clickable(role = Role.Button, onClickLabel = closeLabel) { onRoleExpandedChange(false) }
                        .semantics { contentDescription = closeLabel },
                )
            }
            RoleFooter(
                motion, onChoose, onSend, maxHeight * 0.74f,
                roleExpanded, onRoleExpandedChange,
                Modifier.align(Alignment.BottomCenter).widthIn(max = 600.dp).fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun DoorHeader(playing: Boolean, onBack: () -> Unit, onToggle: () -> Unit) {
    val back = stringResource(R.string.nextdoor_back)
    Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).border(1.dp, C.Line, CircleShape)
                .clickable(role = Role.Button, onClick = onBack).semantics { contentDescription = back },
            contentAlignment = Alignment.Center,
        ) { GlyphView(Glyph.Back, C.White, Modifier.size(18.dp)) }
        Text(stringResource(R.string.nextdoor_title), color = C.White, fontSize = 11.sp, letterSpacing = 2.sp, modifier = Modifier.weight(1f).padding(start = 16.dp))
        Text(
            stringResource(if (playing) R.string.nextdoor_pause else R.string.nextdoor_resume),
            color = C.Muted,
            fontSize = 11.sp,
            modifier = Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onToggle).padding(horizontal = 14.dp, vertical = 16.dp),
        )
    }
}

@Composable
private fun StreetInteraction(motion: NextDoorMotion, interactive: Boolean, modifier: Modifier) {
    val description = stringResource(R.string.nextdoor_scene)
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val badgeWidth = with(LocalDensity.current) { 92.dp.roundToPx() }
    val badgeHeight = with(LocalDensity.current) { 22.dp.roundToPx() }
    Box(
        modifier.onSizeChanged { canvasSize = it }.semantics { contentDescription = description }
            .pointerInput(motion, interactive) {
                if (!interactive) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    fun location(position: Offset): Offset {
                        val unit = min(size.width / 1000f, size.height / 1000f)
                        return Offset((position.x - (size.width - 1000f * unit) / 2f) / unit, (position.y - (size.height - 1000f * unit) / 2f) / unit)
                    }
                    motion.touch(location(down.position))
                    try {
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed) break
                            motion.touch(location(change.position))
                            change.consume()
                        } while (change.pressed)
                    } finally {
                        motion.release()
                    }
                }
            },
    ) {
        NextDoorStreet(motion, Modifier.matchParentSize())
        Box(
            Modifier.offset {
                val unit = min(canvasSize.width / 1000f, canvasSize.height / 1000f)
                IntOffset(
                    ((canvasSize.width - 1000f * unit) / 2f + motion.heroX * unit - badgeWidth / 2f).toInt(),
                    ((canvasSize.height - 1000f * unit) / 2f + 650f * unit - badgeHeight).toInt(),
                )
            }.graphicsLayer { alpha = if (motion.chapter == DoorChapter.Welcomed) 0f else 1f }
                .width(92.dp).height(22.dp).clip(CircleShape)
                .background(C.Background.copy(alpha = 0.94f))
                .border(1.dp, C.Electric.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.nextdoor_hero_status), color = C.Electric, fontSize = 7.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
        }
    }
}

@Composable
private fun RoleFooter(
    motion: NextDoorMotion,
    onChoose: (Int) -> Unit,
    onSend: () -> Unit,
    maxPanelHeight: Dp,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        DoorOpportunity(
            motion.selected, motion.chapter, motion.companyStatus(motion.selected),
            onChoose, onSend, maxPanelHeight, expanded, onExpandedChange,
        )
        Text(
            stringResource(R.string.nextdoor_hint, motion.viewedCount),
            color = C.Muted,
            fontSize = 10.sp,
            lineHeight = 16.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(horizontal = 20.dp, vertical = 17.dp),
        )
    }
}
