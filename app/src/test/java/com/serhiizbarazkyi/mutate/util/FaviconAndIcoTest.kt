package com.serhiizbarazkyi.mutate.util

import org.jsoup.Jsoup
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class FaviconAndIcoTest {

    @Test
    fun normalizeOrigin_and_buildDefaultFaviconUrl_handlePortsAndSchemes() {
        assertEquals("https://example.com", FaviconStore.normalizeOrigin("HTTPS://Example.COM:443/deals?a=1"))
        assertEquals("http://example.com", FaviconStore.normalizeOrigin("http://example.com:80/"))
        assertEquals("http://192.168.1.10:8123", FaviconStore.normalizeOrigin("http://192.168.1.10:8123/lovelace"))
        assertNull(FaviconStore.normalizeOrigin("ftp://example.com/file"))

        assertEquals("https://example.com/favicon.ico", FaviconStore.buildDefaultFaviconUrl("https://example.com/item"))
        assertEquals("http://192.168.1.10:8123/favicon.ico", FaviconStore.buildDefaultFaviconUrl("http://192.168.1.10:8123/ui"))
    }

    @Test
    fun isSupportedFaviconUrl_filtersOutSvgAndUnsafeSchemes() {
        assertTrue(FaviconStore.isSupportedFaviconUrl("https://example.com/favicon.ico"))
        assertTrue(FaviconStore.isSupportedFaviconUrl("https://example.com/icon.png?v=2"))
        assertTrue(FaviconStore.isSupportedFaviconUrl("https://example.com/assets/icon"))

        assertFalse(FaviconStore.isSupportedFaviconUrl("https://example.com/icon.svg"))
        assertFalse(FaviconStore.isSupportedFaviconUrl("https://example.com/icon.svg?v=3"))
        assertFalse(FaviconStore.isSupportedFaviconUrl("https://example.com/icon.svgz"))
        assertFalse(FaviconStore.isSupportedFaviconUrl("data:image/png;base64,AAAA"))
        assertFalse(FaviconStore.isSupportedFaviconUrl("javascript:alert(1)"))
        assertFalse(FaviconStore.isSupportedFaviconUrl("file:///etc/passwd"))
    }

    @Test
    fun isSafeIconTarget_blocksPublicPagePointingToLocalHost() {
        assertFalse(FaviconStore.isSafeIconTarget("https://example.com", "http://192.168.1.1/favicon.ico"))
        assertFalse(FaviconStore.isSafeIconTarget("https://example.com", "http://127.0.0.1:8080/icon.png"))
        assertFalse(FaviconStore.isSafeIconTarget("https://example.com", "http://localhost/icon.png"))

        assertTrue(FaviconStore.isSafeIconTarget("http://192.168.1.10:8123", "http://192.168.1.10:8123/icon.png"))
        assertTrue(FaviconStore.isSafeIconTarget("https://example.com", "https://cdn.example.com/icon.png"))
    }

    @Test
    fun extractFaviconUrlFromDocument_prefersBestRasterIconAndSkipsSvgAndMaskIcon() {
        val html = """
            <html>
              <head>
                <link rel="mask-icon" href="/safari-pinned-tab.svg" color="#000000">
                <link rel="icon" type="image/svg+xml" href="/favicon.svg">
                <link rel="icon" type="image/svg+xml" href="/icon?svg=1">
                <link rel="icon" sizes="16x16" href="/icon-16.png">
                <link rel="shortcut icon" href="/favicon.ico">
                <link rel="apple-touch-icon" sizes="180x180" href="/apple-touch-icon.png">
                <link rel="icon" type="image/png" sizes="64x64" href="//cdn.example.com/icon-64.png">
              </head>
              <body></body>
            </html>
        """.trimIndent()
        val doc = Jsoup.parse(html, "https://example.com/products")
        assertEquals(
            "https://cdn.example.com/icon-64.png",
            FaviconStore.extractFaviconUrlFromDocument(doc, "https://example.com/products")
        )
    }

    @Test
    fun extractFaviconUrlFromDocument_returnsNullWhenOnlySvgOrLocalSsrfPresent() {
        val html = """
            <html>
              <head>
                <link rel="icon" type="image/svg+xml" href="/only.svg">
                <link rel="icon" href="http://192.168.1.1/secret.png">
              </head>
              <body></body>
            </html>
        """.trimIndent()
        val doc = Jsoup.parse(html, "https://example.com")
        assertNull(FaviconStore.extractFaviconUrlFromDocument(doc, "https://example.com"))
    }

    @Test
    fun icoParser_extractsBestPngEntry() {
        val png16 = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1
        )
        val png64 = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 2, 3
        )
        val ico = buildIco(
            listOf(
                Triple(16, 16, png16),
                Triple(64, 64, png64)
            )
        )

        val frames = IcoParser.parseCandidates(ico, targetSizePx = 64)
        assertEquals(2, frames.size)
        assertTrue(frames[0] is ParsedIcoFrame.Png)
        assertArrayEquals(png64, (frames[0] as ParsedIcoFrame.Png).bytes)
    }

    @Test
    fun icoParser_decodes32BitBmpWithZeroAlphaAndAndMask() {
        val bmp = ByteArrayOutputStream()
        writeInt32LE(bmp, 40) // BITMAPINFOHEADER size
        writeInt32LE(bmp, 2)  // width = 2
        writeInt32LE(bmp, 4)  // height = 2 * 2 (XOR + AND mask)
        writeUInt16LE(bmp, 1) // planes
        writeUInt16LE(bmp, 32) // bitCount
        writeInt32LE(bmp, 0)  // BI_RGB
        repeat(5) { writeInt32LE(bmp, 0) } // rest of 40-byte BITMAPINFOHEADER

        // Bottom row (y=1): red opaque, green transparent via AND mask
        bmp.write(byteArrayOf(0, 0, 0xFF.toByte(), 0))
        bmp.write(byteArrayOf(0, 0xFF.toByte(), 0, 0))
        // Top row (y=0): blue opaque, white opaque
        bmp.write(byteArrayOf(0xFF.toByte(), 0, 0, 0))
        bmp.write(byteArrayOf(0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0))

        // AND mask rows (4-byte aligned): bottom row bit 1 = 1 (0b0100_0000), top row 0
        bmp.write(byteArrayOf(0x40, 0, 0, 0))
        bmp.write(byteArrayOf(0x00, 0, 0, 0))

        val ico = buildIco(listOf(Triple(2, 2, bmp.toByteArray())))
        val frames = IcoParser.parseCandidates(ico, targetSizePx = 32)
        assertEquals(1, frames.size)
        val argb = frames[0] as ParsedIcoFrame.ArgbPixels
        assertEquals(2, argb.width)
        assertEquals(2, argb.height)
        assertEquals(0xFF0000FF.toInt(), argb.pixels[0]) // top-left blue
        assertEquals(0xFFFFFFFF.toInt(), argb.pixels[1]) // top-right white
        assertEquals(0xFFFF0000.toInt(), argb.pixels[2]) // bottom-left red
        assertEquals(0x0000FF00, argb.pixels[3])         // bottom-right transparent green
    }

    @Test
    fun icoParser_decodes24BitBmpWithAndMask() {
        val bmp = ByteArrayOutputStream()
        writeInt32LE(bmp, 40)
        writeInt32LE(bmp, 1)
        writeInt32LE(bmp, 2)
        writeUInt16LE(bmp, 1)
        writeUInt16LE(bmp, 24)
        writeInt32LE(bmp, 0)
        repeat(5) { writeInt32LE(bmp, 0) }

        // 1 pixel (BGR) + 1 padding byte for 4-byte row stride
        bmp.write(byteArrayOf(0x11, 0x22, 0x33, 0x00))
        // AND mask row (opaque)
        bmp.write(byteArrayOf(0x00, 0x00, 0x00, 0x00))

        val ico = buildIco(listOf(Triple(1, 1, bmp.toByteArray())))
        val frames = IcoParser.parseCandidates(ico, targetSizePx = 32)
        assertEquals(1, frames.size)
        val argb = frames[0] as ParsedIcoFrame.ArgbPixels
        assertEquals(0xFF332211.toInt(), argb.pixels[0])
    }

    @Test
    fun icoParser_rejectsInvalidHeaderAndCurType() {
        assertTrue(IcoParser.parseCandidates(byteArrayOf(0, 0, 2, 0, 1, 0)).isEmpty())
        assertTrue(IcoParser.parseCandidates(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0, 0)).isEmpty())
        assertTrue(IcoParser.parseCandidates(byteArrayOf()).isEmpty())
    }

    private fun buildIco(entries: List<Triple<Int, Int, ByteArray>>): ByteArray {
        val out = ByteArrayOutputStream()
        writeUInt16LE(out, 0) // reserved
        writeUInt16LE(out, 1) // ICO type
        writeUInt16LE(out, entries.size)

        var offset = 6 + entries.size * 16
        entries.forEach { [w, h, payload] ->
            out.write(if (w >= 256) 0 else w)
            out.write(if (h >= 256) 0 else h)
            out.write(0) // colorCount
            out.write(0) // reserved
            writeUInt16LE(out, 1) // planes
            writeUInt16LE(out, 32) // bitCount
            writeInt32LE(out, payload.size)
            writeInt32LE(out, offset)
            offset += payload.size
        }
        entries.forEach { [_, _, payload] ->
            out.write(payload)
        }
        return out.toByteArray()
    }

    private fun writeUInt16LE(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
    }

    private fun writeInt32LE(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
        out.write((value ushr 16) and 0xFF)
        out.write((value ushr 24) and 0xFF)
    }

    @Test
    fun extractFaviconUrlFromDocument_prefersStandardIcoOverAppleTouchPng() {
        val html = """
            <html>
              <head>
                <link rel="apple-touch-icon-precomposed" sizes="180x180" href="https://cdn.example.com/news120.png">
                <link rel="icon" type="image/vnd.microsoft.icon" href="https://cdn.example.com/favicon.ico">
              </head>
              <body></body>
            </html>
        """.trimIndent()
        val doc = Jsoup.parse(html, "https://news.example.com")
        assertEquals(
            "https://cdn.example.com/favicon.ico",
            FaviconStore.extractFaviconUrlFromDocument(doc, "https://news.example.com")
        )
    }
}