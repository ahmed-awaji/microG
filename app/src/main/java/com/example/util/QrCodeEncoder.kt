package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code encoder (Byte mode, Error Correction Level M, Versions 1..10).
 * Produces real, camera-scannable QR codes offline with zero external dependencies.
 */
object QrCodeEncoder {

    data class QrMatrix(val size: Int, val modules: Array<BooleanArray>)

    // EC Level M table: version -> (totalDataCodewords, ecCodewordsPerBlock, numBlocksGroup1, dataCodewordsGroup1, numBlocksGroup2, dataCodewordsGroup2)
    private data class VersionSpec(
        val version: Int,
        val totalData: Int,
        val ecPerBlock: Int,
        val g1Blocks: Int,
        val g1Data: Int,
        val g2Blocks: Int = 0,
        val g2Data: Int = 0,
        val alignmentCoords: IntArray = intArrayOf()
    )

    private val VERSION_SPECS = listOf(
        VersionSpec(1, 16, 10, 1, 16),
        VersionSpec(2, 28, 16, 1, 28, alignmentCoords = intArrayOf(6, 18)),
        VersionSpec(3, 44, 26, 1, 44, alignmentCoords = intArrayOf(6, 22)),
        VersionSpec(4, 64, 18, 2, 32, alignmentCoords = intArrayOf(6, 26)),
        VersionSpec(5, 86, 24, 2, 43, alignmentCoords = intArrayOf(6, 30)),
        VersionSpec(6, 108, 16, 4, 27, alignmentCoords = intArrayOf(6, 34)),
        VersionSpec(7, 124, 18, 4, 31, alignmentCoords = intArrayOf(6, 22, 38)),
        VersionSpec(8, 154, 22, 2, 38, 2, 39, alignmentCoords = intArrayOf(6, 24, 42)),
        VersionSpec(9, 182, 22, 3, 36, 2, 37, alignmentCoords = intArrayOf(6, 26, 46)),
        VersionSpec(10, 216, 26, 4, 43, 1, 44, alignmentCoords = intArrayOf(6, 28, 50))
    )

    // Precomputed format info bits for EC Level M (00) + masks 0..7, masked with 101010000010010
    private val FORMAT_INFO_M = intArrayOf(
        0x5412, 0x5125, 0x5E7C, 0x5B4B, 0x45F9, 0x40CE, 0x4F97, 0x4AA0
    )

