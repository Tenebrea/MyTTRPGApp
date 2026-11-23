package com.example.myttrpgapp.data.image

import kotlinx.coroutines.test.runTest
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CharacterImageCodecTest {

    @Test
    fun `picked bytes become a jpeg data url that decodes back`() = runTest {
        val dataUrl = encodeCharacterImage(pngBytes(width = 64, height = 32))

        assertNotNull(dataUrl)
        assertTrue(dataUrl.startsWith("data:image/jpeg;base64,"))

        val decoded = decodeCharacterImage(dataUrl)
        assertNotNull(decoded)
        assertEquals(64, decoded.width)
        assertEquals(32, decoded.height)
    }

    @Test
    fun `large images are scaled down to the portrait limit`() = runTest {
        val dataUrl = encodeCharacterImage(pngBytes(width = 2000, height = 1000))

        val decoded = decodeCharacterImage(dataUrl)
        assertNotNull(decoded)
        assertEquals(1024, decoded.width)
        assertEquals(512, decoded.height)
    }

    @Test
    fun `decoding tolerates missing or malformed values`() {
        assertNull(decodeCharacterImage(null))
        assertNull(decodeCharacterImage(""))
        assertNull(decodeCharacterImage("not-a-data-url"))
        assertNull(decodeCharacterImage("data:image/jpeg;base64,not-base64!!"))
    }

    @Test
    fun `encoding rejects non-image bytes`() = runTest {
        assertNull(encodeCharacterImage(byteArrayOf(1, 2, 3, 4)))
    }

    private fun pngBytes(width: Int, height: Int): ByteArray {
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        image.createGraphics().apply {
            color = Color.RED
            fillRect(0, 0, width, height)
            dispose()
        }
        return ByteArrayOutputStream()
            .also { ImageIO.write(image, "png", it) }
            .toByteArray()
    }
}
