@file:Suppress("UNUSED_PARAMETER")
package com.nuvio.vpn.android

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import java.net.HttpURLConnection
import java.net.URL

/** Direct transport for shared upstream readers. No tunnel, service, profile store or worker. */
internal object VpnHttpClient {
    fun wrap(client: OkHttpClient) = client
    fun wrapForRefresh(client: OkHttpClient, interceptor: Interceptor? = null) =
        if (interceptor == null) client else client.newBuilder().addInterceptor(interceptor).build()
    fun openConnection(url: URL) = url.openConnection() as HttpURLConnection
    fun openConnectionWith(url: URL, client: OkHttpClient) = openConnection(url)
}

internal object VpnPlaybackProtection {
    interface NativeProxy : AutoCloseable { fun address(): String }
    private val inactive = AutoCloseable {}
    fun isOn() = false
    fun networkRecoveryRevision() = 0L
    fun settingsRevision() = 0L
    fun observeSettings(callback: () -> Unit) = inactive
    fun observeConnectionRecovered(callback: () -> Unit) = inactive
    fun observeNetworkRecovery(callback: () -> Unit) = inactive
    fun requireUniformHttpRouting() = "OFF"
    fun beforeRequest(url: String, cancelled: () -> Boolean = { false }) {
        if (cancelled()) throw java.io.InterruptedIOException()
    }
    fun activeUserProfile() = 0
    fun initializeActiveUserProfile(id: Int) = Unit
    fun setActiveUserProfile(id: Int) = Unit
    fun removeUserProfile(id: Int) = Unit
}

internal object VpnPlaybackDiagnostics {
    fun playbackSample(url: String) = "direct"
    fun appCpuSample() = ""
}
