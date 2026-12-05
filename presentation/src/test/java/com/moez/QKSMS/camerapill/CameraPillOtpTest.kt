package dev.octoshrimpy.quik.camerapill

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CameraPillOtpTest {

    @Test
    fun extractCode_requiresKeywordAndDigits() {
        assertEquals("582914", CameraPillOtp.extractCode("Votre code de vérification : 582914"))
        assertNull(CameraPillOtp.extractCode("Rendez-vous demain à 15h"))
        assertNull(CameraPillOtp.extractCode("Commande 582914 sans mot-clé"))
    }

    @Test
    fun initials_andFirstName() {
        assertEquals("ML", CameraPillOtp.initials("Marie Loiseau"))
        assertEquals("Marie", CameraPillOtp.firstName("Marie Loiseau"))
    }
}