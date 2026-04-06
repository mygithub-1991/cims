package com.p4mindset.tutorials.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import com.p4mindset.tutorials.sync.AutoSyncManager

/**
 * Network callback that triggers sync when internet becomes available
 */
class NetworkCallback(private val context: Context) {

    companion object {
        private const val TAG = "NetworkCallback"
        private var instance: NetworkCallback? = null

        fun register(context: Context) {
            if (instance == null) {
                instance = NetworkCallback(context.applicationContext)
                instance?.registerCallback()
            }
        }

        fun unregister() {
            instance?.unregisterCallback()
            instance = null
        }
    }

    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private var wasOffline = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            Log.d(TAG, "Network available")

            // If we were offline before, trigger sync now
            if (wasOffline) {
                Log.d(TAG, "Internet restored, triggering sync...")
                AutoSyncManager.triggerSyncInBackground(context)
                wasOffline = false
            }
        }

        override fun onLost(network: Network) {
            Log.d(TAG, "Network lost")
            wasOffline = true
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                             networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

            if (hasInternet && wasOffline) {
                Log.d(TAG, "Internet capabilities validated, triggering sync...")
                AutoSyncManager.triggerSyncInBackground(context)
                wasOffline = false
            }
        }
    }

    private fun registerCallback() {
        try {
            val networkRequest = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                .build()

            connectivityManager.registerNetworkCallback(networkRequest, networkCallback)
            Log.d(TAG, "Network callback registered")

            // Check initial state
            val activeNetwork = connectivityManager.activeNetwork
            val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork)
            val hasInternet = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
                             capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

            wasOffline = !hasInternet
            Log.d(TAG, "Initial network state - Has internet: $hasInternet")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register network callback: ${e.message}", e)
        }
    }

    private fun unregisterCallback() {
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
            Log.d(TAG, "Network callback unregistered")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to unregister network callback: ${e.message}", e)
        }
    }
}
