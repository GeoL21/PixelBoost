package co.geol.pixelboost

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import org.conscrypt.Conscrypt
import java.security.Security

class PixelBoostApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // TLS 1.3 para el emparejamiento y la conexión ADB
        Security.insertProviderAt(Conscrypt.newProvider(), 1)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CANAL_EMPAREJAR, "Emparejamiento", NotificationManager.IMPORTANCE_HIGH)
        )
    }

    companion object {
        const val CANAL_EMPAREJAR = "emparejar"
    }
}
