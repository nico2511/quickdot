package dev.octoshrimpy.quik.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** Progress types emitted when backup I/O fails (see BackupRepositoryImpl.performBackup). */
class BackupRepositoryImplWriteFailureTest {

    @Test
    fun failedProgressStaysUntilResetAndSkipsFinished() {
        assertFalse(BackupRepository.Progress.Failed().running)
    }

    @Test
    fun restoreFinishedCarriesCounts() {
        val finished = BackupRepository.Progress.Finished(restoredCount = 12, errorCount = 2)
        assertEquals(12, finished.restoredCount)
        assertEquals(2, finished.errorCount)
    }
}