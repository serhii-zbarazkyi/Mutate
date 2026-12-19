package com.serhiizbarazkyi.mutate.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.graphics.drawable.toDrawable
import coil.ImageLoader
import coil.decode.DecodeResult
import coil.decode.Decoder
import coil.decode.ImageSource
import coil.fetch.SourceResult
import coil.request.Options
import coil.size.pxOrElse
import okio.Buffer
import okio.BufferedSource
import kotlin.math.abs

internal sealed class ParsedIcoFrame {
    class Png(val bytes: ByteArray) : ParsedIcoFrame()
    class ArgbPixels(val width: Int, val height: Int, val pixels: IntArray) : ParsedIcoFrame()
}

internal object IcoParser {

    private const val MAX_ENTRIES = 64
    private const val MAX_DIMENSION = 512
    private const val MIN_BMP_HEADER_SIZE = 40

    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    )

    private data class IcoEntry(
        val width: Int,
        val height: Int,
        val bitCount: Int,
        val offset: Int,
        val size: Int
    )

    fun hasIcoHeader(headerBytes: ByteArray): Boolean {
        if (headerBytes.size < 6) return false
        val reserved = readUInt16LE(headerBytes, 0)
        val type = readUInt16LE(headerBytes, 2)
        val count = readUInt16LE(headerBytes, 4)
        return reserved == 0 && type == 1 && count in 1..MAX_ENTRIES
    }

    fun parseCandidates(data: ByteArray, targetSizePx: Int = 64): List<ParsedIcoFrame> {
        if (!hasIcoHeader(data)) return emptyList()
        val count = readUInt16LE(data, 4)
        val minDataOffset = 6L + count.toLong() * 16L
        if (data.size.toLong() < minDataOffset) return emptyList()

        val entries = ArrayList<IcoEntry>(count)
        for (i in 0 until count) {
            val dirOffset = 6 + i * 16
            val rawWidth = data[dirOffset].toInt() and 0xFF
            val rawHeight = data[dirOffset + 1].toInt() and 0xFF
            val width = if (rawWidth == 0) 256 else rawWidth
            val height = if (rawHeight == 0) 256 else rawHeight
            val bitCount = readUInt16LE(data, dirOffset + 6)
            val bytesInRes = readUInt32LE(data, dirOffset + 8)
            val imageOffset = readUInt32LE(data, dirOffset + 12)

            if (imageOffset < minDataOffset ||
                bytesInRes <= 0L ||
                imageOffset + bytesInRes > data.size.toLong()
            ) {
                continue
            }
            entries.add(
                IcoEntry(
                    width = width,
                    height = height,
                    bitCount = bitCount,
                    offset = imageOffset.toInt(),
                    size = bytesInRes.toInt()
                )
            )
        }

        val sorted = entries.sortedWith(
            compareByDescending<IcoEntry> { scoreEntry(it, targetSizePx) }
                .thenByDescending { it.bitCount }
        )

        return sorted.mapNotNull { entry -> decodeEntry(data, entry) }
    }

    private fun scoreEntry(entry: IcoEntry, targetSizePx: Int): Int {
        val dim = maxOf(entry.width, entry.height)
        return when {
            dim in targetSizePx..256 -> 1000 - dim
            dim in 32 until targetSizePx -> 500 + dim
            dim > 256 -> 250 - (dim - 256).coerceAtMost(200)
            else -> dim
        }
    }

    private fun decodeEntry(data: ByteArray, entry: IcoEntry): ParsedIcoFrame? {
        if (matchesPngSignature(data, entry.offset, entry.size)) {
            return ParsedIcoFrame.Png(data.copyOfRange(entry.offset, entry.offset + entry.size))
        }
        return decodeBmpEntry(data, entry)
    }

    private fun matchesPngSignature(data: ByteArray, offset: Int, length: Int): Boolean {
        if (length < PNG_SIGNATURE.size || offset < 0 || offset + PNG_SIGNATURE.size > data.size) {
            return false
        }
        for (i in PNG_SIGNATURE.indices) {
            if (data[offset + i] != PNG_SIGNATURE[i]) return false
        }
        return true
    }

    private fun decodeBmpEntry(data: ByteArray, entry: IcoEntry): ParsedIcoFrame.ArgbPixels? {
        val offset = entry.offset
        val entryEnd = offset + entry.size
        if (entry.size < MIN_BMP_HEADER_SIZE) return null

        val headerSize = readInt32LE(data, offset)
        if (headerSize < MIN_BMP_HEADER_SIZE || offset.toLong() + headerSize.toLong() > entryEnd.toLong()) {
            return null
        }

        val bmpWidth = readInt32LE(data, offset + 4)
        val rawBmpHeight = readInt32LE(data, offset + 8)
        val bitCount = readUInt16LE(data, offset + 14)
        val compression = readInt32LE(data, offset + 16)
        val colorsUsed = readInt32LE(data, offset + 32)

        if (compression != 0 || bmpWidth !in 1..MAX_DIMENSION) return null
        if (bitCount != 1 && bitCount != 4 && bitCount != 8 && bitCount != 24 && bitCount != 32) {
            return null
        }

        val isTopDown = rawBmpHeight < 0
        val absBmpHeight = abs(rawBmpHeight.toLong())
        val actualHeight = when {
            entry.height in 1..MAX_DIMENSION && absBmpHeight == entry.height.toLong() * 2L -> entry.height
            entry.height in 1..MAX_DIMENSION && absBmpHeight == entry.height.toLong() -> entry.height
            absBmpHeight >= 2L && absBmpHeight % 2L == 0L && (absBmpHeight / 2L) in 1L..MAX_DIMENSION.toLong() ->
                (absBmpHeight / 2L).toInt()
            else -> return null
        }

        val paletteEntries = when {
            bitCount > 8 -> 0
            colorsUsed in 1..256 -> colorsUsed
            else -> 1 shl bitCount
        }
        val colorTableOffset = offset.toLong() + headerSize.toLong()
        val xorOffsetLong = colorTableOffset + paletteEntries.toLong() * 4L
        val xorRowStride = ((bmpWidth.toLong() * bitCount.toLong() + 31L) / 32L) * 4L
        val xorTotalBytes = xorRowStride * actualHeight.toLong()
        val andOffsetLong = xorOffsetLong + xorTotalBytes
        val andRowStride = ((bmpWidth.toLong() + 31L) / 32L) * 4L
        val andTotalBytes = andRowStride * actualHeight.toLong()

        if (xorOffsetLong + xorTotalBytes > entryEnd.toLong()) return null
        val hasAndMask = andOffsetLong + andTotalBytes <= entryEnd.toLong()

        val colorTableIdx = colorTableOffset.toInt()
        val xorOffset = xorOffsetLong.toInt()
        val xorStride = xorRowStride.toInt()
        val andOffset = andOffsetLong.toInt()
        val andStride = andRowStride.toInt()

        val pixels = IntArray(bmpWidth * actualHeight)
        var hasAnyNonZeroAlpha = false

        for (y in 0 until actualHeight) {
            val rowIndex = if (isTopDown) y else (actualHeight - 1 - y)
            val xorRowStart = xorOffset + rowIndex * xorStride
            val andRowStart = andOffset + rowIndex * andStride

            for (x in 0 until bmpWidth) {
                var r: Int
                var g: Int
                var b: Int
                var a = 255

                when (bitCount) {
                    32 -> {
                        val px = xorRowStart + x * 4
                        b = data[px].toInt() and 0xFF
                        g = data[px + 1].toInt() and 0xFF
                        r = data[px + 2].toInt() and 0xFF
                        a = data[px + 3].toInt() and 0xFF
                        if (a != 0) hasAnyNonZeroAlpha = true
                    }
                    24 -> {
                        val px = xorRowStart + x * 3
                        b = data[px].toInt() and 0xFF
                        g = data[px + 1].toInt() and 0xFF
                        r = data[px + 2].toInt() and 0xFF
                    }
                    8 -> {
                        val idx = data[xorRowStart + x].toInt() and 0xFF
                        if (idx >= paletteEntries) return null
                        val pal = colorTableIdx + idx * 4
                        b = data[pal].toInt() and 0xFF
                        g = data[pal + 1].toInt() and 0xFF
                        r = data[pal + 2].toInt() and 0xFF
                    }
                    4 -> {
                        val byteVal = data[xorRowStart + (x ushr 1)].toInt() and 0xFF
                        val idx = if ((x and 1) == 0) (byteVal ushr 4) else (byteVal and 0x0F)
                        if (idx >= paletteEntries) return null
                        val pal = colorTableIdx + idx * 4
                        b = data[pal].toInt() and 0xFF
                        g = data[pal + 1].toInt() and 0xFF
                        r = data[pal + 2].toInt() and 0xFF
                    }
                    else -> {
                        val byteVal = data[xorRowStart + (x ushr 3)].toInt() and 0xFF
                        val idx = (byteVal ushr (7 - (x and 7))) and 1
                        if (idx >= paletteEntries) return null
                        val pal = colorTableIdx + idx * 4
                        b = data[pal].toInt() and 0xFF
                        g = data[pal + 1].toInt() and 0xFF
                        r = data[pal + 2].toInt() and 0xFF
                    }
                }

                if (bitCount != 32 && hasAndMask) {
                    val maskByte = data[andRowStart + (x ushr 3)].toInt() and 0xFF
                    val isTransparent = ((maskByte ushr (7 - (x and 7))) and 1) == 1
                    if (isTransparent) a = 0
                }

                pixels[y * bmpWidth + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }

        if (bitCount == 32 && !hasAnyNonZeroAlpha) {
            for (y in 0 until actualHeight) {
                val rowIndex = if (isTopDown) y else (actualHeight - 1 - y)
                val andRowStart = andOffset + rowIndex * andStride
                for (x in 0 until bmpWidth) {
                    val isTransparent = hasAndMask &&
                            (((data[andRowStart + (x ushr 3)].toInt() and 0xFF) ushr (7 - (x and 7))) and 1) == 1
                    val idx = y * bmpWidth + x
                    val rgb = pixels[idx] and 0x00FF_FFFF
                    pixels[idx] = (if (isTransparent) 0 else 0xFF00_0000.toInt()) or rgb
                }
            }
        }

        return ParsedIcoFrame.ArgbPixels(width = bmpWidth, height = actualHeight, pixels = pixels)
    }

    private fun readUInt16LE(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or
                ((data[offset + 1].toInt() and 0xFF) shl 8)

    private fun readInt32LE(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or
                ((data[offset + 1].toInt() and 0xFF) shl 8) or
                ((data[offset + 2].toInt() and 0xFF) shl 16) or
                ((data[offset + 3].toInt() and 0xFF) shl 24)

    private fun readUInt32LE(data: ByteArray, offset: Int): Long =
        readInt32LE(data, offset).toLong() and 0xFFFF_FFFFL
}

class IcoDecoder(
    private val source: ImageSource,
    private val options: Options
) : Decoder {

    override suspend fun decode(): DecodeResult? {
        val bytes = source.source().use { buffered ->
            readBoundedBytes(buffered)
        } ?: return null

        val targetPx = maxOf(
            options.size.width.pxOrElse { 64 },
            options.size.height.pxOrElse { 64 }
        )

        val candidates = IcoParser.parseCandidates(bytes, targetPx)
        for (frame in candidates) {
            val bitmap: Bitmap? = when (frame) {
                is ParsedIcoFrame.Png -> BitmapFactory.decodeByteArray(frame.bytes, 0, frame.bytes.size)
                is ParsedIcoFrame.ArgbPixels -> Bitmap.createBitmap(
                    frame.pixels,
                    frame.width,
                    frame.height,
                    Bitmap.Config.ARGB_8888
                )
            }
            if (bitmap != null) {
                return DecodeResult(
                    drawable = bitmap.toDrawable(options.context.resources),
                    isSampled = false
                )
            }
        }
        return null
    }

    private fun readBoundedBytes(source: BufferedSource): ByteArray? {
        val maxBytes = FaviconStore.MAX_FAVICON_BYTES
        val buffer = Buffer()
        while (!source.exhausted() && buffer.size <= maxBytes) {
            val read = source.read(buffer, 8192L)
            if (read == -1L) break
        }
        if (buffer.size > maxBytes || buffer.size == 0L) return null
        return buffer.readByteArray()
    }

    class Factory : Decoder.Factory {
        override fun create(
            result: SourceResult,
            options: Options,
            imageLoader: ImageLoader
        ): Decoder? {
            return if (isIco(result.source.source())) {
                IcoDecoder(result.source, options)
            } else {
                null
            }
        }

        private fun isIco(source: BufferedSource): Boolean {
            return try {
                val peek = source.peek()
                if (!peek.request(6L)) return false
                val header = peek.readByteArray(6L)
                IcoParser.hasIcoHeader(header)
            } catch (_: Exception) {
                false
            }
        }
    }
}