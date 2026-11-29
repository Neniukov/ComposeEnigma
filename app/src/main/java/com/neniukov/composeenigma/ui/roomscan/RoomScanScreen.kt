package com.neniukov.composeenigma.ui.roomscan

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import com.neniukov.composeenigma.ui.apartment.TourBackButton
import com.neniukov.composeenigma.ui.apartment.TourButton
import com.neniukov.composeenigma.ui.apartment.WalkPad
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.neniukov.composeenigma.ui.theme.ApartmentTourColors as C

@Composable
internal fun RoomScanRoute(isActive: Boolean, onBack: () -> Unit) {
    var attempt by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf(RoomScanStatus.Loading) }
    var roomView by remember { mutableStateOf<RoomScanView?>(null) }
    var scan by remember { mutableStateOf<RoomScanFile?>(null) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var invalidSelection by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { selectedUri = it }
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val active = isActive && lifecycleState.isAtLeast(Lifecycle.State.STARTED)

    LaunchedEffect(selectedUri) {
        val uri = selectedUri ?: return@LaunchedEffect
        val file = withContext(Dispatchers.IO) { RoomScanFile.selected(context, uri) }
        selectedUri = null
        invalidSelection = file == null
        if (file != null) {
            scan = file
            attempt++
            status = RoomScanStatus.Loading
        }
    }

    LaunchedEffect(attempt, status, active) {
        if (status == RoomScanStatus.Loading && active) {
            delay(30_000)
            status = RoomScanStatus.Failed
        }
    }

    Box(Modifier.fillMaxSize().background(C.Night)) {
        if (status != RoomScanStatus.Failed) key(attempt) {
            val generation = attempt
            AndroidView(
                factory = { context ->
                    RoomScanView(context, scan) {
                        if (generation == attempt && status != RoomScanStatus.Failed) status = it
                    }.also { roomView = it }
                },
                modifier = Modifier.fillMaxSize(),
                update = { it.setRunning(active) },
                onRelease = {
                    if (roomView === it) roomView = null
                    it.setRunning(false)
                    it.dispose()
                },
            )
        }
        RoomScanControls(
            status = status,
            imported = scan != null,
            invalidSelection = invalidSelection,
            onBack = onBack,
            onMove = { x, forward -> roomView?.move(x, forward) },
            onReset = { roomView?.reset() },
            onOpen = { picker.launch(arrayOf("*/*")) },
            onRetry = {
                attempt++
                status = RoomScanStatus.Loading
            },
        )
    }
}

@Composable
private fun RoomScanControls(
    status: RoomScanStatus,
    imported: Boolean,
    invalidSelection: Boolean,
    onBack: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onReset: () -> Unit,
    onOpen: () -> Unit,
    onRetry: () -> Unit,
) {
    val ready = status == RoomScanStatus.Walking || status == RoomScanStatus.Exploring
    Box(Modifier.fillMaxSize()) {
        if (ready) {
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(188.dp)
                    .background(Brush.verticalGradient(listOf(C.Night.copy(alpha = 0f), C.Night.copy(alpha = .85f)))),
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
                    val shape = RoundedCornerShape(50)
                    Text(
                        stringResource(if (imported) R.string.room_scan_imported else R.string.room_scan_title),
                        Modifier.clip(shape).background(C.Panel).border(1.dp, C.Line, shape)
                            .padding(horizontal = 15.dp, vertical = 10.dp).semantics { heading() },
                        color = C.Paper,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            if (ready) {
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        WalkPad(onMove)
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TourButton(
                                stringResource(R.string.room_scan_reset),
                                enabled = true,
                                onClick = onReset,
                                showArrow = false,
                            )
                            TourButton(
                                stringResource(R.string.room_scan_open),
                                enabled = true,
                                onClick = onOpen,
                                showArrow = false,
                            )
                        }
                    }
                    if (invalidSelection) {
                        Text(stringResource(R.string.room_scan_format), color = C.Paper, fontSize = 13.sp)
                    }
                    val caption = if (imported || status == RoomScanStatus.Exploring) R.string.room_scan_explore
                    else R.string.room_scan_credit
                    Text(stringResource(caption), color = C.Paper, fontSize = 11.sp, lineHeight = 14.sp)
                }
            } else {
                Column(
                    Modifier.align(Alignment.Center).padding(28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val loading = status == RoomScanStatus.Loading
                    if (loading) CircularProgressIndicator(color = C.Paper)
                    Text(
                        stringResource(if (loading) R.string.room_scan_loading else R.string.room_scan_failed),
                        color = C.Paper,
                        textAlign = TextAlign.Center,
                    )
                    if (!loading) {
                        TourButton(stringResource(R.string.apartment_retry), enabled = true, onClick = onRetry, showArrow = false)
                        TourButton(stringResource(R.string.room_scan_open), enabled = true, onClick = onOpen, showArrow = false)
                        if (invalidSelection) {
                            Text(stringResource(R.string.room_scan_format), color = C.Paper, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}
