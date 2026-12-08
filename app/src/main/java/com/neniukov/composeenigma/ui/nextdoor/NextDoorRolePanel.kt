package com.neniukov.composeenigma.ui.nextdoor

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.components.Glyph
import com.neniukov.composeenigma.ui.components.GlyphView
import com.neniukov.composeenigma.ui.theme.NextDoorColors as C

@Composable
internal fun DoorOpportunity(
    index: Int,
    chapter: DoorChapter,
    searchStatus: CompanySearchStatus,
    onChoose: (Int) -> Unit,
    onSend: () -> Unit,
    maxPanelHeight: Dp,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val welcomed = chapter == DoorChapter.Welcomed
    val exploring = chapter == DoorChapter.Exploring
    val statusLabel = when (searchStatus) {
        CompanySearchStatus.New -> R.string.nextdoor_status_new
        CompanySearchStatus.Explored -> R.string.nextdoor_status_explored
        CompanySearchStatus.RoleViewed -> R.string.nextdoor_status_role_viewed
        CompanySearchStatus.ApplicationSent -> R.string.nextdoor_status_application_sent
    }
    val accent = C.Opportunities[index]
    val roles = listOf(R.string.nextdoor_android, R.string.nextdoor_creative, R.string.nextdoor_product)
    val studios = listOf(R.string.nextdoor_studio_one, R.string.nextdoor_studio_two, R.string.nextdoor_studio_three)
    val turn = animateFloatAsState(if (expanded) 90f else -90f, spring(dampingRatio = 0.85f, stiffness = 260f), label = "Role disclosure")
    val disclosureState = stringResource(if (expanded) R.string.nextdoor_role_expanded else R.string.nextdoor_role_collapsed)
    BackHandler(enabled = expanded) { onExpandedChange(false) }

    Column(
        Modifier.padding(horizontal = 22.dp).heightIn(max = maxPanelHeight)
            .clip(RoundedCornerShape(24.dp)).background(C.Glass)
            .border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
            .padding(horizontal = 19.dp, vertical = 16.dp),
    ) {
        Box(Modifier.align(Alignment.CenterHorizontally).width(32.dp).height(3.dp).background(accent.copy(alpha = 0.35f), CircleShape))
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(5.dp).background(if (welcomed) C.Amber else accent, CircleShape))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(statusLabel), color = if (searchStatus == CompanySearchStatus.ApplicationSent) C.Amber else accent, fontSize = 8.sp, letterSpacing = 1.3.sp,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            if (exploring) {
                Row(
                    Modifier.clip(CircleShape).clickable(role = Role.Button) {
                        onExpandedChange(!expanded)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }.semantics { stateDescription = disclosureState }
                        .padding(horizontal = 8.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(if (expanded) R.string.nextdoor_close_role else R.string.nextdoor_view_role), color = accent, fontSize = 10.sp)
                    Spacer(Modifier.width(6.dp))
                    GlyphView(Glyph.Back, accent, Modifier.size(12.dp).graphicsLayer { rotationZ = turn.value })
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(if (welcomed) R.string.nextdoor_success else roles[index]),
            color = C.White, fontFamily = FontFamily.Serif, fontSize = 26.sp, lineHeight = 30.sp,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Spacer(Modifier.height(5.dp))
        Text(stringResource(if (welcomed) R.string.nextdoor_success_detail else studios[index]), color = C.Muted, fontSize = 11.sp, lineHeight = 17.sp)

        AnimatedVisibility(
            visible = expanded && exploring,
            modifier = Modifier.weight(1f, fill = false),
            enter = expandVertically(
                animationSpec = tween(620, easing = FastOutSlowInEasing),
                expandFrom = Alignment.Top,
            ) + fadeIn(tween(220, delayMillis = 80)) +
                slideInVertically(tween(620, easing = FastOutSlowInEasing)) { height -> -height / 7 },
            exit = shrinkVertically(
                animationSpec = tween(520, easing = FastOutSlowInEasing),
                shrinkTowards = Alignment.Top,
            ) + fadeOut(tween(180)) +
                slideOutVertically(tween(520, easing = FastOutSlowInEasing)) { height -> -height / 8 },
            label = "Role scroll unroll",
        ) {
            RoleDetails(index, accent)
        }

        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (exploring) {
                repeat(3) { i ->
                    val label = stringResource(roles[i])
                    Box(
                        Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (i == index) accent.copy(alpha = 0.12f) else C.Background.copy(alpha = 0.35f))
                            .border(1.dp, if (i == index) accent.copy(alpha = 0.55f) else C.Line, RoundedCornerShape(12.dp))
                            .clickable(role = Role.Tab, onClick = { onChoose(i) })
                            .semantics { contentDescription = label; selected = i == index },
                        contentAlignment = Alignment.Center,
                    ) { Text(stringResource(R.string.nextdoor_tab, i + 1), color = if (i == index) accent else C.Muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace) }
                }
            }
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(13.dp))
                    .background(Brush.horizontalGradient(listOf(C.Amber, C.Coat)))
                    .clickable(enabled = chapter != DoorChapter.Flying, role = Role.Button, onClick = onSend)
                    .padding(horizontal = 12.dp, vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(when (chapter) {
                        DoorChapter.Welcomed -> R.string.nextdoor_again
                        DoorChapter.Flying -> R.string.nextdoor_flying
                        DoorChapter.Exploring -> R.string.nextdoor_send
                    }),
                    color = C.Background, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp,
                )
            }
        }
    }
}

