package com.research.edgeids.features

/**
 * Running Flow State with Online Welford Variance and Inter-Arrival Timing.
 */
class FlowState(val firstSeenNs: Long) {
    var lastSeenNs: Long = firstSeenNs
    var fwdPkts = 0; var bwdPkts = 0
    var fwdBytes = 0L; var bwdBytes = 0L
    var minLen = Int.MAX_VALUE; var maxLen = 0
    var sumLen = 0.0; var sumSqLen = 0.0
    var iatMean = 0.0; var iatM2 = 0.0; var iatCount = 0
    var synCnt = 0; var ackCnt = 0; var finCnt = 0; var rstCnt = 0; var pshCnt = 0; var urgCnt = 0

    fun update(len: Int, tsNs: Long, isFwd: Boolean, tcpFlags: Int) {
        if (iatCount > 0 || fwdPkts + bwdPkts > 0) {
            val iatMs = (tsNs - lastSeenNs) / 1e6
            iatCount++
            val delta = iatMs - iatMean
            iatMean += delta / iatCount
            iatM2 += delta * (iatMs - iatMean)
        }
        lastSeenNs = tsNs
        if (isFwd) { fwdPkts++; fwdBytes += len } else { bwdPkts++; bwdBytes += len }
        if (len < minLen) minLen = len
        if (len > maxLen) maxLen = len
        sumLen += len; sumSqLen += len.toDouble() * len
        if ((tcpFlags and 0x02) != 0) synCnt++
        if ((tcpFlags and 0x10) != 0) ackCnt++
        if ((tcpFlags and 0x01) != 0) finCnt++
        if ((tcpFlags and 0x04) != 0) rstCnt++
        if ((tcpFlags and 0x08) != 0) pshCnt++
        if ((tcpFlags and 0x20) != 0) urgCnt++
    }
}
