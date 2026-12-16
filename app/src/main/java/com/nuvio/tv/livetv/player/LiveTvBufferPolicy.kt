package com.nuvio.tv.livetv.player

/** IPTV download-ahead shares memory with guide models, artwork and native codec surfaces. */
internal object LiveTvBufferPolicy {
    data class Budget(val targetBytes: Int, val prioritizeTime: Boolean)

    fun forDevice(effectiveHeapMb: Long, physicalRamBytes: Long): Budget {
        val heapMb = effectiveHeapMb.takeIf { it > 0L } ?: 512L
        // Bound Media3 compressed data independently of the heap advertised by TV firmware.
        val limitMb = when (physicalRamBytes) {
            in 1..(1152L shl 20) -> 32L
            in 1..(2L shl 30) -> 48L
            else -> 160L
        }
        val bytes = ((heapMb shl 20) * 3 / 10).coerceIn(32L shl 20, limitMb shl 20).toInt()
        val constrainedDevice = physicalRamBytes in 1..(2L shl 30)
        return Budget(bytes, heapMb >= 512L && !constrainedDevice)
    }
}
