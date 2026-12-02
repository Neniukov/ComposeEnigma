package com.neniukov.composeenigma.ui.express

internal enum class CoachClass { Comfort, Classic, Private }
internal enum class BookingStep { Train, Coach, Review, Confirmed }

internal sealed interface BookingAction {
    data class SelectCoach(val number: Int) : BookingAction
    data class ChangePartySize(val delta: Int) : BookingAction
    data object ToggleLowerPreference : BookingAction
    data object SuggestBerths : BookingAction
    data class ChooseBerth(val id: Int) : BookingAction
    data class ReplaceBerth(val travelerIndex: Int) : BookingAction
    data class Continue(val from: BookingStep) : BookingAction
    data object Back : BookingAction
}

internal data class Berth(
    val coach: Int,
    val number: Int,
    val cabin: Int,
    val lower: Boolean,
    val fare: Int,
    val occupied: Boolean,
) {
    val id: Int get() = coach * 100 + number
}

internal data class Coach(val number: Int, val type: CoachClass, val berths: List<Berth>) {
    val cabins = berths.groupBy(Berth::cabin).values.toList()

    fun group(count: Int, lowerMinimum: Int): List<Berth>? {
        if (count < 1 || lowerMinimum !in 0..count) return null
        return cabins
            .mapNotNull { cabin ->
                val available = cabin.filterNot(Berth::occupied).sortedBy(Berth::fare)
                val lower = available.filter(Berth::lower).take(lowerMinimum)
                if (lower.size < lowerMinimum || available.size < count) {
                    null
                } else {
                    val remaining = available.filterNot { it in lower }
                    (lower + remaining.take(count - lowerMinimum)).sortedBy(Berth::number)
                }
            }
            .minByOrNull { group -> group.sumOf(Berth::fare) }
    }
}

internal val expressCoaches = listOf(
    makeCoach(4, CoachClass.Comfort, 92, setOf(2, 4, 7)),
    makeCoach(5, CoachClass.Classic, 68, setOf(2, 5, 7, 9, 12)),
    makeCoach(6, CoachClass.Private, 124, setOf(2, 6)),
)

private fun makeCoach(number: Int, type: CoachClass, fare: Int, occupied: Set<Int>): Coach {
    val cabinCapacity = if (type == CoachClass.Private) 2 else 4
    val berths = List(cabinCapacity * 3) { index ->
        val lower = type == CoachClass.Private || index % 2 == 0
        Berth(number, index + 1, index / cabinCapacity + 1, lower, fare + if (lower) 8 else 0, index + 1 in occupied)
    }
    return Coach(number, type, berths)
}

private val berthsById = expressCoaches.flatMap(Coach::berths).associateBy(Berth::id)
internal val expressPartySizes = 1..4

internal data class ExpressDraft(
    val step: BookingStep = BookingStep.Train,
    val coachNumber: Int = 5,
    val travelers: Int = 3,
    val preferLower: Boolean = true,
    val seats: List<Int> = emptyList(),
    val replacing: Int? = null,
) {
    val coach: Coach get() = expressCoaches.first { it.number == coachNumber }
    val lowerMinimum: Int get() = if (preferLower) minOf(travelers, 2) else 0
    val assignments: List<Berth> get() = seats.mapNotNull(berthsById::get)
    val canReview: Boolean get() = replacing == null && seats.size == travelers

    fun apply(action: BookingAction): ExpressDraft = when (action) {
        is BookingAction.SelectCoach -> selectCoach(action.number)
        is BookingAction.ChangePartySize -> changePartySize(action.delta)
        BookingAction.ToggleLowerPreference -> if (step == BookingStep.Train) copy(preferLower = !preferLower) else this
        BookingAction.SuggestBerths -> if (step == BookingStep.Train) suggest() else this
        is BookingAction.ChooseBerth -> choose(action.id)
        is BookingAction.ReplaceBerth -> replaceBerth(action.travelerIndex)
        is BookingAction.Continue -> continueFrom(action.from)
        BookingAction.Back -> goBack()
    }

    private fun selectCoach(number: Int): ExpressDraft =
        if ((step == BookingStep.Train || step == BookingStep.Coach) && expressCoaches.any { it.number == number }) {
            copy(coachNumber = number)
        } else {
            this
        }

    private fun changePartySize(delta: Int): ExpressDraft {
        if (step != BookingStep.Train) return this
        val count = (travelers + delta).coerceIn(expressPartySizes)
        return copy(travelers = count, seats = seats.take(count))
    }

    private fun replaceBerth(index: Int): ExpressDraft {
        if (step != BookingStep.Review) return this
        val berth = seats.getOrNull(index)?.let(berthsById::get) ?: return this
        return copy(step = BookingStep.Coach, coachNumber = berth.coach, replacing = index)
    }

    private fun continueFrom(source: BookingStep): ExpressDraft {
        if (source != step) return this
        return when (step) {
            BookingStep.Train -> copy(step = BookingStep.Coach)
            BookingStep.Coach -> if (canReview) copy(step = BookingStep.Review) else this
            BookingStep.Review -> if (canReview) copy(step = BookingStep.Confirmed) else this
            BookingStep.Confirmed -> ExpressDraft()
        }
    }

    private fun goBack(): ExpressDraft = when (step) {
        BookingStep.Train -> this
        BookingStep.Coach -> if (replacing != null) copy(step = BookingStep.Review, replacing = null)
            else copy(step = BookingStep.Train)
        BookingStep.Review -> copy(step = BookingStep.Coach)
        BookingStep.Confirmed -> ExpressDraft()
    }

    private fun suggest(): ExpressDraft {
        val group = expressCoaches.mapNotNull { it.group(travelers, lowerMinimum) }
            .minByOrNull { it.sumOf(Berth::fare) } ?: return this
        return copy(step = BookingStep.Coach, coachNumber = group.first().coach, seats = group.map(Berth::id))
    }

    fun canChoose(berth: Berth): Boolean {
        if (step != BookingStep.Coach || berth.occupied || berth.coach != coachNumber) return false
        val replacement = replacing
        return if (replacement == null) {
            berth.id in seats || seats.size < travelers
        } else {
            replacement in seats.indices && (berth.id !in seats || seats[replacement] == berth.id)
        }
    }

    private fun choose(id: Int): ExpressDraft {
        val berth = berthsById[id] ?: return this
        if (!canChoose(berth)) return this
        return if (replacing != null) {
            copy(
                step = BookingStep.Review,
                seats = seats.toMutableList().also { it[replacing] = id },
                replacing = null,
            )
        } else {
            copy(seats = if (id in seats) seats - id else seats + id)
        }
    }

    /** Revalidates the saved selection against the current inventory before drawing or editing it. */
    fun restored(): ExpressDraft {
        val party = travelers.coerceIn(expressPartySizes)
        val available = seats.distinct().filter { berthsById[it]?.occupied == false }.take(party)
        val validStep = if (step >= BookingStep.Review && available.size != party) BookingStep.Coach else step
        val validReplacement = replacing?.takeIf {
            validStep == BookingStep.Coach && available.size == party && available == seats && it in available.indices
        }
        return copy(
            step = validStep,
            coachNumber = coachNumber.takeIf { number -> expressCoaches.any { it.number == number } } ?: ExpressDraft().coachNumber,
            travelers = party,
            seats = available,
            replacing = validReplacement,
        )
    }
}
