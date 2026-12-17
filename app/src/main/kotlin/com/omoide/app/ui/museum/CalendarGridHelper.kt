package com.omoide.app.ui.museum

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * Generates Sunday-first 7-column calendar cells for [yearMonth], padding leading and
 * trailing overflow slots with null to complete full 7-day rows (matching Omoide's layout).
 */
fun buildMonthGridDates(yearMonth: YearMonth): List<LocalDate?> {
  val firstDay = yearMonth.atDay(1)
  // DayOfWeek: MON=1 .. SAT=6, SUN=7 -> Sunday-first offset is value % 7
  val leadingNulls = firstDay.dayOfWeek.value % 7
  val daysInMonth = yearMonth.lengthOfMonth()
  val total = leadingNulls + daysInMonth
  val trailingNulls = (7 - (total % 7)) % 7

  return buildList(total + trailingNulls) {
    repeat(leadingNulls) { add(null) }
    for (day in 1..daysInMonth) {
      add(yearMonth.atDay(day))
    }
    repeat(trailingNulls) { add(null) }
  }
}

val WEEKDAY_LABELS_SUNDAY_FIRST: List<Pair<DayOfWeek, String>> = listOf(
  DayOfWeek.SUNDAY to "SUN",
  DayOfWeek.MONDAY to "MON",
  DayOfWeek.TUESDAY to "TUE",
  DayOfWeek.WEDNESDAY to "WED",
  DayOfWeek.THURSDAY to "THU",
  DayOfWeek.FRIDAY to "FRI",
  DayOfWeek.SATURDAY to "SAT",
)
