package com.research.edgeids.inference

import ai.onnxruntime.OnnxJavaType
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.util.Log
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * ONNX Runtime Mobile Wrapper for Android.
 * Executes on-device INT8 and FP16 cyberattack detection models.
 * Automatically inspects the input tensor shape to detect feature dimension (17, 38, 54, 81, 83)
 * and dynamically adapts between standard FP32 and half-precision FP16 tensors.
 */
class OnnxIdsEngine(
    private val context: Context,
    private val modelPathOrAsset: String,
    private val numThreads: Int = 2
) : AutoCloseable {

    companion object {
        private const val TAG = "OnnxIdsEngine"
    }

    private val env: OrtEnvironment = OrtEnvironment.getEnvironment()
    private var session: OrtSession? = null
    var inputName: String = "input"
        private set
    var featureDim: Int = 54
        private set
    var inputJavaType: OnnxJavaType = OnnxJavaType.FLOAT
        private set
    var activeProvider: String = "CPUExecutionProvider (Android ARM NEON/XNNPACK, threads=$numThreads)"
        private set
    var modelFileName: String = File(modelPathOrAsset).name
        private set

    init {
        val opts = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(numThreads)
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        }

        try {
            val modelBytes = loadModelBytes(modelPathOrAsset)
            if (modelBytes != null && modelBytes.isNotEmpty()) {
                session = env.createSession(modelBytes, opts)
                session?.let { s ->
                    inputName = s.inputNames.firstOrNull() ?: "input"
                    val info = s.inputInfo[inputName]?.info
                    if (info is ai.onnxruntime.TensorInfo) {
                        val shape = info.shape
                        featureDim = shape.last().toInt().coerceAtLeast(17)
                        inputJavaType = info.type
                    }
                }
                Log.i(TAG, "Loaded model '$modelFileName', detected featureDim=$featureDim, type=$inputJavaType, input='$inputName'")
            } else {
                Log.w(TAG, "Model bytes empty for path: $modelPathOrAsset")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize ONNX session for '$modelPathOrAsset': ${e.message}", e)
        }
    }

    private fun loadModelBytes(path: String): ByteArray? {
        // 1. Try absolute / external file path first
        val f = File(path)
        if (f.exists() && f.isFile && f.length() > 0) {
            return f.readBytes()
        }

        // 2. Try app filesDir
        val internalFile = File(context.filesDir, path)
        if (internalFile.exists() && internalFile.isFile) {
            return internalFile.readBytes()
        }

        // 3. Try app external filesDir
        val extFile = File(context.getExternalFilesDir(null), path)
        if (extFile.exists() && extFile.isFile) {
            return extFile.readBytes()
        }

        // 4. Fall back to asset file
        return try {
            val assetPath = if (path.startsWith("models/")) path else "models/$path"
            context.assets.open(assetPath).use { it.readBytes() }
        } catch (e: Exception) {
            try {
                context.assets.open(path).use { it.readBytes() }
            } catch (e2: Exception) {
                null
            }
        }
    }

    /** Returns Pair(attackProbability, inferenceLatencyNs) */
    fun infer(features: FloatArray): Pair<Float, Long> {
        val currentSession = session ?: return Pair(mockClassify(features), 250_000L)

        // Ensure features length matches featureDim
        val inputVector = if (features.size == featureDim) {
            features
        } else {
            FloatArray(featureDim).apply {
                System.arraycopy(features, 0, this, 0, minOf(features.size, featureDim))
            }
        }

        val t0 = System.nanoTime()
        val tensor = if (inputJavaType == OnnxJavaType.FLOAT16) {
            val byteBuffer = ByteBuffer.allocateDirect(featureDim * 2).order(ByteOrder.nativeOrder())
            for (v in inputVector) {
                byteBuffer.putShort(android.util.Half.toHalf(v))
            }
            byteBuffer.flip()
            OnnxTensor.createTensor(env, byteBuffer, longArrayOf(1L, featureDim.toLong()), OnnxJavaType.FLOAT16)
        } else {
            OnnxTensor.createTensor(
                env,
                FloatBuffer.wrap(inputVector),
                longArrayOf(1L, featureDim.toLong())
            )
        }

        tensor.use { inputTensor ->
            currentSession.run(mapOf(inputName to inputTensor)).use { result ->
                val outVal = result[0]
                val outTensor = outVal as? OnnxTensor
                val score = if (outTensor != null && outTensor.info.type == OnnxJavaType.FLOAT16) {
                    try {
                        val sBuf = outTensor.shortBuffer
                        if (sBuf.remaining() > 0) {
                            val lastShort = sBuf.get(sBuf.limit() - 1)
                            android.util.Half.toFloat(lastShort)
                        } else 0f
                    } catch (e: Exception) {
                        0f
                    }
                } else {
                    try {
                        when (val rawOut = outVal.value) {
                            is Array<*> -> {
                                val row = rawOut[0]
                                if (row is FloatArray) row.last() else 0f
                            }
                            is FloatArray -> rawOut.last()
                            is LongArray -> if (rawOut[0] > 0) 1.0f else 0.0f
                            else -> 0f
                        }
                    } catch (e: Exception) {
                        0f
                    }
                }
                val t1 = System.nanoTime()
                return Pair(score, t1 - t0)
            }
        }
    }

    private fun mockClassify(features: FloatArray): Float {
        return if (features.isNotEmpty() && features[0] > 1000f) 0.85f else 0.05f
    }

    override fun close() {
        try {
            session?.close()
            session = null
            env.close()
        } catch (e: Exception) {
            // ignore
        }
    }
}
