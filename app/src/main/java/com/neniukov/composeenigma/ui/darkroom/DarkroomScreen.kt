package com.neniukov.composeenigma.ui.darkroom

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.withScale
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.components.Glyph
import com.neniukov.composeenigma.ui.components.GlyphView
import com.neniukov.composeenigma.ui.theme.MotionStudiesTheme
import kotlinx.coroutines.flow.collectLatest

private class DarkroomViewModel : ViewModel() {
    val motion = DarkroomMotion()
}

@Composable
internal fun DarkroomRoute(isActive: Boolean, onBack: () -> Unit) {
    val holder = viewModel { DarkroomViewModel() }
    val motion = holder.motion
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(motion, lifecycle, isActive) {
        if (isActive) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                val durationScale = coroutineContext[MotionDurationScale]
                snapshotFlow { motion.animating }.collectLatest { animating ->
                    if (animating) {
                        var previous = withFrameNanos { it }
                        while (motion.animating) {
                            val now = withFrameNanos { it }
                            motion.advanceFrame(
                                (now - previous) / 1_000_000_000f,
                                durationScale?.scaleFactor ?: 1f,
                            )
                            previous = now
                        }
                    }
                }
            }
        }
    }
    DarkroomScreen(motion, isActive, onBack)
}

@Composable
private fun DarkroomScreen(motion: DarkroomMotion, isActive: Boolean, onBack: () -> Unit) {
    val lamp = remember {
        Brush.verticalGradient(listOf(Color(0xff3e191d), DarkroomColors.Background, Color(0xff130a10)))
    }
    BoxWithConstraints(
        Modifier.fillMaxSize().background(lamp).windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        val wide = maxWidth >= 620.dp && maxWidth > maxHeight
        if (wide) {
            val stageWidth = ((maxHeight - 28.dp) * (DARKROOM_WIDTH / DARKROOM_HEIGHT))
                .coerceIn(235.dp, minOf(maxWidth * 0.49f, 480.dp))
            Row(
                Modifier.widthIn(max = 1020.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 30.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(30.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    DarkroomHeader(isActive, onBack)
                    PrintControls(motion, isActive)
                }
                DarkroomStage(motion, isActive, Modifier.width(stageWidth))
            }
        } else {
            Column(
                Modifier.widthIn(max = 500.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                DarkroomHeader(isActive, onBack, Modifier.fillMaxWidth())
                DarkroomStage(motion, isActive, Modifier.fillMaxWidth())
                PrintControls(motion, isActive, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun DarkroomHeader(isActive: Boolean, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val backLabel = stringResource(R.string.darkroom_back)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).border(1.dp, DarkroomColors.Line, CircleShape)
                .clickable(enabled = isActive, role = Role.Button, onClick = onBack)
                .semantics { contentDescription = backLabel },
            contentAlignment = Alignment.Center,
        ) {
            GlyphView(Glyph.Back, DarkroomColors.Paper, Modifier.size(22.dp))
        }
        Text(
            stringResource(R.string.darkroom_title),
            Modifier.semantics { heading() },
            color = DarkroomColors.Paper,
            fontFamily = FontFamily.Serif,
            fontSize = 47.sp,
            lineHeight = 51.sp,
            letterSpacing = (-1.6).sp,
        )
    }
}

@Composable
private fun PrintControls(motion: DarkroomMotion, isActive: Boolean, modifier: Modifier = Modifier) {
    val stage = motion.stage
    val status = when (stage) {
        PrintStage.Fresh -> R.string.darkroom_fresh
        PrintStage.Developing -> R.string.darkroom_developing
        PrintStage.Ready -> R.string.darkroom_ready
        PrintStage.Lifted -> R.string.darkroom_lifted
    }
    val hint = when (stage) {
        PrintStage.Fresh, PrintStage.Developing -> R.string.darkroom_swipe
        PrintStage.Ready -> R.string.darkroom_pull
        PrintStage.Lifted -> R.string.darkroom_finished
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(status), color = DarkroomColors.Amber, fontSize = 13.sp, letterSpacing = 0.7.sp)
        DevelopmentLine(motion)
        Text(
            stringResource(hint),
            color = DarkroomColors.Paper,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            minLines = 2,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val action = when (stage) {
                PrintStage.Fresh, PrintStage.Developing -> R.string.darkroom_rock
                PrintStage.Ready -> R.string.darkroom_lift
                PrintStage.Lifted -> R.string.darkroom_new
            }
            Button(
                enabled = isActive,
                onClick = {
                    when (stage) {
                        PrintStage.Fresh, PrintStage.Developing -> motion.agitate()
                        PrintStage.Ready -> motion.liftPrint()
                        PrintStage.Lifted -> motion.newPrint()
                    }
                },
                modifier = Modifier.weight(1f, fill = false),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkroomColors.Amber,
                    contentColor = DarkroomColors.Background,
                ),
            ) {
                Text(stringResource(action))
            }
            if (stage == PrintStage.Developing || stage == PrintStage.Ready) {
                TextButton(
                    enabled = isActive,
                    onClick = motion::newPrint,
                    colors = ButtonDefaults.textButtonColors(contentColor = DarkroomColors.Paper),
                ) {
                    Text(stringResource(R.string.darkroom_reset))
                }
            }
        }
    }
}

@Composable
private fun DevelopmentLine(motion: DarkroomMotion) {
    Canvas(
        Modifier.fillMaxWidth().height(3.dp).clip(CircleShape)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(motion.progress, 0f..1f) },
    ) {
        drawRect(DarkroomColors.Line)
        drawRect(DarkroomColors.Amber, size = size.copy(width = size.width * motion.progress))
    }
}

@Composable
private fun DarkroomStage(motion: DarkroomMotion, isActive: Boolean, modifier: Modifier = Modifier) {
    val resources = LocalResources.current
    val artwork = remember(resources) {
        DarkroomArtwork(BitmapFactory.decodeResource(resources, R.drawable.darkroom_lighthouse))
    }
    val description = stringResource(R.string.darkroom_stage)
    val shape = RoundedCornerShape(20.dp)
    Canvas(
        modifier.aspectRatio(DARKROOM_WIDTH / DARKROOM_HEIGHT).clip(shape)
            .border(1.dp, DarkroomColors.Line, shape)
            .semantics { contentDescription = description }
            .pointerInput(motion, isActive) {
                if (!isActive) return@pointerInput
                var lifting = false
                var firstDrag = true
                var liftDistance = 0f
                try {
                    detectDragGestures(
                        onDragStart = { point ->
                            val x = point.x / size.width * DARKROOM_WIDTH
                            val y = point.y / size.height * DARKROOM_HEIGHT
                            lifting = motion.stage == PrintStage.Ready && x in 212f..314f && y in 40f..168f
                            firstDrag = true
                            liftDistance = 0f
                        },
                        onDragEnd = {
                            if (lifting) motion.releasePrint()
                            lifting = false
                        },
                        onDragCancel = {
                            if (lifting) motion.cancelPull()
                            lifting = false
                        },
                    ) { change, delta ->
                        change.consume()
                        val scaled = Offset(
                            delta.x / size.width * DARKROOM_WIDTH,
                            delta.y / size.height * DARKROOM_HEIGHT,
                        )
                        if (lifting) {
                            liftDistance = (liftDistance - scaled.y + scaled.x * 0.28f).coerceAtLeast(0f)
                            motion.pullPrint(liftDistance / 95f)
                        } else {
                            motion.nudge(scaled, firstDrag)
                            if (scaled.getDistance() >= 0.5f) firstDrag = false
                        }
                    }
                } finally {
                    if (lifting) motion.cancelPull()
                }
            },
    ) {
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.withScale(size.width / DARKROOM_WIDTH, size.height / DARKROOM_HEIGHT) {
                artwork.draw(this, motion, motion.frame)
            }
        }
    }
}

@Composable
internal fun DarkroomCover(modifier: Modifier = Modifier) {
    Box(modifier.background(Color(0xff43262a)), contentAlignment = Alignment.Center) {
        val shape = RoundedCornerShape(4.dp)
        Box(
            Modifier.fillMaxSize(0.8f).clip(RoundedCornerShape(9.dp))
                .border(2.dp, Color(0xffac7663), RoundedCornerShape(9.dp))
                .background(Color(0xff271117)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painterResource(R.drawable.darkroom_lighthouse),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(0.73f).clip(shape)
                    .border(3.dp, DarkroomColors.Paper, shape),
            )
        }
    }
}

private object DarkroomColors {
    val Background = Color(0xff211017)
    val Paper = Color(0xfff1daca)
    val Amber = Color(0xffefac8e)
    val Line = Color(0xff754947)
}

@Preview(name = "Darkroom", widthDp = 393, heightDp = 852, apiLevel = 36)
@Preview(name = "Darkroom landscape", widthDp = 852, heightDp = 393, apiLevel = 36)
@Composable
private fun DarkroomPreview() {
    val motion = remember { DarkroomMotion() }
    MotionStudiesTheme { DarkroomScreen(motion, isActive = true, onBack = {}) }
}
