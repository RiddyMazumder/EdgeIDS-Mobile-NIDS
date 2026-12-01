package com.research.edgeids.telemetry

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CsvReportItem(
    val file: File,
    val name: String,
    val sizeKb: Long,
    val lastModifiedFormatted: String,
    val recordCount: Int,
    val deviceTag: String
)

object CsvReportManager {

    private const val TAG = "CsvReportManager"

    /**
     * Scans for all benchmark CSV files in the app's external files directory.
     * Guaranteed to maintain one report per device.
     */
    fun listReports(context: Context): List<CsvReportItem> {
        val benchmarksDir = File(context.getExternalFilesDir(null), "benchmarks")
        if (!benchmarksDir.exists() || !benchmarksDir.isDirectory) {
            return emptyList()
        }

        val df = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val files = benchmarksDir.listFiles { f -> f.isFile && f.extension.lowercase() == "csv" } ?: emptyArray()

        return files.sortedByDescending { it.lastModified() }.map { f ->
            val lines = try { f.readLines() } catch (e: Exception) { emptyList() }
            val recordCount = (lines.size - 1).coerceAtLeast(0)
            val deviceTag = parseDeviceTag(f.name)

            CsvReportItem(
                file = f,
                name = f.name,
                sizeKb = (f.length() / 1024).coerceAtLeast(1L),
                lastModifiedFormatted = df.format(Date(f.lastModified())),
                recordCount = recordCount,
                deviceTag = deviceTag
            )
        }
    }

    private fun parseDeviceTag(filename: String): String {
        return try {
            val name = filename.removeSuffix(".csv")
            when {
                name.startsWith("Benchmark_") -> name.removePrefix("Benchmark_").replace("_", " ")
                name.startsWith("Comparative_Summary_") -> "Summary (" + name.removePrefix("Comparative_Summary_").replace("_", " ") + ")"
                name.startsWith("Q1_Benchmark_") -> name.removePrefix("Q1_Benchmark_").replace("_", " ")
                name.startsWith("Q1_Comparative_Summary_") -> "Summary (" + name.removePrefix("Q1_Comparative_Summary_").replace("_", " ") + ")"
                name.startsWith("Live_Telemetry_") -> "Live (" + name.removePrefix("Live_Telemetry_").replace("_", " ") + ")"
                else -> name.replace("_", " ")
            }
        } catch (e: Exception) {
            "Device Benchmark"
        }
    }

    /**
     * Shares the CSV file via system Intent Chooser (Save to Drive, Email, Bluetooth, etc.).
     */
    fun shareReport(context: Context, file: File) {
        try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/comma-separated-values"
                putExtra(Intent.EXTRA_SUBJECT, "EdgeIDS Benchmark CSV - ${file.name}")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Save or Share Benchmark CSV"))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to share CSV: ${e.message}", e)
            Toast.makeText(context, "Error sharing CSV: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Copies / Exports the CSV directly into the public Downloads directory without duplicate clutter.
     */
    fun saveToDownloads(context: Context, file: File): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Delete existing duplicate in MediaStore if already present
                try {
                    val resolver = context.contentResolver
                    val uri = MediaStore.Downloads.EXTERNAL_CONTENT_URI
                    val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ?"
                    val selectionArgs = arrayOf(file.name)
                    resolver.delete(uri, selection, selectionArgs)
                } catch (ignored: Exception) {}

                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                    put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/EdgeIDS_Benchmarks")
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        FileInputStream(file).use { input ->
                            input.copyTo(out)
                        }
                    }
                    Toast.makeText(context, "Saved to Downloads/EdgeIDS_Benchmarks/${file.name}", Toast.LENGTH_LONG).show()
                    true
                } else {
                    false
                }
            } else {
                val publicDownloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val targetDir = File(publicDownloads, "EdgeIDS_Benchmarks").apply { mkdirs() }
                val destFile = File(targetDir, file.name)
                FileInputStream(file).use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
                Toast.makeText(context, "Saved to ${destFile.absolutePath}", Toast.LENGTH_LONG).show()
                true
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to export CSV: ${e.message}", e)
            Toast.makeText(context, "Export error: ${e.message}", Toast.LENGTH_LONG).show()
            false
        }
    }

    /**
     * Deletes a report file.
     */
    fun deleteReport(file: File): Boolean {
        return try {
            file.delete()
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Reads a short preview of the CSV report.
     */
    fun getPreview(file: File, maxLines: Int = 18): String {
        return try {
            file.bufferedReader().useLines { lines ->
                lines.take(maxLines).joinToString("\n")
            }
        } catch (e: Exception) {
            "Unable to read file: ${e.message}"
        }
    }
}
