package com.neniukov.composeenigma.ui.express

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

private class ExpressViewModel(private val handle: SavedStateHandle) : ViewModel() {
    var draft by mutableStateOf(handle.get<Bundle>("booking")?.toDraft() ?: ExpressDraft())
        private set

    fun dispatch(action: BookingAction) {
        val next = draft.apply(action)
        if (next == draft) return
        draft = next
        handle["booking"] = Bundle().apply {
            putString("stepName", next.step.name)
            putInt("coach", next.coachNumber)
            putInt("travelers", next.travelers)
            putBoolean("preferLower", next.preferLower)
            putIntArray("seats", next.seats.toIntArray())
            putInt("replacing", next.replacing ?: -1)
        }
    }

    private fun Bundle.toDraft(): ExpressDraft {
        val defaults = ExpressDraft()
        val stepName = getString("stepName")
        val step = if (stepName == null) {
            // Older drafts stored the step as an ordinal.
            when (getInt("step", -1)) {
                0 -> BookingStep.Train
                1 -> BookingStep.Coach
                2 -> BookingStep.Review
                3 -> BookingStep.Confirmed
                else -> null
            }
        } else {
            BookingStep.entries.firstOrNull { it.name == stepName }
        }
        return defaults.copy(
            step = step ?: defaults.step,
            coachNumber = getInt("coach", defaults.coachNumber),
            travelers = getInt("travelers", defaults.travelers),
            preferLower = getBoolean("preferLower", defaults.preferLower),
            seats = getIntArray("seats")?.toList().orEmpty(),
            replacing = getInt("replacing", -1).takeIf { it >= 0 },
        ).restored()
    }
}

@Composable
internal fun ExpressRoute(isActive: Boolean, onBack: () -> Unit) {
    val booking = viewModel { ExpressViewModel(createSavedStateHandle()) }
    val draft = booking.draft
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val back = {
        if (isActive && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            if (booking.draft.step == BookingStep.Train) onBack() else booking.dispatch(BookingAction.Back)
        }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = isActive && draft.step != BookingStep.Train,
        onBackCompleted = back,
    )
    ExpressScreen(
        draft,
        onAction = { action ->
            if (isActive && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) booking.dispatch(action)
        },
        onBack = back,
    )
}
