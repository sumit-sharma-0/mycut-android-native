package com.mycut.nativeeditor

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class StoreLutItem(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val lutUrl: String,
    val sizeBytes: Long,
    val defaultIntensity: Float
)

data class DownloadedLut(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val localPath: String,
    val sizeBytes: Long,
    val lutSize: Int,
    val defaultIntensity: Float
)

class LutStoreRepository(private val context: Context) {

    companion object {
        const val CATALOG_URL =
            "https://raw.githubusercontent.com/sumit-sharma-0/mycut-lut-library-/main/filters/catalog.json"
        private const val BASE_URL =
            "https://raw.githubusercontent.com/sumit-sharma-0/mycut-lut-library-/main/filters/"
    }

    private val lutDir: File
        get() = File(context.filesDir, "luts").apply { mkdirs() }

    private val manifestFile: File
        get() = File(lutDir, "downloaded_luts.json")

    private val favoritesFile: File
        get() = File(lutDir, "favorite_filters.json")

    suspend fun fetchCatalog(): Result<List<StoreLutItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(CATALOG_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 15_000
                requestMethod = "GET"
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val root = JSONObject(body)
            val filtersArray = root.optJSONArray("filters") ?: JSONArray()
            buildList {
                for (i in 0 until filtersArray.length()) {
                    val obj = filtersArray.getJSONObject(i)
                    val id = obj.getString("id")
                    val rawLutUrl = obj.getString("lutUrl")
                    val resolvedUrl = if (rawLutUrl.startsWith("http", ignoreCase = true)) {
                        rawLutUrl
                    } else {
                        BASE_URL + rawLutUrl.trimStart('/')
                    }
                    val effectObj = obj.optJSONObject("effect")
                    val defaultIntensity = ((effectObj?.optDouble("intensity", 100.0) ?: 100.0) / 100.0)
                        .toFloat()
                        .coerceIn(0f, 1f)

                    add(
                        StoreLutItem(
                            id = id,
                            name = obj.optString("name", id),
                            category = obj.optString("category", "General"),
                            description = obj.optString("description", ""),
                            lutUrl = resolvedUrl,
                            sizeBytes = obj.optLong("lutSizeBytes", obj.optLong("sizeBytes", 0L)),
                            defaultIntensity = defaultIntensity
                        )
                    )
                }
            }
        }
    }

    fun loadDownloadedLuts(): List<DownloadedLut> {
        if (!manifestFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(manifestFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val path = obj.getString("localPath")
                    if (File(path).exists()) {
                        add(
                            DownloadedLut(
                                id = obj.getString("id"),
                                name = obj.getString("name"),
                                category = obj.optString("category", "LUT"),
                                description = obj.optString("description", ""),
                                localPath = path,
                                sizeBytes = obj.optLong("sizeBytes", File(path).length()),
                                lutSize = obj.optInt("lutSize", 17),
                                defaultIntensity = obj.optDouble("defaultIntensity", 1.0).toFloat()
                            )
                        )
                    }
                }
            }
        }.getOrElse { emptyList() }
    }

    suspend fun downloadAndCacheLut(
        item: StoreLutItem,
        onProgress: (Float) -> Unit
    ): Result<DownloadedLut> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(0.02f)
            val conn = (URL(item.lutUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 20_000
                requestMethod = "GET"
            }

            val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: item.sizeBytes
            val buffer = ByteArray(8192)
            val output = ByteArrayOutputStream()
            var downloaded = 0L

            conn.inputStream.use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    output.write(buffer, 0, read)
                    downloaded += read
                    if (totalBytes > 0L) {
                        onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0.02f, 0.95f))
                    }
                }
            }
            conn.disconnect()

            val rawText = output.toString(Charsets.UTF_8.name())
            val parsed = CubeLutParser.parse(rawText).getOrThrow()

            val safeId = item.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val targetFile = File(lutDir, "$safeId.cube")
            targetFile.writeText(rawText, Charsets.UTF_8)

            val downloadedEntry = DownloadedLut(
                id = item.id,
                name = item.name,
                category = item.category,
                description = item.description,
                localPath = targetFile.absolutePath,
                sizeBytes = targetFile.length(),
                lutSize = parsed.size,
                defaultIntensity = item.defaultIntensity
            )

            val updated = loadDownloadedLuts()
                .filterNot { it.id == downloadedEntry.id } + downloadedEntry
            saveManifest(updated)
            onProgress(1.0f)
            downloadedEntry
        }
    }

    fun deleteDownloadedLut(id: String): List<DownloadedLut> {
        val current = loadDownloadedLuts()
        val target = current.firstOrNull { it.id == id }
        if (target != null) {
            runCatching { File(target.localPath).delete() }
        }
        val remaining = current.filterNot { it.id == id }
        saveManifest(remaining)
        return remaining
    }

    fun loadFavoriteKeys(): Set<String> {
        if (!favoritesFile.exists()) return emptySet()
        return runCatching {
            val arr = JSONArray(favoritesFile.readText())
            buildSet {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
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

    private fun saveManifest(items: List<DownloadedLut>) {
        val arr = JSONArray()
        items.forEach { lut ->
            arr.put(
                JSONObject().apply {
                    put("id", lut.id)
                    put("name", lut.name)
                    put("category", lut.category)
                    put("description", lut.description)
                    put("localPath", lut.localPath)
                    put("sizeBytes", lut.sizeBytes)
                    put("lutSize", lut.lutSize)
                    put("defaultIntensity", lut.defaultIntensity.toDouble())
                }
            )
        }
        manifestFile.writeText(arr.toString(2), Charsets.UTF_8)
    }
}
