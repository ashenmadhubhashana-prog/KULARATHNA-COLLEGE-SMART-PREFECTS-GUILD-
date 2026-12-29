package com.example.hardware

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.security.MessageDigest

/**
 * Compact pure-Kotlin deterministic opaque QR-style matrix badge generator.
 * Encodes non-PII `kcspb://id/<token>` identifiers with Version 2 finder patterns,
 * timing patterns, and SHA-256 checksum parity modules so zero external dependencies
 * are required and no personal data is ever embedded in badges.
 */
object QrBadgeMatrix {
    fun encode(data: String, modules: Int = 25): Array<BooleanArray> {
        val grid = Array(modules) { BooleanArray(modules) }
        val reserved = Array(modules) { BooleanArray(modules) }

        fun placeFinder(startR: Int, startC: Int) {
            for (r in -1..7) {
                for (c in -1..7) {
                    val rr = startR + r
                    val cc = startC + c
                    if (rr !in 0 until modules || cc !in 0 until modules) continue
                    reserved[rr][cc] = true
                    val isDark = r in 0..6 && c in 0..6 && (
                        r == 0 || r == 6 || c == 0 || c == 6 || (r in 2..4 && c in 2..4)
                        )
                    grid[rr][cc] = isDark
                }
            }
        }

        placeFinder(0, 0)
        placeFinder(0, modules - 7)
        placeFinder(modules - 7, 0)

        // Alignment pattern (Version 2 at bottom-right)
        val ar = modules - 9
        val ac = modules - 9
        for (r in 0..4) {
            for (c in 0..4) {
                reserved[ar + r][ac + c] = true
                grid[ar + r][ac + c] = r == 0 || r == 4 || c == 0 || c == 4 || (r == 2 && c == 2)
            }
        }

        // Timing patterns
        for (i in 8 until modules - 8) {
            reserved[6][i] = true
            grid[6][i] = i % 2 == 0
            reserved[i][6] = true
            grid[i][6] = i % 2 == 0
        }

        // Deterministic payload bitstream from UTF-8 bytes + SHA-256 integrity hash
        val raw = data.toByteArray(Charsets.UTF_8)
        val digest = MessageDigest.getInstance("SHA-256").digest(raw)
        val stream = raw + digest

        var bitIdx = 0
        for (r in modules - 1 downTo 0) {
            for (c in modules - 1 downTo 0) {
                if (!reserved[r][c]) {
                    val byte = stream[(bitIdx / 8) % stream.size].toInt() and 0xFF
                    val bit = (byte shr (7 - (bitIdx % 8))) and 1
                    // Mask pattern (r + c) % 2 == 0 for visual balance
                    grid[r][c] = (bit xor (if ((r + c) % 2 == 0) 1 else 0)) == 1
                    bitIdx++
                }
            }
        }
        return grid
    }
}

@Composable
fun KcsQrBadgeView(
    token: String,
    modifier: Modifier = Modifier,
    darkColor: Color = Color(0xFF06513C),
    lightColor: Color = Color.White
) {
    val matrix = remember(token) { QrBadgeMatrix.encode(token) }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(lightColor)
            .padding(12.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val n = matrix.size
            val cellW = size.width / n
            val cellH = size.height / n
            for (r in 0 until n) {
                for (c in 0 until n) {
                    if (matrix[r][c]) {
                        drawRect(
                            color = darkColor,
                            topLeft = Offset(c * cellW, r * cellH),
                            size = Size(cellW + 0.5f, cellH + 0.5f)
                        )
                    }
                }
            }
        }
    }
}
