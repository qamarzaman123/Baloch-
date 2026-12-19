package com.example

import com.example.engine.AutomationCoordinator
import com.example.engine.ContactResolver
import com.example.engine.VoiceCommandParser
import com.example.model.PendingAutomation
import com.example.model.VoiceCommand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class VoiceCommandParserTest {

    @Before
    fun setUp() {
        AutomationCoordinator.clearPendingAutomation()
    }

    @Test
    fun `detects wake words in roman urdu urdu and english`() {
        assertTrue(VoiceCommandParser.containsWakeWord("Hello Boss"))
        assertTrue(VoiceCommandParser.containsWakeWord("hey boss"))
        assertTrue(VoiceCommandParser.containsWakeWord("salam boss"))
        assertTrue(VoiceCommandParser.containsWakeWord("ہیلو باس"))
        assertFalse(VoiceCommandParser.containsWakeWord("aaj mausam acha hai"))
    }

    @Test
    fun `parses standalone wake word and inline wake command`() {
        assertEquals(VoiceCommand.WakeWord, VoiceCommandParser.parse("Hello Boss"))

        val inline = VoiceCommandParser.parse("Hello Boss WhatsApp kholo")
        assertTrue(inline is VoiceCommand.OpenApp)
        assertEquals("WhatsApp", (inline as VoiceCommand.OpenApp).appName)
    }

    @Test
    fun `parses app launch commands in roman urdu urdu and english`() {
        val wa = VoiceCommandParser.parse("WhatsApp kholo")
        assertTrue(wa is VoiceCommand.OpenApp)
        assertEquals("WhatsApp", (wa as VoiceCommand.OpenApp).appName)

        val tiktok = VoiceCommandParser.parse("TikTok kholo")
        assertTrue(tiktok is VoiceCommand.OpenApp)
        assertEquals("TikTok", (tiktok as VoiceCommand.OpenApp).appName)

        val fb = VoiceCommandParser.parse("Facebook kholo")
        assertTrue(fb is VoiceCommand.OpenApp)
        assertEquals("Facebook", (fb as VoiceCommand.OpenApp).appName)

        val yt = VoiceCommandParser.parse("YouTube kholo")
        assertTrue(yt is VoiceCommand.OpenApp)
        assertEquals("YouTube", (yt as VoiceCommand.OpenApp).appName)

        val insta = VoiceCommandParser.parse("open Instagram")
        assertTrue(insta is VoiceCommand.OpenApp)
        assertEquals("Instagram", (insta as VoiceCommand.OpenApp).appName)

        val urduWa = VoiceCommandParser.parse("واٹس ایپ کھولو")
        assertTrue(urduWa is VoiceCommand.OpenApp)
        assertEquals("WhatsApp", (urduWa as VoiceCommand.OpenApp).appName)
    }

    @Test
    fun `parses whatsapp auto message in roman urdu urdu and english`() {
        val cmd1 = VoiceCommandParser.parse("Rehan ko WhatsApp par message karo, aaj me nahi aaunga")
        assertTrue("Expected WhatsAppMessage but got $cmd1", cmd1 is VoiceCommand.WhatsAppMessage)
        cmd1 as VoiceCommand.WhatsAppMessage
        assertEquals("Rehan", cmd1.contactName)
        assertEquals("aaj me nahi aaunga", cmd1.message)

        val cmd2 = VoiceCommandParser.parse("Rehan ko WhatsApp pe message bhejo ke main late hun")
        assertTrue("Expected WhatsAppMessage but got $cmd2", cmd2 is VoiceCommand.WhatsAppMessage)
        cmd2 as VoiceCommand.WhatsAppMessage
        assertEquals("Rehan", cmd2.contactName)
        assertEquals("main late hun", cmd2.message)

        val cmd3 = VoiceCommandParser.parse("send whatsapp message to Ali saying I reached home")
        assertTrue("Expected WhatsAppMessage but got $cmd3", cmd3 is VoiceCommand.WhatsAppMessage)
        cmd3 as VoiceCommand.WhatsAppMessage
        assertEquals("Ali", cmd3.contactName)
        assertEquals("I reached home", cmd3.message)

        val cmd4 = VoiceCommandParser.parse("ریحان کو واٹس ایپ پر میسج کرو آج میں نہیں آؤں گا")
        assertTrue("Expected WhatsAppMessage but got $cmd4", cmd4 is VoiceCommand.WhatsAppMessage)
        cmd4 as VoiceCommand.WhatsAppMessage
        assertEquals("ریحان", cmd4.contactName)
        assertEquals("آج میں نہیں آؤں گا", cmd4.message)
    }

    @Test
    fun `parses phone calls in roman urdu urdu and english`() {
        val c1 = VoiceCommandParser.parse("Rehan ko Call karo")
        assertTrue(c1 is VoiceCommand.PhoneCall)
        assertEquals("Rehan", (c1 as VoiceCommand.PhoneCall).contactName)

        val c2 = VoiceCommandParser.parse("Ammi ko phone lagao")
        assertTrue(c2 is VoiceCommand.PhoneCall)
        assertEquals("Ammi", (c2 as VoiceCommand.PhoneCall).contactName)

        val c3 = VoiceCommandParser.parse("call Bilal")
        assertTrue(c3 is VoiceCommand.PhoneCall)
        assertEquals("Bilal", (c3 as VoiceCommand.PhoneCall).contactName)

        val c4 = VoiceCommandParser.parse("ریحان کو کال کرو")
        assertTrue(c4 is VoiceCommand.PhoneCall)
        assertEquals("ریحان", (c4 as VoiceCommand.PhoneCall).contactName)
    }

    @Test
    fun `parses whatsapp voice and video calls`() {
        val c1 = VoiceCommandParser.parse("Ammi ko WhatsApp Call karo")
        assertTrue("Expected WhatsAppCall but got $c1", c1 is VoiceCommand.WhatsAppCall)
        c1 as VoiceCommand.WhatsAppCall
        assertEquals("Ammi", c1.contactName)
        assertFalse(c1.isVideo)

        val c2 = VoiceCommandParser.parse("Ammi ko WhatsApp video call karo")
        assertTrue(c2 is VoiceCommand.WhatsAppCall)
        c2 as VoiceCommand.WhatsAppCall
        assertEquals("Ammi", c2.contactName)
        assertTrue(c2.isVideo)

        val c3 = VoiceCommandParser.parse("call Rehan on whatsapp")
        assertTrue(c3 is VoiceCommand.WhatsAppCall)
        c3 as VoiceCommand.WhatsAppCall
        assertEquals("Rehan", c3.contactName)
        assertFalse(c3.isVideo)

        val c4 = VoiceCommandParser.parse("امی کو واٹس ایپ کال کرو")
        assertTrue(c4 is VoiceCommand.WhatsAppCall)
        c4 as VoiceCommand.WhatsAppCall
        assertEquals("امی", c4.contactName)
        assertFalse(c4.isVideo)
    }

    @Test
    fun `normalizes phone numbers for whatsapp deep links`() {
        assertEquals("923001234567", ContactResolver.normalizeForWhatsApp("0300-1234567"))
        assertEquals("923001234567", ContactResolver.normalizeForWhatsApp("+92 300 1234567"))
        assertEquals("923001234567", ContactResolver.normalizeForWhatsApp("00923001234567"))
        assertEquals("923001234567", ContactResolver.normalizeForWhatsApp("3001234567"))
    }

    @Test
    fun `automation coordinator consumes once and expires stale actions`() {
        AutomationCoordinator.queueWhatsAppSend("Rehan", "Hello", timeoutMs = 5_000L)
        val pending = AutomationCoordinator.consumePendingAutomation()
        assertNotNull(pending)
        assertTrue(pending is PendingAutomation.SendWhatsAppMessage)
        assertNull(AutomationCoordinator.consumePendingAutomation())

        AutomationCoordinator.queueWhatsAppCall("Ammi", isVideo = false, timeoutMs = -100L)
        assertNull(AutomationCoordinator.activePendingAutomation())
    }
}
