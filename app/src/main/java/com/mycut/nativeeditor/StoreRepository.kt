package com.mycut.nativeeditor

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class StoreCatalogItem(
    val storeKind: StoreKind,
    val id: String,
    val name: String,
    val category: String,
    val version: String,
    val description: String,
    val sizeBytes: Long,
    val thumbnailUrl: String?,
    val downloadUrl: String,
    val effectKind: String? = null,
    val defaultIntensity: Float = 0.85f,
    val assetEncoding: String? = null,
    val durationSec: Float = 0f,
    val bpm: Int = 0
)

data class DownloadedStoreItem(
    val storeKind: StoreKind,
    val id: String,
    val name: String,
    val category: String,
    val version: String,
    val description: String,
    val localPath: String,
    val thumbnailPath: String?,
    val sizeBytes: Long,
    val effectKind: String? = null,
    val defaultIntensity: Float = 0.85f,
    val durationSec: Float = 0f,
    val bpm: Int = 0
)

/**
 * Unified online Store & offline cache repository for Filters (.cube), Effects (.json),
 * Stickers (.svg), and Audio (.b64 -> .mp3) matching `sumit-sharma-0/mycut-lut-library-`.
 */
class StoreRepository(private val context: Context) {

    private val storeRoot: File
        get() = File(context.filesDir, "mycut_store").apply { mkdirs() }

    private val catalogCacheDir: File
        get() = File(context.cacheDir, "mycut_catalog_cache").apply { mkdirs() }

    private val endpointsFile: File
        get() = File(storeRoot, "endpoints.json")

    private val favoritesFile: File
        get() = File(storeRoot, "favorites.json")

    fun loadEndpoints(): Map<StoreKind, String> {
        val defaults = StoreKind.entries.associateWith { it.defaultEndpoint }.toMutableMap()
        if (!endpointsFile.exists()) return defaults
        runCatching {
            val obj = JSONObject(endpointsFile.readText())
            StoreKind.entries.forEach { kind ->
                val custom = obj.optString(kind.id, "")
                if (custom.startsWith("http")) defaults[kind] = custom
            }
        }
        return defaults
    }

    fun saveEndpoint(kind: StoreKind, url: String): Map<StoreKind, String> {
        val updated = loadEndpoints().toMutableMap()
        updated[kind] = url.trim().takeIf { it.startsWith("http") } ?: kind.defaultEndpoint
        val obj = JSONObject()
        updated.forEach { (k, v) -> obj.put(k.id, v) }
        endpointsFile.writeText(obj.toString(2), Charsets.UTF_8)
        return updated
    }

    suspend fun fetchCatalog(
        kind: StoreKind,
        endpointUrl: String? = null
    ): Result<List<StoreCatalogItem>> = withContext(Dispatchers.IO) {
        val resolvedEndpoint = endpointUrl?.trim()?.takeIf { it.startsWith("http") }
            ?: loadEndpoints()[kind]
            ?: kind.defaultEndpoint
        val cacheFile = File(catalogCacheDir, "${kind.id}.json")

        runCatching {
            val conn = (URL(resolvedEndpoint).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 15_000
                requestMethod = "GET"
            }
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code")
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            cacheFile.writeText(body, Charsets.UTF_8)
            parseCatalog(kind, resolvedEndpoint, body)
        }.recoverCatching { err ->
            if (cacheFile.exists()) {
                parseCatalog(kind, resolvedEndpoint, cacheFile.readText())
            } else {
                throw err
            }
        }
    }

