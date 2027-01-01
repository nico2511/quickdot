package dev.octoshrimpy.quik.common.util

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = RobolectricQKApplication::class, qualifiers = "fr-rFR")
class DateFormatterLastBackupTest {

    @Test
    fun lastBackupTimestampIncludesYearAndTime() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val formatter = DateFormatter(context)
        val time = Calendar.getInstance(Locale.FRANCE).apply {
            set(2027, Calendar.JANUARY, 1, 10, 45, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val formatted = formatter.getLastBackupTimestamp(time)
        assertTrue(formatted.contains("2027"))
        assertTrue(formatted.contains("10") || formatted.contains("22")) // 10:45 or 22:45 locale
    }
}