package com.bukojo

import com.bukojo.ui.PAGE_COUNT
import com.bukojo.ui.PAGE_TODAY
import com.bukojo.ui.migrateTarget
import com.bukojo.ui.pageToDate
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class PageDateTest {
    private val today = LocalDate.of(2026, 8, 9)

    @Test fun todayPageIsToday() = assertEquals(today, pageToDate(PAGE_TODAY, today))

    @Test fun adjacentPagesAreAdjacentDays() {
        assertEquals(today.minusDays(1), pageToDate(PAGE_TODAY - 1, today))
        assertEquals(today.plusDays(1), pageToDate(PAGE_TODAY + 1, today))
    }

    @Test fun rangeCoversTenYearsEachWay() {
        assertEquals(today.minusDays(PAGE_TODAY.toLong()), pageToDate(0, today))
        assertEquals(today.plusDays(PAGE_TODAY.toLong()), pageToDate(PAGE_COUNT - 1, today))
    }

    @Test fun migrateFromPastLandsOnToday() =
        assertEquals(today, migrateTarget(today.minusDays(6), today))

    @Test fun migrateFromTodayLandsOnTomorrow() =
        assertEquals(today.plusDays(1), migrateTarget(today, today))

    @Test fun migrateFromFutureLandsOnFollowingDay() =
        assertEquals(today.plusDays(4), migrateTarget(today.plusDays(3), today))
}
