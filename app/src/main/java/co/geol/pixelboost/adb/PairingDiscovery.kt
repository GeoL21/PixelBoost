package co.geol.pixelboost.adb

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Busca por mDNS el puerto del servicio de emparejamiento que Android abre
 * mientras está visible "Vincular dispositivo con código".
 */
object PairingDiscovery {
    private const val TIPO = "_adb-tls-pairing._tcp"

    @Suppress("DEPRECATION")
    suspend fun buscarPuerto(ctx: Context, tiempoMs: Long = 15000): Int? {
        val nsd = ctx.getSystemService(NsdManager::class.java)
        val resultado = CompletableDeferred<Int>()

        val oyente = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(tipo: String) {}
            override fun onDiscoveryStopped(tipo: String) {}
            override fun onStartDiscoveryFailed(tipo: String, error: Int) {}
            override fun onStopDiscoveryFailed(tipo: String, error: Int) {}
            override fun onServiceLost(info: NsdServiceInfo) {}
            override fun onServiceFound(info: NsdServiceInfo) {
                nsd.resolveService(info, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(i: NsdServiceInfo, error: Int) {}
                    override fun onServiceResolved(i: NsdServiceInfo) {
                        if (i.port > 0) resultado.complete(i.port)
                    }
                })
            }
        }
        nsd.discoverServices(TIPO, NsdManager.PROTOCOL_DNS_SD, oyente)
        return try {
            withTimeoutOrNull(tiempoMs) { resultado.await() }
        } finally {
            runCatching { nsd.stopServiceDiscovery(oyente) }
        }
    }
}
