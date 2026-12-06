package dev.octoshrimpy.quik.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class ThreadDayLabelFormatTest {

    @Test
    fun pastDay_singleLongLabelWithoutShortPrefix() {
        val ref = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 30, 12, 0)
        }
        val past = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 26, 10, 0)
        }
        val label = ThreadDayLabelFormat.format(
            dateMillis = past.timeInMillis,
            referenceMillis = ref.timeInMillis,
            todayLabel = "Aujourd'hui",
            yesterdayLabel = "Hier",
            locale = Locale.FRENCH,
        )
        assertFalse(label.contains("nov."))
        assertEquals("jeudi 26 novembre", label)
    }
}