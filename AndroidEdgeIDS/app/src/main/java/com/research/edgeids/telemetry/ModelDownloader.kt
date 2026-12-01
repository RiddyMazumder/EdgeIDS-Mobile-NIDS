package com.research.edgeids.telemetry

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

/**
 * EdgeIDS Automatic Model Downloader & Manager.
 * Downloads ONNX model weights from GitHub Release on first launch,
 * extracts them into app storage, and provides instant offline fallbacks.
 */
class ModelDownloader(private val context: Context) {

    companion object {
        private const val TAG = "ModelDownloader"
        private const val PREF_NAME = "edgeids_prefs"
        private const val KEY_MODELS_INITIALIZED = "models_initialized"

        // Primary GitHub Release download URL for models archive
        private const val PRIMARY_DOWNLOAD_URL =
            "https://github.com/RiddyMazumder/EdgeIDS-Mobile-NIDS/releases/download/v1.0.0/models.zip"

        // Fallback download URL
        private const val FALLBACK_DOWNLOAD_URL =
            "https://raw.githubusercontent.com/RiddyMazumder/EdgeIDS-Mobile-NIDS/main/models.zip"
    }

    private val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun isModelsInstalled(): Boolean {
        val extModelsDir = File(context.getExternalFilesDir(null), "models")
        return extModelsDir.exists() && (extModelsDir.walkTopDown().any { it.isFile && it.extension.equals("onnx", ignoreCase = true) })
    }

    suspend fun autoDownloadAndInstallModels(
        onProgress: (downloadedBytes: Long, totalBytes: Long, message: String) -> Unit,
        onComplete: (success: Boolean, installedCount: Int) -> Unit
    ) = withContext(Dispatchers.IO) {
        val targetDir = File(context.getExternalFilesDir(null), "models").apply { mkdirs() }

        // 1. Check if models are already installed
        val existingOnnx = targetDir.walkTopDown().filter { it.isFile && it.extension.equals("onnx", ignoreCase = true) }.toList()
        if (existingOnnx.isNotEmpty()) {
            Log.i(TAG, "Models already present on device (${existingOnnx.size} ONNX files found).")
            prefs.edit().putBoolean(KEY_MODELS_INITIALIZED, true).apply()
            withContext(Dispatchers.Main) { onComplete(true, existingOnnx.size) }
            return@withContext
        }

        // 2. Try network download from GitHub Releases
        val urls = listOf(PRIMARY_DOWNLOAD_URL, FALLBACK_DOWNLOAD_URL)
        var downloadedZipFile: File? = null

        for (urlStr in urls) {
            try {
                withContext(Dispatchers.Main) { onProgress(0, 0, "Connecting to model repository...") }
                val tempZip = File(context.cacheDir, "temp_models.zip")
                if (tempZip.exists()) tempZip.delete()

                val url = URL(urlStr)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000
                    readTimeout = 30000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "EdgeIDS-Android-App/1.0")
                }

                if (conn.responseCode in 200..299) {
                    val totalLength = conn.contentLengthLong
                    conn.inputStream.use { input ->
                        FileOutputStream(tempZip).use { output ->
                            val buffer = ByteArray(8192)
                            var read: Int
                            var totalRead = 0L
                            while (input.read(buffer).also { read = it } != -1) {
                                output.write(buffer, 0, read)
                                totalRead += read
                                withContext(Dispatchers.Main) {
                                    val mbRead = totalRead / (1024 * 1024.0)
                                    val mbTotal = totalLength / (1024 * 1024.0)
                                    val msg = if (totalLength > 0) {
                                        String.format("Downloading ONNX models: %.1f MB / %.1f MB", mbRead, mbTotal)
                                    } else {
                                        String.format("Downloading ONNX models: %.1f MB", mbRead)
                                    }
                                    onProgress(totalRead, totalLength, msg)
                                }
                            }
                        }
                    }
                    downloadedZipFile = tempZip
                    break
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed downloading from $urlStr: ${e.message}")
            }
        }

        // 3. Extract downloaded ZIP archive if present
        if (downloadedZipFile != null && downloadedZipFile.exists() && downloadedZipFile.length() > 0) {
            try {
                withContext(Dispatchers.Main) { onProgress(0, 0, "Extracting ONNX model weights...") }
                val installedCount = extractZip(downloadedZipFile, targetDir)
                downloadedZipFile.delete()

                prefs.edit().putBoolean(KEY_MODELS_INITIALIZED, true).apply()
                Log.i(TAG, "Successfully extracted $installedCount ONNX models!")
                withContext(Dispatchers.Main) { onComplete(true, installedCount) }
                return@withContext
            } catch (e: Exception) {
                Log.e(TAG, "Error extracting model ZIP: ${e.message}", e)
            }
        }

        // 4. Offline fallback: install bundled asset models
        Log.w(TAG, "Network download unavailable. Extracting bundled offline model weights...")
        withContext(Dispatchers.Main) { onProgress(0, 0, "Installing bundled offline models...") }
        val bundledCount = installBundledModels(targetDir)
        prefs.edit().putBoolean(KEY_MODELS_INITIALIZED, true).apply()

        withContext(Dispatchers.Main) { onComplete(true, bundledCount) }
    }

    private fun extractZip(zipFile: File, destDir: File): Int {
        var count = 0
        ZipInputStream(BufferedInputStream(zipFile.inputStream())).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val outFile = File(destDir, entry.name)
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { out ->
                        zip.copyTo(out)
                    }
                    if (outFile.extension.equals("onnx", ignoreCase = true)) {
                        count++
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return count
    }

    private fun installBundledModels(destDir: File): Int {
        var count = 0
        try {
            val assetModels = context.assets.list("models") ?: emptyArray()
            for (modelName in assetModels) {
                if (modelName.endsWith(".onnx", ignoreCase = true)) {
                    val outFile = File(destDir, modelName)
                    context.assets.open("models/$modelName").use { input ->
                        FileOutputStream(outFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    count++
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed installing bundled models: ${e.message}")
        }
        return count
    }
}
