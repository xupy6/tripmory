package dev.tripmory.core.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/** Reports whether the current default network has internet capability. */
@Singleton
class NetworkMonitor @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val isOnline: Flow<Boolean> = callbackFlow {
        val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
        fun current(): Boolean {
            val manager = connectivityManager ?: return false
            val network = manager.activeNetwork ?: return false
            val capabilities = manager.getNetworkCapabilities(network) ?: return false
            return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }

        trySend(current())
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: android.net.Network) {
                trySend(current())
            }

            override fun onLost(network: android.net.Network) {
                trySend(current())
            }

            override fun onCapabilitiesChanged(
                network: android.net.Network,
                networkCapabilities: NetworkCapabilities,
            ) {
                trySend(current())
            }
        }
        try {
            connectivityManager?.registerDefaultNetworkCallback(callback)
        } catch (_: RuntimeException) {
            trySend(false)
        }
        awaitClose {
            try {
                connectivityManager?.unregisterNetworkCallback(callback)
            } catch (_: RuntimeException) {
                // Already unregistered / manager unavailable.
            }
        }
    }.distinctUntilChanged()
}
