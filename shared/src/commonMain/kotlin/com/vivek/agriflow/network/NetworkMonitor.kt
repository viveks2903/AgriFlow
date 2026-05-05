package com.vivek.agriflow.network

import kotlinx.coroutines.flow.StateFlow

expect class NetworkMonitor() {
    val isOnline: StateFlow<Boolean>
    fun currentStatus(): Boolean
}
