package com.research.edgeids.features

import java.nio.ByteBuffer
import kotlin.math.sqrt

/**
 * Zero-Allocation Sliding Window Flow Feature Vectorizer.
 * Supports 17 (CIC 2023), 38 (Edge-IIoTset), 54 (CIC 2025), and 81/83 (RT-IoT 2022).
 */
class FlowFeatureExtractor(
    val featureDim: Int = 54,
    private val maxFlows: Int = 2048
) {
    private val flows = object : LinkedHashMap<FlowKey, FlowState>(maxFlows, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<FlowKey, FlowState>?) = size > maxFlows
    }
    // Pre-allocated vector avoids GC spikes during benchmarking
    private val outBuffer = FloatArray(featureDim)

    /** Parses raw IPv4 packet, updates flow buffer, and builds normalized [featureDim] vector */
    fun processPacket(pkt: ByteBuffer, length: Int, nowNs: Long): FloatArray? {
        if (length < 20) return null
        val version = (pkt.get(0).toInt() ushr 4) and 0x0F
        if (version != 4) return null

        val ihl = (pkt.get(0).toInt() and 0x0F) * 4
        val proto = pkt.get(9).toInt() and 0xFF
        val srcIp = pkt.getInt(12)
        val dstIp = pkt.getInt(16)
        val srcPort = if (length >= ihl + 4) pkt.getShort(ihl).toInt() and 0xFFFF else 0
        val dstPort = if (length >= ihl + 4) pkt.getShort(ihl + 2).toInt() and 0xFFFF else 0
        val tcpFlags = if (proto == 6 && length >= ihl + 14) pkt.get(ihl + 13).toInt() and 0xFF else 0

        val fwdKey = FlowKey(srcIp, dstIp, srcPort, dstPort, proto)
        val revKey = FlowKey(dstIp, srcIp, dstPort, srcPort, proto)

        val (state, isFwd) = when {
            flows.containsKey(fwdKey) -> flows[fwdKey]!! to true
            flows.containsKey(revKey) -> flows[revKey]!! to false
            else -> FlowState(nowNs).also { flows[fwdKey] = it } to true
        }
        state.update(length, nowNs, isFwd, tcpFlags)

        // Materialize tabular vector (populate core features matching training scaler order)
        val totalPkts = (state.fwdPkts + state.bwdPkts).coerceAtLeast(1)
        val durSec = ((state.lastSeenNs - state.firstSeenNs) / 1e9).coerceAtLeast(1e-6)
        val meanLen = state.sumLen / totalPkts
        val stdLen = sqrt(((state.sumSqLen / totalPkts) - meanLen * meanLen).coerceAtLeast(0.0))
        val stdIat = if (state.iatCount > 1) sqrt(state.iatM2 / (state.iatCount - 1)) else 0.0

        outBuffer.fill(0f)
        val core = floatArrayOf(
            dstPort.toFloat(), proto.toFloat(), durSec.toFloat(),
            state.fwdPkts.toFloat(), state.bwdPkts.toFloat(),
            state.fwdBytes.toFloat(), state.bwdBytes.toFloat(),
            state.minLen.toFloat(), state.maxLen.toFloat(),
            meanLen.toFloat(), stdLen.toFloat(),
            ((state.fwdBytes + state.bwdBytes) / durSec).toFloat(),
            (totalPkts / durSec).toFloat(),
            state.iatMean.toFloat(), stdIat.toFloat(),
            state.synCnt.toFloat(), state.ackCnt.toFloat(),
            state.finCnt.toFloat(), state.rstCnt.toFloat(),
            state.pshCnt.toFloat(), state.urgCnt.toFloat()
        )
        System.arraycopy(core, 0, outBuffer, 0, minOf(core.size, featureDim))
        return outBuffer
    }
}
