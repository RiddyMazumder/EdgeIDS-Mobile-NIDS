package com.research.edgeids.telemetry

/**
 * Nanosecond-Precision Pipeline Timing Record for Q1 Reporting.
 */
data class PipelineMetrics(
    val packetSeq: Long,
    val captureMs: Double,
    val featureExtractMs: Double,
    val onnxInferMs: Double,
    val e2eTotalMs: Double,
    val attackProbability: Float,
    val isAttack: Boolean,
    val memorySnapshot: MemorySnapshot
)