@Composable
private fun RoleDetails(index: Int, accent: Color) {
    val overview = listOf(R.string.nextdoor_details_android, R.string.nextdoor_details_creative, R.string.nextdoor_details_product)
    val teams = listOf(R.string.nextdoor_team_android, R.string.nextdoor_team_creative, R.string.nextdoor_team_product)
    val tasks = listOf(R.string.nextdoor_tasks_android, R.string.nextdoor_tasks_creative, R.string.nextdoor_tasks_product)
    val stack = listOf(R.string.nextdoor_stack_android, R.string.nextdoor_stack_creative, R.string.nextdoor_stack_product)
    val scroll = rememberScrollState()
    Column(Modifier.fillMaxWidth().verticalScroll(scroll).padding(top = 18.dp, bottom = 8.dp)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.5f), C.Line.copy(alpha = 0.1f)))))
        Spacer(Modifier.height(16.dp))
        Text(stringResource(stack[index]), color = accent, fontFamily = FontFamily.Monospace, fontSize = 10.sp, lineHeight = 17.sp)
        if (index == 0) {
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(C.Teal.copy(alpha = 0.08f))
                    .border(1.dp, C.Teal.copy(alpha = 0.32f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 13.dp, vertical = 12.dp),
            ) {
                Text(stringResource(R.string.nextdoor_profile_match_title), color = C.Teal, fontSize = 9.sp, letterSpacing = 1.1.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.nextdoor_profile_match_detail), color = C.White, fontSize = 11.sp, lineHeight = 16.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        RoleSection(R.string.nextdoor_section_overview, overview[index], accent)
        RoleSection(R.string.nextdoor_section_tasks, tasks[index], accent)
        RoleSection(R.string.nextdoor_section_team, teams[index], accent)
        RoleSection(R.string.nextdoor_section_fit, R.string.nextdoor_fit_detail, accent)
        Text(stringResource(R.string.nextdoor_demo_role), color = C.Muted, fontSize = 9.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun RoleSection(title: Int, body: Int, accent: Color) {
    Text(stringResource(title), color = accent, fontSize = 9.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold, lineHeight = 15.sp)
    Spacer(Modifier.height(7.dp))
    Text(stringResource(body), color = C.White, fontSize = 12.sp, lineHeight = 19.sp)
    Spacer(Modifier.height(19.dp))
}
