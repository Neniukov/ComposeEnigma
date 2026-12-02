package com.neniukov.composeenigma.ui.express

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.components.Glyph
import com.neniukov.composeenigma.ui.components.GlyphView
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import com.neniukov.composeenigma.ui.theme.ExpressColors as C

@Composable
internal fun ExpressScreen(draft: ExpressDraft, onAction: (BookingAction) -> Unit, onBack: () -> Unit) {
    val scroll = rememberScrollState()
    LaunchedEffect(draft.step) { scroll.scrollTo(0) }
    val choosingBerths = draft.step == BookingStep.Train || draft.step == BookingStep.Coach
    val onCoach = { number: Int -> onAction(BookingAction.SelectCoach(number)) }
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(C.Raised, C.Night, C.Deep)))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
            ExpressHeader(draft.step, onBack)
            Column(
                Modifier.weight(1f).verticalScroll(scroll).padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (choosingBerths) {
                    ExpressStage(
                        draft,
                        onChoose = { onAction(BookingAction.ChooseBerth(it)) },
                        onCoach = onCoach,
                    )
                    if (draft.step == BookingStep.Train) {
                        TrainOptions(
                            draft,
                            onCoach = onCoach,
                            onSuggest = { onAction(BookingAction.SuggestBerths) },
                            onPartySizeChange = { onAction(BookingAction.ChangePartySize(it)) },
                            onToggleLowerPreference = { onAction(BookingAction.ToggleLowerPreference) },
                        )
                    } else {
                        CoachOptions(draft, onCoach)
                    }
                } else {
                    AnimatedContent(
                        targetState = draft.step,
                        label = "Journey ticket",
                        transitionSpec = {
                            (slideInVertically(tween(380)) { it / 12 } + fadeIn(tween(330)))
                                .togetherWith(fadeOut(tween(130))).using(SizeTransform(clip = false))
                        },
                    ) { step ->
                        ReviewTicket(
                            assignments = draft.assignments,
                            confirmed = step == BookingStep.Confirmed,
                            canChange = draft.step == BookingStep.Review,
                            onReplace = { onAction(BookingAction.ReplaceBerth(it)) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            ExpressFooter(draft, onContinue = { onAction(BookingAction.Continue(draft.step)) })
        }
    }
}

@Composable
private fun ExpressHeader(step: BookingStep, onBack: () -> Unit) {
    val back = stringResource(R.string.express_back)
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).border(1.dp, C.Line, CircleShape)
                .clickable(role = Role.Button, onClick = onBack)
                .semantics { contentDescription = back },
            contentAlignment = Alignment.Center,
        ) {
            GlyphView(Glyph.Back, C.Ink, Modifier.size(20.dp))
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            ExpressLabel(stringResource(R.string.express_service))
            Text(
                stringResource(R.string.express_title),
                Modifier.semantics { heading() },
                color = C.Ink, fontFamily = FontFamily.Serif, fontSize = 29.sp, lineHeight = 31.sp,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(3) { index ->
                val active = index <= step.ordinal
                Box(Modifier.size(width = if (active) 13.dp else 7.dp, height = 3.dp).clip(CircleShape)
                    .background(if (active) C.Brass else C.Line))
            }
        }
    }
}

@Composable
private fun TrainOptions(
    draft: ExpressDraft,
    onCoach: (Int) -> Unit,
    onSuggest: () -> Unit,
    onPartySizeChange: (Int) -> Unit,
    onToggleLowerPreference: () -> Unit,
) {
    val count = expressCoaches.count { it.group(draft.travelers, draft.lowerMinimum) != null }
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ExpressTitle(stringResource(R.string.express_train), Modifier.weight(1f))
            TextButton(onClick = onSuggest, enabled = count > 0) {
                Text(
                    stringResource(R.string.express_find_together),
                    color = if (count > 0) C.Brass else C.Muted,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        CoachStrip(draft, onCoach)
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(C.Panel)
            .border(1.dp, C.Line, RoundedCornerShape(17.dp)).padding(horizontal = 13.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.express_travelers), Modifier.weight(1f), color = C.Ink, fontSize = 15.sp)
            CountButton(
                R.string.express_remove_traveler, stringResource(R.string.express_minus),
                draft.travelers > expressPartySizes.first,
            ) {
                onPartySizeChange(-1)
            }
            Text(
                draft.travelers.toString(), Modifier.width(30.dp), color = C.Brass, fontSize = 15.sp,
                fontFamily = FontFamily.Monospace, textAlign = TextAlign.Center,
            )
            CountButton(
                R.string.express_add_traveler, stringResource(R.string.express_plus),
                draft.travelers < expressPartySizes.last,
            ) {
                onPartySizeChange(1)
            }
        }
        val preference = stringResource(
            if (draft.travelers == 1) R.string.express_prefer_one_lower else R.string.express_prefer_lower,
        )
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .clip(RoundedCornerShape(7.dp)).toggleable(value = draft.preferLower, role = Role.Checkbox) {
                    onToggleLowerPreference()
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val shape = RoundedCornerShape(5.dp)
            Box(
                Modifier.size(20.dp).clip(shape).background(if (draft.preferLower) C.Brass else C.Panel)
                    .border(1.dp, if (draft.preferLower) C.Brass else C.Muted, shape),
                contentAlignment = Alignment.Center,
            ) {
                if (draft.preferLower) GlyphView(Glyph.Check, C.Deep, Modifier.size(15.dp))
            }
            Text(preference, Modifier.padding(start = 9.dp), color = C.Ink, fontSize = 13.sp)
        }
        Text(
            if (count > 0) stringResource(R.string.express_matches, count) else stringResource(R.string.express_no_match),
            color = if (count > 0) C.Patina else C.Brass, fontSize = 12.sp, lineHeight = 17.sp,
        )
    }
}

