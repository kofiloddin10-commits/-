package com.example

import com.example.model.BangladeshLocations
import com.example.model.DefaultMenuCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun bangladeshi_mobile_validation_works() {
        assertTrue(BangladeshLocations.isValidBangladeshiMobile("01711223344"))
        assertTrue(BangladeshLocations.isValidBangladeshiMobile("+8801812345678"))
        assertFalse(BangladeshLocations.isValidBangladeshiMobile("12345"))
        assertEquals("01711223344", BangladeshLocations.normalizeBangladeshiMobile("+8801711223344"))
    }

    @Test
    fun default_menu_contains_core_signature_dishes() {
        val names = DefaultMenuCatalog.signatureItems.map { it.nameBn }
        assertTrue(names.any { it.contains("মালাই চা") })
        assertTrue(names.any { it.contains("দুধ চা") })
        assertTrue(names.any { it.contains("মালাই রুটি") })
    }

    @Test
    fun admin_defaults_and_password_hash_are_valid() {
        assertEquals("01726054249", BangladeshLocations.ADMIN_VIRTUAL_BD_NUMBER)
        assertEquals("123456", BangladeshLocations.DEFAULT_ADMIN_PASSWORD)
        val hash = BangladeshLocations.hashAdminPassword("123456")
        assertEquals(64, hash.length)
        assertEquals(hash, BangladeshLocations.hashAdminPassword("123456"))
    }
}
