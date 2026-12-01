package com.research.edgeids.features

/**
 * Bidirectional 5-Tuple Flow Key.
 * (srcIp, dstIp, srcPort, dstPort, proto)
 */
data class FlowKey(
    val srcIp: Int,
    val dstIp: Int,
    val srcPort: Int,
    val dstPort: Int,
    val proto: Int
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FlowKey) return false
        return (srcIp == other.srcIp && dstIp == other.dstIp && srcPort == other.srcPort && dstPort == other.dstPort && proto == other.proto) ||
               (srcIp == other.dstIp && dstIp == other.srcIp && srcPort == other.dstPort && dstPort == other.srcPort && proto == other.proto)
    }

    override fun hashCode(): Int {
        // Commutative hash for bidirectional matching
        return (srcIp xor dstIp) + (srcPort xor dstPort) * 31 + proto * 31
    }
}
