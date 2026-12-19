package dev.octoshrimpy.quik.feature.conversationinfo

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ConversationInfoDesignLayoutTest {

    @Test
    fun sectionHeadersUseSurfaceCardsAndDoto() {
        val layout = File("src/main/res/layout")
        val settings = layout.resolve("conversation_info_settings.xml").readText()
        val section = layout.resolve("conversation_info_section.xml").readText()
        val recipient = layout.resolve("conversation_recipient_list_item.xml").readText()
        assertTrue(settings.contains("conversation_info_surface_card"))
        assertTrue(settings.contains("textAllCaps=\"false\""))
        assertTrue(section.contains("textAllCaps=\"false\""))
        assertTrue(recipient.contains("conversation_info_surface_card"))
    }

    @Test
    fun controllerListHasSymmetricPaddingWithoutSprocketRail() {
        val controller = File("src/main/res/layout/conversation_info_controller.xml").readText()
        assertFalse("sprocket_rail still in controller", controller.contains("sprocket_rail"))
        assertTrue(controller.contains("android:paddingStart=\"12dp\""))
        assertTrue(controller.contains("android:paddingEnd=\"12dp\""))
    }
}