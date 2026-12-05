package dev.octoshrimpy.quik.camerapill

import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.manager.ActiveConversationManager
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = android.app.Application::class, manifest = Config.NONE)
class CameraPillBridgeImplTest {

    private lateinit var bridge: CameraPillBridgeImpl
    private lateinit var active: ActiveConversationManager

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        active = mock(ActiveConversationManager::class.java)
        bridge = CameraPillBridgeImpl(context, active)
    }

    @Test
    fun whenHostInactive_notifyIncomingIsIgnored() {
        bridge.notifyIncomingMessage(1L, "Alice", "Salut")
        assertEquals(CameraPillController.Phase.REST, bridge.state.blockingFirst().phase)
    }

    @Test
    fun whenHostActive_routesOtpMessage() {
        bridge.setHostActive(true)
        bridge.notifyIncomingMessage(2L, "Service", "Votre code de vérification : 582914")
        assertEquals(CameraPillController.Phase.OTP, bridge.state.blockingFirst().phase)
        assertEquals("582914", bridge.state.blockingFirst().otpCode)
    }

    @Test
    fun skipsActiveConversationThread() {
        bridge.setHostActive(true)
        `when`(active.getActiveConversation()).thenReturn(3L)
        bridge.notifyIncomingMessage(3L, "Bob", "Hello")
        assertEquals(CameraPillController.Phase.REST, bridge.state.blockingFirst().phase)
    }

    @Test
    fun sendLifecycle_whenActive() {
        bridge.setHostActive(true)
        bridge.notifySendStarted()
        assertEquals(CameraPillController.Phase.SENDING, bridge.state.blockingFirst().phase)
        bridge.notifySendFinished(success = true)
        assertEquals(CameraPillController.Phase.SENT, bridge.state.blockingFirst().phase)
    }
}