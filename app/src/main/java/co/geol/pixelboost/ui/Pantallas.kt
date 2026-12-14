package co.geol.pixelboost.ui

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import co.geol.pixelboost.tweaks.Catalogo
import co.geol.pixelboost.tweaks.Grupo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------- piezas comunes ----------

private fun LazyListScope.titulo(texto: String, subtitulo: String? = null) {
    item {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 12.dp)) {
            Text(texto, style = MaterialTheme.typography.displaySmall)
            subtitulo?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun LazyListScope.seccion(texto: String) {
    item {
        Text(texto, Modifier.padding(start = 20.dp, top = 16.dp, bottom = 6.dp),
            style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun Fila(
    titulo: String,
    detalle: String? = null,
    inicio: (@Composable () -> Unit)? = null,
    fin: (@Composable () -> Unit)? = null,
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        inicio?.invoke()
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge)
            detalle?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        fin?.invoke()
    }
}

@Composable
private fun SinConexion() {
    Column(Modifier.padding(24.dp)) {
        Text("Conecta primero", style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(8.dp))
        Text("Ve a Inicio y empareja PixelBoost con la depuración inalámbrica.",
            style = MaterialTheme.typography.bodyLarge)
    }
}

// ---------- Inicio ----------

@Composable
fun PantallaInicio(vm: PixelBoostViewModel, irA: (Int) -> Unit) {
    val ctx = LocalContext.current
    var codigo by remember { mutableStateOf("") }
    val conectado = vm.conexion == Conexion.CONECTADO

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        titulo("PixelBoost", "${Build.MODEL} · Android ${Build.VERSION.RELEASE}")

        item {
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (conectado) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                ),
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(if (conectado) Icons.Outlined.Link else Icons.Outlined.LinkOff, null)
                        Text(
                            when (vm.conexion) {
                                Conexion.CONECTADO -> "Conectado por ADB inalámbrico"
                                Conexion.CONECTANDO -> "Conectando…"
                                Conexion.DESCONECTADO -> "Desconectado"
                                Conexion.SIN_EMPAREJAR -> "Falta emparejar"
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    when (vm.conexion) {
                        Conexion.CONECTADO -> Text("Sin PC. Se reconecta sola al abrir la app.",
                            style = MaterialTheme.typography.bodyMedium)
                        Conexion.DESCONECTADO -> {
                            Text("Revisa que estés en una red Wi‑Fi y que la depuración inalámbrica esté encendida.",
                                style = MaterialTheme.typography.bodyMedium)
                            Button(onClick = { vm.conectar() }) { Text("Reconectar") }
                        }
                        Conexion.SIN_EMPAREJAR -> {
                            Text(
                                "1. Activa las Opciones de desarrollador y entra a Depuración inalámbrica.\n" +
                                    "2. Toca «Pedir código» aquí abajo.\n" +
                                    "3. En Ajustes toca «Vincular dispositivo con código» y escribe ese código en la notificación de PixelBoost.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { vm.pedirCodigo() }) { Text("Pedir código") }
                                OutlinedButton(onClick = {
                                    ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }) { Text("Abrir ajustes") }
                            }
                            Text("¿Usas pantalla dividida? Escribe el código aquí:",
                                style = MaterialTheme.typography.bodyMedium)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = codigo, onValueChange = { codigo = it.filter(Char::isDigit).take(6) },
                                    label = { Text("Código") }, singleLine = true, modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                )
                                FilledTonalButton(onClick = { vm.emparejarManual(codigo) }, enabled = codigo.length == 6) {
                                    Text("Emparejar")
                                }
                            }
                        }
                        Conexion.CONECTANDO -> {}
                    }
                }
            }
        }

        if (conectado) {
            seccion("Accesos")
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Acceso(Icons.Outlined.CleaningServices, "Debloat",
                            "${vm.cambiosDebloat()} por aplicar", Modifier.weight(1f)) { irA(1) }
                        Acceso(Icons.Outlined.Bolt, "Fluidez",
                            "Animaciones ${vm.escalaAnimacion}x", Modifier.weight(1f)) { irA(2) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Acceso(Icons.Outlined.BatteryChargingFull, "Batería",
                            "Apps en segundo plano", Modifier.weight(1f)) { irA(3) }
                        Acceso(Icons.Outlined.History, "Respaldo",
                            "${vm.respaldos.size} guardados", Modifier.weight(1f)) { irA(3) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Acceso(icono: ImageVector, titulo: String, detalle: String, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier.clickable(onClick = onClick), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Column(Modifier.padding(16.dp)) {
            Icon(icono, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            Text(detalle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---------- Debloat ----------

@Composable
fun PantallaDebloat(vm: PixelBoostViewModel) {
    if (vm.conexion != Conexion.CONECTADO) return SinConexion()
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        titulo("Debloat", "Solo lo recomendado. Se deshabilita, no se borra.")
        seccion("Recomendado")
        items(vm.debloatDisponibles, key = { it.paquete }) { app ->
            val marcada = vm.debloatMarcadas[app.paquete] == true
            val yaHecha = vm.debloatDeshabilitadas[app.paquete] == true
            Fila(
                titulo = app.nombre + if (yaHecha) " · deshabilitada" else "",
                detalle = "Ganas: ${app.ganas} · Pierdes: ${app.pierdes}",
                inicio = { Checkbox(marcada, { vm.debloatMarcadas[app.paquete] = it }) },
            )
        }
        item {
            Button(
                onClick = { vm.aplicarDebloat() },
                enabled = vm.cambiosDebloat() > 0 && vm.ocupado == null,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            ) { Text(if (vm.cambiosDebloat() > 0) "Aplicar ${vm.cambiosDebloat()} cambios" else "Todo al día") }
        }
        seccion("Protegidas")
        items(vm.protegidasPresentes) { p ->
            Fila(Catalogo.protegidas[p] ?: p, "No se puede tocar",
                inicio = { Icon(Icons.Outlined.Shield, null, tint = MaterialTheme.colorScheme.primary) })
        }
    }
}

// ---------- Fluidez ----------

@Composable
fun PantallaFluidez(vm: PixelBoostViewModel) {
    if (vm.conexion != Conexion.CONECTADO) return SinConexion()
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        titulo("Fluidez", "Animaciones actuales: ${vm.escalaAnimacion}x")
        Grupo.entries.forEach { grupo ->
            seccion(if (grupo == Grupo.RECOMENDADO) "Recomendados" else "Opcionales (gastan batería)")
            items(Catalogo.tweaks.filter { it.grupo == grupo }, key = { it.id }) { t ->
                Fila(
                    titulo = t.titulo,
                    detalle = "Ganas: ${t.ganas} · Pierdes: ${t.pierdes}",
                    fin = {
                        Switch(vm.tweaksActivos[t.id] == true, { vm.alternarTweak(t, it) }, enabled = vm.ocupado == null)
                    },
                )
            }
            if (grupo == Grupo.RECOMENDADO) item {
                Fila(
                    "Compilar apps con optimización",
                    "Ganas: apps abren más rápido tras la actualización · Pierdes: unos minutos y algo de calor",
                    fin = { FilledTonalButton(onClick = { vm.compilarApps() }, enabled = vm.ocupado == null) { Text("Compilar") } },
                )
            }
        }
        seccion("Solo verificar")
        item {
            Fila("Congelador de apps en caché",
                when (vm.congelador) { true -> "Activo, como debe ser"; false -> "Está apagado"; null -> "Sin dato" })
        }
    }
}

// ---------- Batería y respaldo ----------

@Composable
fun PantallaBateria(vm: PixelBoostViewModel) {
    if (vm.conexion != Conexion.CONECTADO) return SinConexion()
    val formato = remember { SimpleDateFormat("d MMM, HH:mm", Locale("es", "CO")) }
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        titulo("Batería", "Restringe apps para que no corran en segundo plano")
        seccion("Apps instaladas")
        if (vm.apps.isEmpty()) item {
            FilledTonalButton(onClick = { vm.cargarApps() }, enabled = vm.ocupado == null,
                modifier = Modifier.padding(horizontal = 20.dp)) { Text("Cargar apps") }
        }
        items(vm.apps, key = { it.paquete }) { app ->
            Fila(app.nombre, if (app.restringida) "Restringida" else "Puede correr en segundo plano",
                fin = { Switch(app.restringida, { vm.restringir(app, it) }, enabled = vm.ocupado == null) })
        }
        seccion("Respaldo")
        if (vm.respaldos.isEmpty()) item { Fila("Aún no hay cambios guardados") }
        items(vm.respaldos, key = { it.id }) { r ->
            Column {
                Fila(r.etiqueta, formato.format(Date(r.id)),
                    inicio = { Icon(Icons.Outlined.History, null, Modifier.size(22.dp)) },
                    fin = { AssistChip(onClick = { vm.deshacer(r) }, label = { Text("Deshacer") }) })
                HorizontalDivider(Modifier.padding(horizontal = 20.dp))
            }
        }
    }
}
