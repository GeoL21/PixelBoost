# PixelBoost — notas para Claude

- App personal de Jorge (GeoL21). Toda la interfaz y los textos van en español.
- Estilo PixelUI: colores Material You (dynamic color), títulos grandes y letras con más peso. No usar color vino salvo que él lo pida.
- Kotlin + Jetpack Compose. El paquete es `co.geol.pixelboost`, con minSdk 30 (el emparejamiento inalámbrico existe desde Android 11).
- ADB dentro de la app con `libadb-android` (JitPack). El certificado del cliente se genera con BouncyCastle.
- Antes de cualquier cambio en el sistema hay que guardar un respaldo (`Respaldo.kt`). Nunca se tocan los paquetes de `Catalogo.protegidas`.
- La APK se compila en GitHub Actions (`.github/workflows/compilar.yml`) y se publica en Releases.
- Antes de agregar un ajuste nuevo, mostrar un bosquejo y esperar su aprobación.
