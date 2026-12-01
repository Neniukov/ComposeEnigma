package com.neniukov.composeenigma.ui.alba

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import com.neniukov.composeenigma.ui.theme.AlbaColors as C

@Composable
internal fun AlbaTurntable(
    selectedAngle: Int,
    onAngleSelected: (Int) -> Unit,
    compactHeight: Boolean,
    description: String,
    photo: @Composable (AlbaShot) -> Unit,
) {
    var position by remember { mutableFloatStateOf(selectedAngle.toFloat()) }
    var settle by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val options = listOf(R.string.alba_front_angle, R.string.alba_oblique_angle, R.string.alba_profile_angle)

    fun select(angle: Int) {
        onAngleSelected(angle)
        settle?.cancel()
        settle = scope.launch {
            animate(position, angle.toFloat(), animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy)) { value, _ ->
                position = value
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val step = with(LocalDensity.current) { maxWidth.toPx() * 0.42f }.coerceAtLeast(1f)
        val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) -1f else 1f
        val drag = rememberDraggableState { delta ->
            position = (position + direction * delta / step).coerceIn(0f, AlbaShot.angles.lastIndex.toFloat())
        }
        Box(
            Modifier.fillMaxSize().draggable(
                state = drag,
                orientation = Orientation.Horizontal,
                onDragStarted = { settle?.cancel() },
                onDragStopped = { velocity ->
                    val target = (position + direction * velocity / step * 0.10f)
                        .roundToInt().coerceIn(0, AlbaShot.angles.lastIndex)
                    select(target)
                },
            ),
        ) {
            AlbaPhotoReel(AlbaShot.angles, compactHeight, description, position = { position }, photo = photo)
            AlbaReelOptions(options, selectedAngle, ::select, Modifier.align(Alignment.TopStart).padding(10.dp))
        }
    }
}

@Composable
internal fun AlbaSizedRoom(
    selectedSize: AlbaSize,
    onSizeSelected: (AlbaSize) -> Unit,
    compactHeight: Boolean,
    description: String,
    photo: @Composable (AlbaShot) -> Unit,
) {
    val position = animateFloatAsState(
        selectedSize.ordinal.toFloat(),
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "Chair size in room",
    )
    Box(Modifier.fillMaxSize()) {
        AlbaPhotoReel(AlbaShot.sizes, compactHeight, description, position = { position.value }, photo = photo)
        AlbaReelOptions(
            AlbaSize.entries.map { it.label },
            selectedSize.ordinal,
            { onSizeSelected(AlbaSize.entries[it]) },
            Modifier.align(Alignment.TopCenter).padding(10.dp),
        )
    }
}

@Composable
private fun AlbaPhotoReel(
    shots: List<AlbaShot>,
    compactHeight: Boolean,
    description: String,
    position: () -> Float,
    photo: @Composable (AlbaShot) -> Unit,
) {
    val room = shots.first().view == AlbaView.Room
    val plate = if (room) R.drawable.alba_room_plate else R.drawable.alba_studio_plate
    // Approximate foreground widths in the source photos keep both silhouettes aligned during size changes.
    val widths = remember(room) { if (room) listOf(372f, 440f, 470f) else listOf(1f, 1f, 1f) }
    val floor = when {
        compactHeight && room -> 0.76f
        compactHeight -> 0.78f
        room -> 0.82f
        else -> 0.83f
    }

    Box(Modifier.fillMaxSize().semantics { contentDescription = description }) {
        Image(
            painterResource(plate),
            contentDescription = null,
            alignment = if (compactHeight) Alignment.BottomCenter else Alignment.Center,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Canvas(Modifier.matchParentSize()) {
            val pivot = Offset(size.width * 0.47f, size.height * floor)
            val radius = size.width * (if (room) 0.36f + position() * 0.026f else 0.42f)
            scale(scaleX = 1f, scaleY = 0.18f, pivot = pivot) {
                drawCircle(
                    Brush.radialGradient(listOf(C.Ink.copy(alpha = 0.50f), Color.Transparent), pivot, radius),
                    radius,
                    pivot,
                )
            }
        }
        Box(
            Modifier.matchParentSize().clearAndSetSemantics {}.graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
            },
        ) {
            shots.forEachIndexed { index, shot ->
                Box(
                    Modifier.matchParentSize().graphicsLayer {
                        val frame = position().coerceIn(0f, shots.lastIndex.toFloat())
                        alpha = (1f - abs(index - frame)).coerceIn(0f, 1f)
                        blendMode = BlendMode.Plus
                        if (room && alpha > 0f) {
                            val low = frame.toInt()
                            val high = (low + 1).coerceAtMost(widths.lastIndex)
                            val width = widths[low] + (widths[high] - widths[low]) * (frame - low)
                            scaleX = width / widths[index]
                            transformOrigin = TransformOrigin(0.45f, floor)
                        }
                    },
                ) {
                    photo(shot)
                }
            }
        }
    }
}

@Composable
private fun AlbaReelOptions(
    labels: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val outer = RoundedCornerShape(25.dp)
    Row(
        modifier.clip(outer).background(C.Paper).padding(horizontal = 3.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                Modifier.heightIn(min = 48.dp)
                    .clip(outer)
                    .selectable(selected = active, role = Role.RadioButton) { onSelect(index) }
                    .padding(vertical = 5.dp)
                    .background(if (active) C.Sand else Color.Transparent, outer)
                    .padding(horizontal = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(label), color = C.Ink, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}