    fun loadDownloaded(kind: StoreKind): List<DownloadedStoreItem> {
        val manifest = File(File(storeRoot, kind.id), "manifest.json")
        if (!manifest.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(manifest.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val path = obj.getString("localPath")
                    if (File(path).exists()) {
                        add(
                            DownloadedStoreItem(
                                storeKind = kind,
                                id = obj.getString("id"),
                                name = obj.optString("name", obj.getString("id")),
                                category = obj.optString("category", "General"),
                                version = obj.optString("version", "1.0.0"),
                                description = obj.optString("description", ""),
                                localPath = path,
                                thumbnailPath = obj.optString("thumbnailPath", "").takeIf { it.isNotBlank() && File(it).exists() },
                                sizeBytes = obj.optLong("sizeBytes", File(path).length()),
                                effectKind = obj.optString("effectKind", "").takeIf { it.isNotBlank() },
                                defaultIntensity = obj.optDouble("defaultIntensity", 0.85).toFloat(),
                                durationSec = obj.optDouble("durationSec", 0.0).toFloat(),
                                bpm = obj.optInt("bpm", 0)
                            )
                        )
                    }
                }
            }
        }.getOrElse { emptyList() }
    }

    suspend fun downloadItem(
        item: StoreCatalogItem,
        onProgress: (Float) -> Unit
    ): Result<DownloadedStoreItem> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(0.05f)
            val kindDir = File(storeRoot, item.storeKind.id).apply { mkdirs() }
            val safeId = item.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")

            val rawBytes = downloadBytes(item.downloadUrl, item.sizeBytes) { p ->
                onProgress(p * 0.85f)
            }

            val isBase64Audio = item.assetEncoding.equals("base64", ignoreCase = true) ||
                item.downloadUrl.endsWith(".b64", ignoreCase = true)

            val ext = when {
                isBase64Audio -> "mp3"
                item.storeKind == StoreKind.FILTERS -> "cube"
                item.storeKind == StoreKind.STICKERS -> "svg"
                else -> item.downloadUrl.substringBefore('?').substringAfterLast('.', "json").take(6)
            }

            val finalBytes: ByteArray = when {
                isBase64Audio -> {
                    val b64 = String(rawBytes, Charsets.UTF_8).replace(Regex("\\s+"), "")
                    Base64.decode(b64, Base64.DEFAULT)
                }
                item.storeKind == StoreKind.FILTERS -> {
                    val text = String(rawBytes, Charsets.UTF_8)
                    CubeLutParser.parse(text).getOrThrow()
                    rawBytes
                }
                else -> rawBytes
            }

            val targetFile = File(kindDir, "$safeId.$ext")
            targetFile.writeBytes(finalBytes)

            var parsedEffectKind = item.effectKind
            var parsedIntensity = item.defaultIntensity
            if (item.storeKind == StoreKind.EFFECTS) {
                runCatching {
                    val cfg = JSONObject(String(finalBytes, Charsets.UTF_8))
                    if (cfg.has("kind")) parsedEffectKind = cfg.optString("kind", parsedEffectKind)
                    if (cfg.has("intensity")) {
                        parsedIntensity = (cfg.optDouble("intensity", 80.0) / 100.0).toFloat().coerceIn(0f, 1f)
                    }
                }
            }

            // Cache SVG thumbnail offline if provided
            var thumbPath: String? = null
            if (!item.thumbnailUrl.isNullOrBlank()) {
                runCatching {
                    val thumbBytes = downloadBytes(item.thumbnailUrl, 2048L) {}
                    val thumbFile = File(kindDir, "${safeId}_thumb.svg")
                    thumbFile.writeBytes(thumbBytes)
                    thumbPath = thumbFile.absolutePath
                }
            }

            onProgress(0.96f)
            val entry = DownloadedStoreItem(
                storeKind = item.storeKind,
                id = item.id,
                name = item.name,
                category = item.category,
                version = item.version,
                description = item.description,
                localPath = targetFile.absolutePath,
                thumbnailPath = thumbPath,
                sizeBytes = targetFile.length(),
                effectKind = parsedEffectKind,
                defaultIntensity = parsedIntensity,
                durationSec = item.durationSec,
                bpm = item.bpm
            )

            val updated = loadDownloaded(item.storeKind).filterNot { it.id == entry.id } + entry
            saveManifest(item.storeKind, updated)
            onProgress(1.0f)
            entry
        }
    }

    fun deleteDownloaded(kind: StoreKind, id: String): List<DownloadedStoreItem> {
        val current = loadDownloaded(kind)
        current.firstOrNull { it.id == id }?.let { item ->
            runCatching { File(item.localPath).delete() }
            item.thumbnailPath?.let { runCatching { File(it).delete() } }
        }
        val remaining = current.filterNot { it.id == id }
        saveManifest(kind, remaining)
        return remaining
    }

    fun loadFavoriteKeys(): Set<String> {
        if (!favoritesFile.exists()) return emptySet()
        return runCatching {
            val arr = JSONArray(favoritesFile.readText())
            buildSet { for (i in 0 until arr.length()) add(arr.getString(i)) }
        }.getOrElse { emptySet() }
    }

    fun toggleFavoriteKey(key: String): Set<String> {
        val current = loadFavoriteKeys().toMutableSet()
        if (!current.add(key)) current.remove(key)
        val arr = JSONArray()
        current.forEach { arr.put(it) }
        favoritesFile.writeText(arr.toString(), Charsets.UTF_8)
        return current
    }

    private fun saveManifest(kind: StoreKind, items: List<DownloadedStoreItem>) {
        val manifest = File(File(storeRoot, kind.id), "manifest.json")
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("category", item.category)
                    put("version", item.version)
                    put("description", item.description)
                    put("localPath", item.localPath)
                    put("thumbnailPath", item.thumbnailPath ?: "")
                    put("sizeBytes", item.sizeBytes)
                    put("effectKind", item.effectKind ?: "")
                    put("defaultIntensity", item.defaultIntensity.toDouble())
                    put("durationSec", item.durationSec.toDouble())
                    put("bpm", item.bpm)
                }
            )
        }
        manifest.writeText(arr.toString(2), Charsets.UTF_8)
    }

    private fun downloadBytes(url: String, expectedSize: Long, onProgress: (Float) -> Unit): ByteArray {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 25_000
            requestMethod = "GET"
        }
        val code = conn.responseCode
        if (code !in 200..299) error("Download failed (HTTP $code)")
        val total = conn.contentLengthLong.takeIf { it > 0L } ?: expectedSize
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var readTotal = 0L
        conn.inputStream.use { input ->
            while (true) {
                val r = input.read(buf)
                if (r == -1) break
                out.write(buf, 0, r)
                readTotal += r
                if (total > 0L) {
                    onProgress((readTotal.toFloat() / total.toFloat()).coerceIn(0.05f, 0.98f))
                }
            }
        }
        conn.disconnect()
        return out.toByteArray()
    }

    private fun parseCatalog(kind: StoreKind, endpoint: String, raw: String): List<StoreCatalogItem> {
        val baseUrl = endpoint.substringBeforeLast('/') + "/"
        val root = JSONObject(raw)
        val arr = root.optJSONArray("items") ?: root.optJSONArray("filters") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.getString("id")
                val rawAsset = obj.optString("lutUrl", obj.optString("assetUrl", ""))
                if (rawAsset.isBlank()) continue
                val rawThumb = obj.optString("thumbnailUrl", "").takeIf { it.isNotBlank() }

                val effectObj = obj.optJSONObject("effect")
                val intensityRaw = effectObj?.optDouble("intensity", obj.optDouble("intensity", 85.0))
                    ?: obj.optDouble("intensity", 85.0)

                add(
                    StoreCatalogItem(
                        storeKind = kind,
                        id = id,
                        name = obj.optString("name", id),
                        category = obj.optString("category", "General"),
                        version = obj.optString("version", "1.0.0"),
                        description = obj.optString("description", ""),
                        sizeBytes = obj.optLong("lutSizeBytes", obj.optLong("sizeBytes", 0L)),
                        thumbnailUrl = rawThumb?.let { resolveUrl(baseUrl, it) },
                        downloadUrl = resolveUrl(baseUrl, rawAsset),
                        effectKind = obj.optString("kind", "").takeIf { it.isNotBlank() },
                        defaultIntensity = (intensityRaw / 100.0).toFloat().coerceIn(0f, 1f),
                        assetEncoding = obj.optString("assetEncoding", "").takeIf { it.isNotBlank() },
                        durationSec = obj.optDouble("durationSec", 0.0).toFloat(),
                        bpm = obj.optInt("bpm", 0)
                    )
                )
            }
        }
    }

    private fun resolveUrl(base: String, rel: String): String {
        return if (rel.startsWith("http", ignoreCase = true)) rel else base + rel.trimStart('/')
    }
}
