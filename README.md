# PixelBoost

App nativa de Android para optimizar un Pixel sin PC ni root: se empareja con la
depuración inalámbrica del propio teléfono y aplica los ajustes por ADB.

## Qué hace

- **Debloat "Recomendado"**: deshabilita (no borra) apps que no se usan y muestra qué ganas y qué pierdes con cada una. Wallet/NFC, la app de Google (Circle to Search), el launcher y otras apps clave están protegidas.
- **Fluidez**: animaciones a 0,5x, sin desenfoque de ventanas, toque largo de 300 ms y compilación optimizada de apps. Como opcionales: refresco fijo a 120 Hz y sin escaneo de Wi‑Fi/Bluetooth en segundo plano. También verifica que el congelador de apps en caché esté activo.
- **Batería**: restringe apps en segundo plano.
- **Respaldo**: antes de cada cambio guarda el estado anterior, y cualquier cambio se deshace con un toque.

## Instalar

Descarga la APK más reciente desde **Releases** (se compila sola en GitHub Actions con cada cambio).

## Primer uso

1. Activa las Opciones de desarrollador (toca 7 veces el número de compilación).
2. Conéctate a una red Wi‑Fi y enciende **Depuración inalámbrica**.
3. En PixelBoost toca **Pedir código**.
4. En Ajustes toca **Vincular dispositivo con código** y escribe el código en la notificación de PixelBoost.

Después de emparejar, la app se concede el permiso `WRITE_SECURE_SETTINGS`. Con él vuelve a encender sola la depuración inalámbrica después de cada reinicio, siempre que estés en Wi‑Fi.

## Firma fija (opcional)

Si no hay una clave configurada, cada compilación se firma con una clave distinta y hay que desinstalar la versión anterior antes de instalar la nueva. Para que las actualizaciones se instalen encima, crea un keystore y agrega estos secretos en *Settings → Secrets and variables → Actions*:

- `FIRMA_BASE64`: el archivo .jks en base64
- `FIRMA_CLAVE`: la contraseña
- `FIRMA_ALIAS`: el alias de la clave
