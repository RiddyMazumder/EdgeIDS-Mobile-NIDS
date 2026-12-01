package com.research.edgeids.telemetry

import android.app.ActivityManager
import android.content.Context
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.os.Build
import android.system.Os
import android.system.OsConstants
import android.util.Log
import java.io.File
import java.io.RandomAccessFile

data class DeviceHardwareInfo(
    val manufacturer: String,
    val model: String,
    val deviceCode: String,
    val androidVersion: String,
    val apiLevel: Int,
    val cpuSoC: String,
    val cpuCores: Int,
    val supportedAbis: String,
    val gpuRenderer: String,
    val gpuVendor: String,
    val openGlVersion: String,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val pageSizeBytes: Long,
    val is16KbPage: Boolean
)

object HardwareProfiler {
    private const val TAG = "HardwareProfiler"
    private var cachedInfo: DeviceHardwareInfo? = null

    fun getDeviceInfo(context: Context): DeviceHardwareInfo {
        cachedInfo?.let { return it }

        val manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        val model = Build.MODEL
        val deviceCode = "${Build.DEVICE} (${Build.PRODUCT})"
        val androidVersion = "Android ${Build.VERSION.RELEASE}"
        val apiLevel = Build.VERSION.SDK_INT
        val cpuCores = Runtime.getRuntime().availableProcessors()
        val abis = Build.SUPPORTED_ABIS.joinToString(", ")

        // Detect CPU SoC Name (e.g., SM7150 / Snapdragon 732G)
        val cpuSoC = detectCpuSoC()

        // Detect GPU Renderer and Vendor via offscreen EGL context
        val (gpuRenderer, gpuVendor, glVersion) = detectGpuInfo()

        // Detect RAM
        val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        actManager.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024 * 1024)
        val availRamMb = memInfo.availMem / (1024 * 1024)

        // Linux Kernel Page Size (dynamic query for 4KB vs 16KB Android 15/16)
        val pageSize = Os.sysconf(OsConstants._SC_PAGESIZE)
        val is16Kb = pageSize >= 16384L

        val info = DeviceHardwareInfo(
            manufacturer = manufacturer,
            model = model,
            deviceCode = deviceCode,
            androidVersion = androidVersion,
            apiLevel = apiLevel,
            cpuSoC = cpuSoC,
            cpuCores = cpuCores,
            supportedAbis = abis,
            gpuRenderer = gpuRenderer,
            gpuVendor = gpuVendor,
            openGlVersion = glVersion,
            totalRamMb = totalRamMb,
            availableRamMb = availRamMb,
            pageSizeBytes = pageSize,
            is16KbPage = is16Kb
        )
        cachedInfo = info
        return info
    }

    private fun detectCpuSoC(): String {
        return try {
            // 1. Try reading system property
            val socModel = getSystemProperty("ro.soc.model")
            if (socModel.isNotEmpty()) return socModel

            val chipModel = getSystemProperty("ro.board.platform")
            if (chipModel.isNotEmpty()) return chipModel

            // 2. Parse /proc/cpuinfo
            var hardware = ""
            var processor = ""
            File("/proc/cpuinfo").forEachLine { line ->
                val lower = line.lowercase()
                if (lower.startsWith("hardware") && hardware.isEmpty()) {
                    hardware = line.substringAfter(":").trim()
                } else if (lower.startsWith("model name") || lower.startsWith("processor")) {
                    if (processor.isEmpty()) processor = line.substringAfter(":").trim()
                }
            }
            if (hardware.isNotEmpty()) hardware else if (processor.isNotEmpty()) processor else Build.HARDWARE
        } catch (e: Exception) {
            Build.HARDWARE
        }
    }

    private fun getSystemProperty(propName: String): String {
        return try {
            val process = Runtime.getRuntime().exec("getprop $propName")
            process.inputStream.bufferedReader().use { it.readLine()?.trim() ?: "" }
        } catch (e: Exception) {
            ""
        }
    }

    private fun detectGpuInfo(): Triple<String, String, String> {
        return try {
            val display: EGLDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            val version = IntArray(2)
            EGL14.eglInitialize(display, version, 0, version, 1)

            val confAttr = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            EGL14.eglChooseConfig(display, confAttr, 0, configs, 0, 1, numConfigs, 0)

            val ctxAttr = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            val context: EGLContext = EGL14.eglCreateContext(display, configs[0], EGL14.EGL_NO_CONTEXT, ctxAttr, 0)

            val surfAttr = intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE)
            val surface: EGLSurface = EGL14.eglCreatePbufferSurface(display, configs[0], surfAttr, 0)

            EGL14.eglMakeCurrent(display, surface, surface, context)

            val renderer = GLES20.glGetString(GLES20.GL_RENDERER) ?: "Adreno / Mali Unknown"
            val vendor = GLES20.glGetString(GLES20.GL_VENDOR) ?: "Unknown Vendor"
            val glVer = GLES20.glGetString(GLES20.GL_VERSION) ?: "OpenGL ES 3.x"

            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(display, surface)
            EGL14.eglDestroyContext(display, context)
            EGL14.eglTerminate(display)

            Triple(renderer, vendor, glVer)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to query GPU info via EGL: ${e.message}")
            Triple("GPU (Adreno / Mali)", "Qualcomm / ARM", "OpenGL ES")
        }
    }
}
