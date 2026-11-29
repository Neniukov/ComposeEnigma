package com.neniukov.composeenigma.ui.floorplan

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.components.Glyph
import com.neniukov.composeenigma.ui.components.GlyphView
import com.neniukov.composeenigma.ui.theme.MotionStudiesTheme
import com.neniukov.composeenigma.ui.theme.FloorplanColors as C

@Composable
internal fun FloorplanRoute(onBack: () -> Unit) {
    var tilted by rememberSaveable { mutableStateOf(false) }
    var room by rememberSaveable { mutableStateOf(FloorplanRoom.Living) }
    FloorplanScreen(
        tilted = tilted,
        room = room,
        onSetTilt = { tilted = it },
        onSelectRoom = { room = it },
        onBack = onBack,
    )
}

@Composable
private fun FloorplanScreen(
    tilted: Boolean,
    room: FloorplanRoom,
    onSetTilt: (Boolean) -> Unit,
    onSelectRoom: (FloorplanRoom) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize()
            .background(C.Paper)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.widthIn(max = 500.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val back = stringResource(R.string.floorplan_back)
                Box(
                    Modifier.size(48.dp)
                        .clip(CircleShape)
                        .border(1.dp, C.Rule, CircleShape)
                        .clickable(role = Role.Button, onClick = onBack)
                        .semantics { contentDescription = back },
                    contentAlignment = Alignment.Center,
                ) {
                    GlyphView(Glyph.Back, C.Ink, Modifier.size(22.dp))
                }
                Text(
                    stringResource(R.string.floorplan_area, FloorplanRoom.entries.sumOf { it.area }),
                    color = C.Muted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    stringResource(R.string.floorplan_title),
                    Modifier.semantics { heading() },
                    color = C.Ink,
                    fontFamily = FontFamily.Serif,
                    fontSize = 43.sp,
                    lineHeight = 46.sp,
                    letterSpacing = (-1.8).sp,
                )
                Text(
                    stringResource(R.string.floorplan_hint),
                    color = C.Muted,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
            }

            FloorplanStage(
                tilted,
                room,
                onSelectRoom,
                Modifier.fillMaxWidth().aspectRatio(1.12f).clip(RoundedCornerShape(18.dp)),
            )

            Row(
                Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlanOption(stringResource(R.string.floorplan_plan), !tilted, { onSetTilt(false) }, Modifier.weight(1f))
                PlanOption(stringResource(R.string.floorplan_model), tilted, { onSetTilt(true) }, Modifier.weight(1f))
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.fillMaxWidth().selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (option in FloorplanRoom.entries) {
                        PlanOption(
                            stringResource(option.label),
                            room == option,
                            { onSelectRoom(option) },
                            Modifier.weight(1f),
                        )
                    }
                }

                Column(
                    Modifier.fillMaxWidth()
                        .background(C.Rule.copy(alpha = .47f), RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        stringResource(R.string.floorplan_room_area, stringResource(room.label), room.area),
                        color = C.Ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(stringResource(room.description), color = C.Muted, fontSize = 13.sp, lineHeight = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun PlanOption(label: String, selected: Boolean, onSelect: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier.heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) C.Ink else C.Paper)
            .border(1.dp, if (selected) C.Ink else C.Rule, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) C.Paper else C.Ink,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun FloorplanStage(
    tilted: Boolean,
    room: FloorplanRoom,
    onSelectRoom: (FloorplanRoom) -> Unit,
    modifier: Modifier = Modifier,
) {
    val artwork = remember { FloorplanArtwork() }
    val camera = animateFloatAsState(
        if (tilted) 1f else 0f,
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "Floorplan tilt",
    )
    val highlights = FloorplanRoom.entries.map { candidate ->
        animateFloatAsState(if (candidate == room) 1f else 0f, label = "Room highlight")
    }
    val onRoomTap by rememberUpdatedState(onSelectRoom)
    val description = stringResource(R.string.floorplan_scene)
    Canvas(
        modifier
            .semantics { contentDescription = description }
            .pointerInput(Unit) {
                detectTapGestures { tap ->
                    val projection = FloorplanProjection(
                        Size(size.width.toFloat(), size.height.toFloat()),
                        camera.value.coerceIn(0f, 1f),
                    )
                    projection.roomAt(tap)?.let(onRoomTap)
                }
            },
    ) {
        with(artwork) {
            draw(camera.value.coerceIn(0f, 1f)) { candidate ->
                lerp(candidate.floorColor, C.Highlight, highlights[candidate.ordinal].value.coerceIn(0f, 1f))
            }
        }
    }
}

private val FloorplanRoom.floorColor get() = if (this == FloorplanRoom.Bath) C.Tile else C.Floor

@Composable
internal fun FloorplanCover(modifier: Modifier = Modifier) {
    val artwork = remember { FloorplanArtwork() }
    Canvas(modifier) {
        with(artwork) {
            draw(1f) { if (it == FloorplanRoom.Living) C.Highlight else it.floorColor }
        }
    }
}

@Preview(name = "Plan", widthDp = 393, heightDp = 852, apiLevel = 36)
@Composable
private fun FloorplanPlanPreview() {
    MotionStudiesTheme {
        FloorplanScreen(false, FloorplanRoom.Living, {}, {}, {})
    }
}

@Preview(name = "Model", widthDp = 393, heightDp = 852, apiLevel = 36)
@Composable
private fun FloorplanModelPreview() {
    MotionStudiesTheme {
        FloorplanScreen(true, FloorplanRoom.Bedroom, {}, {}, {})
    }
}
