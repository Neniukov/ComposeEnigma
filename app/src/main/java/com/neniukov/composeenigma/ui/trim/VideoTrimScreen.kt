package com.neniukov.composeenigma.ui.trim

import android.content.Intent
import android.net.Uri
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.repeatOnLifecycle
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.components.Glyph
import com.neniukov.composeenigma.ui.components.GlyphView
import com.neniukov.composeenigma.ui.theme.MotionStudiesTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.neniukov.composeenigma.ui.theme.TrimColors as C

@Composable
internal fun VideoTrimRoute(isActive: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    var selectedUri by rememberSaveable { mutableStateOf<String?>(null) }
    var selectionRevision by rememberSaveable { mutableIntStateOf(0) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
                // Some document providers grant access only for the current session.
            }
            selectedUri = uri.toString()
            selectionRevision++
        }
    }
    val onOpenVideo: () -> Unit = { picker.launch(arrayOf("video/*")) }
    key(selectedUri, selectionRevision) {
        val source = remember { TrimMediaSource(selectedUri?.let(Uri::parse)) }
        val loaded by produceState<Result<TrimMedia>?>(initialValue = null, source, context) {
            value = try {
                Result.success(source.read(context))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Result.failure(error)
            }
        }
        val media = loaded?.getOrNull()
        if (media != null) {
            TrimMediaRoute(media, isActive, onBack, onOpenVideo)
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(C.Background)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 20.dp),
            ) {
                TrimToolbar(onBack, onOpenVideo)
                Box(Modifier
                    .weight(1f)
                    .fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (loaded == null) {
                        CircularProgressIndicator(color = C.Accent)
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.trim_preview_failed), color = C.Text)
                            TrimTileButton(stringResource(R.string.trim_open_video), true, onClick = onOpenVideo)
                            if (selectedUri != null) {
                                TrimTileButton(stringResource(R.string.trim_sample_video), true) { selectedUri = null }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrimMediaRoute(media: TrimMedia, isActive: Boolean, onBack: () -> Unit, onOpenVideo: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val preview = remember(media.source, context) { TrimPlayback(context, media.source) }
    val session = rememberSaveable(media.durationMs, saver = TrimSession.Saver) {
        if (media.source.uri == null && media.durationMs == TrimSampleDurationMs) TrimSession()
        else TrimSession(durationMs = media.durationMs, initialSelection = TrimSelection(0, media.durationMs))
    }
    val notifications = remember { SnackbarHostState() }
    val notificationScope = rememberCoroutineScope()
    var pendingSelection by rememberSaveable { mutableStateOf<IntArray?>(null) }
    var exportRequest by remember { mutableStateOf<TrimExportRequest?>(null) }
    val saveToFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("video/mp4")) { uri ->
        val range = pendingSelection
        pendingSelection = null
        if (uri != null && range != null) {
            exportRequest = TrimExportRequest(
                (range.indices step 2).map { TrimSelection(range[it], range[it + 1]) },
                uri,
            )
        }
    }
    val savedMessage = stringResource(R.string.trim_saved)
    val failedMessage = stringResource(R.string.trim_save_failed)
    LaunchedEffect(exportRequest) {
        val request = exportRequest ?: return@LaunchedEffect
        val message = try {
            exportTrimSelection(context, media, request)
            savedMessage
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failedMessage
        }
        notificationScope.launch { notifications.showSnackbar(message) }
        exportRequest = null
    }

    var retry by remember { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val lifecycleState by lifecycle.currentStateAsState()
    val enabled = isActive && lifecycleState.isAtLeast(Lifecycle.State.RESUMED)

    DisposableEffect(preview) {
        onDispose { preview.close() }
    }
    LaunchedEffect(preview, retry) { preview.open() }
    LaunchedEffect(preview, session, lifecycle, isActive) {
        if (!isActive) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                launch {
                    snapshotFlow { session.request }.conflate().collect { request ->
                        preview.submit(request)
                        if (request is TrimPreviewRequest.Show && request.scrubbing) delay(33)
                    }
                }
                launch {
                    snapshotFlow { preview.status }.filter { it == TrimVideoStatus.Failed }.collect {
                        session.pause()
                    }
                }
                snapshotFlow { session.playing }.collectLatest { playing ->
                    if (playing) {
                        // Wake the clock only while a selection is being played.
                        while (session.playing) {
                            preview.positionFor(session.request)?.let(session::onPlaybackPosition)
                            delay(20)
                        }
                    }
                }
            } finally {
                preview.suspendPlayback()
                session.pause()
            }
        }
    }

    val saving = exportRequest != null
    Box {
        VideoTrimScreen(
            session = session,
            playEnabled = preview.status == TrimVideoStatus.Ready && enabled,
            enabled = enabled,
            onBack = onBack,
            onOpenVideo = { if (!saving && pendingSelection == null) onOpenVideo() },
            clipName = media.title,
            source = media.source,
            expandPreview = media.aspectRatio < 1f,
            saving = saving,
            onSave = {
                if (!saving && pendingSelection == null) {
                    session.pause()
                    pendingSelection = session.exportSegments()
                        .flatMap { listOf(it.startMs, it.endMs) }.toIntArray()
                    val baseName = media.title.substringBeforeLast('.').replace('/', '_').replace('\\', '_')
                    saveToFile.launch("$baseName-trim.mp4")
                }
            },
        ) { padding, fillStage ->
            TrimPreview(preview, media, padding, fillStage, enabled) { retry++ }
        }
        SnackbarHost(
            notifications,
            Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun VideoTrimScreen(
    session: TrimSession,
    playEnabled: Boolean,
    enabled: Boolean,
    onBack: () -> Unit,
    onOpenVideo: () -> Unit,
    clipName: String,
    source: TrimMediaSource? = null,
    expandPreview: Boolean = false,
    saving: Boolean = false,
    onSave: () -> Unit = {},
    previewContent: @Composable (Dp, Boolean) -> Unit,
) {
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(C.Background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        val wide = maxWidth > maxHeight && maxWidth >= 630.dp
        val previewWidth = minOf(maxWidth * 0.43f, (maxHeight - 112.dp).coerceAtLeast(140.dp) * (16f / 9f), 550.dp)
        Column(
            Modifier
                .widthIn(max = if (wide) 1120.dp else 520.dp)
                .fillMaxSize()
                .padding(horizontal = if (wide) 24.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TrimToolbar(onBack, onOpenVideo)
            if (wide) {
                Row(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        Modifier
                            .widthIn(max = previewWidth),
//                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        previewContent(0.dp, false)
                        PreviewCaption(session, clipName)
                    }
                    TrimEditor(
                        session, playEnabled, enabled, Modifier.weight(1.15f), source,
                        saving = saving, onSave = onSave,
                    )
                }
            } else if (expandPreview) {
                ExpandedTrimPreview(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    preview = { previewContent(0.dp, true) },
                    caption = { PreviewCaption(session, clipName) },
                    editor = {
                        TrimEditor(
                            session = session,
                            playEnabled = playEnabled,
                            enabled = enabled,
                            modifier = Modifier.padding(top = 12.dp),
                            source = source,
                            saving = saving,
                            onSave = onSave,
                        )
                    },
                )
            } else {
                BoxWithConstraints(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    val previewHeight = maxWidth * (9f / 16f)
                    val extraHeight = (maxHeight - previewHeight - 365.dp).coerceAtLeast(0.dp)
                    val previewPadding = (extraHeight * 0.16f).coerceAtMost(28.dp)

                    Column(
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .heightIn(min = maxHeight)
                            .padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            previewContent(previewPadding, false)
                            PreviewCaption(session, clipName)
                        }
                        TrimEditor(
                            session = session,
                            playEnabled = playEnabled,
                            enabled = enabled,
                            modifier = Modifier.padding(top = 12.dp),
                            source = source,
                            saving = saving,
                            onSave = onSave,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandedTrimPreview(
    modifier: Modifier,
    preview: @Composable () -> Unit,
    caption: @Composable () -> Unit,
    editor: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier) {
        val viewportHeight = maxHeight
        val bottomPadding = 12.dp
        Layout(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = bottomPadding),
            content = {
                preview()
                caption()
                editor()
            },
        ) { (video, metadata, controls), constraints ->
            val childConstraints = constraints.copy(minHeight = 0)
            val captionPlaceable = metadata.measure(childConstraints)
            val editorPlaceable = controls.measure(childConstraints)
            val width = constraints.maxWidth
            val gap = 10.dp.roundToPx()
            val available = viewportHeight.roundToPx() - bottomPadding.roundToPx()
            val previewHeight = maxOf(
                (width * 9f / 16f).roundToInt(),
                available - captionPlaceable.height - editorPlaceable.height - gap,
            )
            val previewPlaceable = video.measure(
                childConstraints.copy(minHeight = previewHeight, maxHeight = previewHeight),
            )
            val captionTop = previewPlaceable.height + gap
            val editorTop = captionTop + captionPlaceable.height
            layout(width, editorTop + editorPlaceable.height) {
                previewPlaceable.placeRelative(0, 0)
                captionPlaceable.placeRelative(0, captionTop)
                editorPlaceable.placeRelative(0, editorTop)
            }
        }
    }
}

@Composable
private fun TrimToolbar(onBack: () -> Unit, onOpenVideo: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val backLabel = stringResource(R.string.trim_back)
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(C.Panel)
                .border(1.dp, C.Stroke, RoundedCornerShape(14.dp))
                .clickable(role = Role.Button, onClick = onBack)
                .semantics { contentDescription = backLabel },
            contentAlignment = Alignment.Center,
        ) {
            GlyphView(Glyph.Back, C.Text, Modifier.size(20.dp))
        }
        Spacer(Modifier.weight(1f))
        Box(
            Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(C.Panel)
                .clickable(role = Role.Button, onClick = onOpenVideo)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.trim_open_video), color = C.Accent, fontSize = 12.sp)
        }
    }
}

@Composable
private fun TrimPreview(
    preview: TrimPlayback,
    media: TrimMedia,
    verticalPadding: Dp,
    fillStage: Boolean,
    enabled: Boolean,
    onRetry: () -> Unit,
) {
    TrimPreviewFrame(verticalPadding, fillStage) {
        TrimVideoBounds(media.aspectRatio) { bounds ->
            AndroidView(
                modifier = bounds,
                factory = { context -> TextureView(context).apply { surfaceTextureListener = preview } },
            )
        }
        if (!preview.hasFrame && media.source.uri == null) TrimPoster()
        if (!preview.hasFrame && media.source.uri != null && preview.status != TrimVideoStatus.Failed) {
            CircularProgressIndicator(color = C.Accent)
        }
        if (preview.status == TrimVideoStatus.Failed) {
            Column(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(C.Panel)
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.trim_preview_failed), color = C.Text, fontSize = 13.sp)
                TrimTileButton(stringResource(R.string.trim_retry), enabled, onClick = onRetry)
            }
        }
    }
}

@Composable
private fun TrimPreviewFrame(
    verticalPadding: Dp,
    fillStage: Boolean = false,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(17.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(C.Recess)
            .then(if (fillStage || verticalPadding > 0.dp) Modifier.border(1.dp, C.Stroke, shape) else Modifier)
            .padding(vertical = verticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            if (fillStage) Modifier.fillMaxSize() else Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun TrimVideoBounds(aspectRatio: Float, content: @Composable (Modifier) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val videoWidth = minOf(maxWidth, maxHeight * aspectRatio)
        content(Modifier
            .widthIn(max = videoWidth)
            .fillMaxWidth()
            .aspectRatio(aspectRatio))
    }
}

@Composable
private fun TrimPoster() {
    Image(
        painterResource(R.drawable.trim_poster),
        contentDescription = null,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
    )
}

@Composable
private fun PreviewCaption(session: TrimSession, clipName: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            clipName,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = C.Text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
        )
        TimeText(
            stringResource(
                R.string.trim_playback_times,
                trimTimecode(session.previewTimeMs),
                trimTimecode(session.durationMs),
            ),
            C.Secondary,
        )
    }
}

@Composable
private fun TrimEditor(
    session: TrimSession,
    playEnabled: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    source: TrimMediaSource? = null,
    saving: Boolean = false,
    onSave: () -> Unit = {},
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(17.dp))
                .background(C.Panel)
                .border(1.dp, C.Stroke, RoundedCornerShape(17.dp)),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            TimelineToolbar(session, enabled)
            TrimFilmstrip(session, enabled, source = source)
            Text(
                stringResource(if (session.canDelete) R.string.trim_clip_hint else R.string.trim_gesture_hint),
                modifier = Modifier.padding(start = 13.dp, end = 13.dp, bottom = 8.dp),
                color = C.Secondary,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            )
        }
        TrimRangeSummary(session, enabled)
        TrimEditControls(session, enabled)
        val playing = session.playing
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TrimTransportButton(
                stringResource(if (playing) R.string.trim_pause else R.string.trim_play),
                enabled = playEnabled,
                primary = false,
                onClick = session::togglePlayback,
                modifier = Modifier.weight(1f),
            ) { tint ->
                GlyphView(if (playing) Glyph.Pause else Glyph.Play, tint, Modifier.size(16.dp))
            }
            TrimTransportButton(
                stringResource(if (saving) R.string.trim_saving else R.string.trim_save_video),
                enabled = enabled && !saving,
                primary = true,
                onClick = onSave,
                modifier = Modifier.weight(1f),
            ) { tint ->
                if (saving) {
                    CircularProgressIndicator(Modifier.size(15.dp), color = tint, strokeWidth = 2.dp)
                }
            }
        }

    }
}

