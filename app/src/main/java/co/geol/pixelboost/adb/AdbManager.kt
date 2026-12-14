package co.geol.pixelboost.adb

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.File
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Date

/**
 * Cliente ADB que vive dentro de la app: se empareja una vez con la depuración
 * inalámbrica del propio teléfono y luego ejecuta comandos de shell sin PC.
 */
class AdbManager private constructor(private val ctx: Context) : AbsAdbConnectionManager() {

    private val llave: PrivateKey
    private val certificado: Certificate
    private val mutex = Mutex()

    init {
        setApi(Build.VERSION.SDK_INT)
        val archivoLlave = File(ctx.filesDir, "adb_llave.pk8")
        val archivoCert = File(ctx.filesDir, "adb_cert.der")
        if (archivoLlave.exists() && archivoCert.exists()) {
            llave = KeyFactory.getInstance("RSA")
                .generatePrivate(PKCS8EncodedKeySpec(archivoLlave.readBytes()))
            certificado = CertificateFactory.getInstance("X.509")
                .generateCertificate(archivoCert.inputStream())
        } else {
            val kpg = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }
            val par = kpg.generateKeyPair()
            val nombre = X500Name("CN=PixelBoost")
            val ahora = Date()
            val vence = Date(ahora.time + 3650L * 24 * 60 * 60 * 1000)
            val constructor = JcaX509v3CertificateBuilder(
                nombre, BigInteger(64, SecureRandom()), ahora, vence, nombre, par.public
            )
            val firmante = JcaContentSignerBuilder("SHA256withRSA").build(par.private)
            certificado = JcaX509CertificateConverter().getCertificate(constructor.build(firmante))
            llave = par.private
            archivoLlave.writeBytes(llave.encoded)
            archivoCert.writeBytes(certificado.encoded)
        }
    }

    override fun getPrivateKey(): PrivateKey = llave
    override fun getCertificate(): Certificate = certificado
    override fun getDeviceName(): String = "PixelBoost"

    val estaEmparejado: Boolean
        get() = ctx.getSharedPreferences("adb", Context.MODE_PRIVATE).getBoolean("emparejado", false)

    val tienePermisoAjustes: Boolean
        get() = ctx.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED

    /** Empareja con el código de 6 dígitos de "Vincular dispositivo con código". */
    suspend fun emparejar(puerto: Int, codigo: String): Boolean = withContext(Dispatchers.IO) {
        val ok = pair("127.0.0.1", puerto, codigo.trim())
        if (ok) {
            ctx.getSharedPreferences("adb", Context.MODE_PRIVATE).edit().putBoolean("emparejado", true).apply()
        }
        ok
    }

    /**
     * Conecta (o reconecta). Si la app ya tiene WRITE_SECURE_SETTINGS, enciende ella
     * misma la depuración inalámbrica, que Android apaga en cada reinicio.
     */
    suspend fun asegurarConexion(): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (isConnected) return@withLock true
            if (!estaEmparejado) return@withLock false
            if (tienePermisoAjustes) {
                runCatching {
                    Settings.Global.putInt(ctx.contentResolver, "adb_wifi_enabled", 1)
                }
                delay(1500)
            }
            val ok = runCatching { autoConnect(ctx, 8000) }.getOrDefault(false)
            if (ok && !tienePermisoAjustes) {
                runCatching { shellCrudo("pm grant ${ctx.packageName} android.permission.WRITE_SECURE_SETTINGS") }
            }
            ok
        }
    }

    /** Ejecuta un comando y devuelve su salida (stdout + stderr). */
    suspend fun shell(cmd: String): String = withContext(Dispatchers.IO) {
        if (!asegurarConexion()) throw IllegalStateException("Sin conexión ADB")
        shellCrudo(cmd)
    }

    private fun shellCrudo(cmd: String): String =
        openStream("shell:$cmd 2>&1").use { stream ->
            stream.openInputStream().bufferedReader().readText().trim()
        }

    companion object {
        @Volatile private var instancia: AdbManager? = null
        fun get(ctx: Context): AdbManager =
            instancia ?: synchronized(this) {
                instancia ?: AdbManager(ctx.applicationContext).also { instancia = it }
            }
    }
}
