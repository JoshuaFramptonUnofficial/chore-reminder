package com.chorereminder.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Quick snooze choices offered by the delay picker; a picked date carries its own value. */
sealed interface DelayOption {
    data object OneHour : DelayOption
    data object ThreeHours : DelayOption
    data object Tomorrow : DelayOption
    data class PickedDate(val date: LocalDate, val time: LocalTime = DELAY_REMINDER_TIME) : DelayOption
}

/** Delivery time used for day-granularity delays, matching the normal reminder slot. */
val DELAY_REMINDER_TIME: LocalTime = LocalTime.of(9, 0)

/**
 * Resolves a delay choice to the instant the chore should next alert at.
 *
 * [dueDate] anchors the relative options (1 hour / 3 hours / tomorrow) so a chore
 * that isn't due yet never gets snoozed to a moment *before* it's actually due --
 * that anchor is whichever is later, now or the chore's own due time.
 */
fun DelayOption.resolve(now: Instant, dueDate: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Instant {
    val dueInstant = dueDate.atTime(DELAY_REMINDER_TIME).atZone(zone).toInstant()
    val reference = maxOf(now, dueInstant)
    return when (this) {
        DelayOption.OneHour -> reference.plusSeconds(3600)
        DelayOption.ThreeHours -> reference.plusSeconds(3 * 3600)
        DelayOption.Tomorrow ->
            maxOf(now.atZone(zone).toLocalDate(), dueDate).plusDays(1).atTime(DELAY_REMINDER_TIME).atZone(zone).toInstant()
        is DelayOption.PickedDate -> date.atTime(time).atZone(zone).toInstant()
    }
}
