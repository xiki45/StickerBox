package com.ouo.stickerbox.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManifestParserTest {

    private fun manifest(body: String): String =
        """{"format":"stickerbox-backup","version":1,$body}"""

    @Test
    fun `parses categories tags and stickers`() {
        val parsed = BackupManifestParser.parse(
            manifest(
                """
                "categories":[{"name":"猫","color":1,"createdAt":10}],
                "tags":[{"name":"可爱","color":2,"createdAt":11}],
                "stickers":[{
                    "file":"./0001.JPG",
                    "category":"猫",
                    "tags":["可爱","日常"],
                    "createdAt":12
                }]
                """.trimIndent(),
            ),
            now = 99,
        )

        assertEquals(1, parsed.categories.size)
        assertEquals("猫", parsed.categories[0].name)
        assertEquals(1L, parsed.categories[0].color)
        assertEquals(10L, parsed.categories[0].createdAt)

        assertEquals(1, parsed.tags.size)
        assertEquals("可爱", parsed.tags[0].name)

        val sticker = parsed.stickers.getValue("0001.JPG")
        assertEquals("0001.JPG", sticker.file)
        assertEquals("猫", sticker.categoryName)
        assertEquals(listOf("可爱", "日常"), sticker.tagNames)
        assertEquals(12L, sticker.createdAt)
    }

    @Test
    fun `uses provided now for missing timestamps`() {
        val parsed = BackupManifestParser.parse(
            manifest(
                """
                "categories":[{"name":"猫"}],
                "tags":[{"name":"可爱"}],
                "stickers":[{"file":"0001.png"}]
                """.trimIndent(),
            ),
            now = 1234,
        )

        assertEquals(1234L, parsed.categories[0].createdAt)
        assertEquals(1234L, parsed.tags[0].createdAt)
        assertEquals(1234L, parsed.stickers.getValue("0001.png").createdAt)
        assertNull(parsed.stickers.getValue("0001.png").categoryName)
        assertTrue(parsed.stickers.getValue("0001.png").tagNames.isEmpty())
    }

    @Test
    fun `missing arrays are treated as empty`() {
        val parsed = BackupManifestParser.parse("""{"format":"stickerbox-backup","version":1}""")
        assertTrue(parsed.categories.isEmpty())
        assertTrue(parsed.tags.isEmpty())
        assertTrue(parsed.stickers.isEmpty())
    }

    @Test
    fun `invalid json is rejected`() {
        assertThrows(StickerArchiveException::class.java) {
            BackupManifestParser.parse("{not json")
        }
    }

    @Test
    fun `wrong format is rejected`() {
        assertThrows(StickerArchiveException::class.java) {
            BackupManifestParser.parse("""{"format":"other","version":1}""")
        }
    }

    @Test
    fun `too new version is rejected`() {
        assertThrows(StickerArchiveException::class.java) {
            BackupManifestParser.parse("""{"format":"stickerbox-backup","version":2}""")
        }
    }

    @Test
    fun `blank file names are skipped`() {
        val parsed = BackupManifestParser.parse(
            manifest(""""stickers":[{"file":""},{"file":"0002.png"}]"""),
        )
        assertEquals(setOf("0002.png"), parsed.stickers.keys)
    }
}
