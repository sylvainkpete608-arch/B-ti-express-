package com.example

import com.example.data.MON_NUMERO
import com.example.data.MON_NUMERO_DIGITS
import com.example.data.buildCallUri
import com.example.ui.components.WHATSAPP_DEFAULT_MESSAGE
import com.example.ui.components.WHATSAPP_PHONE_E164
import com.example.ui.components.buildWhatsAppUri
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WhatsAppButtonTest {

    @Test
    fun `buildWhatsAppUri targets MON_NUMERO with French order message`() {
        val uri = buildWhatsAppUri()
        assertEquals("https", uri.scheme)
        assertEquals("wa.me", uri.host)
        assertEquals("/$MON_NUMERO_DIGITS", uri.path)
        assertEquals(WHATSAPP_DEFAULT_MESSAGE, uri.getQueryParameter("text"))
        assertEquals(MON_NUMERO_DIGITS, WHATSAPP_PHONE_E164)
        assertEquals("+228 71 01 54 59", MON_NUMERO)
        assertEquals(
            "Bonjour, je veux commander des matériaux de construction à Lomé",
            WHATSAPP_DEFAULT_MESSAGE
        )
    }

    @Test
    fun `buildCallUri targets tel scheme with MON_NUMERO digits`() {
        val uri = buildCallUri()
        assertEquals("tel", uri.scheme)
        assertEquals("tel:+$MON_NUMERO_DIGITS", uri.toString())
    }
}
