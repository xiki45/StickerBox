package com.ouo.stickerbox.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GalleryNamingTest {

    @Test
    fun `时间戳是 yyyyMMdd_HHmmss`() {
        val stamp = GalleryNaming.timestamp(0L)
        assertTrue("实际：$stamp", Regex("""\d{8}_\d{6}""").matches(stamp))
    }

    @Test
    fun `文件名带三位序号`() {
        assertEquals(
            "表情坞_20261122_230412_007.gif",
            GalleryNaming.fileName("20261122_230412", 7, "gif"),
        )
    }

    @Test
    fun `序号超过三位时不截断`() {
        assertEquals(
            "表情坞_20261122_230412_1000.png",
            GalleryNaming.fileName("20261122_230412", 1000, "png"),
        )
    }

    @Test
    fun `常见 MIME 映射到固定扩展名`() {
        assertEquals("jpg", GalleryNaming.extensionFor("image/jpeg", "abc.bin"))
        assertEquals("jpg", GalleryNaming.extensionFor("IMAGE/JPG", "abc.bin"))
        assertEquals("png", GalleryNaming.extensionFor("image/png", "abc.bin"))
        assertEquals("gif", GalleryNaming.extensionFor("image/gif", "abc.bin"))
        assertEquals("webp", GalleryNaming.extensionFor("image/webp", "abc.bin"))
    }

    @Test
    fun `未知 MIME 退回原文件后缀`() {
        assertEquals("png", GalleryNaming.extensionFor("application/octet-stream", "abc.PNG"))
        assertEquals("jpg", GalleryNaming.extensionFor("", "无后缀文件"))
        assertEquals("jpg", GalleryNaming.extensionFor("", "abc.toolongext"))
    }

    @Test
    fun `避重名后缀插在扩展名之前`() {
        assertEquals("表情坞(1).gif", GalleryNaming.withSuffix("表情坞.gif", 1))
        assertEquals("a.tar(2).gz", GalleryNaming.withSuffix("a.tar.gz", 2))
        assertEquals("noext(3)", GalleryNaming.withSuffix("noext", 3))
    }
}
