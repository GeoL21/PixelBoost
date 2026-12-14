package co.geol.pixelboost.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import co.geol.pixelboost.adb.AdbManager
import co.geol.pixelboost.adb.PairingDiscovery
import co.geol.pixelboost.adb.PairingReceiver
import co.geol.pixelboost.tweaks.AppBloat
import co.geol.pixelboost.tweaks.Catalogo
import co.geol.pixelboost.tweaks.EntradaRespaldo
import co.geol.pixelboost.tweaks.EstadoApp
import co.geol.pixelboost.tweaks.Optimizador
import co.geol.pixelboost.tweaks.Tweak
import kotlinx.coroutines.launch

enum class Conexion { SIN_EMPAREJAR, CONECTANDO, CONECTADO, DESCONECTADO }

class PixelBoostViewModel(app: Application) : AndroidViewModel(app) {
    private val adb = AdbManager.get(app)
    private val opt = Optimizador(app)

    var conexion by mutableStateOf(if (adb.estaEmparejado) Conexion.CONECTANDO else Conexion.SIN_EMPAREJAR)
    var ocupado by mutableStateOf<String?>(null)          // texto de la tarea en curso
    var mensaje by mutableStateOf<String?>(null)          // aviso para el snackbar

    val tweaksActivos = mutableStateMapOf<String, Boolean>()
    var escalaAnimacion by mutableStateOf("—")
    var congelador by mutableStateOf<Boolean?>(null)

    val debloatDisponibles = mutableStateListOf<AppBloat>()
    val debloatDeshabilitadas = mutableStateMapOf<String, Boolean>() // estado real
    val debloatMarcadas = mutableStateMapOf<String, Boolean>()       // lo que el usuario marca
    val protegidasPresentes = mutableStateListOf<String>()

    val apps = mutableStateListOf<EstadoApp>()
    val respaldos = mutableStateListOf<EntradaRespaldo>()

    init { conectar() }

    private fun tarea(texto: String, bloque: suspend () -> Unit) {
        if (ocupado != null) return
        viewModelScope.launch {
            ocupado = texto
            try { bloque() } catch (e: Exception) { mensaje = e.message ?: "Algo falló" }
            ocupado = null
            refrescarRespaldos()
        }
    }

    fun conectar() {
        if (!adb.estaEmparejado) { conexion = Conexion.SIN_EMPAREJAR; return }
        viewModelScope.launch {
            conexion = Conexion.CONECTANDO
            conexion = if (adb.asegurarConexion()) Conexion.CONECTADO else Conexion.DESCONECTADO
            if (conexion == Conexion.CONECTADO) cargarTodo()
        }
    }

    /** Paso 1 del emparejamiento: aviso con campo para el código. */
    fun pedirCodigo() {
        PairingReceiver.mostrar(getApplication(), "Abre «Vincular dispositivo con código» y escribe aquí el código")
    }

    /** Alternativa en pantalla dividida: el usuario escribe el código en la app. */
    fun emparejarManual(codigo: String) = tarea("Emparejando…") {
        val puerto = PairingDiscovery.buscarPuerto(getApplication())
            ?: throw IllegalStateException("No encontré el servicio. Deja abierta la ventana del código.")
        if (!adb.emparejar(puerto, codigo)) throw IllegalStateException("Código incorrecto")
        mensaje = "Emparejado"
        conectar()
    }

    private suspend fun cargarTodo() {
        Catalogo.tweaks.forEach { tweaksActivos[it.id] = runCatching { opt.tweakActivo(it) }.getOrDefault(false) }
        escalaAnimacion = runCatching { opt.escalaAnimacionActual() }.getOrDefault("—")
        congelador = runCatching { opt.congeladorActivo() }.getOrNull()
        cargarDebloat()
        refrescarRespaldos()
    }

    private suspend fun cargarDebloat() {
        val instaladas = opt.appsInstaladas()
        val deshabilitadas = opt.appsDeshabilitadas()
        debloatDisponibles.clear()
        debloatDisponibles.addAll(Catalogo.debloat.filter { it.paquete in instaladas })
        debloatDeshabilitadas.clear(); debloatMarcadas.clear()
        debloatDisponibles.forEach {
            val d = it.paquete in deshabilitadas
            debloatDeshabilitadas[it.paquete] = d
            debloatMarcadas[it.paquete] = true // todo lo recomendado viene marcado
        }
        protegidasPresentes.clear()
        protegidasPresentes.addAll(Catalogo.protegidas.keys.filter { it in instaladas })
    }

    fun cambiosDebloat(): Int = debloatDisponibles.count {
        debloatMarcadas[it.paquete] != debloatDeshabilitadas[it.paquete]
    }

    fun aplicarDebloat() = tarea("Aplicando debloat…") {
        val deshabilitar = debloatDisponibles.filter {
            debloatMarcadas[it.paquete] == true && debloatDeshabilitadas[it.paquete] == false
        }.map { it.paquete }.toSet()
        val habilitar = debloatDisponibles.filter {
            debloatMarcadas[it.paquete] == false && debloatDeshabilitadas[it.paquete] == true
        }.map { it.paquete }.toSet()
        mensaje = opt.aplicarDebloat(deshabilitar, habilitar)
        cargarDebloat()
    }

    fun alternarTweak(t: Tweak, activar: Boolean) = tarea(if (activar) "Aplicando…" else "Restaurando…") {
        if (activar) opt.activarTweak(t) else opt.desactivarTweak(t)
        tweaksActivos[t.id] = opt.tweakActivo(t)
        escalaAnimacion = opt.escalaAnimacionActual()
    }

    fun compilarApps() = tarea("Optimizando apps… puede tardar varios minutos") {
        mensaje = opt.compilarApps()
    }

    fun cargarApps() = tarea("Leyendo apps…") {
        val l = opt.appsDeUsuario()
        apps.clear(); apps.addAll(l)
    }

    fun restringir(app: EstadoApp, restringir: Boolean) = tarea("Aplicando…") {
        opt.restringirFondo(app, restringir)
        val i = apps.indexOfFirst { it.paquete == app.paquete }
        if (i >= 0) apps[i] = app.copy(restringida = restringir)
    }

    fun deshacer(e: EntradaRespaldo) = tarea("Deshaciendo…") {
        opt.deshacer(e)
        mensaje = "Se deshizo: ${e.etiqueta}"
        cargarTodo()
        if (apps.isNotEmpty()) { val l = opt.appsDeUsuario(); apps.clear(); apps.addAll(l) }
    }

    private fun refrescarRespaldos() {
        respaldos.clear(); respaldos.addAll(opt.respaldo.lista())
    }
}
