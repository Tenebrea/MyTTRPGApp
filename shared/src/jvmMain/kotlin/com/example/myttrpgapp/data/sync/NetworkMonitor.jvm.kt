package com.example.myttrpgapp.data.sync

import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Desktop connectivity probe. There is no OS-level callback on the JVM, so a
 * short TCP probe runs periodically. The probe only informs when a sync could
 * succeed; a failed sync is still handled gracefully.
 */
private class JvmNetworkMonitor : NetworkMonitor {
    private val _isOnline = MutableStateFlow(true)
    override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var started = false

    override fun start() {
        if (started) return
        started = true
        scope.launch {
            while (true) {
                _isOnline.value = probe()
                delay(PROBE_INTERVAL_MS)
            }
        }
    }

    private fun probe(): Boolean = runCatching {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(PROBE_HOST, PROBE_PORT), PROBE_TIMEOUT_MS)
        }
        true
    }.getOrDefault(false)

    private companion object {
        const val PROBE_HOST = "1.1.1.1"
        const val PROBE_PORT = 443
        const val PROBE_TIMEOUT_MS = 1_500
        const val PROBE_INTERVAL_MS = 15_000L
    }
}

actual fun createNetworkMonitor(): NetworkMonitor = JvmNetworkMonitor()
