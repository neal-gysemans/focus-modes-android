package be.nealgysemans.focusmodes.di

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.util.TimeZone

class SystemZoneClockTest {

    @Test
    fun `SystemZoneClock tracks live timezone changes instead of freezing startup zone`() {
        val previous = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Europe/Brussels"))
            assertEquals(ZoneId.of("Europe/Brussels"), SystemZoneClock.zone)

            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
            assertEquals(ZoneId.of("America/New_York"), SystemZoneClock.zone)
        } finally {
            TimeZone.setDefault(previous)
        }
    }
}
