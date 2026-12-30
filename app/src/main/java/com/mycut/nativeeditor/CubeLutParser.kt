package com.mycut.nativeeditor

/**
 * Parses and validates 3D `.cube` LUT files (`LUT_3D_SIZE`) into a 2D strip RGBA atlas
 * (`width = size * size`, `height = size`) for OpenGL ES 2.0/3.0 texture sampling.
 */
class ParsedCubeLut(
    val title: String,
    val size: Int,
    val rgbaAtlas: ByteArray
)

object CubeLutParser {

    fun parse(rawText: String): Result<ParsedCubeLut> = runCatching {
        var title = "LUT"
        var size = 0
        val values = ArrayList<Float>(17 * 17 * 17 * 3)

        rawText.lineSequence().forEach { raw ->
            val line = raw.substringBefore('#').trim()
            if (line.isEmpty()) return@forEach
            when {
                line.startsWith("TITLE", ignoreCase = true) -> {
                    title = line.substringAfter(' ').trim().trim('"').ifEmpty { "LUT" }
                }
                line.startsWith("LUT_3D_SIZE", ignoreCase = true) -> {
                    size = line.substringAfter(' ').trim().toIntOrNull()
                        ?: error("Invalid LUT_3D_SIZE header")
                    require(size in 2..65) { "Unsupported LUT_3D_SIZE: $size" }
                }
                line.startsWith("DOMAIN_", ignoreCase = true) ||
                    line.startsWith("LUT_1D_", ignoreCase = true) -> {
                    // Standard 0..1 domain headers
                }
                else -> {
                    val parts = line.split(Regex("\\s+"))
                    if (parts.size >= 3) {
                        val r = parts[0].toFloatOrNull()
                        val g = parts[1].toFloatOrNull()
                        val b = parts[2].toFloatOrNull()
                        if (r != null && g != null && b != null) {
                            values.add(r.coerceIn(0f, 1f))
                            values.add(g.coerceIn(0f, 1f))
                            values.add(b.coerceIn(0f, 1f))
                        }
                    }
                }
            }
        }

        require(size >= 2) { "Missing LUT_3D_SIZE header" }
        val expectedFloats = size * size * size * 3
        require(values.size >= expectedFloats) {
            "Incomplete .cube data: got ${values.size / 3} entries, expected ${size * size * size}"
        }

        val width = size * size
        val rgba = ByteArray(width * size * 4)
        for (b in 0 until size) {
            for (g in 0 until size) {
                for (r in 0 until size) {
                    val srcIdx = ((b * size * size) + (g * size) + r) * 3
                    val dstX = b * size + r
                    val dstIdx = (g * width + dstX) * 4
                    rgba[dstIdx] = (values[srcIdx] * 255f).toInt().coerceIn(0, 255).toByte()
                    rgba[dstIdx + 1] = (values[srcIdx + 1] * 255f).toInt().coerceIn(0, 255).toByte()
                    rgba[dstIdx + 2] = (values[srcIdx + 2] * 255f).toInt().coerceIn(0, 255).toByte()
                    rgba[dstIdx + 3] = 255.toByte()
                }
            }
        }
        ParsedCubeLut(title = title, size = size, rgbaAtlas = rgba)
    }
}
