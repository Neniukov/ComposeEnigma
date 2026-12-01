package com.neniukov.composeenigma.ui.alba

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.theme.MotionStudiesTheme
import com.neniukov.composeenigma.ui.theme.AlbaColors as C

internal enum class AlbaView(val title: Int, val description: Int) {
    Chair(R.string.alba_overview, R.string.alba_chair_alt),
    Detail(R.string.alba_detail, R.string.alba_detail_alt),
    Room(R.string.alba_room, R.string.alba_room_alt),
}

private data class AlbaMaterialChange(val from: AlbaMaterial, val to: AlbaMaterial)

@Composable
internal fun AlbaGallery(
    fabric: AlbaFabric,
    material: AlbaMaterial,
    selectedSize: AlbaSize,
    compactHeight: Boolean,
    onSizeSelected: (AlbaSize) -> Unit,
) {
    var view by rememberSaveable { mutableStateOf(AlbaView.Chair) }
    var showMeasurements by rememberSaveable { mutableStateOf(false) }
    var angle by rememberSaveable { mutableIntStateOf(0) }

    AlbaGalleryContent(
        fabric = fabric,
        material = material,
        selectedSize = selectedSize,
        view = view,
        showMeasurements = showMeasurements,
        compactHeight = compactHeight,
        onViewSelected = { view = it },
        onMeasurementsChanged = { showMeasurements = it },
        angle = angle,
        onAngleSelected = { angle = it },
        onSizeSelected = onSizeSelected,
    )
}

@Composable
private fun AlbaGalleryContent(
    fabric: AlbaFabric,
    material: AlbaMaterial,
    selectedSize: AlbaSize,
    view: AlbaView,
    showMeasurements: Boolean,
    compactHeight: Boolean,
    onViewSelected: (AlbaView) -> Unit,
    onMeasurementsChanged: (Boolean) -> Unit,
    angle: Int = 0,
    onAngleSelected: (Int) -> Unit = {},
    onSizeSelected: (AlbaSize) -> Unit = {},
) {
    val fabricWave = rememberAlbaFabricWave(fabric)
    val requestedMaterial by rememberUpdatedState(material)
    var materialChange by remember { mutableStateOf(AlbaMaterialChange(material, material)) }
    val drape = remember { Animatable(1f) }
    val drapeProgress = remember { { drape.value } }
    LaunchedEffect(Unit) {
        snapshotFlow { requestedMaterial }.collect { selected ->
            val previous = materialChange.to
            if (selected != previous) {
                drape.snapTo(0f)
                materialChange = AlbaMaterialChange(previous, selected)
                drape.animateTo(1f, tween(durationMillis = 850, easing = FastOutSlowInEasing))
                materialChange = AlbaMaterialChange(selected, selected)
            }
        }
    }
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(if (compactHeight) 1.28f else 1f)
            .clip(RoundedCornerShape(28.dp))
            .background(C.Sand),
    ) {
        AnimatedContent(
            targetState = view,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                (fadeIn(spring(stiffness = 190f)) + scaleIn(
                    animationSpec = spring(stiffness = 190f),
                    initialScale = if (targetState == AlbaView.Chair) 1.1f else 0.91f,
                    transformOrigin = TransformOrigin(0.45f, 0.56f),
                )) togetherWith ExitTransition.KeepUntilTransitionsFinished
            },
            label = "Gallery view",
        ) { galleryView ->
            val drawPhoto: @Composable (AlbaShot?) -> Unit = { shot ->
                AlbaFabricPhoto(
                    fabric = fabric,
                    material = materialChange.to,
                    view = galleryView,
                    compactHeight = compactHeight,
                    wave = fabricWave,
                    previousMaterial = materialChange.from,
                    drapeProgress = drapeProgress,
                    shot = shot,
                )
            }
            val fabricName = stringResource(fabric.label)
            val materialName = stringResource(material.label)
            when (galleryView) {
                AlbaView.Chair -> AlbaTurntable(
                    angle,
                    onAngleSelected,
                    compactHeight,
                    stringResource(R.string.alba_chair_alt, fabricName, materialName),
                    photo = { drawPhoto(it) },
                )
                AlbaView.Detail -> AlbaFabricLoupe { drawPhoto(null) }
                AlbaView.Room -> AlbaSizedRoom(
                    selectedSize,
                    onSizeSelected,
                    compactHeight,
                    stringResource(
                        R.string.alba_sized_room_alt,
                        stringResource(selectedSize.label),
                        fabricName,
                        materialName,
                    ),
                    photo = { drawPhoto(it) },
                )
            }
        }

        AlbaMeasurementOverlay(
            visible = view == AlbaView.Chair && angle == 0 && showMeasurements,
            selectedSize = selectedSize,
            compactHeight = compactHeight,
            modifier = Modifier.matchParentSize(),
        )
        AnimatedVisibility(
            visible = view == AlbaView.Chair && angle == 0,
            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            AlbaMeasurementToggle(showMeasurements, onMeasurementsChanged)
        }
        AlbaGalleryTabs(
            view = view,
            onSelect = onViewSelected,
            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 10.dp, vertical = 10.dp),
        )
    }
}

@Preview(name = "Alba in a room", widthDp = 353, apiLevel = 36)
@Composable
private fun AlbaRoomPreview() {
    MotionStudiesTheme {
        AlbaGalleryContent(AlbaFabric.Mist, AlbaMaterial.Linen, AlbaSize.Grand, AlbaView.Room, false, false, {}, {})
    }
}