@Composable
private fun CountButton(label: Int, character: String, enabled: Boolean, onClick: () -> Unit) {
    val description = stringResource(label)
    Box(
        Modifier.size(48.dp).clip(CircleShape).clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(32.dp).border(1.dp, C.Line, CircleShape), contentAlignment = Alignment.Center) {
            Text(character, color = if (enabled) C.Brass else C.Muted, fontSize = 18.sp)
        }
    }
}

@Composable
private fun CoachOptions(draft: ExpressDraft, onCoach: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ExpressTitle(stringResource(R.string.express_coach_number, draft.coachNumber), Modifier.weight(1f))
            ExpressLabel(stringResource(draft.coach.type.title()))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            LegendDot(stringResource(R.string.express_available), C.Patina)
            LegendDot(stringResource(R.string.express_chosen), C.Brass)
            LegendDot(stringResource(R.string.express_occupied), C.OccupiedInk)
        }
        if (draft.replacing != null) {
            Text(
                stringResource(R.string.express_replace_hint, draft.replacing + 1),
                color = C.Brass, fontSize = 14.sp, lineHeight = 19.sp,
            )
        }
        CoachStrip(draft, onCoach)
    }
}

@Composable
private fun LegendDot(label: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(label, color = C.Muted, fontSize = 12.sp)
    }
}

@Composable
private fun ExpressFooter(draft: ExpressDraft, onContinue: () -> Unit) {
    val total = draft.assignments.sumOf(Berth::fare)
    val (action, enabled) = when (draft.step) {
        BookingStep.Train -> R.string.express_open_coach to true
        BookingStep.Coach -> R.string.express_review to draft.canReview
        BookingStep.Review -> R.string.express_confirm to draft.canReview
        BookingStep.Confirmed -> R.string.express_book_again to true
    }
    Row(
        Modifier.fillMaxWidth().background(C.Deep).padding(start = 20.dp, end = 20.dp, top = 9.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val caption = when (draft.step) {
            BookingStep.Train -> stringResource(R.string.express_from)
            BookingStep.Coach -> stringResource(R.string.express_selected_count, draft.seats.size, draft.travelers)
            BookingStep.Review, BookingStep.Confirmed -> stringResource(R.string.express_trip_total)
        }
        val amount = if (draft.step == BookingStep.Train) {
            draft.coach.berths.filterNot(Berth::occupied).minOfOrNull(Berth::fare)
        } else {
            total
        }
        Column(Modifier.weight(0.8f)) {
            Text(caption, color = C.Muted, fontSize = 11.sp)
            Text(
                amount?.let { expressMoney(it) } ?: stringResource(R.string.express_occupied),
                color = C.Ink,
                fontSize = 23.sp,
                fontFamily = FontFamily.Serif,
            )
        }
        Button(
            modifier = Modifier.weight(1.36f).heightIn(min = 50.dp),
            enabled = enabled,
            colors = ButtonDefaults.buttonColors(
                containerColor = C.Brass, contentColor = C.Deep,
                disabledContainerColor = C.Raised, disabledContentColor = C.Muted,
            ),
            shape = RoundedCornerShape(13.dp),
            onClick = onContinue,
        ) {
            Text(stringResource(action), Modifier.weight(1f), fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            if (enabled) GlyphView(Glyph.Arrow, C.Deep, Modifier.size(16.dp))
        }
    }
}

@Composable
internal fun ExpressTitle(label: String, modifier: Modifier = Modifier) {
    Text(label, modifier.semantics { heading() }, color = C.Ink, fontFamily = FontFamily.Serif,
        fontSize = 25.sp, lineHeight = 28.sp)
}

@Composable
internal fun ExpressLabel(label: String) {
    Text(label, color = C.Brass, fontFamily = FontFamily.Monospace, fontSize = 10.sp,
        lineHeight = 14.sp, letterSpacing = 0.6.sp)
}

internal fun CoachClass.title() = when (this) {
    CoachClass.Comfort -> R.string.express_comfort
    CoachClass.Classic -> R.string.express_classic
    CoachClass.Private -> R.string.express_private
}

@Composable
internal fun expressMoney(fare: Int): String {
    val locale = LocalConfiguration.current.locales[0] ?: Locale.ROOT
    return remember(fare, locale) {
        NumberFormat.getCurrencyInstance(locale).apply {
            currency = Currency.getInstance("EUR")
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }.format(fare)
    }
}
