package com.nuvio.tv.core.vpn

import android.content.Context
import com.nuvio.vpn.android.VpnPlaybackProtection
internal suspend fun awaitVpnForPlayback(context: Context, source: String) = Unit

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun protectHttpFactory(
    upstream: androidx.media3.datasource.HttpDataSource.Factory,
    headers: Map<String, String>,
    userAgent: String,
): androidx.media3.datasource.HttpDataSource.Factory {
    return upstream
}

internal suspend fun awaitNativeVpnProxy(context: Context): VpnPlaybackProtection.NativeProxy? = null
