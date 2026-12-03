package com.example.myttrpgapp.data.sync

import kotlinx.coroutines.flow.StateFlow

/**
 * Observable connectivity used to trigger sync as soon as the device is back
 * online, rather than waiting for the next foreground interaction.
 */
interface NetworkMonitor {
    val isOnline: StateFlow<Boolean>

    fun start()
}

expect fun createNetworkMonitor(): NetworkMonitor
