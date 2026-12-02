package com.p4mindset.tutorials.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build

/**
 * Helper class to monitor network connectivity changes and update the UI
 */
class NetworkStatusHelper(
    private val context: Context,
    private val banner: NetworkStatusBanner
) {
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var isRegistered = false

    /**
     * Starts monitoring network connectivity changes
     */
    fun startMonitoring() {
        if (isRegistered) return

        // Update initial status
        banner.updateStatus(NetworkUtils.isNetworkAvailable(context))

        // Create network callback
        networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                // Network is available
                banner.post {
                    banner.updateStatus(true)
                }
            }

            override fun onLost(network: Network) {
                // Network is lost
                banner.post {
                    banner.updateStatus(false)
                }
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                // Check if we have internet capability
                val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                val hasValidated = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

                banner.post {
                    banner.updateStatus(hasInternet && hasValidated)
                }
            }
        }

        // Register the callback
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                connectivityManager.registerDefaultNetworkCallback(networkCallback!!)
            } else {
                val networkRequest = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                connectivityManager.registerNetworkCallback(networkRequest, networkCallback!!)
            }
            isRegistered = true
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Stops monitoring network connectivity changes
     */
    fun stopMonitoring() {
        if (!isRegistered) return

        try {
            networkCallback?.let {
                connectivityManager.unregisterNetworkCallback(it)
            }
            isRegistered = false
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
