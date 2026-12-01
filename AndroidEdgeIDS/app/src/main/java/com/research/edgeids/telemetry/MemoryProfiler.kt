package com.research.edgeids.telemetry

import android.os.Debug
import android.system.Os
import android.system.OsConstants
import java.io.File

data class MemorySnapshot(
    val pageSizeBytes: Long,
    val rssMb: Double,         // Total Process Resident Set Size (ART + ORT + VpnService buffers)
    val vmHwmMb: Double,       // Peak Process RSS High-Water Mark from /proc/self/status
    val nativeHeapMb: Double,  // C++ ONNX Runtime + JNI allocations
    val dalvikPssMb: Double    // Kotlin/Java ART heap + flow table objects
)

object MemoryProfiler {
    private val pageSizeBytes: Long = try {
        Os.sysconf(OsConstants._SC_PAGESIZE)
    } catch (e: Exception) {
        4096L
    }

    fun capture(): MemorySnapshot {
        // 1. Exact RSS from Linux kernel /proc/self/statm
        var rssMb = 0.0
        try {
            val statmFile = File("/proc/self/statm")
            if (statmFile.exists()) {
                val statmParts = statmFile.readText().trim().split(Regex("\\s+"))
                if (statmParts.size > 1) {
                    val rssPages = statmParts[1].toLong()
                    rssMb = (rssPages * pageSizeBytes) / (1024.0 * 1024.0)
                }
            }
        } catch (e: Exception) {
            // fallback handled below
        }

        // 2. Peak RSS (VmHWM) from /proc/self/status
        var vmHwmKb = 0L
        try {
            val statusFile = File("/proc/self/status")
            if (statusFile.exists()) {
                vmHwmKb = statusFile.useLines { lines ->
                    lines.firstOrNull { it.startsWith("VmHWM:") }
                        ?.replace(Regex("[^0-9]"), "")?.toLongOrNull() ?: 0L
                }
            }
        } catch (e: Exception) {
            // fallback
        }

        // 3. Split ART vs Native C++ memory via Debug.MemoryInfo
        val memInfo = Debug.MemoryInfo()
        try {
            Debug.getMemoryInfo(memInfo)
        } catch (e: Exception) {
            // fallback
        }

        if (rssMb <= 0.0) {
            rssMb = memInfo.totalPss / 1024.0
        }
        val vmHwmMb = if (vmHwmKb > 0) vmHwmKb / 1024.0 else rssMb

        return MemorySnapshot(
            pageSizeBytes = pageSizeBytes,
            rssMb = Math.round(rssMb * 100.0) / 100.0,
            vmHwmMb = Math.round(vmHwmMb * 100.0) / 100.0,
            nativeHeapMb = Math.round((memInfo.nativePss / 1024.0) * 100.0) / 100.0,
            dalvikPssMb = Math.round((memInfo.dalvikPss / 1024.0) * 100.0) / 100.0
        )
    }
}
