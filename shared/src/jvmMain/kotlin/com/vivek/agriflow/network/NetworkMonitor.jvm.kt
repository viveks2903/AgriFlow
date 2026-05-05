package com.vivek.agriflow.network

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.NetworkInterface
import kotlin.concurrent.fixedRateTimer

actual class NetworkMonitor actual constructor() {
    private val _isOnline = MutableStateFlow(checkCurrent())
    actual val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    init {
        fixedRateTimer(
            name = "agriflow-network-monitor",
            daemon = true,
            initialDelay = 0L,
            period = 10_000L,
        ) {
            _isOnline.value = checkCurrent()
        }
    }

    actual fun currentStatus(): Boolean = _isOnline.value

    private fun checkCurrent(): Boolean =
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            if (interfaces == null) {
                true
            } else {
                generateSequence { if (interfaces.hasMoreElements()) interfaces.nextElement() else null }
                    .any { it.isUp && !it.isLoopback }
            }
        }.getOrDefault(true)
}
