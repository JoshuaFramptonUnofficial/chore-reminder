package com.chorereminder.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class DelayTest {
    private val zone = ZoneId.of("Europe/London")
    private val now = Instant.parse("2026-11-13T14:00:00Z")
    private val today = LocalDate.parse("2026-11-13")

    @Test fun oneHour_addsExactlyOneHour_whenAlreadyDue() {
        assertEquals(now.plusSeconds(3600), DelayOption.OneHour.resolve(now, today, zone))
    }

    @Test fun threeHours_addsExactlyThreeHours_whenAlreadyDue() {
        assertEquals(now.plusSeconds(3 * 3600), DelayOption.ThreeHours.resolve(now, today, zone))
    }

    @Test fun tomorrow_landsOnTheNextDayAtTheUsualReminderTime_whenAlreadyDue() {
        val resolved = DelayOption.Tomorrow.resolve(now, today, zone)
        assertEquals(LocalDate.parse("2026-11-14").atTime(9, 0).atZone(zone).toInstant(), resolved)
    }

    @Test fun pickedDate_landsOnThatDateAtTheUsualReminderTime() {
        val picked = DelayOption.PickedDate(LocalDate.parse("2026-12-01"))
        assertEquals(LocalDate.parse("2026-12-01").atTime(9, 0).atZone(zone).toInstant(), picked.resolve(now, today, zone))
    }

    @Test fun pickedDate_honoursACustomTime() {
        val picked = DelayOption.PickedDate(LocalDate.parse("2026-12-01"), LocalTime.of(14, 30))
        assertEquals(LocalDate.parse("2026-12-01").atTime(14, 30).atZone(zone).toInstant(), picked.resolve(now, today, zone))
    }

    @Test fun oneHour_anchorsOnTheFutureDueTime_notOnNow() {
        val dueDate = LocalDate.parse("2026-11-20")
        val resolved = DelayOption.OneHour.resolve(now, dueDate, zone)
        val expected = dueDate.atTime(9, 0).atZone(zone).toInstant().plusSeconds(3600)
        assertEquals(expected, resolved)
        assertEquals(true, resolved.isAfter(dueDate.atTime(9, 0).atZone(zone).toInstant()))
    }

    @Test fun threeHours_anchorsOnTheFutureDueTime_notOnNow() {
        val dueDate = LocalDate.parse("2026-11-20")
        val resolved = DelayOption.ThreeHours.resolve(now, dueDate, zone)
        val expected = dueDate.atTime(9, 0).atZone(zone).toInstant().plusSeconds(3 * 3600)
        assertEquals(expected, resolved)
    }

    @Test fun tomorrow_landsAfterAFutureDueDate_notAfterToday() {
        val dueDate = LocalDate.parse("2026-11-20")
        val resolved = DelayOption.Tomorrow.resolve(now, dueDate, zone)
        assertEquals(dueDate.plusDays(1).atTime(9, 0).atZone(zone).toInstant(), resolved)
    }
}
