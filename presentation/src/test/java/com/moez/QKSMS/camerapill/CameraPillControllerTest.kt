package dev.octoshrimpy.quik.camerapill

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraPillControllerTest {

    private var clock = 0L

    private fun controller() = CameraPillController(
        now = { clock },
        reduceMotion = { true },
    )

    @Test
    fun incomingMessage_holdsThenReturnsToRest() {
        val c = controller()
        c.dispatch(
            CameraPillEvent.IncomingMessage(
                threadId = 1L,
                initials = "ML",
                firstName = "Marie",
                snippet = "Salut",
            ),
        )
        assertEquals(CameraPillController.Phase.INCOMING_HOLD, c.currentModel().phase)
        clock += CameraPillController.INCOMING_HOLD_MS + 1
        c.tick()
        assertEquals(CameraPillController.Phase.REST, c.currentModel().phase)
    }

    @Test
    fun otpCopied_movesToCopiedPhase() {
        val c = controller()
        c.dispatch(CameraPillEvent.IncomingOtp(2L, "582914", "Votre code 582914"))
        assertEquals(CameraPillController.Phase.OTP, c.currentModel().phase)
        c.dispatch(CameraPillEvent.OtpCopied)
        assertEquals(CameraPillController.Phase.OTP_COPIED, c.currentModel().phase)
    }

    @Test
    fun sendFailure_showsFailedThenRest() {
        val c = controller()
        c.dispatch(CameraPillEvent.SendStarted)
        c.dispatch(CameraPillEvent.SendFailed)
        assertEquals(CameraPillController.Phase.SEND_FAILED, c.currentModel().phase)
        clock += CameraPillController.SEND_FAILED_HOLD_MS + 1
        c.tick()
        assertEquals(CameraPillController.Phase.REST, c.currentModel().phase)
    }

    @Test
    fun sendFlow_progressThenSent() {
        val c = controller()
        c.dispatch(CameraPillEvent.SendStarted)
        assertEquals(CameraPillController.Phase.SENDING, c.currentModel().phase)
        c.dispatch(CameraPillEvent.SendSucceeded)
        assertEquals(CameraPillController.Phase.SENT, c.currentModel().phase)
        clock += CameraPillController.SENT_HOLD_MS + 1
        c.tick()
        assertEquals(CameraPillController.Phase.REST, c.currentModel().phase)
    }

    @Test
    fun queue_drainsAfterRest() {
        val c = controller()
        c.dispatch(CameraPillEvent.SendStarted)
        c.dispatch(
            CameraPillEvent.IncomingMessage(3L, "AB", "Alice", "Ping"),
        )
        c.dispatch(CameraPillEvent.SendSucceeded)
        clock += CameraPillController.SENT_HOLD_MS + 1
        c.tick()
        assertEquals(CameraPillController.Phase.INCOMING_HOLD, c.currentModel().phase)
        assertTrue(c.currentModel().firstName == "Alice")
    }
}