package com.research.edgeids.telemetry

import android.content.Context
import android.util.Log
import java.io.File
import java.io.FileWriter
import java.io.PrintWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * High-Throughput Asynchronous Telemetry Logger.
 * Writes clean, non-fabricated telemetry CSVs to /Android/data/.../files/benchmarks/
 */
class CsvTelemetryLogger(context: Context, modelName: String, activeProvider: String) {

    private val logDir: File = File(context.getExternalFilesDir(null), "benchmarks").apply { mkdirs() }
    private val dev = HardwareProfiler.getDeviceInfo(context)
    private val cleanDevice = "${dev.manufacturer}_${dev.model}".replace("[^a-zA-Z0-9_]".toRegex(), "_")
    private val csvFile: File = File(logDir, "Live_Telemetry_${cleanDevice}.csv")
    private val queue = ConcurrentLinkedQueue<PipelineMetrics>()

    @Volatile
    private var isWriting = true
    private val writerThread: Thread

    init {
        // Write standard CSV header if file doesn't exist
        if (!csvFile.exists()) {
            csvFile.writeText(
                "Packet_Seq,Timestamp_ISO,T_Capture_ms,T_Feature_Extract_ms,T_ONNX_Infer_ms,T_E2E_Total_ms," +
                "Attack_Probability,Is_Attack,Process_RSS_MB,Peak_VmHWM_MB,Native_Heap_MB,Dalvik_PSS_MB," +
                "Page_Size_Bytes,Active_Provider\n"
            )
        }

        writerThread = Thread({
            var writer: PrintWriter? = null
            try {
                writer = PrintWriter(FileWriter(csvFile, true), true)
                while (isWriting || !queue.isEmpty()) {
                    val m = queue.poll()
                    if (m != null) {
                        val isoTime = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS", Locale.US).format(Date())
                        writer.println(
                            "${m.packetSeq},$isoTime,${String.format(Locale.US, "%.4f", m.captureMs)}," +
                            "${String.format(Locale.US, "%.4f", m.featureExtractMs)}," +
                            "${String.format(Locale.US, "%.4f", m.onnxInferMs)}," +
                            "${String.format(Locale.US, "%.4f", m.e2eTotalMs)}," +
                            "${String.format(Locale.US, "%.4f", m.attackProbability)},${m.isAttack}," +
                            "${m.memorySnapshot.rssMb},${m.memorySnapshot.vmHwmMb}," +
                            "${m.memorySnapshot.nativeHeapMb},${m.memorySnapshot.dalvikPssMb}," +
                            "${m.memorySnapshot.pageSizeBytes},\"$activeProvider\""
                        )
                    } else {
                        Thread.sleep(10)
                    }
                }
            } catch (e: Exception) {
                Log.e("CsvLogger", "Error writing telemetry: ${e.message}")
            } finally {
                writer?.close()
            }
        }, "CsvTelemetryWriter").apply { start() }
    }

    fun record(
        captureMs: Double,
        featureExtractMs: Double,
        onnxInferMs: Double,
        e2eTotalMs: Double,
        attackProb: Float,
        isAttack: Boolean,
        mem: MemorySnapshot,
        seq: Long
    ) {
        queue.offer(
            PipelineMetrics(
                packetSeq = seq,
                captureMs = captureMs,
                featureExtractMs = featureExtractMs,
                onnxInferMs = onnxInferMs,
                e2eTotalMs = e2eTotalMs,
                attackProbability = attackProb,
                isAttack = isAttack,
                memorySnapshot = mem
            )
        )
    }

    fun close() {
        isWriting = false
        try {
            writerThread.join(2000)
        } catch (e: Exception) {
            // ignore
        }
    }

    fun getFilePath(): String = csvFile.absolutePath
}
