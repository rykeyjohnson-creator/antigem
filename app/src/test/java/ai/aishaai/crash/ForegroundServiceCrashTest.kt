package ai.aishaai.crash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ForegroundServiceCrashTest {
    private val message = "Context.startForegroundService() did not then call Service.startForeground()"

    @Test fun componentComesBeforeLongExceptionName() {
        val error = "android.app.RemoteServiceException\$${ForegroundServiceCrash.EXCEPTION}: $message: " +
            "ServiceRecord{3dee7a u0 ai.antidev/ai.aishaai.app.TermuxService c:ai.antidev}"
        assertEquals("TermuxService\n${ForegroundServiceCrash.EXCEPTION}", ForegroundServiceCrash.summary(error))
    }

    @Test fun oldScreenReportsStillShowTheService() {
        val error = "android.app.RemoteServiceException\$<hidden>: $message: " +
            "ServiceRecord{3dee7a u10 ai.aishaai/androidx.work.impl.foreground.SystemForegroundService}"
        assertEquals("SystemForegroundService\n${ForegroundServiceCrash.EXCEPTION}", ForegroundServiceCrash.summary(error))
    }

    @Test fun reportsWithoutComponentsAndUnrelatedErrorsArePreserved() {
        assertEquals(message, ForegroundServiceCrash.summary(message))
        assertNull(ForegroundServiceCrash.summary("java.lang.IllegalStateException: service is unavailable"))
    }

    @Test fun scrubberKeepsTheExceptionNameAndStillRemovesOtherLongValues() {
        val error = "android.app.RemoteServiceException\$${ForegroundServiceCrash.EXCEPTION}: $message: " +
            "ServiceRecord{3dee7a u0 ai.aishaai/.app.TermuxService}"
        val report = "$error\nExtra: ${"a".repeat(40)}"
        assertEquals("$error\nExtra: <hidden>", CrashReportScrubber.scrub("ai.aishaai", report))
    }
}
