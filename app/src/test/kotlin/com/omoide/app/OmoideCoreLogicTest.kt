package com.omoide.app

import com.omoide.app.core.media.downsampleAmplitudes
import com.omoide.app.core.media.formatDurationMinLabel
import com.omoide.app.data.local.decodeAmplitudes
import com.omoide.app.data.local.encodeAmplitudes
import com.omoide.app.data.media.epochMillisToLocalDate
import com.omoide.app.data.media.resolveTimestampMillis
import com.omoide.app.data.repository.buildFtsPrefixQuery
import com.omoide.app.ui.components.stampTiltForDate
import com.omoide.app.ui.museum.buildMonthGridDates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class OmoideCoreLogicTest {

  @Test
  fun buildMonthGridDates_september2026_startsTuesdayWithTwoLeadingSlots() {
    val grid = buildMonthGridDates(YearMonth.of(2026, 9))
    assertEquals(35, grid.size)
    assertNull(grid[0]) // Sun
    assertNull(grid[1]) // Mon
    assertEquals(LocalDate.of(2026, 9, 1), grid[2]) // Tue
    assertEquals(DayOfWeek.TUESDAY, grid[2]?.dayOfWeek)
    assertEquals(LocalDate.of(2026, 9, 30), grid[31]) // Wed
    assertNull(grid[32])
    assertNull(grid[33])
    assertNull(grid[34])
  }

  @Test
  fun buildMonthGridDates_february2026_handlesExact4Rows() {
    // Feb 1, 2026 is a Sunday, 28 days -> exact 28 cells (4 rows)
    val grid = buildMonthGridDates(YearMonth.of(2026, 2))
    assertEquals(28, grid.size)
    assertEquals(LocalDate.of(2026, 2, 1), grid.first())
    assertEquals(LocalDate.of(2026, 2, 28), grid.last())
  }

  @Test
  fun resolveTimestampMillis_prefersDateTakenOverAddedAndModified() {
    assertEquals(5_000L, resolveTimestampMillis(5_000L, 10L, 20L, 999L))
    assertEquals(10_000L, resolveTimestampMillis(0L, 10L, 20L, 999L))
    assertEquals(20_000L, resolveTimestampMillis(0L, 0L, 20L, 999L))
    assertEquals(999L, resolveTimestampMillis(0L, 0L, 0L, 999L))
  }

  @Test
  fun epochMillisToLocalDate_bucketsUtcCorrectly() {
    val date = epochMillisToLocalDate(1_790_380_800_000L, ZoneOffset.UTC) // 2026-09-26T00:00:00Z
    assertEquals(LocalDate.of(2026, 9, 26), date)
  }

  @Test
  fun buildFtsPrefixQuery_sanitizesSpecialCharsAndAddsPrefixWildcards() {
    assertEquals("", buildFtsPrefixQuery("   ***  "))
    assertEquals("lagos* rainy*", buildFtsPrefixQuery("Lagos, rainy!"))
    assertEquals("see* you* again*", buildFtsPrefixQuery("see you again"))
  }

  @Test
  fun downsampleAmplitudes_normalizesToRequestedBarCount() {
    val input = List(100) { i -> (i % 10) / 10f }
    val out = downsampleAmplitudes(input, targetBars = 28)
    assertEquals(28, out.size)
    assertTrue(out.all { it in 0.15f..1f })
  }

  @Test
  fun amplitudesRoundTripSerialization_preservesValues() {
    val src = listOf(0.2f, 0.75f, 0.9f, 0.35f)
    val decoded = decodeAmplitudes(encodeAmplitudes(src))
    assertEquals(src, decoded)
  }

  @Test
  fun stampTiltForDate_isDeterministicAndBounded() {
    val d = LocalDate.of(2026, 9, 14)
    val t1 = stampTiltForDate(d)
    val t2 = stampTiltForDate(d)
    assertEquals(t1, t2, 0.0001f)
    assertTrue(t1 in -6f..6f)
  }

  @Test
  fun formatDurationMinLabel_formatsMinutesAndSeconds() {
    assertEquals("2:34 MIN", formatDurationMinLabel(154_000L))
    assertEquals("0:05 MIN", formatDurationMinLabel(5_000L))
  }
}
