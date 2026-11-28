# Shenlong Galería

Galería de fotos y videos para Android, hecha desde cero con **Kotlin + Jetpack Compose** (Material 3).
Logo e imagen del título: los tuyos (`app/src/main/res/drawable-nodpi/` y `mipmap-*`).

## Qué incluye

- Álbumes (carpetas del dispositivo), pestaña **Fotos** (todo) y pestaña **Favoritos**
- Miniaturas de fotos, GIF animados y videos (con duración)
- Visor a pantalla completa: deslizar entre archivos, **zoom** (pellizco y doble toque), modo inmersivo
- **Reproductor de video** (Media3 / ExoPlayer)
- Selección múltiple (mantener pulsado): compartir, favorito, eliminar
- Compartir, **detalles** (nombre, ruta, tamaño, resolución, fecha), **presentación** automática
- Eliminar con el diálogo del sistema (Android 11+) o confirmación propia (Android 10 y anteriores)
- Ocultar / mostrar álbumes
- Ajustes: tema claro/oscuro/sistema, columnas de fotos y álbumes, orden (fecha/nombre/tamaño), mostrar videos
- "Abrir con…": puede abrir fotos y videos desde otras apps
- Español e inglés
- Android 8.0 (API 26) en adelante

## Compilar con GitHub Desktop (sin instalar nada en tu PC)

1. Descomprime el ZIP.
2. En **GitHub Desktop**: `File → Add local repository…` y elige la carpeta (si te dice que no es un repositorio, pulsa *create a repository*). Haz **Commit** y **Publish repository**.
3. En github.com abre tu repositorio → pestaña **Actions** → se ejecuta **Build APK** (o ejecútalo con *Run workflow*).
4. Al terminar (unos 5-8 min), entra a la ejecución y descarga **ShenlongGaleria-apk** en la sección *Artifacts*.

Sin firma propia genera un APK de **debug** (instalable). Con tu firma genera el **release** firmado.

## Poner tu firma (keystore)

1. Crea tu keystore (una sola vez, guárdalo bien y **nunca lo subas al repositorio**):

   ```
   keytool -genkeypair -v -keystore shenlong.jks -alias shenlong -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Conviértelo a texto:
   - Linux/macOS: `base64 -w0 shenlong.jks`
   - Windows (PowerShell): `[Convert]::ToBase64String([IO.File]::ReadAllBytes("shenlong.jks"))`
3. En GitHub: *Settings → Secrets and variables → Actions → New repository secret*, crea:

   | Secreto | Valor |
   |---|---|
   | `KEYSTORE_BASE64` | el texto del paso 2 |
   | `KEYSTORE_PASSWORD` | contraseña del keystore |
   | `KEY_ALIAS` | `shenlong` (o el alias que usaste) |
   | `KEY_PASSWORD` | contraseña de la clave |

4. Vuelve a ejecutar **Build APK**: ahora el artefacto es el APK **release firmado**.

Para firmar en tu propia PC con Android Studio: copia `keystore.properties.example` a `keystore.properties`, rellénalo y ejecuta `./gradlew assembleRelease`.

## Personalizar

| Qué | Dónde |
|---|---|
| Nombre de la app | `app/src/main/res/values/strings.xml` → `app_name` |
| ID del paquete (tu "firma" de desarrollador) | `app/build.gradle.kts` → `applicationId` y `namespace` (y renombra la carpeta `com/shenlong/galeria` + las líneas `package`) |
| Versión | `app/build.gradle.kts` → `versionCode` / `versionName` |
| Colores neón | `ui/theme/Theme.kt` |
| Icono | `drawable-nodpi/ic_launcher_foreground.png` + `values/colors.xml` (fondo) |
| Título dentro de la app | `drawable-nodpi/title_shenlong.png` |
| Icono 512×512 para Play Store | `assets/icon_512.png` |

## Estructura

```
app/src/main/java/com/shenlong/galeria/
├── MainActivity.kt          punto de entrada, tema, "abrir con…"
├── GalleryViewModel.kt      estado: medios, álbumes, favoritos, ajustes
├── ShenlongApp.kt           Coil (miniaturas de video, GIF)
├── data/                    Models, MediaRepository (MediaStore), Prefs
└── ui/                      Navigation, HomeScreen, MediaGridScreen, ViewerScreen,
                             SettingsScreen, PermissionGate, Common, theme/
```

## Ideas para seguir

Papelera de reciclaje, editor básico (recortar/rotar), renombrar/mover/copiar, fondo de pantalla,
bloqueo con huella para álbumes ocultos, búsqueda y agrupar por fecha.

## Licencia

Código escrito desde cero (no copia código de Fossify Gallery), así que puedes ponerle la licencia que quieras.
Si más adelante copias código de Fossify, ese código sí es GPL v3 y tu app tendría que serlo también.
