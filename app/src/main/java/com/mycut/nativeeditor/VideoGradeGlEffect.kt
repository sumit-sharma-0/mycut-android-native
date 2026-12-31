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
 * Unified Media3 GPU [GlEffect] powering BOTH live ExoPlayer preview and Transformer MP4 export:
 * - Crop Zoom/Pan & Horizontal Flip
 * - 14 Adjust & Colour sliders (Brightness, Contrast, Saturation, Brilliance, Sharpen, Clarity, Hue,
 *   Exposure, Highlights, Shadows, Temperature, Tint, Vignette, Fade)
 * - Basic presets & 3D `.cube` LUTs with 0%..100% intensity blending
 * - Animated Store Effects (Film Grain, Dream Glow, Camera Shake, Glitch RGB, Light Leak, Vignette Pulse)
 * - Transitions (Fade In, Flash, Zoom Pop)
 */
@OptIn(UnstableApi::class)
class VideoGradeGlEffect(
    private val gradeProvider: () -> ActiveGradeSpec
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return VideoGradeShaderProgram(useHdr = useHdr, gradeProvider = gradeProvider)
    }

    private class VideoGradeShaderProgram(
        useHdr: Boolean,
        private val gradeProvider: () -> ActiveGradeSpec
    ) : BaseGlShaderProgram(useHdr, /* inputTexturePoolCapacity= */ 1) {

        private val glProgram: GlProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        private var cubeTexId: Int = 0
        private var loadedLutPath: String? = null
        private var loadedLutSize: Int = 0
        private var frameWidth: Int = 1
        private var frameHeight: Int = 1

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
            frameWidth = inputWidth.coerceAtLeast(1)
            frameHeight = inputHeight.coerceAtLeast(1)
            return Size(frameWidth, frameHeight)
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            try {
                val spec = gradeProvider()
                val filter = spec.filter
                val filterIntensity = spec.filterIntensity.coerceIn(0f, 1f)
                val adj = spec.adjustments
                val crop = spec.crop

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

                val timeSec = presentationTimeUs / 1_000_000f
                val transDurSec = (spec.transitionDurationMs.coerceAtLeast(100L)) / 1000f
                val transProg = if (spec.transitionStyle != TransitionStyle.NONE) {
                    (timeSec / transDurSec).coerceIn(0f, 1f)
                } else {
                    1f
                }

                glProgram.use()
                glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
                glProgram.setSamplerTexIdUniform("uCubeLut", cubeTexId, 1)
                glProgram.setFloatsUniform("uTexelSize", floatArrayOf(1f / frameWidth, 1f / frameHeight))
                glProgram.setFloatUniform("uTimeSec", timeSec)

                // Crop & Flip
                glProgram.setFloatUniform("uCropZoom", crop.zoom.coerceIn(1f, 3f))
                glProgram.setFloatsUniform(
                    "uCropPan",
                    floatArrayOf(crop.panX.coerceIn(-0.5f, 0.5f), crop.panY.coerceIn(-0.5f, 0.5f))
                )
                glProgram.setIntUniform("uFlipH", if (spec.flipHorizontal) 1 else 0)

                // Adjust & Colour sliders
                glProgram.setFloatUniform("uBrightness", (adj.brightness / 100f).coerceIn(-1f, 1f))
                glProgram.setFloatUniform("uContrast", (adj.contrast / 100f).coerceIn(-1f, 1f))
                glProgram.setFloatUniform("uSaturation", (adj.saturation / 100f).coerceIn(-1f, 1f))
                glProgram.setFloatUniform("uBrilliance", (adj.brilliance / 100f).coerceIn(-1f, 1f))
                glProgram.setFloatUniform("uSharpen", (adj.sharpen / 100f).coerceIn(-1f, 1f))
                glProgram.setFloatUniform("uClarity", (adj.clarity / 100f).coerceIn(-1f, 1f))
                glProgram.setFloatUniform("uHue", (adj.hue / 100f).coerceIn(-1f, 1f))
                glProgram.setFloatUniform("uExposure", (adj.exposure / 100f).coerceIn(-1f, 1f))
                glProgram.setFloatUniform("uHighlights", (adj.highlights / 100f).coerceIn(-1f, 1f))
                glProgram.setFloatUniform("uShadows", (adj.shadows / 100f).coerceIn(-1f, 1f))
                glProgram.setFloatUniform("uTemperature", (adj.temperature / 100f).coerceIn(-1f, 1f))
                glProgram.setFloatUniform("uTint", (adj.tint / 100f).coerceIn(-1f, 1f))
                glProgram.setFloatUniform("uVignette", (adj.vignette / 100f).coerceIn(-1f, 1f))
                glProgram.setFloatUniform("uFade", (adj.fade / 100f).coerceIn(-1f, 1f))

                // Filter & 3D LUT
                glProgram.setIntUniform("uBasicMode", basicMode)
                glProgram.setIntUniform("uHasLut", if (lutPath != null && loadedLutSize >= 2) 1 else 0)
                glProgram.setFloatUniform("uLutSize", loadedLutSize.toFloat().coerceAtLeast(2f))
                glProgram.setFloatUniform("uFilterIntensity", filterIntensity)

                // Store / Basic Effects
                glProgram.setIntUniform("uFxMode", spec.effect.kind.shaderMode)
                glProgram.setFloatUniform("uFxIntensity", spec.effect.intensity.coerceIn(0f, 1f))

                // Transition
                glProgram.setIntUniform("uTransMode", spec.transitionStyle.shaderMode)
                glProgram.setFloatUniform("uTransProg", transProg)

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
            uniform vec2 uTexelSize;
            uniform float uTimeSec;

            uniform float uCropZoom;
            uniform vec2 uCropPan;
            uniform int uFlipH;

            uniform float uBrightness;
            uniform float uContrast;
            uniform float uSaturation;
            uniform float uBrilliance;
            uniform float uSharpen;
            uniform float uClarity;
            uniform float uHue;
            uniform float uExposure;
            uniform float uHighlights;
            uniform float uShadows;
            uniform float uTemperature;
            uniform float uTint;
            uniform float uVignette;
            uniform float uFade;

            uniform int uBasicMode;
            uniform int uHasLut;
            uniform float uLutSize;
            uniform float uFilterIntensity;

            uniform int uFxMode;
            uniform float uFxIntensity;

            uniform int uTransMode;
            uniform float uTransProg;

            varying vec2 vTexSamplingCoord;

            float hash(vec2 p) {
                return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
            }

            vec3 adjustSaturation(vec3 c, float sat) {
                float lum = dot(c, vec3(0.2126, 0.7152, 0.0722));
                return clamp(mix(vec3(lum), c, sat), 0.0, 1.0);
            }

            vec3 adjustContrast(vec3 c, float contrast) {
                return clamp((c - 0.5) * contrast + 0.5, 0.0, 1.0);
            }

            vec3 rotateHue(vec3 c, float angleRad) {
                float cosA = cos(angleRad);
                float sinA = sin(angleRad);
                vec3 k = vec3(0.57735);
                return clamp(
                    c * cosA + cross(k, c) * sinA + k * dot(k, c) * (1.0 - cosA),
                    0.0,
                    1.0
                );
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

            vec3 applyBasicPreset(vec3 c, int mode, vec2 uv) {
                if (mode == 1) {
                    return adjustContrast(adjustSaturation(c, 1.06), 1.04);
                } else if (mode == 2) {
                    return adjustContrast(adjustSaturation(c, 1.42), 1.14);
                } else if (mode == 3) {
                    vec3 warmed = clamp(c * vec3(1.10, 1.02, 0.88) + vec3(0.02, 0.0, -0.02), 0.0, 1.0);
                    return adjustContrast(adjustSaturation(warmed, 1.12), 1.05);
                } else if (mode == 4) {
                    vec3 cooled = clamp(c * vec3(0.90, 0.99, 1.14) + vec3(-0.02, 0.0, 0.02), 0.0, 1.0);
                    return adjustContrast(adjustSaturation(cooled, 1.05), 1.06);
                } else if (mode == 5) {
                    float lum = dot(c, vec3(0.299, 0.587, 0.114));
                    return adjustContrast(vec3(lum), 1.18);
                } else if (mode == 6) {
                    vec3 sepia = vec3(
                        dot(c, vec3(0.393, 0.769, 0.189)),
                        dot(c, vec3(0.349, 0.686, 0.168)),
                        dot(c, vec3(0.272, 0.534, 0.131))
                    );
                    vec3 faded = mix(c, sepia, 0.58) * 0.94 + vec3(0.04, 0.03, 0.02);
                    return clamp(adjustContrast(faded, 0.92), 0.0, 1.0);
                } else if (mode == 7) {
                    vec3 graded = adjustContrast(adjustSaturation(c, 0.84), 1.32);
                    float dist = distance(uv, vec2(0.5, 0.5));
                    float vig = smoothstep(0.88, 0.32, dist);
                    return clamp(graded * mix(0.62, 1.0, vig), 0.0, 1.0);
                }
                return c;
            }

            void main() {
                vec2 uv = vTexSamplingCoord;
                if (uFlipH == 1) {
                    uv.x = 1.0 - uv.x;
                }

                float effZoom = uCropZoom;
                if (uTransMode == 3 && uTransProg < 1.0) {
                    effZoom *= mix(1.22, 1.0, uTransProg);
                }

                uv = (uv - 0.5) / max(effZoom, 1.0) + 0.5 + uCropPan;

                if (uFxMode == 3 && uFxIntensity > 0.01) {
                    float amt = uFxIntensity * 0.016;
                    uv.x += sin(uTimeSec * 41.0) * amt;
                    uv.y += cos(uTimeSec * 33.0) * amt;
                }

                uv = clamp(uv, vec2(0.0), vec2(1.0));
                vec4 src = texture2D(uTexSampler, uv);
                vec3 rgb = src.rgb;

                if (uFxMode == 1 && uFxIntensity > 0.01) {
                    float shift = uFxIntensity * 0.02 * (0.5 + 0.5 * sin(uTimeSec * 24.0 + uv.y * 22.0));
                    float r = texture2D(uTexSampler, clamp(uv + vec2(shift, 0.0), 0.0, 1.0)).r;
                    float b = texture2D(uTexSampler, clamp(uv - vec2(shift, 0.0), 0.0, 1.0)).b;
                    rgb = vec3(r, rgb.g, b);
                }

                if (abs(uSharpen) > 0.005 || abs(uClarity) > 0.005) {
                    vec2 step = uTexelSize * (abs(uClarity) > 0.005 ? 2.2 : 1.0);
                    vec3 blur = (
                        texture2D(uTexSampler, clamp(uv + vec2(step.x, 0.0), 0.0, 1.0)).rgb +
                        texture2D(uTexSampler, clamp(uv - vec2(step.x, 0.0), 0.0, 1.0)).rgb +
                        texture2D(uTexSampler, clamp(uv + vec2(0.0, step.y), 0.0, 1.0)).rgb +
                        texture2D(uTexSampler, clamp(uv - vec2(0.0, step.y), 0.0, 1.0)).rgb
                    ) * 0.25;
                    vec3 detail = rgb - blur;
                    rgb = clamp(rgb + detail * (uSharpen * 1.15), 0.0, 1.0);
                    float lum = dot(rgb, vec3(0.2126, 0.7152, 0.0722));
                    float midMask = 1.0 - abs(lum * 2.0 - 1.0);
                    rgb = clamp(rgb + detail * (uClarity * 0.9 * midMask), 0.0, 1.0);
                }

                if (abs(uExposure) > 0.005) {
                    rgb = clamp(rgb * pow(2.0, uExposure * 1.15), 0.0, 1.0);
                }

                if (abs(uBrilliance) > 0.005 || abs(uHighlights) > 0.005 || abs(uShadows) > 0.005) {
                    float lum = dot(rgb, vec3(0.2126, 0.7152, 0.0722));
                    float weight = (1.0 - lum) * 0.55 + 0.15;
                    rgb = clamp(rgb + uBrilliance * weight * 0.35, 0.0, 1.0);
                    rgb = clamp(rgb + uShadows * (1.0 - smoothstep(0.0, 0.55, lum)) * 0.3, 0.0, 1.0);
                    rgb = clamp(rgb + uHighlights * smoothstep(0.45, 1.0, lum) * 0.3, 0.0, 1.0);
                }

                if (abs(uBrightness) > 0.005) {
                    rgb = clamp(rgb + uBrightness * 0.35, 0.0, 1.0);
                }
                if (abs(uContrast) > 0.005) {
                    rgb = adjustContrast(rgb, 1.0 + uContrast * 0.75);
                }
                if (abs(uSaturation) > 0.005) {
                    rgb = adjustSaturation(rgb, 1.0 + uSaturation);
                }
                if (abs(uTemperature) > 0.005 || abs(uTint) > 0.005) {
                    rgb.r = clamp(rgb.r + uTemperature * 0.14 + uTint * 0.06, 0.0, 1.0);
                    rgb.g = clamp(rgb.g - uTint * 0.08, 0.0, 1.0);
                    rgb.b = clamp(rgb.b - uTemperature * 0.14 + uTint * 0.06, 0.0, 1.0);
                }
                if (abs(uHue) > 0.005) {
                    rgb = rotateHue(rgb, uHue * 3.14159265);
                }

                if (uFade > 0.005) {
                    rgb = clamp(mix(rgb, vec3(0.18) + rgb * 0.78, uFade * 0.75), 0.0, 1.0);
                }
                if (uVignette > 0.005) {
                    float d = distance(uv, vec2(0.5, 0.5));
                    float vig = smoothstep(0.9, 0.28, d);
                    rgb = clamp(rgb * mix(1.0 - uVignette * 0.75, 1.0, vig), 0.0, 1.0);
                }

                vec3 filtered = rgb;
                if (uHasLut == 1) {
                    filtered = sampleCubeLut(rgb);
                } else if (uBasicMode > 0) {
                    filtered = applyBasicPreset(rgb, uBasicMode, uv);
                }
                rgb = mix(rgb, filtered, clamp(uFilterIntensity, 0.0, 1.0));

                if (uFxMode == 5 && uFxIntensity > 0.01) {
                    vec2 gstep = uTexelSize * 4.0;
                    vec3 bloom = (
                        texture2D(uTexSampler, clamp(uv + vec2(gstep.x, gstep.y), 0.0, 1.0)).rgb +
                        texture2D(uTexSampler, clamp(uv - vec2(gstep.x, gstep.y), 0.0, 1.0)).rgb +
                        texture2D(uTexSampler, clamp(uv + vec2(-gstep.x, gstep.y), 0.0, 1.0)).rgb +
                        texture2D(uTexSampler, clamp(uv + vec2(gstep.x, -gstep.y), 0.0, 1.0)).rgb
                    ) * 0.25;
                    float lum = dot(bloom, vec3(0.2126, 0.7152, 0.0722));
                    rgb = clamp(rgb + bloom * smoothstep(0.35, 1.0, lum) * uFxIntensity * 0.75, 0.0, 1.0);
                }

                if (uFxMode == 2 && uFxIntensity > 0.01) {
                    float sweep = smoothstep(0.9, 0.0, distance(uv, vec2(0.15 + 0.12 * sin(uTimeSec * 1.4), 0.2)));
                    rgb = clamp(rgb + vec3(1.0, 0.45, 0.12) * sweep * uFxIntensity * 0.65, 0.0, 1.0);
                }

                if (uFxMode == 4 && uFxIntensity > 0.01) {
                    float pulse = 0.5 + 0.5 * sin(uTimeSec * 4.5);
                    float d = distance(uv, vec2(0.5, 0.5));
                    float vig = smoothstep(0.85, 0.25, d);
                    rgb = clamp(rgb * mix(1.0 - uFxIntensity * (0.35 + 0.45 * pulse), 1.0, vig), 0.0, 1.0);
                }

                if (uFxMode == 6 && uFxIntensity > 0.01) {
                    float n = (hash(uv * 512.0 + fract(uTimeSec * 17.0)) - 0.5) * uFxIntensity * 0.22;
                    rgb = clamp(rgb + n, 0.0, 1.0);
                }

                if (uTransMode == 1 && uTransProg < 1.0) {
                    rgb *= uTransProg;
                } else if (uTransMode == 2 && uTransProg < 1.0) {
                    rgb = mix(vec3(1.0), rgb, uTransProg);
                }

                gl_FragColor = vec4(rgb, src.a);
            }
        """
    }
}
