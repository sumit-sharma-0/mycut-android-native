package com.mycut.nativeeditor

import android.content.Context
import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import java.io.File
import java.nio.ByteBuffer

/**
 * Custom Media3 [GlEffect] that renders both built-in color presets and 3D `.cube` LUTs
 * with smooth 0%..100% intensity blending in ExoPlayer preview and Transformer export.
 */
@OptIn(UnstableApi::class)
class FilterGlEffect(
    private val filterProvider: () -> ActiveFilterSpec
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return FilterShaderProgram(useHdr = useHdr, filterProvider = filterProvider)
    }

    private class FilterShaderProgram(
        useHdr: Boolean,
        private val filterProvider: () -> ActiveFilterSpec
    ) : BaseGlShaderProgram(useHdr, /* inputTexturePoolCapacity= */ 1) {

        private val glProgram: GlProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        private var cubeTexId: Int = 0
        private var loadedLutPath: String? = null
        private var loadedLutSize: Int = 0

        init {
            glProgram.setBufferAttribute(
                "aFramePosition",
                GlUtil.getNormalizedCoordinateBounds(),
                GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
            )
            val identity = GlUtil.create4x4IdentityMatrix()
            glProgram.setFloatsUniform("uTransformationMatrix", identity)
            glProgram.setFloatsUniform("uTexTransformationMatrix", identity)
            cubeTexId = createEmptyTexture()
        }

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            return Size(inputWidth, inputHeight)
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            try {
                val spec = filterProvider()
                val filter = spec.filter
                val intensity = spec.intensity.coerceIn(0f, 1f)

                var basicMode = 0
                var lutPath: String? = null

                when (filter) {
                    ClipFilter.None -> Unit
                    is ClipFilter.Basic -> basicMode = filter.preset.shaderMode
                    is ClipFilter.CubeLut -> lutPath = filter.localPath
                }

                if (lutPath != loadedLutPath) {
                    loadedLutPath = lutPath
                    loadedLutSize = 0
                    if (!lutPath.isNullOrBlank()) {
                        val file = File(lutPath)
                        if (file.exists()) {
                            CubeLutParser.parse(file.readText()).getOrNull()?.let { parsed ->
                                uploadCubeLut(parsed)
                                loadedLutSize = parsed.size
                            }
                        }
                    }
                }

                glProgram.use()
                glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
                glProgram.setSamplerTexIdUniform("uCubeLut", cubeTexId, 1)
                glProgram.setIntUniform("uBasicMode", basicMode)
                glProgram.setIntUniform("uHasLut", if (lutPath != null && loadedLutSize >= 2) 1 else 0)
                glProgram.setFloatUniform("uLutSize", loadedLutSize.toFloat().coerceAtLeast(2f))
                glProgram.setFloatUniform("uIntensity", intensity)

                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                glProgram.bindAttributesAndUniforms()
                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            } catch (e: Exception) {
                throw VideoFrameProcessingException(e, presentationTimeUs)
            }
        }

        private fun uploadCubeLut(parsed: ParsedCubeLut) {
            val buf = ByteBuffer.allocateDirect(parsed.rgbaAtlas.size)
            buf.put(parsed.rgbaAtlas)
            buf.position(0)
            GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, cubeTexId)
            GLES20.glTexImage2D(
                GLES20.GL_TEXTURE_2D,
                0,
                GLES20.GL_RGBA,
                parsed.size * parsed.size,
                parsed.size,
                0,
                GLES20.GL_RGBA,
                GLES20.GL_UNSIGNED_BYTE,
                buf
            )
        }

        private fun createEmptyTexture(): Int {
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0])
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            val neutral = ByteBuffer.allocateDirect(4).apply {
                put(byteArrayOf(128.toByte(), 128.toByte(), 128.toByte(), 255.toByte()))
                position(0)
            }
            GLES20.glTexImage2D(
                GLES20.GL_TEXTURE_2D,
                0,
                GLES20.GL_RGBA,
                1,
                1,
                0,
                GLES20.GL_RGBA,
                GLES20.GL_UNSIGNED_BYTE,
                neutral
            )
            return ids[0]
        }

        override fun release() {
            super.release()
            glProgram.delete()
            GLES20.glDeleteTextures(1, intArrayOf(cubeTexId), 0)
        }
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            varying vec2 vTexSamplingCoord;
            uniform mat4 uTransformationMatrix;
            uniform mat4 uTexTransformationMatrix;
            void main() {
                gl_Position = uTransformationMatrix * aFramePosition;
                vec4 texPos = vec4(aFramePosition.xy * 0.5 + 0.5, 0.0, 1.0);
                vTexSamplingCoord = (uTexTransformationMatrix * texPos).xy;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision highp float;
            uniform sampler2D uTexSampler;
            uniform sampler2D uCubeLut;
            uniform int uBasicMode;
            uniform int uHasLut;
            uniform float uLutSize;
            uniform float uIntensity;
            varying vec2 vTexSamplingCoord;

            vec3 adjustSaturation(vec3 c, float sat) {
                float lum = dot(c, vec3(0.2126, 0.7152, 0.0722));
                return clamp(mix(vec3(lum), c, sat), 0.0, 1.0);
            }

            vec3 adjustContrast(vec3 c, float contrast) {
                return clamp((c - 0.5) * contrast + 0.5, 0.0, 1.0);
            }

            vec3 sampleCubeLut(vec3 color) {
                float size = uLutSize;
                float bSlice = clamp(color.b, 0.0, 1.0) * (size - 1.0);
                float b0 = floor(bSlice);
                float b1 = min(size - 1.0, b0 + 1.0);
                float f = bSlice - b0;
                float invW = 1.0 / (size * size);
                float invH = 1.0 / size;
                float r = clamp(color.r, 0.0, 1.0) * (size - 1.0) + 0.5;
                float g = clamp(color.g, 0.0, 1.0) * (size - 1.0) + 0.5;
                vec2 uv0 = vec2((b0 * size + r) * invW, g * invH);
                vec2 uv1 = vec2((b1 * size + r) * invW, g * invH);
                return mix(texture2D(uCubeLut, uv0).rgb, texture2D(uCubeLut, uv1).rgb, f);
            }

            vec3 applyBasicPreset(vec3 c, int mode) {
                if (mode == 1) {
                    // Normal (clean subtle punch)
                    return adjustContrast(adjustSaturation(c, 1.06), 1.04);
                } else if (mode == 2) {
                    // Vivid
                    return adjustContrast(adjustSaturation(c, 1.42), 1.14);
                } else if (mode == 3) {
                    // Warm
                    vec3 warmed = clamp(c * vec3(1.10, 1.02, 0.88) + vec3(0.02, 0.0, -0.02), 0.0, 1.0);
                    return adjustContrast(adjustSaturation(warmed, 1.12), 1.05);
                } else if (mode == 4) {
                    // Cool
                    vec3 cooled = clamp(c * vec3(0.90, 0.99, 1.14) + vec3(-0.02, 0.0, 0.02), 0.0, 1.0);
                    return adjustContrast(adjustSaturation(cooled, 1.05), 1.06);
                } else if (mode == 5) {
                    // B&W
                    float lum = dot(c, vec3(0.299, 0.587, 0.114));
                    return adjustContrast(vec3(lum), 1.18);
                } else if (mode == 6) {
                    // Vintage
                    vec3 sepia = vec3(
                        dot(c, vec3(0.393, 0.769, 0.189)),
                        dot(c, vec3(0.349, 0.686, 0.168)),
                        dot(c, vec3(0.272, 0.534, 0.131))
                    );
                    vec3 faded = mix(c, sepia, 0.58) * 0.94 + vec3(0.04, 0.03, 0.02);
                    return clamp(adjustContrast(faded, 0.92), 0.0, 1.0);
                } else if (mode == 7) {
                    // Drama
                    vec3 graded = adjustContrast(adjustSaturation(c, 0.84), 1.32);
                    float dist = distance(vTexSamplingCoord, vec2(0.5, 0.5));
                    float vig = smoothstep(0.88, 0.32, dist);
                    return clamp(graded * mix(0.62, 1.0, vig), 0.0, 1.0);
                }
                return c;
            }

            void main() {
                vec4 src = texture2D(uTexSampler, vTexSamplingCoord);
                vec3 filtered = src.rgb;

                if (uHasLut == 1) {
                    filtered = sampleCubeLut(src.rgb);
                } else if (uBasicMode > 0) {
                    filtered = applyBasicPreset(src.rgb, uBasicMode);
                }

                vec3 finalRgb = mix(src.rgb, filtered, clamp(uIntensity, 0.0, 1.0));
                gl_FragColor = vec4(finalRgb, src.a);
            }
        """
    }
}
