package com.nirva.app.help

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyTest {

    @Test fun `tree text hides long numbers even when split`() {
        assertEquals("OTP #", Privacy.maskTree("OTP 482913", true))
        assertEquals("Code: #", Privacy.maskTree("Code: 48 29 13", true))
        assertEquals("Card #", Privacy.maskTree("Card 4111 1111 1111 1111", true))
        assertEquals("Call #", Privacy.maskTree("Call +91 98765-43210", true))
        assertEquals("Aadhaar #", Privacy.maskTree("Aadhaar 1234 5678 9012", true))
    }

    @Test fun `tree text keeps short numbers and ordinary labels`() {
        assertEquals("Wi-Fi", Privacy.maskTree("Wi-Fi", true))
        assertEquals("Android 15", Privacy.maskTree("Android 15", true))
        assertEquals("10:30", Privacy.maskTree("10:30", true))
    }

    @Test fun `tree text hides email and UPI ids`() {
        assertEquals("Pay <id>", Privacy.maskTree("Pay ramesh@okhdfc", true))
        assertEquals("<id>", Privacy.maskTree("asha.k+1@gmail.com", true))
    }

    @Test fun `long non-button text becomes message, buttons are cut to 60`() {
        val long = "Beta kal shaam ko ghar aa jaana, mummy ne kheer banayi hai aur papa bhi"
        assertEquals("<message>", Privacy.maskTree(long, false))
        assertEquals(60, Privacy.maskTree(long, true)!!.length)
    }

    @Test fun `text recognition blacks out every number`() {
        assertEquals("Total ₹#", Privacy.maskOcr("Total ₹1,250.00"))
        assertEquals("Room # Floor #", Privacy.maskOcr("Room 7 Floor 2"))
        assertEquals("OTP #", Privacy.maskOcr("OTP 4 8 2 9"))
        assertEquals("Date #", Privacy.maskOcr("Date 28/11/2026"))
        assertEquals("Settings", Privacy.maskOcr("  Settings \n"))
    }

    @Test fun `secret labels are caught`() {
        for (s in listOf("Enter OTP", "One-time password", "CVV", "Enter UPI PIN", "MPIN", "Card number", "ओटीपी डालें")) {
            assertTrue(s, Privacy.asksForSecret(s))
        }
        for (s in listOf("Notifications", "Pin app", "Screen lock", "Options", "Topper")) {
            assertFalse(s, Privacy.asksForSecret(s))
        }
    }

    @Test fun `money and remote-control buttons are dangerous`() {
        for (s in listOf("Pay", "Pay now", "Send money", "Transfer", "₹500 bhejiye", "Install unknown apps", "Allow from this source", "Start screen sharing", "भुगतान करें")) {
            assertTrue(s, Privacy.isDangerous(s))
        }
        for (s in listOf("Notifications", "YouTube", "Display & touch", "Send", "Payload", "Allow")) {
            assertFalse(s, Privacy.isDangerous(s))
        }
    }
}
