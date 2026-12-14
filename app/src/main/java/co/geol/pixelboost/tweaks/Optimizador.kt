package co.geol.pixelboost.tweaks

import android.content.Context
import co.geol.pixelboost.adb.AdbManager

data class EstadoApp(val paquete: String, val nombre: String, val restringida: Boolean)

/** Toda la lógica que habla con el sistema a través de ADB. */
class Optimizador(private val ctx: Context) {
    private val adb = AdbManager.get(ctx)
    val respaldo = Respaldo(ctx)

    // ---------- settings ----------

    private suspend fun leer(a: Ajuste): String? =
        adb.shell("settings get ${a.espacio} ${a.clave}").takeUnless { it == "null" || it.isBlank() }

    private suspend fun escribir(espacio: String, clave: String, valor: String?) {
        if (valor == null) adb.shell("settings delete $espacio $clave")
        else adb.shell("settings put $espacio $clave $valor")
    }

    suspend fun tweakActivo(t: Tweak): Boolean = t.ajustes.all { a ->
        leer(a)?.toFloatOrNull() == a.valor.toFloatOrNull()
    }

    suspend fun activarTweak(t: Tweak) {
        val previos = t.ajustes.map { ElementoRespaldo("setting", "${it.espacio}/${it.clave}", leer(it)) }
        respaldo.agregar(EntradaRespaldo(System.currentTimeMillis(), t.titulo, t.id, previos))
        t.ajustes.forEach { escribir(it.espacio, it.clave, it.valor) }
    }

    /** Apagar un tweak = deshacer su último respaldo (o volver al valor de fábrica si no hay). */
    suspend fun desactivarTweak(t: Tweak) {
        val entrada = respaldo.lista().firstOrNull { it.origen == t.id }
        if (entrada != null) deshacer(entrada)
        else t.ajustes.forEach { escribir(it.espacio, it.clave, null) }
    }

    /** Velocidad actual de las animaciones, para mostrarla en pantalla. */
    suspend fun escalaAnimacionActual(): String =
        adb.shell("settings get global animator_duration_scale").ifBlank { "1.0" }.let { if (it == "null") "1.0" else it }

    // ---------- compilar apps ----------

    /** Optimiza (dexopt) todas las apps. Tarda varios minutos; no necesita respaldo. */
    suspend fun compilarApps(): String {
        val salida = adb.shell("cmd package bg-dexopt-job")
        return if (salida.contains("Failure", true) || salida.contains("Error", true)) salida else "Apps optimizadas"
    }

    suspend fun congeladorActivo(): Boolean {
        val v = adb.shell("settings get global cached_apps_freezer")
        // En Pixel viene "device_default" o null, que significa activo
        return v != "disabled"
    }

    // ---------- debloat ----------

    suspend fun appsInstaladas(): Set<String> =
        adb.shell("pm list packages").lines().map { it.removePrefix("package:").trim() }.toSet()

    suspend fun appsDeshabilitadas(): Set<String> =
        adb.shell("pm list packages -d").lines().map { it.removePrefix("package:").trim() }.toSet()

    /** Aplica la diferencia entre lo marcado y el estado actual, con un solo respaldo. */
    suspend fun aplicarDebloat(deshabilitar: Set<String>, habilitar: Set<String>): String {
        val seguras = deshabilitar - Catalogo.protegidas.keys
        val els = seguras.map { ElementoRespaldo("app", it, "habilitada") } +
            habilitar.map { ElementoRespaldo("app", it, "deshabilitada") }
        if (els.isEmpty()) return "No hay cambios"
        respaldo.agregar(EntradaRespaldo(System.currentTimeMillis(), "Debloat (${els.size} cambios)", "debloat", els))
        seguras.forEach { adb.shell("pm disable-user --user 0 $it") }
        habilitar.forEach { adb.shell("pm enable $it") }
        return "${els.size} cambios aplicados"
    }

    // ---------- batería / segundo plano ----------

    suspend fun appsDeUsuario(): List<EstadoApp> {
        val pm = ctx.packageManager
        val salida = adb.shell(
            "for p in \$(pm list packages -3 | cut -d: -f2); do echo \"\$p|\$(cmd appops get \$p RUN_ANY_IN_BACKGROUND)\"; done"
        )
        return salida.lines().mapNotNull { linea ->
            val partes = linea.split("|", limit = 2)
            if (partes.size < 2 || partes[0].isBlank() || partes[0] == ctx.packageName) return@mapNotNull null
            val paquete = partes[0].trim()
            val nombre = runCatching {
                @Suppress("DEPRECATION")
                pm.getApplicationLabel(pm.getApplicationInfo(paquete, 0)).toString()
            }.getOrDefault(paquete)
            EstadoApp(paquete, nombre, partes[1].contains("ignore"))
        }.sortedWith(compareByDescending<EstadoApp> { it.restringida }.thenBy { it.nombre.lowercase() })
    }

    suspend fun restringirFondo(app: EstadoApp, restringir: Boolean) {
        respaldo.agregar(
            EntradaRespaldo(
                System.currentTimeMillis(),
                (if (restringir) "Restringir " else "Liberar ") + app.nombre, "bateria",
                listOf(ElementoRespaldo("fondo", app.paquete, if (app.restringida) "ignore" else "allow"))
            )
        )
        adb.shell("cmd appops set ${app.paquete} RUN_ANY_IN_BACKGROUND ${if (restringir) "ignore" else "allow"}")
    }

    // ---------- deshacer ----------

    suspend fun deshacer(e: EntradaRespaldo) {
        e.elementos.forEach { el ->
            when (el.tipo) {
                "setting" -> {
                    val (espacio, clave) = el.objetivo.split("/", limit = 2)
                    escribir(espacio, clave, el.previo)
                }
                "app" -> adb.shell(
                    if (el.previo == "habilitada") "pm enable ${el.objetivo}"
                    else "pm disable-user --user 0 ${el.objetivo}"
                )
                "fondo" -> adb.shell("cmd appops set ${el.objetivo} RUN_ANY_IN_BACKGROUND ${el.previo ?: "allow"}")
            }
        }
        respaldo.quitar(e.id)
    }
}
