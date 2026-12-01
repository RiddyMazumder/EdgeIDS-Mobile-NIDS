package com.research.edgeids.vpn

import java.nio.ByteBuffer

data class ParsedPacketHeader(
    val version: Int,
    val proto: Int,
    val srcIp: Int,
    val dstIp: Int,
    val srcPort: Int,
    val dstPort: Int,
    val tcpFlags: Int,
    val totalLength: Int
)

/**
 * High-Speed Zero-Allocation Network Packet Header Parser.
 */
object PacketParser {

    fun parse(buf: ByteBuffer, length: Int): ParsedPacketHeader? {
        if (length < 20) return null
        val b0 = buf.get(0).toInt() and 0xFF
        val version = (b0 ushr 4) and 0x0F
        if (version != 4) return null

        val ihl = (b0 and 0x0F) * 4
        val totalLen = buf.getShort(2).toInt() and 0xFFFF
        val proto = buf.get(9).toInt() and 0xFF
        val srcIp = buf.getInt(12)
        val dstIp = buf.getInt(16)

        var srcPort = 0
        var dstPort = 0
        var tcpFlags = 0

        if (proto == 6 && length >= ihl + 14) { // TCP
            srcPort = buf.getShort(ihl).toInt() and 0xFFFF
            dstPort = buf.getShort(ihl + 2).toInt() and 0xFFFF
            tcpFlags = buf.get(ihl + 13).toInt() and 0xFF
        } else if (proto == 17 && length >= ihl + 8) { // UDP
            srcPort = buf.getShort(ihl).toInt() and 0xFFFF
            dstPort = buf.getShort(ihl + 2).toInt() and 0xFFFF
        }

        return ParsedPacketHeader(
            version = version,
            proto = proto,
            srcIp = srcIp,
            dstIp = dstIp,
            srcPort = srcPort,
            dstPort = dstPort,
            tcpFlags = tcpFlags,
            totalLength = totalLen
        )
    }
}
