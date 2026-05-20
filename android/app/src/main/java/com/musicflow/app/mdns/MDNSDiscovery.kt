package com.musicflow.app.mdns

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Log
import com.musicflow.app.model.DiscoveredService
import com.musicflow.app.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.InetAddress
import javax.jmdns.JmDNS
import javax.jmdns.ServiceEvent
import javax.jmdns.ServiceListener

object MDNSDiscovery {
    private const val TAG = "MDNSDiscovery"
    private const val SERVICE_TYPE = "_musicflow._tcp.local."

    private var jmDNS: JmDNS? = null
    private var wifiLock: WifiManager.MulticastLock? = null
    private var listener: MusicServiceListener? = null

    fun discover(context: Context, timeoutMs: Long = 5000): List<DiscoveredService> {
        val results = mutableListOf<DiscoveredService>()
        val channel = kotlinx.coroutines.channels.Channel<DiscoveredService>(kotlinx.coroutines.channels.Channel.UNLIMITED)

        try {
            acquireMulticastLock(context)

            val inetAddress = getLocalInetAddress(context)
            jmDNS = JmDNS.create(inetAddress)

            listener = MusicServiceListener(channel)
            jmDNS?.addServiceListener(SERVICE_TYPE, listener)

            kotlinx.coroutines.runBlocking {
                kotlinx.coroutines.withTimeout(timeoutMs) {
                    while (true) {
                        val service = channel.receive()
                        results.add(service)
                    }
                }
            }
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            Log.d(TAG, "Discovery timeout, found ${results.size} services")
        } catch (e: Exception) {
            Log.e(TAG, "Discovery error: ${e.message}")
        } finally {
            cleanup()
        }

        return results
    }

    suspend fun discoverAsync(context: Context, timeoutMs: Long = 5000): List<DiscoveredService> {
        return withContext(Dispatchers.IO) {
            discover(context, timeoutMs)
        }
    }

    private fun acquireMulticastLock(context: Context) {
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        wifiLock = wifi.createMulticastLock("MusicFlowMDNS")
        wifiLock?.acquire()
    }

    private fun getLocalInetAddress(context: Context): InetAddress? {
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val ip = wifi.connectionInfo.ipAddress
        if (ip != 0) {
            val bytes = byteArrayOf(
                (ip and 0xFF).toByte(),
                (ip shr 8 and 0xFF).toByte(),
                (ip shr 16 and 0xFF).toByte(),
                (ip shr 24 and 0xFF).toByte()
            )
            return InetAddress.getByAddress(bytes)
        }
        return InetAddress.getLocalHost()
    }

    private fun cleanup() {
        try {
            jmDNS?.removeServiceListener(SERVICE_TYPE, listener)
            jmDNS?.close()
            wifiLock?.release()
        } catch (e: Exception) {
            Log.e(TAG, "Cleanup error: ${e.message}")
        }
    }

    private class MusicServiceListener(val channel: kotlinx.coroutines.channels.Channel<DiscoveredService>) : ServiceListener {
        override fun serviceAdded(event: ServiceEvent) {
            Log.d(TAG, "Service added: ${event.name}")
            event.dns.getServiceInfo(event.type, event.name)
        }

        override fun serviceRemoved(event: ServiceEvent) {
            Log.d(TAG, "Service removed: ${event.name}")
        }

        override fun serviceResolved(event: ServiceEvent) {
            Log.d(TAG, "Service resolved: ${event.name}")
            val info = event.info
            val service = DiscoveredService(
                name = info.name,
                host = info.server,
                addr_v4 = info.inet4Addresses?.firstOrNull()?.hostAddress ?: "",
                addr_v6 = info.inet6Addresses?.firstOrNull()?.hostAddress ?: "",
                port = info.port,
                info = emptyList()
            )
            channel.trySend(service)
        }
    }
}