package co.geol.pixelboost.adb

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import co.geol.pixelboost.PixelBoostApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Notificación con campo de texto: permite escribir el código de emparejamiento
 * sin salir de la pantalla de Ajustes (que cierra el código si se cambia de app).
 */
class PairingReceiver : BroadcastReceiver() {

    override fun onReceive(ctx: Context, intent: Intent) {
        val codigo = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(CLAVE_CODIGO)?.toString()?.trim().orEmpty()
        if (codigo.isEmpty()) return
        val pendiente = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            val texto = try {
                mostrar(ctx, "Emparejando…", conCampo = false)
                val puerto = PairingDiscovery.buscarPuerto(ctx)
                    ?: throw IllegalStateException("No encontré el servicio. Deja abierta la ventana del código.")
                val adb = AdbManager.get(ctx)
                if (!adb.emparejar(puerto, codigo)) throw IllegalStateException("Código incorrecto")
                if (adb.asegurarConexion()) "Listo: PixelBoost quedó conectado" else "Emparejado. Abre PixelBoost para conectar."
            } catch (e: Exception) {
                "No se pudo emparejar: ${e.message}"
            }
            mostrar(ctx, texto, conCampo = texto.startsWith("No"))
            pendiente.finish()
        }
    }

    companion object {
        const val CLAVE_CODIGO = "codigo"
        private const val ID = 7

        fun mostrar(ctx: Context, texto: String, conCampo: Boolean = true) {
            val b = Notification.Builder(ctx, PixelBoostApp.CANAL_EMPAREJAR)
                .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                .setContentTitle("PixelBoost")
                .setContentText(texto)
                .setOnlyAlertOnce(true)
            if (conCampo) {
                val pi = PendingIntent.getBroadcast(
                    ctx, 0, Intent(ctx, PairingReceiver::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                )
                val entrada = RemoteInput.Builder(CLAVE_CODIGO).setLabel("Código de 6 dígitos").build()
                b.addAction(
                    Notification.Action.Builder(null, "Escribir código", pi)
                        .addRemoteInput(entrada).build()
                )
            }
            ctx.getSystemService(NotificationManager::class.java).notify(ID, b.build())
        }
    }
}
