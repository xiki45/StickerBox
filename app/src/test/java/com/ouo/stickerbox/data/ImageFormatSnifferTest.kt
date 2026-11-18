package com.ouo.stickerbox.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ImageFormatSnifferTest {

    private fun bytes(vararg values: Int): ByteArray = ByteArray(values.size) { values[it].toByte() }

    @Test
    fun `detects jpeg`() {
        val format = ImageFormatSniffer.sniff(bytes(0xFF, 0xD8, 0xFF, 0xE0, 0, 0, 0, 0), 100)
        assertEquals("image/jpeg", format?.mimeType)
        assertEquals("jpg", format?.extension)
    }

    @Test
    fun `detects png`() {
        val format = ImageFormatSniffer.sniff(
            bytes(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0),
            100,
        )
        assertEquals("image/png", format?.mimeType)
        assertEquals("png", format?.extension)
    }

    @Test
    fun `detects gif87a and gif89a`() {
        assertEquals("image/gif", ImageFormatSniffer.sniff("GIF87a".toByteArray(Charsets.US_ASCII), 100)?.mimeType)
        assertEquals("image/gif", ImageFormatSniffer.sniff("GIF89a".toByteArray(Charsets.US_ASCII), 100)?.mimeType)
    }

    @Test
    fun `rejects unknown and short input`() {
        assertNull(ImageFormatSniffer.sniff("hello world!".toByteArray(), 100))
        assertNull(ImageFormatSniffer.sniff(bytes(0xFF, 0xD8, 0xFF), 9))
        assertNull(ImageFormatSniffer.sniff(ByteArray(0), 100))
    }
}