@Preview(name = "Alba compact in a room", widthDp = 353, apiLevel = 36)
@Composable
private fun AlbaCompactRoomPreview() {
    MotionStudiesTheme {
        AlbaGalleryContent(AlbaFabric.Mist, AlbaMaterial.Linen, AlbaSize.Compact, AlbaView.Room, false, false, {}, {})
    }
}

@Preview(name = "Alba profile", widthDp = 353, apiLevel = 36)
@Composable
private fun AlbaProfilePreview() {
    MotionStudiesTheme {
        AlbaGalleryContent(
            AlbaFabric.Rose, AlbaMaterial.Velvet, AlbaSize.Standard, AlbaView.Chair, false, false, {}, {},
            angle = AlbaShot.angles.lastIndex,
        )
    }
}

@Preview(name = "Alba measured", widthDp = 353, apiLevel = 36)
@Composable
private fun AlbaMeasurementsPreview() {
    MotionStudiesTheme {
        AlbaGalleryContent(AlbaFabric.Rose, AlbaMaterial.Velvet, AlbaSize.Grand, AlbaView.Chair, true, false, {}, {})
    }
}

@Preview(name = "Alba upholstery", widthDp = 353, apiLevel = 36)
@Composable
private fun AlbaDetailPreview() {
    MotionStudiesTheme {
        AlbaGalleryContent(AlbaFabric.Cocoa, AlbaMaterial.Linen, AlbaSize.Compact, AlbaView.Detail, false, false, {}, {})
    }
}

@Composable
private fun AlbaGalleryTabs(view: AlbaView, onSelect: (AlbaView) -> Unit, modifier: Modifier = Modifier) {
    val indicator = animateFloatAsState(view.ordinal.toFloat(), label = "Gallery selection")
    Row(
        modifier
            .widthIn(max = 282.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(C.Paper)
            .padding(4.dp)
            .drawBehind {
                val width = size.width / AlbaView.entries.size
                val logicalIndex = indicator.value
                val index = if (layoutDirection == LayoutDirection.Ltr) {
                    logicalIndex
                } else {
                    AlbaView.entries.lastIndex - logicalIndex
                }
                drawRoundRect(
                    C.Sand,
                    topLeft = Offset(width * index, 0f),
                    size = Size(width, size.height),
                    cornerRadius = CornerRadius(size.height / 2f),
                )
            }
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbaView.entries.forEach { entry ->
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .selectable(selected = entry == view, role = Role.Tab) { onSelect(entry) }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(entry.title),
                    color = C.Ink,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
internal fun AlbaSwatches(fabric: AlbaFabric, material: AlbaMaterial, onFabricSelected: (AlbaFabric) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val fabricName = stringResource(fabric.label)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.alba_fabric_heading),
                color = C.Ink,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
            AnimatedContent(
                targetState = fabricName,
                modifier = Modifier.weight(1f),
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "Upholstery name",
            ) { name ->
                Text(name, Modifier.fillMaxWidth(), color = C.Muted, fontSize = 13.sp, textAlign = TextAlign.End)
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = if (maxWidth >= 298.dp) AlbaFabric.entries.size else 3
            FlowRow(
                Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                maxItemsInEachRow = columns,
            ) {
                AlbaFabric.entries.forEach { option ->
                    AlbaSwatch(option, material, selected = option == fabric) {
                        if (option != fabric) {
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onFabricSelected(option)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbaSwatch(fabric: AlbaFabric, material: AlbaMaterial, selected: Boolean, onClick: () -> Unit) {
    val name = stringResource(fabric.label)
    val ring = animateColorAsState(if (selected) C.Moss else C.Line, label = "Swatch outline")
    val scale = animateFloatAsState(if (selected) 1f else 0.86f, label = "Swatch scale")
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(43.dp)) {
            drawCircle(ring.value, radius = (size.minDimension - 1.5.dp.toPx()) / 2f, style = Stroke(1.5.dp.toPx()))
        }
        AlbaFabricTexture(
            fabric,
            material,
            Modifier
                .size(33.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
                .clip(CircleShape),
        )
    }
}

@Composable
internal fun AlbaSpecifications(selectedSize: AlbaSize, material: AlbaMaterial) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val expandedLabel = stringResource(if (expanded) R.string.alba_expanded else R.string.alba_collapsed)
    val turn = animateFloatAsState(if (expanded) 45f else 0f, label = "Specifications disclosure")
    val card = RoundedCornerShape(20.dp)

    Column(Modifier.fillMaxWidth().clip(card).background(C.Paper).border(1.dp, C.Line, card)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { expanded = !expanded }
                .semantics { stateDescription = expandedLabel }
                .heightIn(min = 54.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.alba_specs),
                Modifier.weight(1f),
                color = C.Ink,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
            )
            Canvas(Modifier.size(18.dp).graphicsLayer { rotationZ = turn.value }) {
                val half = size.width * 0.28f
                val stroke = 1.4.dp.toPx()
                drawLine(C.Moss, center - Offset(half, 0f), center + Offset(half, 0f), stroke, StrokeCap.Round)
                drawLine(C.Moss, center - Offset(0f, half), center + Offset(0f, half), stroke, StrokeCap.Round)
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                HorizontalDivider(color = C.Line)
                Text(
                    stringResource(
                        R.string.alba_dimensions,
                        selectedSize.width,
                        selectedSize.depth,
                        selectedSize.height,
                    ),
                    Modifier.padding(top = 12.dp),
                    color = C.Ink,
                    fontFamily = FontFamily.Serif,
                    fontSize = 19.sp,
                    lineHeight = 24.sp,
                )
                Text(
                    stringResource(R.string.alba_materials, stringResource(material.label)),
                    Modifier.padding(top = 5.dp),
                    color = C.Muted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            }
        }
    }
}
