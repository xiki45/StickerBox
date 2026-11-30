package com.ouo.stickerbox.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchiveNamesTest {

    @Test
    fun `normalize handles slashes and dot prefixes`() {
        assertEquals("a/b.png", ArchiveNames.normalize("./a\\b.png"))
        assertEquals("a/b.png", ArchiveNames.normalize("/a/b.png"))
        assertEquals("a/b.png", ArchiveNames.normalize("//a/b.png"))
        assertEquals("a/b.png", ArchiveNames.normalize("a\\b.png"))
    }

    @Test
    fun `normalize keeps parent segments`() {
        // 条目名只用于清单匹配，不会拼到磁盘路径上；保留 .. 以便和清单行为一致。
        assertEquals("../a.png", ArchiveNames.normalize("../a.png"))
    }

    @Test
    fun `manifest is matched by base name`() {
        assertTrue(ArchiveNames.isManifest("stickerbox-backup.json"))
        assertTrue(ArchiveNames.isManifest("backup/stickerbox-backup.json"))
        assertFalse(ArchiveNames.isManifest("0001.jpg"))
    }

    @Test
    fun `parentPrefix and stripPrefix resolve nested backup directories`() {
        assertEquals("", ArchiveNames.parentPrefix("stickerbox-backup.json"))
        assertEquals("backup/", ArchiveNames.parentPrefix("backup/stickerbox-backup.json"))
        assertEquals("a/b/", ArchiveNames.parentPrefix("a/b/stickerbox-backup.json"))

        assertEquals("0001.jpg", ArchiveNames.stripPrefix("backup/0001.jpg", "backup/"))
        assertEquals("sub/0001.jpg", ArchiveNames.stripPrefix("backup/sub/0001.jpg", "backup/"))
        assertEquals("other/0001.jpg", ArchiveNames.stripPrefix("other/0001.jpg", "backup/"))
        assertEquals("0001.jpg", ArchiveNames.stripPrefix("0001.jpg", ""))
    }

    @Test
    fun `ignored entries cover mac metadata and common junk`() {
        assertTrue(ArchiveNames.isIgnored("__MACOSX/0001.jpg"))
        assertTrue(ArchiveNames.isIgnored("sub/._0001.jpg"))
        assertTrue(ArchiveNames.isIgnored(".DS_Store"))
        assertTrue(ArchiveNames.isIgnored("readme.txt"))
        assertFalse(ArchiveNames.isIgnored("0001.jpg"))
    }

    @Test
    fun `temp file detection only matches import prefix`() {
        assertTrue(ArchiveNames.isTempFile(".import-abc.tmp"))
        assertFalse(ArchiveNames.isTempFile("0001.jpg"))
        assertFalse(ArchiveNames.isTempFile("import-abc.tmp"))
    }
}
