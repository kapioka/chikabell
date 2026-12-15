package com.chikabell.app

import com.chikabell.app.domain.model.NotificationPeriod
import com.chikabell.app.importexport.LocationTransferCodec
import com.chikabell.app.importexport.LocationTransferRecord
import com.chikabell.app.importexport.TransferParseResult
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class NotificationPeriodTest {
    @Test fun `one day expires at the following midnight in saved timezone`() {
        val date = LocalDate.parse("2026-12-20")
        val window = NotificationPeriod(date, date, ZoneId.of("Asia/Tokyo"))
        assertEquals(Instant.parse("2026-12-19T15:00:00Z").toEpochMilli(), window.start)
        assertEquals(Instant.parse("2026-12-20T15:00:00Z").toEpochMilli(), window.endExclusive)
        assertEquals(window, NotificationPeriod.parse(window.encode()))
        assertFalse(window.start - 1 in window)
        assertTrue(window.start in window)
        assertTrue(window.endExclusive - 1 in window)
        assertFalse(window.endExclusive in window)
    }

    @Test fun `daylight saving date uses next midnight not a fixed 24 hours`() {
        val date = LocalDate.parse("2026-03-08")
        val window = NotificationPeriod(date, date, ZoneId.of("America/New_York"))
        assertEquals(23 * 3_600_000L, window.endExclusive - window.start)
    }

    @Test fun `invalid or reversed range does not parse`() {
        assertNull(NotificationPeriod.parse("2026-12-21|2026-12-20|Asia/Tokyo"))
        assertNull(NotificationPeriod.parse("2026-12-20|2026-12-20|invalid/zone"))
        assertNull(NotificationPeriod.parse(""))
    }

    @Test fun `portable JSON preserves period and old records stay permanent`() {
        val period = "2026-12-20|2026-12-21|Asia/Tokyo"
        val base = LocationTransferRecord(null, "催事", "", 35.0, 139.0, 300, 60, 30, true, null)
        val dated = LocationTransferCodec.encodeImportJson(listOf(base.copy(periodSpec = period)))
        assertTrue(dated.contains("\"schemaVersion\":3"))
        assertEquals(period, (LocationTransferCodec.parseJson(dated) as TransferParseResult.Success).records.single().periodSpec)
        val old = LocationTransferCodec.encodeImportJson(listOf(base))
        assertTrue(old.contains("\"schemaVersion\":2"))
        assertNull((LocationTransferCodec.parseJson(old) as TransferParseResult.Success).records.single().periodSpec)
    }
}
