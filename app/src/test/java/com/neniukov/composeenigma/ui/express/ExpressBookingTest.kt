package com.neniukov.composeenigma.ui.express

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExpressBookingTest {
    @Test
    fun `automatic selection finds the cheapest cabin with two lower berths`() {
        val result = ExpressDraft().apply(BookingAction.SuggestBerths)
        val group = result.assignments

        assertEquals(BookingStep.Coach, result.step)
        assertEquals(5, result.coachNumber)
        assertEquals(listOf(501, 503, 504), result.seats)
        assertEquals(1, group.map(Berth::cabin).distinct().size)
        assertEquals(2, group.count(Berth::lower))
        assertFalse(group.any(Berth::occupied))
    }

    @Test
    fun `a party of four fits comfort but a private cabin holds at most two`() {
        val result = ExpressDraft(travelers = 4).apply(BookingAction.SuggestBerths)

        assertEquals(4, result.coachNumber)
        assertEquals(4, result.assignments.size)
        assertEquals(1, result.assignments.map(Berth::cabin).distinct().size)
        val private = expressCoaches.last()
        assertNull(private.group(3, 0))
        assertTrue(private.group(2, 2)!!.all(Berth::lower))
    }

    @Test
    fun `replacing one passenger across coaches preserves other assignments and their order`() {
        val original = ExpressDraft().apply(BookingAction.SuggestBerths)
        val draft = original.apply(BookingAction.Continue(BookingStep.Coach))
            .apply(BookingAction.ReplaceBerth(1))
            .apply(BookingAction.SelectCoach(6))
        val replacement = draft.coach.berths.first { !it.occupied }

        val result = draft.apply(BookingAction.ChooseBerth(replacement.id))

        assertEquals(listOf(original.seats[0], replacement.id, original.seats[2]), result.seats)
        assertEquals(BookingStep.Review, result.step)
        assertNull(result.replacing)
    }

    @Test
    fun `manual selection rejects occupied seats and releases a selected berth when tapped again`() {
        val draft = ExpressDraft(travelers = 1, step = BookingStep.Coach)
        val occupied = draft.coach.berths.first(Berth::occupied)
        val first = draft.coach.berths.first { !it.occupied }
        val second = draft.coach.berths.last { !it.occupied }

        assertEquals(draft, draft.apply(BookingAction.ChooseBerth(occupied.id)))
        val selected = draft.apply(BookingAction.ChooseBerth(first.id))
        assertEquals(selected, selected.apply(BookingAction.ChooseBerth(second.id)))
        assertEquals(draft, selected.apply(BookingAction.ChooseBerth(first.id)))
    }

    @Test
    fun `confirmation ignores an edit or continue action from the outgoing review screen`() {
        val review = ExpressDraft().apply(BookingAction.SuggestBerths)
            .apply(BookingAction.Continue(BookingStep.Coach))
        val confirmed = review.apply(BookingAction.Continue(BookingStep.Review))

        assertEquals(BookingStep.Confirmed, confirmed.step)
        assertEquals(confirmed, confirmed.apply(BookingAction.ReplaceBerth(1)))
        assertEquals(confirmed, confirmed.apply(BookingAction.Continue(BookingStep.Review)))
    }

    @Test
    fun `two selection actions keep both berths and an incomplete party cannot continue`() {
        val draft = ExpressDraft().apply(BookingAction.Continue(BookingStep.Train))
        val selected = draft.apply(BookingAction.ChooseBerth(501)).apply(BookingAction.ChooseBerth(503))

        assertEquals(listOf(501, 503), selected.seats)
        assertEquals(selected, selected.apply(BookingAction.Continue(BookingStep.Coach)))
    }

    @Test
    fun `restore removes unavailable and duplicate berths before reopening an incomplete itinerary`() {
        val saved = ExpressDraft(
            step = BookingStep.Review,
            coachNumber = 99,
            seats = listOf(501, 501, 502, 999, 503),
            replacing = 99,
        )
        val restored = saved.restored()

        assertEquals(BookingStep.Coach, restored.step)
        assertEquals(5, restored.coach.number)
        assertEquals(listOf(501, 503), restored.seats)
        assertNull(restored.replacing)
    }

    @Test
    fun `restore preserves a valid replacement draft and all passenger assignments`() {
        val saved = ExpressDraft().apply(BookingAction.SuggestBerths)
            .apply(BookingAction.Continue(BookingStep.Coach))
            .apply(BookingAction.ReplaceBerth(1))
            .apply(BookingAction.SelectCoach(4))

        assertEquals(saved, saved.restored())
    }

    @Test
    fun `group pricing considers the cheapest eligible lower berth in the cabin`() {
        val coach = Coach(
            number = 8,
            type = CoachClass.Classic,
            berths = listOf(
                Berth(8, 1, 1, lower = true, fare = 100, occupied = false),
                Berth(8, 2, 1, lower = false, fare = 30, occupied = false),
                Berth(8, 3, 1, lower = true, fare = 50, occupied = false),
            ),
        )

        assertEquals(listOf(2, 3), coach.group(2, 1)?.map(Berth::number))
    }
}