@Composable
private fun TrimEditControls(session: TrimSession, enabled: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TrimEditButton(R.string.trim_split, enabled && session.canSplit, Modifier.weight(1f), session::split)
        TrimEditButton(R.string.trim_delete, enabled && session.canDelete, Modifier.weight(1f), session::deleteClip)
        TrimEditButton(R.string.trim_undo, enabled && session.canUndo, Modifier.weight(1f), session::undo)
        TrimEditButton(R.string.trim_redo, enabled && session.canRedo, Modifier.weight(1f), session::redo)
    }
}

@Composable
private fun TrimEditButton(label: Int, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier.heightIn(min = 48.dp).clip(shape).background(C.Panel).border(1.dp, C.Stroke, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            stringResource(label),
            color = if (enabled) C.Text else C.Secondary.copy(alpha = 0.60f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TrimTransportButton(
    label: String,
    enabled: Boolean,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: @Composable (androidx.compose.ui.graphics.Color) -> Unit,
) {
    val tint = when {
        !enabled -> C.Secondary
        primary -> C.AccentText
        else -> C.Text
    }
    Row(
        modifier.heightIn(min = 50.dp).clip(RoundedCornerShape(13.dp))
            .background(if (primary && enabled) C.Accent else C.Panel)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading(tint)
        Text(label, color = tint, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}

@Composable
private fun TimelineToolbar(session: TrimSession, enabled: Boolean) {
    val zoom = session.viewport.zoom
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 13.dp, end = 6.dp, top = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.trim_timeline),
            modifier = Modifier.weight(1f),
            color = C.Text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
        TrimTileButton("−", enabled && zoom > 1f, stringResource(R.string.trim_zoom_out)) { session.stepZoom(false) }
        TimeText(stringResource(R.string.trim_zoom, zoom), C.Secondary)
        TrimTileButton(
            "+",
            enabled && zoom < session.viewport.maximumZoom,
            stringResource(R.string.trim_zoom_in),
        ) { session.stepZoom(true) }
    }
}

@Composable
private fun TrimTileButton(text: String, enabled: Boolean, label: String = text, onClick: () -> Unit) {
    Box(
        Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (enabled) C.Accent else C.Secondary, fontSize = 18.sp, lineHeight = 23.sp)
    }
}

@Composable
private fun TrimRangeSummary(session: TrimSession, enabled: Boolean) {
    val selection = session.selection
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(C.Panel)
            .border(1.dp, C.Stroke, RoundedCornerShape(13.dp)),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrimBoundary(session, TrimHandle.Start, enabled, Modifier.weight(1f))
        SummaryCell(
            stringResource(R.string.trim_duration), trimTimecode(selection.lengthMs),
            C.Accent, Modifier.weight(1f),
        )
        TrimBoundary(session, TrimHandle.End, enabled, Modifier.weight(1f))
    }
}

@Composable
private fun TrimBoundary(session: TrimSession, handle: TrimHandle, enabled: Boolean, modifier: Modifier) {
    val selection = session.selection
    val time = selection[handle]
    val start = handle == TrimHandle.Start
    val label = stringResource(if (start) R.string.trim_in else R.string.trim_out)
    val timeText = trimTimecode(time)
    SummaryCell(
        label = label,
        value = timeText,
        tint = if (session.activeHandle == handle) C.Accent else C.Text,
        modifier = modifier
            .clickable(enabled = enabled, role = Role.Button) { session.seek(time.toFloat()) }
            .semantics(mergeDescendants = true) {
                stateDescription = timeText
                val minimum = minOf(TrimMinimumSelectionMs, session.durationMs)
                val range = if (start) 0f..(selection.endMs - minimum).toFloat()
                else (selection.startMs + minimum).toFloat()..session.durationMs.toFloat()
                progressBarRangeInfo = ProgressBarRangeInfo(time.toFloat(), range)
                if (enabled) setProgress { it.isFinite() && session.moveHandle(handle, it.roundToInt()) }
            },
    )
}

@Composable
private fun SummaryCell(label: String, value: String, tint: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Column(
        modifier
            .heightIn(min = 57.dp)
            .padding(horizontal = 5.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(label, color = C.Secondary, fontSize = 11.sp, lineHeight = 14.sp, textAlign = TextAlign.Center)
        TimeText(value, tint)
    }
}

@Composable
private fun TimeText(value: String, tint: androidx.compose.ui.graphics.Color) {
    Text(
        value,
        color = tint,
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        textAlign = TextAlign.Center,
    )
}

internal fun trimTimecode(timeMs: Int): String {
    val totalSeconds = timeMs / 1000
    val minutes = (totalSeconds / 60).toString().padStart(2, '0')
    val seconds = (totalSeconds % 60).toString().padStart(2, '0')
    val hundredths = (timeMs % 1000 / 10).toString().padStart(2, '0')
    return "$minutes:$seconds.$hundredths"
}

@Composable
internal fun VideoTrimCover(modifier: Modifier = Modifier) {
    Image(painterResource(R.drawable.trim_cover), null, modifier, contentScale = ContentScale.Crop)
}

@Preview(name = "Phone", group = "Video Trim", widthDp = 393, heightDp = 852, apiLevel = 36)
@Preview(name = "Compact", group = "Video Trim", widthDp = 360, heightDp = 640, apiLevel = 36)
@Preview(name = "Landscape", group = "Video Trim", widthDp = 852, heightDp = 393, apiLevel = 36)
@Composable
private fun VideoTrimScreenPreview() {
    MotionStudiesTheme {
        val session = remember { TrimSession() }
        VideoTrimScreen(
            session, playEnabled = true, enabled = true, onBack = {}, onOpenVideo = {},
            clipName = stringResource(R.string.trim_clip_name),
        ) { padding, fillStage ->
            TrimPreviewFrame(padding, fillStage) { TrimPoster() }
        }
    }
}

@Preview(name = "Portrait clip", group = "Video Trim", widthDp = 393, heightDp = 852, apiLevel = 36)
@Composable
private fun TallVideoTrimScreenPreview() {
    MotionStudiesTheme {
        val session = remember { TrimSession() }
        VideoTrimScreen(
            session, playEnabled = true, enabled = true, onBack = {}, onOpenVideo = {},
            clipName = stringResource(R.string.trim_clip_name), expandPreview = true,
        ) { padding, fillStage ->
            TrimPreviewFrame(padding, fillStage) {
                TrimVideoBounds(9f / 16f) { bounds ->
                    Image(painterResource(R.drawable.trim_poster), null, bounds, contentScale = ContentScale.Crop)
                }
            }
        }
    }
}

@Preview(name = "Trim controls", group = "Video Trim", widthDp = 393, apiLevel = 36)
@Composable
private fun TrimEditorPreview() {
    MotionStudiesTheme {
        val session = remember { TrimSession() }
        TrimEditor(
            session = session,
            playEnabled = true,
            enabled = true,
            modifier = Modifier
                .background(C.Background)
                .padding(20.dp),
        )
    }
}

@Preview(name = "Video frame", group = "Video Trim", widthDp = 393, apiLevel = 36)
@Composable
private fun TrimPreviewFramePreview() {
    MotionStudiesTheme {
        Box(
            Modifier
                .background(C.Background)
                .padding(20.dp),
        ) {
            TrimPreviewFrame(20.dp) { TrimPoster() }
        }
    }
}
