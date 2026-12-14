package co.geol.pixelboost.tweaks

/** Un valor de `settings` (global, secure o system). */
data class Ajuste(val espacio: String, val clave: String, val valor: String)

enum class Grupo { RECOMENDADO, OPCIONAL }

/** Ajuste de fluidez aprobado. Se activa/desactiva con un interruptor y siempre deja respaldo. */
data class Tweak(
    val id: String,
    val titulo: String,
    val ganas: String,
    val pierdes: String,
    val grupo: Grupo,
    val ajustes: List<Ajuste>,
)

/** App que se puede deshabilitar (no se desinstala: se revierte con un toque). */
data class AppBloat(val paquete: String, val nombre: String, val ganas: String, val pierdes: String)

object Catalogo {

    val tweaks = listOf(
        Tweak(
            "animaciones", "Animaciones a 0,5x",
            "Todo se siente más rápido", "Nada; si se ve brusco, vuelve a 0,75x",
            Grupo.RECOMENDADO,
            listOf("window_animation_scale", "transition_animation_scale", "animator_duration_scale")
                .map { Ajuste("global", it, "0.5") }
        ),
        Tweak(
            "desenfoque", "Quitar desenfoque de ventanas",
            "Menos carga al GPU en notificaciones y Recientes", "El efecto de vidrio esmerilado",
            Grupo.RECOMENDADO,
            listOf(Ajuste("global", "disable_window_blurs", "1"))
        ),
        Tweak(
            "toque_largo", "Toque largo de 400 a 300 ms",
            "Menús y selección de texto responden antes", "Puedes abrir un menú sin querer al hacer scroll",
            Grupo.RECOMENDADO,
            listOf(Ajuste("secure", "long_press_timeout", "300"))
        ),
        Tweak(
            "refresco_120", "Refresco fijo a 120 Hz",
            "El scroll nunca baja a 60 Hz", "Es el ajuste que más batería gasta",
            Grupo.OPCIONAL,
            listOf(
                Ajuste("system", "min_refresh_rate", "120.0"),
                Ajuste("system", "peak_refresh_rate", "120.0"),
            )
        ),
        Tweak(
            "escaneo", "Sin escaneo de Wi‑Fi y Bluetooth en segundo plano",
            "Menos actividad de fondo y algo de batería", "Algo de precisión de ubicación en interiores",
            Grupo.OPCIONAL,
            listOf(
                Ajuste("global", "wifi_scan_always_enabled", "0"),
                Ajuste("global", "ble_scan_always_enabled", "0"),
            )
        ),
    )

    /**
     * Debloat "Recomendado" para Pixel. Solo se muestran las que estén instaladas,
     * así sirve para otros Pixel del grupo.
     */
    val debloat = listOf(
        AppBloat("com.android.egg", "Easter egg de Android", "Un proceso menos", "El juego oculto de la versión"),
        AppBloat("com.google.android.apps.aiwallpapers", "Fondos con IA", "RAM y batería", "Crear fondos con IA"),
        AppBloat("com.google.android.apps.emojiwallpaper", "Fondos de emoji", "RAM", "Fondos de emoji"),
        AppBloat("com.android.dreams.basic", "Protector de pantalla básico", "Menos procesos", "Salvapantallas de colores"),
        AppBloat("com.android.dreams.phototable", "Protector de pantalla de fotos", "Menos procesos", "Salvapantallas de fotos"),
        AppBloat("com.google.android.apps.tips", "Consejos de Pixel", "Menos notificaciones", "La app de consejos"),
        AppBloat("com.google.android.apps.dreamliner", "Pixel Stand", "Un servicio menos", "Funciones del Pixel Stand"),
        AppBloat("com.google.android.apps.dreamlinerupdater", "Actualizador de Pixel Stand", "Un servicio menos", "Actualizar el Pixel Stand"),
        AppBloat("com.google.android.printservice.recommendation", "Recomendador de impresión", "Un servicio menos", "Sugerencias de impresoras"),
        AppBloat("com.android.bips", "Servicio de impresión predeterminado", "Un servicio menos", "Imprimir desde el teléfono"),
        AppBloat("com.google.android.apps.accessibility.voiceaccess", "Voice Access", "RAM", "Controlar el teléfono con la voz"),
        AppBloat("com.google.android.accessibility.soundamplifier", "Amplificador de sonido", "Un servicio menos", "Amplificar sonido ambiente"),
    )

    /** Nunca se tocan: sostienen Circle to Search, Wallet/NFC, el launcher y la salud del dispositivo. */
    val protegidas = mapOf(
        "com.google.android.apps.walletnfcrel" to "Google Wallet (pagos NFC)",
        "com.android.nfc" to "NFC",
        "com.google.android.gms" to "Servicios de Google Play",
        "com.google.android.googlequicksearchbox" to "App de Google (Circle to Search)",
        "com.google.android.as" to "Android System Intelligence",
        "com.google.android.apps.nexuslauncher" to "Pantalla de inicio de Pixel",
        "com.google.android.apps.turbo" to "Servicios de salud del dispositivo",
    )
}