    // GF(256) exp/log tables with primitive polynomial 0x11D
    private val gfExp = IntArray(512)
    private val gfLog = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            gfExp[i] = gfExp[i - 255]
        }
    }

    fun encode(text: String): QrMatrix {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val spec = VERSION_SPECS.firstOrNull { spec ->
            val countBits = if (spec.version <= 9) 8 else 16
            val overheadBits = 4 + countBits
            (overheadBits + bytes.size * 8 + 7) / 8 <= spec.totalData
        } ?: VERSION_SPECS.last()

        val maxBytes = spec.totalData - if (spec.version <= 9) 2 else 3
        val payload = if (bytes.size > maxBytes) bytes.copyOf(maxBytes) else bytes

        val dataCodewords = buildDataCodewords(payload, spec)
        val finalStream = interleaveBlocks(dataCodewords, spec)
        val size = 17 + spec.version * 4

        val base = Array(size) { BooleanArray(size) }
        val isFunction = Array(size) { BooleanArray(size) }

        drawFunctionPatterns(base, isFunction, spec)
        drawCodewords(base, isFunction, finalStream, size)

        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestModules = base

        for (mask in 0 until 8) {
            val candidate = Array(size) { r -> base[r].clone() }
            applyMask(candidate, isFunction, mask, size)
            drawFormatBits(candidate, mask, size)
            val penalty = computePenalty(candidate, size)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestModules = candidate
            }
        }
        drawFormatBits(bestModules, bestMask, size)
        return QrMatrix(size, bestModules)
    }

    private fun buildDataCodewords(payload: ByteArray, spec: VersionSpec): IntArray {
        val bits = ArrayList<Int>(spec.totalData * 8)
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        // Byte mode indicator = 0100
        appendBits(0b0100, 4)
        val countBits = if (spec.version <= 9) 8 else 16
        appendBits(payload.size, countBits)
        for (b in payload) {
            appendBits(b.toInt() and 0xFF, 8)
        }

        val capacityBits = spec.totalData * 8
        val terminator = minOf(4, capacityBits - bits.size)
        repeat(terminator) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        val out = IntArray(spec.totalData)
        var byteIdx = 0
        var i = 0
        while (i < bits.size && byteIdx < out.size) {
            var v = 0
            for (j in 0 until 8) {
                v = (v shl 1) or bits[i + j]
            }
            out[byteIdx++] = v
            i += 8
        }
        val padBytes = intArrayOf(0xEC, 0x11)
        var padIdx = 0
        while (byteIdx < out.size) {
            out[byteIdx++] = padBytes[padIdx and 1]
            padIdx++
        }
        return out
    }

    private fun interleaveBlocks(data: IntArray, spec: VersionSpec): IntArray {
        val dataBlocks = ArrayList<IntArray>()
        val ecBlocks = ArrayList<IntArray>()
        val divisor = rsComputeDivisor(spec.ecPerBlock)
        var offset = 0

        repeat(spec.g1Blocks) {
            val block = data.copyOfRange(offset, offset + spec.g1Data)
            offset += spec.g1Data
            dataBlocks.add(block)
            ecBlocks.add(rsComputeRemainder(block, divisor))
        }
        repeat(spec.g2Blocks) {
            val block = data.copyOfRange(offset, offset + spec.g2Data)
            offset += spec.g2Data
            dataBlocks.add(block)
            ecBlocks.add(rsComputeRemainder(block, divisor))
        }

        val totalLen = spec.totalData + (spec.g1Blocks + spec.g2Blocks) * spec.ecPerBlock
        val result = IntArray(totalLen)
        var pos = 0

        val maxDataLen = maxOf(spec.g1Data, spec.g2Data)
        for (i in 0 until maxDataLen) {
            for (block in dataBlocks) {
                if (i < block.size) result[pos++] = block[i]
            }
        }
        for (i in 0 until spec.ecPerBlock) {
            for (block in ecBlocks) {
                result[pos++] = block[i]
            }
        }
        return result
    }

    private fun gfMul(x: Int, y: Int): Int {
        if (x == 0 || y == 0) return 0
        return gfExp[gfLog[x] + gfLog[y]]
    }

    private fun rsComputeDivisor(degree: Int): IntArray {
        var result = IntArray(degree)
        result[degree - 1] = 1
        var root = 1
        for (i in 0 until degree) {
            val next = IntArray(degree)
            for (j in 0 until degree) {
                next[j] = gfMul(result[j], root)
                if (j + 1 < degree) {
                    next[j] = next[j] xor result[j + 1]
                }
            }
            result = next
            root = gfMul(root, 2)
        }
        return result
    }

    private fun rsComputeRemainder(data: IntArray, divisor: IntArray): IntArray {
        val result = IntArray(divisor.size)
        for (b in data) {
            val factor = b xor result[0]
            System.arraycopy(result, 1, result, 0, result.size - 1)
            result[result.size - 1] = 0
            for (i in divisor.indices) {
                result[i] = result[i] xor gfMul(divisor[i], factor)
            }
        }
        return result
    }

    private fun drawFunctionPatterns(m: Array<BooleanArray>, f: Array<BooleanArray>, spec: VersionSpec) {
        val size = m.size
        fun setFunc(r: Int, c: Int, v: Boolean) {
            if (r in 0 until size && c in 0 until size) {
                m[r][c] = v
                f[r][c] = true
            }
        }

        // Timing patterns
        for (i in 0 until size) {
            setFunc(6, i, i % 2 == 0)
            setFunc(i, 6, i % 2 == 0)
        }

        // Finder patterns + separators
        fun drawFinder(top: Int, left: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val r = top + dr
                    val c = left + dc
                    if (r !in 0 until size || c !in 0 until size) continue
                    val on = dr in 0..6 && dc in 0..6 && (
                        dr == 0 || dr == 6 || dc == 0 || dc == 6 || (dr in 2..4 && dc in 2..4)
                        )
                    setFunc(r, c, on)
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)

        // Alignment patterns
        val coords = spec.alignmentCoords
        for (r in coords) {
            for (c in coords) {
                val overlapsFinder = (r < 9 && c < 9) ||
                    (r < 9 && c >= size - 8) ||
                    (r >= size - 8 && c < 9)
                if (overlapsFinder) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dist = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc))
                        setFunc(r + dr, c + dc, dist != 1)
                    }
                }
            }
        }

        // Reserve format info cells
        for (i in 0..8) {
            if (!f[8][i]) setFunc(8, i, false)
            if (!f[i][8]) setFunc(i, 8, false)
        }
        for (i in 0..7) {
            setFunc(8, size - 1 - i, false)
            setFunc(size - 1 - i, 8, false)
        }
        // Dark module
        setFunc(size - 8, 8, true)

        // Version info for versions >= 7
        if (spec.version >= 7) {
            var rem = spec.version
            repeat(12) {
                rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25)
            }
            val bits = (spec.version shl 12) or rem
            for (i in 0 until 18) {
                val bit = ((bits ushr i) and 1) != 0
                val a = size - 11 + i % 3
                val b = i / 3
                setFunc(a, b, bit)
                setFunc(b, a, bit)
            }
        }
    }

    private fun drawCodewords(m: Array<BooleanArray>, f: Array<BooleanArray>, data: IntArray, size: Int) {
        var bitIdx = 0
        val totalBits = data.size * 8
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (vert in 0 until size) {
                for (j in 0..1) {
                    val c = right - j
                    val upward = ((right + 1) and 2) == 0
                    val r = if (upward) size - 1 - vert else vert
                    if (!f[r][c] && bitIdx < totalBits) {
                        val byteVal = data[bitIdx ushr 3]
                        val bit = ((byteVal ushr (7 - (bitIdx and 7))) and 1) != 0
                        m[r][c] = bit
                        bitIdx++
                    }
                }
            }
            right -= 2
        }
    }

    private fun applyMask(m: Array<BooleanArray>, f: Array<BooleanArray>, mask: Int, size: Int) {
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (f[r][c]) continue
                val invert = when (mask) {
                    0 -> (r + c) % 2 == 0
                    1 -> r % 2 == 0
                    2 -> c % 3 == 0
                    3 -> (r + c) % 3 == 0
                    4 -> (r / 2 + c / 3) % 2 == 0
                    5 -> (r * c) % 2 + (r * c) % 3 == 0
                    6 -> ((r * c) % 2 + (r * c) % 3) % 2 == 0
                    7 -> ((r + c) % 2 + (r * c) % 3) % 2 == 0
                    else -> false
                }
                if (invert) m[r][c] = !m[r][c]
            }
        }
    }

    private fun drawFormatBits(m: Array<BooleanArray>, mask: Int, size: Int) {
        val bits = FORMAT_INFO_M[mask]
        // First copy around top-left finder
        for (i in 0..5) m[i][8] = ((bits ushr i) and 1) != 0
        m[7][8] = ((bits ushr 6) and 1) != 0
        m[8][8] = ((bits ushr 7) and 1) != 0
        m[8][7] = ((bits ushr 8) and 1) != 0
        for (i in 9..14) m[8][14 - i] = ((bits ushr i) and 1) != 0

        // Second copy
        for (i in 0..7) m[8][size - 1 - i] = ((bits ushr i) and 1) != 0
        for (i in 8..14) m[size - 15 + i][8] = ((bits ushr i) and 1) != 0
        m[size - 8][8] = true
    }

    private fun computePenalty(m: Array<BooleanArray>, size: Int): Int {
        var penalty = 0
        for (r in 0 until size) {
            var run = 1
            for (c in 1 until size) {
                if (m[r][c] == m[r][c - 1]) {
                    run++
                    if (run == 5) penalty += 3 else if (run > 5) penalty += 1
                } else {
                    run = 1
                }
            }
        }
        for (c in 0 until size) {
            var run = 1
            for (r in 1 until size) {
                if (m[r][c] == m[r - 1][c]) {
                    run++
                    if (run == 5) penalty += 3 else if (run > 5) penalty += 1
                } else {
                    run = 1
                }
            }
        }
        for (r in 0 until size - 1) {
            for (c in 0 until size - 1) {
                val v = m[r][c]
                if (v == m[r][c + 1] && v == m[r + 1][c] && v == m[r + 1][c + 1]) {
                    penalty += 3
                }
            }
        }
        return penalty
    }

    fun renderBitmap(
        content: String,
        sizePx: Int = 720,
        quietZoneModules: Int = 4,
        moduleColor: Int = Color.parseColor("#0A1B2E"),
        backgroundColor: Int = Color.WHITE
    ): Bitmap {
        val matrix = encode(content)
        val totalModules = matrix.size + quietZoneModules * 2
        val moduleSize = sizePx.toFloat() / totalModules.toFloat()
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(backgroundColor)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = moduleColor
            style = Paint.Style.FILL
        }

        val rect = RectF()
        for (r in 0 until matrix.size) {
            for (c in 0 until matrix.size) {
                if (matrix.modules[r][c]) {
                    val left = (c + quietZoneModules) * moduleSize
                    val top = (r + quietZoneModules) * moduleSize
                    rect.set(left, top, left + moduleSize + 0.5f, top + moduleSize + 0.5f)
                    canvas.drawRect(rect, paint)
                }
            }
        }
        return bitmap
    }

    fun shareQrPng(context: Context, title: String, content: String): Boolean {
        return try {
            val bitmap = renderBitmap(content, sizePx = 900)
            val dir = File(context.cacheDir, "shared_qr").apply { mkdirs() }
            val safeName = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "AwGxx_QR" }
            val file = File(dir, "$safeName.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "$title\n$content")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(
                Intent.createChooser(intent, title).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        } catch (_: Exception) {
            false
        }
    }
}
