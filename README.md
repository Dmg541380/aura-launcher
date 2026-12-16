<p align="center">
  <img src="docs/logo.png" alt="Logo de Aura Launcher" width="140">
</p>

<h1 align="center">Aura Launcher</h1>

<p align="center">
  Launcher para Android minimalista, hecho en Java, con <b>Auri</b>, una mascota que reacciona a lo que pasa en tu teléfono.<br>
  Pensado para el Galaxy S24 y compilado en el propio teléfono con Code on the Go.
</p>

<p align="center">
  <a href="https://github.com/Dmg541380/aura-launcher/releases/latest"><img src="https://img.shields.io/github/v/release/Dmg541380/aura-launcher?label=versi%C3%B3n&logo=android&logoColor=white&color=3DDC84" alt="Última versión"></a>
  <img src="https://img.shields.io/badge/Android-10%2B-555" alt="Necesita Android 10 o más nuevo">
  <a href="LICENSE"><img src="https://img.shields.io/badge/licencia-MIT-blue" alt="Licencia MIT"></a>
  <a href="https://github.com/Dmg541380/aura-launcher/releases"><img src="https://img.shields.io/github/downloads/Dmg541380/aura-launcher/total?label=descargas&color=8A2BE2" alt="Descargas"></a>
</p>

<p align="center">
  <a href="https://github.com/Dmg541380/aura-launcher/releases/latest"><b>⬇ Descargar para Android (APK)</b></a>
</p>

<p align="center">
  <b>Diego García</b> · gratis y de código abierto ·
  <a href="#donaciones">Donaciones</a> ·
  también hice <a href="https://github.com/Dmg541380/dmg-sound">DMG Sound</a>
</p>

<p align="center"><sub><b>English:</b> Aura is a free, open-source minimalist Android launcher written in Java,
with Auri, a little mascot that reacts to Wi‑Fi, charging, music and notifications. The app is in Spanish.</sub></p>

<p align="center">Si te gusta, dale una estrella (<b>Star</b>, arriba a la derecha): así GitHub se lo muestra a más gente.</p>

---

## Qué hace

- **Inicio limpio:** hora grande, fecha, cuatro círculos (temperatura, RAM, ChatGPT, Claude) y la barra de la IA abajo, que abre Claude con un toque.
- **Auri, la mascota:** parpadea, te sigue con la mirada, baila con la música, salta con confeti al conectar el Wi‑Fi, celebra al cargar y avisa cuando la batería baja. No usa ninguna IA de pago.
- **Luces en el borde:** roja con batería baja o en No molestar, azul al jugar y **verde unos segundos al conectar el cargador**.
- **Isla de música** estilo Apple, con carátula, color de la portada y barra para adelantar. Se lleva bien con [DMG Sound](https://github.com/Dmg541380/dmg-sound).
- **Hoy:** notificaciones de tus redes escritas como frases, gigas del mes, tiempo en pantalla y uso de IA del día.
- **Muchos estilos de inicio y de bloqueo**, íconos redondos y personalizables, dock de vidrio y paquetes de íconos (Circo, Appstract o cualquiera instalado).
- **Ajustes en una sola pantalla**, sin menús dentro de menús.
- **Liviano:** sin librerías externas, pausa las animaciones al salir y libera memoria.

La lista completa de cambios, versión por versión, está en [docs/HISTORIAL.md](docs/HISTORIAL.md).

## Descargar

1. Abre la [última versión](https://github.com/Dmg541380/aura-launcher/releases/latest) y baja el archivo `.apk`.
2. Ábrelo en el teléfono y permite instalar apps de esta fuente.
3. Pulsa el botón de inicio y elige **Aura → Siempre**.

Necesita Android 10 o más nuevo.

### Permisos (una sola vez)

Mantén presionado un espacio vacío del inicio → **Permisos**:

- **Notificaciones:** isla de música, redes y chats.
- **Acceso de uso:** tiempo por app, consumo de IA y gigas.
- **Mostrar sobre otras apps:** luz del borde (también la verde al cargar).
- **No molestar:** para activarlo desde Aura.

El único acceso a internet es para el clima ([Open‑Meteo](https://open-meteo.com), sin cuenta ni clave).

## Compilar

En el teléfono con **Code on the Go**:

1. Descarga el código (**Code → Download ZIP**) y descomprímelo.
2. En Code on the Go abre la carpeta que tiene `settings.gradle`.
3. Espera a que Gradle sincronice (la primera vez necesita internet) y compila `app` (**assembleDebug** o **assembleRelease**).

En un PC con Android Studio o con la línea de comandos: `./gradlew assembleDebug`.

Requisitos: compileSdk 34, minSdk 29, AGP 8.2.2, Gradle 8.2, Java 8.

> Las fotos de fondo de algunos estilos no están en el repositorio. Sin ellas, esos estilos usan su fondo dibujado; también puedes poner tu propia foto en **Ajustes → Inicio → Foto del estilo**.

## Estructura

```
app/src/main/java/com/aura/launcher/   código del launcher (Java)
app/src/main/assets/icons/             íconos mínimos (Phosphor + Simple Icons)
app/src/main/assets/circo/             paquete Circo
app/src/main/assets/appstract/         paquete Appstract
app/src/main/assets/fonts/             tipografías libres
docs/                                  historial de cambios e imágenes del README
```

## Créditos

- [Circo Icon Pack](https://github.com/Mookiies/CircoIconPack), de Mookiies. Apache 2.0.
- [Appstract](https://github.com/s-anupam/Appstract), de s-anupam. Apache 2.0.
- [Phosphor Icons](https://phosphoricons.com). MIT.
- [Simple Icons](https://simpleicons.org). CC0. Los logotipos son marcas de sus dueños y solo se usan para identificar cada app.
- Tipografías de [Google Fonts](https://fonts.google.com) (SIL OFL 1.1, Apache 2.0 y Ubuntu Font Licence). Detalle en [assets/fonts/LICENCIAS.md](app/src/main/assets/fonts/LICENCIAS.md).
- Clima: [Open‑Meteo](https://open-meteo.com).

## Donaciones

Aura es gratis. Si te sirve y quieres apoyar el proyecto, puedes dejar una propina.

Dona con **Nequi** o con cualquier banco por **Bre-B** escaneando este código:

<img src="docs/nequi-qr.jpg" alt="Código QR de Nequi / Bre-B de Diego García" width="220">

Gracias de corazón: cada aporte ayuda a seguir mejorando la app.

## Licencia

El código de Aura está bajo la [licencia MIT](LICENSE). Los íconos y las tipografías incluidos conservan sus propias licencias (ver Créditos).
