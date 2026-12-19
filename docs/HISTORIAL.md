# Aura Launcher

Launcher para Android (pensado para el Galaxy S24). Proyecto Java sin librerías externas, listo para Code on the Go.

## Compilar
1. Descomprime el zip y abre en Code on the Go la carpeta `AuraLauncher` (la que tiene `settings.gradle`).
2. Espera a que Gradle sincronice (la primera vez necesita internet) y compila `app` (assembleDebug).
3. Pulsa el botón de inicio y elige **Aura → Siempre**.

Requisitos: Android 10+ (minSdk 29), compileSdk 34, AGP 8.2.2, Gradle 8.2.

## Permisos (una sola vez)
Mantén presionado un espacio vacío del inicio → **Permisos**:
- **Notificaciones**: isla de música, redes y chats de WhatsApp.
- **Acceso de uso**: tiempo por app, consumo de IA, gigas y saber cuándo juegas.
- **Mostrar sobre otras apps**: luz del borde (también la verde al cargar) y abrir la música al conectar audífonos.
- **No molestar**: para activarlo desde Aura.

## Pantalla de inicio (desliza ← → entre páginas)
**Inicio**
- Isla de música arriba, estilo Apple: se expande al tocarla, con la carátula, el color de la portada y una barra para adelantar. Debajo, una **barra de ecualizador** mientras suena la música.
- Reloj, fecha y batería en cápsula con líquido.
- Barra de velocidad de red siempre en movimiento, con la temperatura y el almacenamiento libre al lado.
- Interruptores: **No molestar** (luz roja en el borde) y **Audífonos ♪** (mantén presionado para elegir la app de música).
- **Auri**, la mascota con ojitos: parpadea, te sigue con la mirada y saluda cuando la tocas o cuando vuelves. Se estresa sin internet, duerme de madrugada y se pone feliz con un corazón cuando te escribe alguien importante (Ajustes → Contactos importantes).
- Tus apps favoritas.

**Hoy**
- **Redes en un solo sitio**, escritas como frases: "Mario te escribió: …", "Tienes un correo de …", "En Facebook, María comentó tu foto".
- Gigas de datos móviles del mes y Wi-Fi de hoy.
- Tiempo en pantalla: las apps que más usaste y cuánto duraste seguido en la última.
- Consumo de IA de hoy (Claude, ChatGPT, Gemini…).

**Abajo**: la barra delgada de la IA, "respirando" como si estuviera lista para escuchar. Al tocarla abre Claude; el micrófono abre el asistente de voz.

## Efectos
- Al presionar una app salen **luces detrás del ícono** con su color.
- Al abrirla, la pantalla **se quema como en Linux** o **se desintegra en pedacitos** (Ajustes → Animación).
- Al jugar, el borde se enciende de **azul**. En No molestar, de **rojo**. Con batería baja, de **rojo**.
- Al **conectar el cargador**, el borde se enciende de **verde** unos 12 segundos y se apaga suave. Sin el permiso "Mostrar sobre otras apps" solo se ve dentro de Aura. Se apaga en Ajustes con el interruptor de la luz del borde.

## Límites honestos
- Los chats y las redes salen de las notificaciones: solo ves lo que llegó como notificación, no el historial completo.
- Android no deja leer el porcentaje de tu plan de Claude: Aura mide el tiempo de uso.
- El ecualizador es simulado por defecto. Con "Ecualizador con el audio real" sigue la música de verdad, pero Android pide el permiso de micrófono para eso.

---

## Aura 4: más simple y más liviano

- **Inicio:** arranca con tu boceto (hora grande, fecha, 4 círculos y la barra de Claude). Los otros estilos siguen en Ajustes → Pantalla de inicio.
- **Ajustes en una sola pantalla:** todas las secciones van una debajo de otra, sin entrar y salir de menús. Al tocar tu perfil o las vistas previas, baja a su sección.
- **Luz verde al cargar:** igual que la roja de batería baja, pero verde y solo unos segundos.
- **Más liviano:** revisa la app abierta cada 5 segundos (antes 2,5) y las vistas previas de estilos se dibujan solo cuando aparecen en pantalla. La presentación al abrir viene apagada (se enciende en Ajustes).
- Se quitó el chat a un lado, que ya no se usaba.

## Aura 3: novedades

- **Íconos redondos y personalizables.** Por defecto son redondos. En Ajustes → *Forma de los íconos* puedes elegir Redondo, Squircle, Cuadrado redondeado, Gota u Original. Para cambiar el ícono de una app, mantenla presionada y toca **Cambiar ícono…**; la imagen se elige de la galería. Con **Restaurar ícono** vuelve el original.
- **Panel de IA en el borde.** Es un panel negro pegado a la derecha con anillos para Claude, ChatGPT, Gemini y otras.
  - El % es el tiempo de uso de hoy frente a tu meta diaria (por defecto 60 min; se cambia en el engranaje).
  - Toca un anillo para abrir esa IA.
  - Mantén presionado para ver los minutos.
- **Dock de vidrio estilo Mac.**
  - A la izquierda van tus apps fijas (hasta 5) y a la derecha, después del separador, las más usadas de la semana (las que tienen un punto debajo).
  - Al pasar el dedo se agrandan como en macOS y aparece el nombre.
  - Mantén presionado un ícono para ver sus opciones.
- **Muesca estilo Apple.**
  - Muestra la hora y los íconos de quienes te escribieron.
  - Cuando llega algo, asoma el aviso unos 4 segundos; si lo tocas, lo abre.
  - Si no suena nada, al tocarla se abre **DMG Sound** (o tu app de música).
  - Si suena música, al tocarla se abre el reproductor. Mantenla presionada para abrir el reproductor en cualquier momento.
- **Bola de volumen.** Está dentro del reproductor. Gírala con el dedo para subir o bajar el volumen; cambia de color de azul a verde, ámbar y rojo, y vibra en cada paso.
- **Auri camina sobre la hora.**
  - Baila cuando hay música (♪).
  - Salta con confeti cuando se conecta el Wi‑Fi.
  - Bosteza y dice que tiene pereza.
  - Grita cuando la batería baja del 15 %, y aparece una **barra roja** arriba.
  - Celebra cuando lo conectas a cargar.
  - Se da cuenta cuando llega una notificación.
  - Te recomienda DMG Sound: toca su globo para abrirlo.
- **Cajón nuevo.**
  - Arriba eliges **Grupos** o **A–Z**.
  - En Grupos, las apps se agrupan en tarjetas (Sugerencias, IA, Social, Música, Video, Juegos, Fotos, Productividad, Finanzas, Compras, Mapas, Noticias, Sistema). Cada tarjeta muestra 3 íconos grandes y un racimo 2×2; toca el racimo para ver todo el grupo.
  - Abajo a la derecha hay una **rueda para girar**, como la de un iPod: en A–Z salta de letra en letra y en Grupos baja fila por fila. Toca el centro para volver arriba.

### Memoria (RAM)
- Los íconos ya no se guardan en memoria: se dibujan con su forma y van a una caché de tamaño limitado (1/16 de la memoria de la app, máximo 16 MB). Android la vacía cuando necesita memoria.
- Las animaciones solo corren con la pantalla visible. Auri en reposo baja a unos 8 cuadros por segundo.

### Límites honestos
- La muesca solo existe dentro del launcher. Android no deja que una app dibuje encima de la barra de estado del sistema, así que no aparece mientras usas otras apps.
- El % de IA es tiempo de uso frente a tu meta. Las apps de IA no dan a otras apps el % de su plan.
- No se compiló aquí, porque no hay SDK de Android disponible. Se revisaron la sintaxis y los nombres de métodos.

---

## Aura 4: mascota tipo Tamagotchi y nuevo inicio

### Mascotas originales (Ajustes → Mascota → Personaje, o mantén presionado el botón 🐾)
- **Cacao**: muñeco café, cachetón y con orejitas. Es la mascota por defecto.
- **Perrito**: con orejas caídas, hocico, una mancha en el ojo y una colita que se mueve más cuando está feliz.
- **Auri**: verde menta, con un brotecito en la cabeza.

### Cuidados
- Tiene cuatro necesidades: **comida, energía, limpieza y diversión**. Bajan con el tiempo y no gastan batería, porque se calculan por el tiempo que pasa.
- Tócalo para abrir su menú: 🍔 Comer, 🍦 Helado, 🫧 Bañar, 💤 Dormir/Despertar y 🎵 Música (abre DMG Sound). Cada botón tiene un anillo que muestra cómo está esa necesidad.
- Hace **popó** después de comer y aparece sobre la hora. Tócala para limpiarla. Si no lo limpias, se ensucia: le salen manchas, olor y una mosquita.
- A veces le da antojo de **helado**. Cuando necesita algo, aparece una nube de pensamiento; tócala para dárselo.
- **Arrástralo** por la pantalla: cae con gravedad sobre la hora, sobre las tarjetas o sobre el dock. Si lo sacudes mucho, se marea 😵‍💫.
- Sigue atento al teléfono:
  - Baila con la música.
  - Grita con la batería baja.
  - Se estresa sin internet.
  - Salta con el Wi‑Fi.
  - Se pone feliz con tus contactos importantes.
  - Se da cuenta cuando llega una notificación.

### En WhatsApp
- La mascota se asoma por el borde izquierdo. Tócala para que te diga algo, o arrástrala arriba o abajo.
- Con música baila, y con un contacto importante pone ojos de corazón.
- Necesita el permiso "Mostrar sobre otras apps". Se apaga en Ajustes → Se asoma en WhatsApp.

### Nuevo inicio
- Fecha, batería y botón de **ajustes** ⚙️.
- La hora, con la mascota caminando encima.
- **Sistema**: anillos de RAM, espacio, batería y temperatura, más la velocidad de la red.
- **IA hoy**: el ícono real de cada IA dentro de un anillo de color, con su % de la meta y los minutos de hoy.
- Accesos rápidos: No molestar, Audífonos, Mascota y Apps.
- Íconos de apps siempre redondos.
- Los ajustes salen en una hoja de vidrio y las tarjetas entran en cascada.

## Aura 5
- Mascota pixel (Cacao, Perrito, Auri) con 14 actividades: come, duerme, pelea, juega fútbol, mago, skate, DJ, etc. Menú "🎲 Jugar".
- Muesca en la cámara: toque = música, doble toque = motivación, deslizar a los lados = volumen, deslizar abajo = reproductor.
- Luz celestial al llegar notificaciones (en el launcher y sobre otras apps con permiso de superposición).
- Muesca lateral de IA en el borde derecho: anillos de consumo, arrastrable, se oculta, engranaje.
- Estudio de íconos: estilos Limpio, Glass, Pastel, Mono, Neón; tamaño 85–120 %; etiquetas on/off.
- "Tus apps hoy" + anillos de uso en el dock.
- Estilo glass, ventanas redondeadas, cargadores animados, cajón con animación en cascada e íconos flotantes.
- Acabado "Botón" (nuevo predeterminado): disco blanco en relieve con sombra suave, aro interior hundido y el símbolo de cada app a color en el centro.
- Paquete de íconos **Circo** integrado (acabado por defecto): 587 íconos planos en círculo de colores, emparejados con tus apps por `appfilter.xml`. Las apps que no están en el paquete reciben un ícono generado al mismo estilo (círculo con color de la paleta Circo y símbolo blanco).
  - Créditos: Circo Icon Pack de Mookiies — https://github.com/Mookiies/CircoIconPack — Licencia Apache 2.0 (copia en `app/src/main/assets/circo/LICENSE.txt`).

## Inicio minimalista
- Inicio: hora estilo Pixel (horas sobre minutos, degradado oscuro), fecha, medidores sobrios en tono acero (solo las alertas en rojo), mascota, muesca lateral de IA con accesos directos, dock y barra de IA.
- "Tus apps hoy" y los accesos rápidos (No molestar, Audífonos, Mascota, Apps) pasan a la página "Hoy" (desliza a la izquierda).
- Dock: solo 4 apps, las más usadas de los últimos 7 días, siempre en acabado vidrio (con anillo de uso de hoy). Si no hay permiso de uso, se completan con las apps fijadas.

## Mandarina
- Nuevo personaje por defecto: "Mandarina", criatura naranja esponjosa con forma de nube de 8 lóbulos, dibujada en vectores con brillo de arcilla 3D (degradado radial, reflejo y halo suave).
- 19 actividades con accesorios dibujados: mago, DJ, trabajo con portátil, boxeo, fútbol, patineta, vaquero, detective con lupa, lectura, gamer con audífonos, visera de DJ, corona, siesta con almohada, snack, café, corazón, paraguas con lluvia, astronauta, laboratorio.
- Se cambia en Ajustes → Personaje (Mandarina, Auri, Cacao, Perrito).

## Aero Glass
- Todo con acabado Aero Glass (estilo Windows 7): tarjetas, hojas de ajustes, buscador, dock, barra de IA y muesca lateral llevan vidrio ahumado azulado, reflejo curvo arriba, vetas de luz diagonales, resplandor celeste abajo y borde interior luminoso (clase `AeroGloss`).
- Íconos: estilo "Aero Glass" por defecto, burbuja de vidrio con la ilustración Circo dentro.
- IA: solo Claude y ChatGPT. Se quitaron los botones de acceso rápido.

## Menú de apps estilo Niagara
- Sin grupos: lista vertical A–Z, una app por fila (letra de sección + ícono + nombre grande).
- Abecedario lateral en ola (`AlphaWaveView`): al deslizar, las letras cercanas se curvan y crecen, vibración suave por letra, burbuja con la letra y salto directo. Un punto marca la letra visible.
- Toque: la fila se desliza un poco a la derecha con luz detrás; toque largo abre el menú de la app. El buscador sigue arriba.

## Más íconos y formas
- Formas nuevas (se aplican a todos los acabados): Círculo, Squircle, Cuadro suave, Gota, Hoja, Hexágono, Flor, Guijarro.
- Acabado **Appstract** incluido (280 íconos abstractos). Créditos: Appstract — https://github.com/s-anupam/Appstract — Apache 2.0 (`assets/appstract/LICENSE.txt`).
- Acabado **Paquete instalado**: usa cualquier paquete de íconos instalado (formato ADW/Nova: Arcticons, Lawnicons, Delta, etc.). Se elige en Estudio de íconos → "Paquete instalado". Las apps que el paquete no cubre usan su fondo (iconback) y escala.

## Inicio más limpio
- Los 4 anillos de sistema pasan a una sola línea discreta bajo la fecha (RAM · GB libres · batería · temperatura). Al tocarla se abre Mantenimiento.
- La muesca lateral de IA queda guardada (se abre deslizando su manija).
- Barra de IA: muestra los datos que han gastado hoy Claude y ChatGPT (móvil + wifi), en vez del tiempo de uso.

## Refinamiento visual 2.0

- **Reloj:** tipografía ligera (peso 250); horas nítidas y minutos atenuados; sombra mínima. El color se adapta al fondo con WallpaperColors (texto oscuro en fondos claros) y se actualiza si cambias el fondo.
- **Panel lateral de IA:** cápsula de cristal oscuro, flotante (separada 10 dp del borde) y más delgada (50 dp). Anillos finos y engranaje dentro. Entrada escalonada al abrir; se sigue abriendo y cerrando con la manija.
- **Indicadores:** vuelven los 4 anillos (RAM, espacio, batería, temperatura), más pequeños, de un solo tono por modo. Rojo/naranja solo como alerta. Pulso sutil cuando cambia un valor. Solo se redibujan mientras animan.
- **Dock:** cápsula de cristal sin contorno; 4 apps con espaciado uniforme; lupa suave y rebote al tocar. Se quitó el redibujo continuo a 30 fps (los íconos flotantes).
- **Barra de IA:** menos brillo. Tocar el micrófono activa el reconocimiento de voz de Android dentro de Aura:
  - **Escuchando:** onda que sigue tu volumen y muestra la transcripción parcial.
  - **Procesando:** anillo girando y puntos.
  - **Respondiendo:** tu pregunta se revela y se envía a Claude/ChatGPT con "compartir texto". Si la app no lo acepta, se copia al portapapeles y se abre la app.
  - Mantener presionado el micrófono abre el asistente del sistema (comportamiento anterior).
  - En reposo la barra va a unos 20 fps.
- **Mascota:** estados de escucha (ondas en la oreja) y pensando (nube con puntos), ligados a la voz. En modo juego juega con el control. Se conservan el saludo, la notificación y el reposo.
- **Modos** (mantener presionada la fecha o Ajustes → Modos):
  - **Música:** automático al conectar audífonos. Acento violeta y un chip de cristal sobre el dock con la canción o "Abrir <app>".
  - **Juego:** acento azul y tus juegos (categoría de juego de Android) en el dock; el panel de IA se oculta. Si lo activas y das el permiso, también se enciende No molestar, y al salir se restaura como estaba.
  - **Concentración:** se ocultan la mascota, los indicadores y el panel; el dock muestra las apps que elijas. No bloquea nada del sistema.

## Widgets estilo Pixel abajo

- La fila de 4 íconos de abajo se reemplaza por dos widgets Material You (`PixelWidgetsView`), con los colores tonales del sistema (Android 12+) o del fondo:
  - **Batería:** pastilla vertical con el nivel, rayo al cargar y nombre de los audífonos conectados. Al tocarlo se abre el uso de batería.
  - **De un vistazo:** fecha, clima (Open-Meteo, sin clave; se activa al tocar "Activar clima" y pide ubicación aproximada) y la próxima alarma. Si suena música, muestra la carátula, el título, el artista y los botones de reproducir/pausar y siguiente.
- La fila de apps (`DockView`) se conserva: se muestra en los modos Juego y Concentración, o siempre si cambias Ajustes → "Abajo del inicio".
- Permisos nuevos en el manifiesto: INTERNET (clima) y ACCESS_COARSE_LOCATION (solo se pide si activas el clima).

## Inicio como el boceto

Hora grande (horas sobre minutos), fecha centrada debajo, engranaje de Ajustes arriba a la derecha, 4 círculos (Temperatura, RAM, ChatGPT, Claude) y una barra de búsqueda abajo. Sin mascota, dock, widgets ni panel lateral en el inicio. Los círculos de temperatura y RAM muestran el anillo y el valor; los de ChatGPT y Claude abren la app y muestran los datos gastados hoy. La barra de búsqueda abre el cajón con el teclado listo. Ajustes → "Inicio" vuelve al inicio completo (mascota, widgets, barra de IA); los modos Juego y Concentración siguen mostrando el dock.

## Auri con IA

- La mascota vuelve al inicio del boceto (camina sobre la hora, los círculos y la búsqueda).
- Menú de cuidados de Auri: nuevo botón 💬 "Hablar". Escribes y Auri responde en su globo, con personalidad colombiana, la hora y la batería como contexto, y recuerda los últimos mensajes. Tocar su globo continúa la charla.
- Usa la API de Claude (modelo claude-haiku-5-5) con tu propia clave: Ajustes → "Auri con IA". La clave se guarda solo en el teléfono (SharedPreferences) y las charlas se cobran a tu cuenta de Anthropic.

## Ajustes del boceto (ronda 2)

- Abajo va la barra de Claude (la búsqueda de apps queda en el cajón, deslizando hacia arriba).
- Notch (isla de la cámara) más pequeña: más baja, más angosta, texto menor; se ensancha solo cuando suena música.
- Borde rojo cuando la batería llega a 15% o menos sin cargador: en todo el teléfono si Aura tiene "Mostrar sobre otras apps" y acceso a notificaciones; si no, dentro de Aura. Se apaga al cargar. Respeta el ajuste de luz del borde.
- Auri aparece en todas las pantallas del launcher (inicio, Hoy, cajón de apps, avisos) y camina por abajo fuera del inicio.
- Auri comenta cuando se conecta o se va el Wi‑Fi, cuando conectas o quitas el cargador (con el %) y al llegar a 20%.

## Consumo y burbuja de WhatsApp

- Aura pide 60 Hz como máximo (`preferredRefreshRate`): las animaciones están pensadas para 60 fps y en pantallas de 120 Hz gastaban el doble de CPU/GPU.
- Borde rojo, barra roja de batería baja y barra de IA en reposo ahora se redibujan a ~20/~8 fps con tiempo real (antes a la velocidad de la pantalla); el borde rojo usa 4 capas en vez de 6.
- El conteo de uso (NetworkStats/UsageStats) se consulta cada 3 minutos en vez de cada minuto (y al volver al inicio).
- Chat de WhatsApp a un lado: la pestaña delgada pasó a ser una burbuja redonda de 38 dp con el ícono de WhatsApp; se arrastra arriba/abajo, se toca (o se desliza a la izquierda) para abrir el panel y muestra un punto rojo con mensajes sin leer.

## Ronda minimalista (burbujas, halo, arco, casita)

- **Íconos "Burbuja de luz"** (nuevo estilo por defecto, `IconCache.ST_BUBBLE`): esfera de vidrio casi invisible, borde iridiscente con dos destellos y el ícono como trazo luminoso (versión monocromática de Android 13+ si la app la tiene; si no, el ícono original, pequeño). Cambiable en el Estudio de íconos.
- **Halo de cámara** (`HaloView`) reemplaza la barra superior: un anillo alrededor del lente. Cada app con avisos nuevos es un arco de su color (máx. 4); la música gira como un destello violeta; con 15 % o menos se pone rojo; al llegar algo sale una onda. Tocar abre los avisos (o el reproductor si suena música); mantener también abre los avisos. Si no pasa nada, no se ve. La barra superior anterior sigue en el código: Ajustes → "Barra superior (isla)".
- **Arco del pulgar** (`ThumbArcView`) reemplaza la muesca lateral: una rayita tenue en el borde derecho. Desliza hacia adentro y aparecen 4 burbujas en arco (Claude, ChatGPT y tus 2 apps más recientes); llega a una sin soltar y suelta para abrirla. La zona está excluida del gesto "atrás" del sistema. Se apaga en Ajustes → "Arco del pulgar".
- **Auri sin API**: se eliminó el chat con la API de Claude (y la clave). El botón del menú ahora es 💡 "Curiosidad": datos curiosos, chistes y consejos (`Curiosities`, ~55 frases locales, sin internet, sin repetir hasta agotarlas, con frases especiales en fechas como el 7 de diciembre). Tocar su globo trae otra. Cada ~7 minutos puede compartir una por su cuenta (Ajustes → "Curiosidades de Auri").
- **Casita de Auri**: una casita de trazo luminoso en el piso de abajo. Cuando Auri duerme se mete, la ventana se enciende y sale humo de la chimenea; al despertar sale. Tocar la casita abre su menú.

## Menú de apps minimalista
- Quitada la barra de búsqueda de vidrio. Ahora hay un ⌕ pequeño arriba a la derecha: al tocarlo aparece un campo con solo una línea fina y teclado; al tocarlo otra vez (o cerrar el menú) se limpia el filtro. El "Buscar" del inicio sigue abriendo el menú con la búsqueda lista.
- Filas más aireadas, letra de sección tenue (ya no verde), nombres 18 sp en tipografía light.

## Botón de Apps, sin burbuja de WhatsApp, Auri y los avisos
- Botón ⠿ discreto abajo al centro (sobre la barra de IA) que abre el menú de apps; también sigue el deslizar hacia arriba.
- Burbuja lateral de WhatsApp retirada (siempre desactivada) y quitado su acceso rápido.
- Auri lee los avisos nuevos en voz alta (globo): 📩 normal, 🚨 urgente (9 s, tocar el globo abre el aviso). Cada ~7 min da un resumen de los avisos sin ver por app. Urgente = reglas locales: palabras (urgente, emergencia, ayuda, llámame, hospital…), "!!" o contacto VIP. Sin API ni internet. Se apaga en Ajustes → "Auri habla de tus avisos". Con No molestar, juego o sueño solo habla de los urgentes (en concentración, calla).

## Flecha de apps
El botón de apps ahora es una flecha doble ︿ muy fina y tenue (sin orbe ni animación continua). Tocar o arrastrar hacia arriba abre las apps; al presionar se ilumina y sube.

## Inicio en panel (referencia de la imagen)
- Nuevo `PanelHomeView`: barra lateral clara con 8 accesos de línea fina (ChatGPT, Pinterest, Reddit, Telegram, Instagram, molinete/Fotos, Mensajes, Teléfono) y el nombre vertical **DIEGO G**; a la derecha, secciones separadas por líneas: hora, fecha (día grande + día de la semana/mes), clima, "buscar algo" con lupa y música.
- Música: "pon música." abre DMG Sound (o la app elegida en Audífonos); anterior / play-pausa / siguiente controlan la sesión activa (sin sesión, abren DMG Sound); la barra de progreso busca al tocar o arrastrar; el disco muestra la carátula y gira mientras suena.
- Accesos: mantener presionado uno → elegir otra app (↺ Original vuelve al predeterminado). Si una app por defecto no está instalada, toma otra instalada (WhatsApp, YouTube, Gmail…) con su inicial.
- Nombre: tocar abre Google; mantener presionado lo cambia. Mantener presionado en un espacio vacío del panel abre Ajustes (el engranaje se ocultó en este estilo).
- En este estilo se ocultan la barra de IA, el dock, los widgets Pixel y el botón de apps (apps = deslizar hacia arriba o "buscar algo"). Claude/ChatGPT siguen en el arco del pulgar.
- Auri sigue en el inicio y camina por las líneas divisorias. Ajustes → "Estilo del inicio" vuelve al boceto anterior.

## Panel a pantalla completa, apps en rueda y colores
- Inicio en panel ocupa toda la pantalla (sin márgenes ni esquinas): se ocultan halo, isla, arco del pulgar, panel lateral, puntos de página, barras de sonido y barra de batería baja (el borde rojo de batería baja se mantiene). No hay segunda página en este estilo. Auri sigue caminando por las líneas.
- Nuevo `ArcDrawerView` (pantalla de apps como la referencia): título "Elige tu app", apps sobre una curva; la del centro en píldora de color con nombre en negrita y resplandor; arco fino a la derecha con marcador. Deslizar = recorrer con inercia y vibración por paso; arrastrar sobre el arco = recorrido rápido con burbuja de letra; tocar una app la centra y tocar la centrada la abre; botón grande "Abrir …" abajo; mantener presionado = menú de la app; "⌕ buscar" filtra; deslizar hacia abajo estando en la primera app cierra. Íconos monocromos (Android 13+) o en gris si la app no trae versión monocroma.
- Ajustes → "Colores": acento, fondo, barra lateral y texto (se aplican al panel y a la pantalla de apps al instante; "Restablecer" vuelve a los originales). Ajustes → "Pantalla de apps": Rueda / Lista.

## Negro AMOLED, Personalizar inicio y ecualizador
- Fondo del inicio por defecto negro puro (#000000).
- Hoja "Personalizar inicio" (mantener presionado un espacio vacío del inicio, o Ajustes → Personalizar inicio): colores (acento, fondo, barra, texto), los 8 accesos de la barra (App: cambiar la app · Ícono: automático, uno de los 8 dibujos, letra inicial o el ícono de la app en monocromo), nombre de la barra, pantalla de apps rueda/lista, ecualizador real/simulado, app de música, estilo del inicio y acceso a todos los ajustes.
- Ecualizador de 28 barras al pie de la sección de música (color de acento → texto). Simulado por defecto; con "audio real" lee el ritmo con Visualizer (permiso de micrófono). Se detiene fuera del inicio y en pausa. Tocarlo abre la app de música. La sección de música se reacomodó para dejarle espacio.

## Estilos del inicio (10)
- Nuevo `HomeStylesView` con 9 estilos a pantalla completa además del Panel: Burbujas de color (hora en palabras), Reloj analógico (riel de batería naranja), Diagonal naranja (fecha gigante, BUSCAR, lista de apps con nombre, controles de música en la franja), Calendario blanco (rueda de días, tarjetas, esquina APPS), Barra roja (hora, clima, batería y música con marcadores), Luna roja (hora grande, luna procedural o carátula, montaña), Neumórfico claro (¡Hola! DIEGO G, reloj circular, clima, música, buscar), Pastel (reloj de agujas, píldoras, tarjetas y espacio para Auri) y Editorial oscuro (mes grande, abanico, Hoy/Fecha/Batería).
- Ajustes → "Estilo del inicio" (y en Personalizar inicio) para elegir; "Boceto" vuelve al inicio anterior.
- Cada estilo guarda sus propios 8 accesos (`st{estilo}_{i}`); por defecto: WhatsApp Business, Claude, DMG Sound, Facebook, Nequi, WhatsApp, Cámara, Teléfono (si alguna falta, toma tus apps más usadas). Mantener presionado un ícono o Personalizar inicio → App para cambiarlo. El Panel también usa ahora estas apps por defecto (respeta lo que ya habías elegido).
- Color de acento por estilo (Personalizar inicio → Colores). El nombre DIEGO G aparece en todos; Auri camina sobre las superficies de cada estilo.

## Configurador siempre a mano + pantallas de bloqueo
- Mantener presionado el inicio abre "Personalizar inicio" en todos los estilos (también en el clásico). En el selector, los estilos a pantalla completa van primero y "Clásico" queda al final. Al cambiar de estilo aparece una barra con "Volver al anterior" / "Me gusta" (se oculta a los 10 s).
- Nuevo `LockActivity` + `LockStylesView` con 12 pantallas de bloqueo: Árbol y búho, Dunas, Reloj de marcas, Curva 3·1, Números grandes, Arco de horas, Verde mínimo, Calendario de bolsillo, Calendario café, Mes en cursiva, Anillo de batería y Calendario oscuro (DIEGO G en varias).
- Funciona encima del bloqueo de Samsung: se prepara al apagar la pantalla (receptor SCREEN_OFF en el servicio de notificaciones; requiere acceso a notificaciones y "Mostrar sobre otras apps"); deslizar hacia arriba pide huella/PIN del sistema; al desbloquear con huella se cierra sola. Accesos: teléfono, cámara (segura, sin desbloquear), WhatsApp Business/WhatsApp, música (DMG Sound) y play/pausa.
- Siempre visible (AOD): Apagado / Solo cargando / Siempre (>20 % de batería). Tras 12 s sin tocar, la misma pantalla pasa a negro (los estilos claros se invierten), brillo mínimo, refresco cada 30 s y desplazamiento de píxeles por minuto. Si apagas con el botón estando en AOD, se apaga de verdad.
- Personalizar inicio → Pantalla de bloqueo: activar, estilo, AOD, color por estilo, vista previa normal y en AOD.

## Íconos del menú de apps + carátulas corregidas
- Personalizar inicio → "Íconos del menú de apps": Pantalla de apps (rueda/lista), Íconos en la rueda (línea blanca o con estilo), Estilo de los íconos (Limpio, Aero Glass, Pastel, Mono, Neón, Botón, Circo, Appstract, Paquete, Burbuja de luz) y acceso al Estudio de íconos.
- Las carátulas se verificaron renderizándolas a 1080×2340 con un simulador de Canvas (Java2D) y se corrigió: botones anterior/siguiente al revés (inicio y panel), clima cortado y hora en palabras en Diagonal, números encimados y esquina APPS tapando la tarjeta en Calendario, título de música aplastado en Neumórfico, fecha y textos encimados en Curva 3·1, texto del clima sobre la línea en Mes en cursiva, anillo y botones chocando en Anillo de batería, árbol más grande.
- AOD: Curva 3·1 tiene versión propia en negro; los estilos claros o de fondo gris pasan a negro con más contraste.

## Configurador visual y rueda sin cápsulas
- Personalizar inicio muestra miniaturas reales (dibujadas con las mismas vistas) de los 10 estilos de inicio y las 12 pantallas de bloqueo: tocar elige (con borde de color y ✓), mantener presionado en bloqueo la abre en grande. Los estilos de íconos se eligen viendo una app de muestra en cada estilo. "Usar el inicio clásico" queda como fila aparte.
- Rueda de apps: sin la cápsula detrás de cada ícono; íconos más grandes (30→42 dp en línea, 44→58 dp con estilo) y la elegida se ilumina con un halo del color de acento, manteniendo el arco y el resplandor.

## 20 estilos de inicio más (10–29)
Tarjetas suaves, Noche roja, Hoy naranja, Noche pixel, Degradado azul, Bienvenido, Tinta blanca, Montañas, Es jueves, Tarjeta, Hoja de otoño, Tulipán, Amarillo partido, Tulipanes, Hexágonos, Azul petróleo, Sí puedes, Molinos, Puntos y botones, Gato. Todos dibujados en código (sin fotos ni personajes con derechos: el dibujo de anime, el dinosaurio de Chrome y la caricatura se cambiaron por ilustraciones propias o por espacio para Auri). Cada uno usa los 8 accesos del estilo, DIEGO G, clima, batería, música y notificaciones sin leer; los botones de "Puntos y botones" abren volumen, internet, modo avión y Bluetooth. Verificados en el simulador de Canvas a 1080×2340.

## 9 pantallas de bloqueo más (12–20)
Reloj de tarjeta, Gato pescador, Columna, Aura de color, Carga (porcentaje en puntos), Puntos del año (horas y días restantes), Cristal vino (calendario con festivos de Colombia), Menos es más y Cristal (botones de vidrio: desbloquear, cámara, play, DMG Sound). Todas con DIEGO G, versión AOD y miniatura en Personalizar inicio. Verificadas en el simulador.

## Texto e íconos más grandes
- Estilos del inicio: todo texto menor a 18 sp se agranda (×1.32, mínimo 11 sp) y los íconos pequeños ×1.3 (máx. 30 dp); controles de música más grandes; se corrigieron los renglones que quedaban encimados (Degradado azul, Tinta blanca, Azul petróleo, Tulipán, Gato, Puntos y botones). Azul petróleo se amplía 1,38× completo (con zonas táctiles y suelos de Auri ajustados) y Auri ya no se para sobre el saludo.
- Panel: fecha, artista y tema más grandes.
- Rueda de apps: íconos 34→48 dp (con estilo 48→62), nombres 17,5→20,5 sp, más separación.
- Bloqueo: texto pequeño con mínimo de 10 sp.

## Escala general más grande (todo el inicio y todo el bloqueo)
- `HomeStylesView` y `LockStylesView` usan una unidad 1,28× mayor (texto, íconos, separaciones y tarjetas crecen juntos, así no se montan), con ajuste fino por estilo (`STYLE_U`) para los diseños más cargados. Texto pequeño con mínimo de 10 sp. Revisados los 30 inicios y 21 bloqueos en el simulador.

## Íconos de línea propios + tulipán nuevo
- Nuevo `LineIcons`: íconos de trazo fino dibujados en código para WhatsApp, WA Business, Facebook, Messenger, Instagram, TikTok, Telegram, YouTube, Teléfono, Cámara, Mensajes, navegadores, Gmail, Maps, música/DMG Sound, Claude, ChatGPT, Nequi, Fotos, Ajustes, Calculadora, X, Pinterest, Netflix y Play Store. Los 30 estilos del inicio y la rueda de apps (modo línea) los usan, así todos los íconos tienen el mismo trazo; apps sin ícono propio ni monocromo muestran su inicial en un círculo fino (antes salía el ícono a color o recortado, como el teléfono "(").
- Tulipán: flor rehecha con 8 pétalos en capas con degradado y venas, luz suave y hojas curvas; Auri ya no camina sobre las líneas del texto en ese estilo.

## Carátulas calcadas de las referencias (diciembre 2026)
- Los 29 estilos de inicio se rehicieron midiendo cada referencia (enderezada en perspectiva) y colocando cada elemento en la misma proporción de la pantalla (posición y tamaño en fracción del ancho/alto), en lugar de la escala general ×1.28 que deformaba todo.
- Fondos fotográficos tomados de tus propias imágenes, con el texto borrado: paraguas (Puntos y botones), luna y roca (Luna roja), flor azul (Editorial), mar de nubes (Es jueves), humo (Tarjeta), hoja (Hoja de otoño), tulipán blanco (Tulipán), ramo (Tulipanes). Bloqueo: árbol con búho, dunas, mesa con taza. Están en `app/src/main/assets/bg/` y se cargan con `Bg.java` (caché pequeña).
- Ilustraciones de personajes con derechos (dinosaurio de Chrome, Bart, gatos de dibujos, chico anime) se reemplazaron por arte propio o por Auri.
- Íconos nuevos rellenos para conmutadores: altavoz, avión, wifi, bluetooth, datos, paraguas. Fuente de puntos 5×7 para el reloj estilo Nothing.
- Textos nunca por debajo de 10.5 sp.

## Bloqueos corregidos: gato, aura de color y anillo (4 dic 2026)
- Gato pescando (13): usa tu ilustración como fondo, limpia y ampliada; fecha y hora encima como en la referencia. Botones abajo: linterna (prende y apaga el flash, con su estado) y cámara. En siempre visible usa una versión oscura propia del dibujo (`bg/l13a.jpg`).
- Aura de color (15): resplandor cian, verde, rosa y violeta detrás del cuadro de cristal translúcido; número con degradado índigo; medidas tomadas de la referencia.
- Anillo de batería (10): fondo negro AMOLED; segundos en un círculo fijo sin rayas encima; reloj, anillo y tres accesos alineados en una fila con espacio entre ellos; "MÚSICA" con tres cuadros quietos (llenos si suena, vacíos en pausa). La pantalla se actualiza justo al cambiar cada segundo, así no salta.
- Arreglo general: antes de cada degradado se fija la opacidad del pincel; algunos degradados salían casi invisibles según lo último que se había dibujado.

## Mascota apagable y primer estilo sin ecualizador (4 dic 2026)
- Interruptor "Mascota Auri" (Personalizar inicio → Más) y "Mostrar a Auri" (Ajustes → Mascota). Guardado en `petOn`. Apagada: no se dibuja, no se anima, no habla y tampoco se asoma en WhatsApp. Los avisos útiles (modos, voz no entendida, 20 % de batería) salen como mensaje normal.
- Primer estilo (panel DIEGO G): se quitó el ecualizador de abajo; la tarjeta de música reparte su contenido en el espacio que quedó. La fila "Ecualizador con audio real" solo aparece en el inicio clásico.

## Luz del borde al girar el teléfono (4 dic 2026)
- Error: con el teléfono en horizontal, la luz roja del borde (batería baja, juego o no molestar) se quedaba con el tamaño vertical y solo cubría la mitad izquierda.
- Arreglo: `MediaListener` mide la pantalla real en su orientación actual (`realSize`) y, al girar (DisplayListener + onConfigurationChanged), reajusta la luz del borde y la luz celestial. Auri asomada en WhatsApp también se mantiene dentro de la pantalla.

## 16 inicios nuevos (30–45), copiados de tus referencias (5 dic 2026)
- Estilos: Neumórfico suave, Hoja de arce, Mosaico, Cristal táctil, Ondas oscuras, Pantalla partida, Riel rojo, Katana, Rosa, Pelirroja, Columnas, Retrato urbano, Hola, Viernes, Reloj de puntos y Jueves. Se eligen en Personalizar inicio igual que los demás.
- Cada elemento se midió sobre la referencia enderezada y se colocó en la misma proporción de la pantalla. Fondos tomados de tus imágenes, sin el texto encima (`assets/bg/h31…h42p`); fuentes iguales a las de las referencias, guardadas en `assets/fonts` (Montserrat, Poppins, Inter, Quicksand, Tektur, Fredoka, Bebas Neue, Share Tech Mono, Ubuntu, Roboto Condensed, Varela Round, Open Sans, Josefin Sans, Nunito; licencia OFL/Apache) y cargadas con `Fx.java`.
- Funciones: deslizador de volumen y barra de canción táctiles, abecedario lateral que salta a esa letra en el cajón, tarjeta de avisos que abre el feed, micrófono que abre la voz, pronóstico de 4 días (clima con humedad y viento), calendario del mes, festivos de Colombia, batería, wifi y bluetooth reales. Íconos reales de tus apps (a color donde la referencia los usa a color, de línea donde usa línea); mantén presionado para cambiar cada acceso.
- Para que nada se monte: en estos 16 estilos el texto mínimo es 7,5 sp (los widgets copiados son pequeños); todo texto que no quepa se achica y, si aún no cabe, se corta con "…". Hora siempre con dos dígitos en Rosa y Katana.
- Contorno de nubes unido (ya no se ven los círculos por dentro).

## Noche roja rehecha y botones neumórficos (6 dic 2026)
- Noche roja (estilo 11) ahora sigue la referencia: la ilustración del chico tapándose la cara (tomada de tu imagen, enderezada, ampliada x4 con un modelo de mejora para dibujo y limpiada de reflejos y textos, `assets/bg/h11.jpg`), "HOY" hecho con líneas grises como el "NOW" original (palos simples, bandas huecas, círculo con banda diagonal y triángulo), el día en letra a mano rosa neón con resplandor (Mr Dafoe, OFL), la hora pequeña arriba (Josefin Sans), el clima en tres líneas que se acortan solas si no caben, avisos con campana (abre el feed), y el reproductor de la referencia: audífonos, nombre de la app, canción, barra táctil para adelantar y botones de doble triángulo.
- Fila de accesos con botones claros neumórficos como tu imagen de íconos: disco convexo, aro fino oscuro, sombra suave y glifo negro macizo (f, YouTube, TikTok, teléfono, cámara, nota, engranaje, etc.). Apps sin dibujo propio usan su ícono monocromo o su inicial.
- Nuevo acabado de íconos "Neumórfico" en el Estudio de íconos (sección Acabado) para usar ese mismo botón en todo el launcher.
- `LineIcons.drawSolid`: variante maciza de los glifos para fondos claros.

## Paquete de íconos mínimo en todas las carátulas (6 dic 2026)
- Nuevo `IconPack.java` + `assets/icons/pack.txt`: 254 glifos vectoriales (Phosphor Icons, MIT, y logos de Simple Icons, CC0; avisos en `assets/icons/LICENSES.txt`) con versión rellena y de línea, más ~150 reglas que relacionan cada app con su glifo por paquete o nombre (WhatsApp, WA Business, Facebook, Instagram, TikTok, Telegram, YouTube, Spotify, Claude, ChatGPT, Gemini, Nequi, bancos, Mercado Libre/Pago, Uber, Rappi, apps de Samsung y Google, juegos, etc.).
- Cada acceso se dibuja como la referencia: botón blanco redondo con degradado suave, sombra larga y glifo azul pizarra. Si una app no tiene glifo propio se usa su símbolo monocromo de Android, luego el de su categoría y al final su inicial.
- Aplicado en los 46 inicios (incluido el panel con barra lateral). En varias carátulas se quitaron los círculos o cuadros oscuros que quedaban detrás del ícono, para que el botón blanco ocupe su lugar. El mosaico (Metro) conserva sus baldosas de color con el glifo blanco del mismo paquete.
- La rueda de apps en modo "Línea blanca" usa la versión de línea de los mismos glifos.
- En el Estudio de íconos el acabado "Mínimo blanco" (antes "Neumórfico") aplica este mismo botón a todos los íconos del launcher.

## Huella, 6 bloqueos con foto y Animaciones (8 dic 2026)
- **Huella en todos los bloqueos**: círculo con el ícono de huella y un halo que respira, abajo al centro (se apaga solo a los ~3 s y reaparece al tocar). Mantén el dedo ~0,25 s y se abre el desbloqueo del sistema (huella/PIN de Samsung); deslizar hacia arriba sigue funcionando. Ajustes > Personalizar inicio > Pantalla de bloqueo: activar/desactivar y altura de la huella.
- **6 bloqueos nuevos (21–26)** con tus imágenes: Conejo enojado, Árbol en la niebla, Montañas de cristal, Hojas verdes, Pájaro en vuelo y Verde creativo. Los fondos son tus mismas fotos con la hora/fecha/botones originales quitados (relleno con modelo LaMa) y el reloj real dibujado encima: el sujeto (orejas del conejo, árbol y niebla, cordillera, hojas, pájaro) queda delante de los números como en tu referencia (capas WebP con transparencia en `assets/bg/l2Nf.webp` y máscara `l22m.webp`).
- Números altos propios (`TallDigits.java`) para conejo/árbol/montañas; Bebas Neue/Oswald para Hojas; contorno Montserrat para Pájaro; póster con Roboto Condensed y Mr Dafoe. Todo el texto en español; "DIEGO G" aparece en Verde creativo.
- Botones que funcionan: linterna, calculadora, cámara, fila de apps del pájaro (TikTok, WhatsApp, Spotify, Instagram), Instagram y Telegram del póster; la píldora del póster muestra la hora y desbloquea.
- **Animaciones** (Ajustes > Animaciones, también dentro de Pantalla de bloqueo): destellos, luces (bokeh), estrellas con fugaces, corazones, emojis (tú eliges cuáles), nieve, pétalos, burbujas y luciérnagas. Se combinan, con cantidad (pocas/normal/muchas), dónde verlas (bloqueo / inicio), ráfaga al tocar y vista previa en vivo. Se pausan en el modo siempre visible.
- Nuevo `AmbientFxView.java`; `Bg.java` carga capas con transparencia.

## Desbloqueo por deslizamiento, Ajustes en una sola pantalla y barra A–Z (8 dic 2026)
- Bloqueo: ya no hay que mantener presionado. Una guía (dos flechas que suben + huella + "Desliza hacia arriba") invita a deslizar hacia arriba desde cualquier parte; al soltar aparece directo el lector de huella/PIN del sistema. Se puede ocultar en Ajustes > Pantalla de bloqueo.
- Ajustes rediseñados: se unieron "Ajustes" y "Personalizar inicio" en una sola pantalla. Ocho secciones (Inicio, Apps e íconos, Pantalla de bloqueo, Animaciones y luces, Auri, Música e IA, Barra y bordes, Sistema) que se abren en su sitio (una a la vez). Los interruptores cambian al instante y la pantalla no se cierra; las listas se abren como ventana encima y al volver todo se actualiza. Mantener presionado el inicio abre la misma pantalla.
- Barra de letras del menú de apps: más angosta (34 dp en vez de 110), muestra siempre # A–Z completo, recorre todo el abecedario en un solo trazo con el dedo y avanza suave dentro de cada letra; las letras sin apps se ven apagadas y llevan a la siguiente que sí tenga.

## Bloqueo: sin imagen de huella y más aire arriba (8 dic 2026)
- Se quitó la guía con la huella y las flechas; se desbloquea deslizando hacia arriba (umbral corto) y aparece el lector del sistema.
- Los estilos con el contenido pegado arriba (5, 6, 7, 19 y 20) se achican un 8 % hacia abajo para no quedar bajo la cámara; en Montañas de cristal la fecha y los números bajaron.

## Ronda calidad de imagen (skins)
- Fondos h*.jpg (19): reducción de ruido + nitidez suave, JPEG calidad 94 en 4:4:4. h36p, h38p y h39p ampliados proporcionalmente a 1080 px de ancho (Lanczos) tras limpiar el tramado.
- Bg.java: decodificación sin reescalado del sistema (inScaled=false), ARGB_8888, sin dither.

## Ronda referencias (estilos 5, 8, 17, 18, 24, 29, 38)
- Se revirtió el retoque de fondos de la ronda anterior (originales restaurados).
- 29 Gato: gato y nube tomados de la referencia (ampliados con Real-ESRGAN y recortados con transparencia), fecha Anton, saludo Playfair, lista con círculos negros.
- 17 Montañas: ilustración de la referencia enderezada, ampliada, sin textos ni íconos y en colores planos (h17.jpg).
- 18: fondo de la carretera enviada (h18.jpg) con velo inferior para leer.
- 38: chica enviada (h38p.jpg) en el panel izquierdo.
- 8 Pastel: gatos de la referencia en su franja; fecha Bowlby con contorno.
- 24 Hexágonos y 5 Barra roja: íconos solo de contorno; 24 admite foto en el hexágono.
- Ajustes → Inicio → "Foto del estilo" / "Quitar mi foto" (todos los estilos con foto).
- Bg.java: caché por memoria, decodificación con la reducción mínima según el tamaño real, fotos propias; largeHeap.
- Fuentes nuevas: anton_400, playfair_400, bowlby_400.

## Ronda calendario (estilo 4)
- Rehecho según la referencia: píldora pequeña arriba a la izquierda, rueda compacta de días con círculo rojo, CALENDARIO vertical tenue sobre panel claro, tarjetas pequeñas con cuadro negro, título subrayado y marca de lápiz, esquina negra con flecha, accesos de línea abajo.

## Estilo 42 Hola
- Nueva imagen (chica con café en otoño), ampliada y recortada a 1080x861 (h42p.jpg).

## Ronda de cambios (40, 45, 44, 43, 39, 21, 37)
- 40 Columnas: quitado de la galería y del selector (si estaba en uso pasa al siguiente).
- 45 Jueves: paleta cálida (arena, terracota, dorado); anillo de batería completo con el texto dentro.
- 44 Reloj de puntos: reloj nuevo de matriz con rejilla tenue, puntos con halo y fecha debajo.
- 43 Viernes: onda rehecha como cinta en perspectiva (arcos anidados arriba y valles abajo), íconos de línea.
- 39 Pelirroja: foto nueva (chica en el tren) y reloj redondo limpio sin números encimados.
- 21 Tulipán: tulipán rojo sobre cielo claro, textos oscuros.
- 37 Katana: fondo de los audífonos en lugar del yin yang.

## Estilo 45 Jueves (Windows)
- Fondo de la flor azul de Windows 11 (h45.jpg), colores Fluent (azul 0078D4, tinta azul marino), fecha con línea azul degradada, botón de voz azul, anillo de batería en vidrio claro y barra de tareas clara tipo Windows 11.

## Ronda batería y RAM
- Pantalla del launcher y del bloqueo a 60 Hz (modo de pantalla, no solo sugerencia).
- Bloqueo: de 60 fps fijos a 30 fps y sin redibujo en AOD (solo el reloj cada 30 s).
- Animaciones (destellos, luz celestial, Auri, Auri en WhatsApp) limitadas a 25–30 fps; Auri durmiendo casi no redibuja.
- Luz de borde (batería baja / no molestar / juego) gira 10 s y queda fija.
- Batería de inicio: la ola se redibuja ~8 veces por segundo en vez de 60–120.
- Revisión de app en primer plano: cada 2,5 s con pantalla encendida y cada 30 s apagada.
- Animaciones en pausa al salir del inicio y del bloqueo.
- RAM: sin largeHeap; caché de fondos de 32 MB máx. (antes hasta 120 MB); se libera al salir del inicio y cuando el sistema pide memoria.

## Ronda bloqueo (27–30 y estilos bajados)
- Nuevos estilos de bloqueo: 27 Once (número redondo Comfortaa, mes en minúscula, franja blanca con joroba y accesos), 28 Patrón oscuro (panel con reloj AM/PM y fondo de figuras), 29 Buen día (línea de tiempo vertical, frase Lexend/Caveat, accesos en tres columnas), 30 Curva S (dos discos con borde de luz en S, reloj en óvalo, mes en curva, rueda de accesos).
- Diseñados en 1080×2340 y ajustados sin recortar a cualquier pantalla; íconos de línea del paquete propio, todos con su toque.
- Nuevos accesos directos de apps en el bloqueo: Chrome, YouTube, Play Store, Gmail, Pinterest, Reddit, YT Music, Facebook, Fotos, Ajustes, ChatGPT.
- Fuentes nuevas: robotoslab_700, caveat_500, worksans_400, lexend_300/600/700.
- 16 Carga, 17 Puntos del año y 20 Cristal: el bloque completo baja para quedar centrado (ya no sobra espacio abajo).

## Arreglo cajón de apps (filas fantasma)
- Al desplazar o tocar la barra de letras mientras las filas entraban en cascada, Android seguía dibujando las filas que salían encima de las nuevas (nombres montados). Ahora la animación se corta al desplazarse, se limpian las filas que salen y cada fila reciclada se restablece.

## Estilo 46 · Cristal personalizable
- Tarjetas de vidrio esmerilado (el fondo real se ve borroso detrás, con brillo diagonal y borde de luz): frase grande, cuadro de foto/fecha, reloj, 8 apps, palabra de abajo con brillo, cita, buscar y muelle de 4 apps.
- Personalizable en Ajustes → Inicio: Foto del estilo (fondo), Foto del cuadro, Frase de arriba, Frase de abajo, Cita, Vidrio (Suave/Medio/Fuerte), color del estilo (brillo de la palabra) y las 12 apps.
- Fondo por defecto h46.jpg (atardecer lila); fuente gótica pirata_400.

## Estilo 46 · Cristal (rehecho con widgets editables)
- GlassHome.java: vidrio líquido real (fondo desenfocado de verdad con desenfoque de caja de 3 pasadas, refracción de lente hacia el centro del panel, velo, brillo superior, luz interior en el canto y borde especular en dos esquinas), sombra suave.
- Widgets: Frase cromada (gótica en arco, cromo), Frase con brillo, Dado de cristal 3D (toca para lanzarlo), Reloj, Foto, Fecha, Clima, Batería, Música, Fila de 4 apps, Buscar. Muelle de vidrio con 4 apps. Íconos plateados con sombra sobre vidrio.
- Se agregan, quitan, suben/bajan, cambian de tamaño (Pequeño/Mediano/Grande según el widget) y de color (7 tintes) desde Ajustes → Inicio o manteniendo presionado el widget. Texto y cita editables por widget; foto por widget; fondo propio; nivel de vidrio.
- Todo se acomoda solo: si no cabe se reduce, si sobra espacio se reparte (no queda vacío abajo).
- Capa fija en caché: solo se redibujan hora, fecha, clima, batería, música y avisos.
- Fondo por defecto h46.jpg: el atardecer lila de la referencia, reconstruido sin los widgets.

## Cristal transparente (iOS)
- El vidrio ya no es opaco: modo Transparente por defecto con el fondo nítido y refracción real en el canto (malla drawBitmapMesh con compresión tanh: el centro se ve igual y en el borde el fondo se dobla), brillo, luz interior, línea oscura de profundidad y borde especular.
- Tipos de vidrio: Transparente (iOS), Esmerilado, Desenfocado (One UI), en Ajustes y en el menú de cada widget.
- Sombra suave en los textos sobre vidrio transparente para que se lean.

## Cristal tipo iPhone (iOS 26)
- Distribución del iPhone: widgets 2×2 con su nombre debajo (Notas, Clima…), 4 filas de 4 apps con nombre, píldora Buscar y muelle de vidrio.
- Íconos de vidrio: placa transparente con refracción + dibujo en vidrio blanco translúcido con sombra; Calendario muestra el día y Reloj sus agujas en vivo.
- Widget Notas nuevo (texto de varios renglones editable y pie con fecha); tipos: Notas, Clima, Reloj, Calendario, Foto, Batería, Música, Dado, Frases, Fila de apps.
- Refracción más fuerte (centro un poco aumentado, canto doblado).
- Fondo por defecto: el techo de madera con el árbol de la referencia, reconstruido sin los íconos y ampliado (h46.jpg).

## Vidrio líquido píxel a píxel
- GlassHome.liquid(): cada panel se calcula píxel a píxel con distancia al borde redondeado: lente con grosor (centro aumentado, canto muy doblado), separación de colores en el canto, brillo especular según la normal (luz arriba-izquierda y contraluz abajo-derecha), banda de grosor y borde suavizado. Funciona igual en los modos Transparente, Esmerilado y Desenfocado (con el fondo borroso).
- Tinta automática: sobre fondos muy claros, textos, íconos, reloj y números pasan a oscuro (como iOS); sombras más suaves.
- Se calcula solo al cambiar algo (fondo, widgets, apps); el resto del tiempo se dibuja la capa guardada.

## Ajustes rediseñados (una sola pantalla)
- Barra fija arriba: título, botón Listo, buscador en vivo y atajos a cada sección (se resalta la sección que estás viendo).
- Vista previa en vivo del inicio y del bloqueo con accesos rápidos: Fondo, Color, Estilo, Bloqueo.
- Todas las secciones abiertas como tarjetas (sin acordeón); el buscador filtra filas, encabezados y secciones.
- Controles en la misma pantalla en vez de ventanas: chips (animación al abrir apps, personaje de Auri, tipo de vidrio, agregar widget), campos de texto que se guardan solos (tu nombre, nombre de la barra, textos de widgets), − / + (día de corte).
- Widgets de cristal editables ahí mismo: tamaño, color (toca el punto), subir, bajar, quitar, texto y foto.
- Vistas previas en caché: la pantalla se actualiza al instante sin volver a dibujar todas las miniaturas.

## Arreglo definitivo de nombres montados en el cajón
- Se quitó la animación por fila (LayoutAnimationController) de la lista de apps: era la que dejaba filas viejas dibujadas encima de las nuevas al llegar la lista completa o al desplazarse. Ahora la lista entera entra con un fundido suave (listEnter).

## Ajustes simples
- Arriba solo lo esencial, en 5 tarjetas con una idea cada una: Tu inicio (estilo, foto, color y widgets de cristal si aplica), Íconos, Pantalla de bloqueo (encender y elegir), Auri (mostrar y personaje), Efectos (Ninguno / Suaves / Muchos).
- Todo lo demás queda plegado en «Más ajustes» (sin repetir lo de arriba).
- El buscador encuentra cualquier ajuste, esté arriba o dentro de «Más ajustes».

## Ajustes tipo Google Pixel + Glass + Dynamic Island
- Presentación al abrir: el orbe de Aura aparece, una línea de luz lo cruza, se escribe "Aura · DIEGO G", Auri saluda y todo se disuelve hacia el inicio (SplashView, se libera de memoria al terminar). Se apaga en Animaciones o Acerca de.
- Ajustes rehechos como los de un Pixel: lista por categorías con íconos de color, cada una abre su página (título grande que se pliega, flecha atrás, transición lateral), filas agrupadas en tarjetas redondeadas, interruptores Material 3 con palomita, chips con ✓, buscador con índice, tarjeta de perfil con Auri y sugerencia si falta el acceso a notificaciones. Todas las opciones anteriores siguen ahí, repartidas en: Fondo y estilo, Pantalla de inicio, Modo Glass, Apps e íconos, Pantalla de bloqueo, Dynamic Island, Música · DMG Sound, Asistente y modos, Auri, Animaciones, Modo fácil y niños, Batería y rendimiento, Sistema, Acerca de.
- Fondo y estilo: vista previa grande de bloqueo e inicio, paleta Material You (colores sacados del fondo + básicos), íconos con tema.
- Modo Glass (iOS 27): un interruptor activa íconos "Cristal iOS" (squircle de color con borde de luz y símbolo blanco), cajón de apps de vidrio y Ajustes de vidrio sobre tu fondo desenfocado. Tu skin no cambia.
- Dynamic Island en el bloqueo (IslandView): píldora en la cámara con carátula, barras y Auri bailando; un toque la abre con título, artista, barra de tiempo (se puede tocar para adelantar) y controles; tocar la carátula abre DMG Sound. Destello verde "Cargando %" al conectar el cargador. En siempre visible se queda quieta y tenue.
- Modo fácil (letra grande e íconos grandes con nombre), tamaño de letra, Modo niños (multiplicación para entrar a Ajustes, sin "Desinstalar").
- Batería: muestra la RAM que usa Aura, botón para liberar memoria y Ahorro de batería.

## Arreglo de la isla
- Con una skin activa la isla vieja del inicio nunca se mostraba: ahora la Dynamic Island nueva aparece en el inicio encima de cualquier estilo (Ajustes > Dynamic Island > En el inicio).
- Si Android no entrega la sesión de música, la isla igual detecta que suena música (cada 1,5 s) y sus botones usan las teclas multimedia; además reintenta tomar la sesión sola.
- La isla ahora se ve siempre: píldora negra en reposo alrededor de la cámara (como el iPhone). Al tocarla se abre el reproductor de DMG Sound (▶ reanuda aunque no haya nada sonando). Se puede apagar en Ajustes > Dynamic Island > Siempre visible.
- Llamadas en la isla: entrante = isla ancha con iniciales, nombre y botones rojo (rechazar) / verde (contestar) usando los botones de la propia notificación de la llamada; en curso = píldora con teléfono verde, cronómetro y onda; tocarla abre la pantalla de la llamada. Lo lee el servicio de notificaciones (MediaListener.readCall → Hub.call).

## Isla personalizable
- Ajustes > Dynamic Island: ancho, altura, grosor del borde; borde sin/color/degradado (azul-fucsia-naranja que gira); animación Suave/Rebote/Gelatina/Respira.
- Halo de reproducción del color de la carátula (onda al empezar y brillo que late con la música).
- Avisos de WhatsApp y demás: solo una luz que recorre el borde con el color de la app (sin íconos ni números).
- Auri se mezcla: se acomoda en la punta de la isla con colita negra, parpadea, mira, se estira cada tanto (la isla se estira con él) y baila con la música.
- Llamadas encima de otras apps: ventana flotante con la isla (tiempo + colgar/contestar) mientras no estás en el inicio ni en el bloqueo de Aura.
- Vista previa en vivo de la isla en Ajustes (tocarla cambia reposo/música/llamada/entrante). Altura desde 10 dp, ancho desde 30 %, posición vertical -10 a +40 dp.
- Arreglo: la isla se veía como un óvalo grande porque Samsung reporta el recorte de la cámara desde el borde superior; ahora se toma el agujero real (círculo del ancho del recorte, pegado abajo). La barra superior de Ajustes en modo vidrio ya no deja el título encima del contenido.

## Bloqueo AMOLED
- Todas las pantallas de bloqueo se dibujan sobre negro puro (mismo tratamiento del modo siempre visible pero a brillo completo; los estilos claros se invierten y los de fondo gris se bajan a negro). Ajustes > Pantalla de bloqueo > Fondo negro AMOLED (encendido por defecto).
- AMOLED rehecho sin dañar los skins: ya no se invierte nada de color. Estilos oscuros: solo su color de fondo pasa a negro puro. Estilos claros de interfaz (5, 7, 15, 16, 19, 20): se voltean solo los grises (blanco → negro, texto oscuro → claro) y todo lo que tiene color queda igual. Árbol y búho, Calendario café y Árbol en la niebla usan versiones nocturnas de sus imágenes (l0k, l8k, l22k); el Gato pescador usa su versión oscura. Las fotos oscuras (Dunas, Conejo, Montañas, Hojas, Pájaro, Verde) se dejan intactas.
- Llamada sobre otras apps: ventana a todo el ancho y la isla centrada con la pantalla (antes quedaba corrida a la izquierda); en llamada la isla es más grande (248 dp) y siempre centrada. Vista previa en Ajustes con botones Reposo / Música / Llamada / Entrante (empieza en Música, que es como más se ve en el inicio).
- Saludo: al volver al inicio o prender el bloqueo (cada 10 min como mucho) la isla se estira y escribe "¡Hola, Diego!" mientras Auri saluda; tocar la isla en reposo saluda y luego abre la música. En llamada, tocar la isla la abre: iniciales, nombre, tiempo grande y botón rojo para colgar (tocar el resto abre la llamada); se cierra sola a los 6 s.

## Versión 5.0
- **Modo claro y modo oscuro** para toda la interfaz (Ajustes, menús, hojas y diálogos), con transición circular. Ajustes › Estilo › Modo de la interfaz: Oscuro, Claro o Automático (sigue al sistema).
- **Editor de íconos por carátula**: mantén presionado un ícono de la carátula (o Ajustes › Inicio › Editar íconos de esta carátula). Cambia la app de cada acceso, pon una foto de la galería, un ícono de cualquier paquete instalado (con buscador) o el ícono original; elige el aspecto de todos (Aura, Originales o Paquete) y el tamaño de 70 % a 150 %. Los cambios se ven en vivo detrás de la hoja.
- **Isla dinámica con forma**: Píldora, Círculo, Muesca o Gota, con redondeo, tamaño del círculo y orejas de la muesca ajustables (Ajustes › Isla).
- **Menú de apps cursivo**: lista vertical sobre el fondo difuminado, día de la semana en letra cursiva, hora · fecha · batería e íconos de línea con el nombre al lado.
- **Menú de apps circular**: burbujas que crecen en el centro y se achican en los bordes, en forma de esfera o de panal; se arrastra con el dedo y sigue con inercia.
- Los cuatro menús (Rueda, Lista, Cursiva, Circular) se eligen en Ajustes › Apps › Menú de apps. El fondo del inicio se difumina de verdad al abrirlos (Android 12 o más nuevo).
- **Cuatro carátulas nuevas**, dibujadas sin fotos y con entrada animada: Hogar de cristal (tarjetas de vidrio esmerilado sobre luces cálidas, música, Wi‑Fi, Bluetooth, batería en dial y alarma), Asistente (semana, 4 tareas que se tachan al tocarlas y se editan manteniendo presionado, idea del día y dock en píldora), Bloques (hora enorme que rueda dígito a dígito, frase y batería por segmentos) y Ola amarilla (ola que se mueve al tocar, clima, música y batería).
- **Bloqueo "Año en colores"**: cada día del año es un punto del color de su mes; los días vividos se encienden en una onda que sale desde hoy, el día de hoy respira unos segundos, y abajo van los días restantes y el % del año.
- Memoria: las capas de vidrio se guardan a media resolución y se sueltan cuando Android pide memoria.
- Incluye todo lo de la 4.1: Auri pregunta tu nombre la primera vez, aviso de versión nueva (Ajustes › Acerca de › Buscar actualización), "by: Diego García" en la presentación y en Acerca de, y el ahorro de batería en notificaciones y barra de velocidad.

## Versión 5.1
- **Menú circular**: los íconos ya no salen cuadrados. Cada burbuja se recorta con la forma elegida en el editor de íconos (círculo, squircle, etc.) y el cambio de estilo se ve también ahí. Nuevo botón de **búsqueda** abajo para encontrar una app al instante.
- **Bloques** rehecho: bloque superior vino oscuro con la hora en números finos, altos y condensados del mismo tono; tarjeta crema plana con día en negrita, fecha y frase; zona verde petróleo con batería en texto y barra delgada, accesos de línea y botones redondos de linterna y cámara.
- **Ola amarilla** rehecha: fondo oscuro, forma amarilla con pestaña unida en curva (rebota como gelatina al tocarla), hora negra gruesa, tarjetas doradas de clima y música, píldora de batería, panel gris inferior y dock.
- **Asistente** rehecho: fondo café, marca AURA, saludo grande, fecha, cuatro pétalos (Agenda, Notas, Idea del día, Tareas) que se unen en el centro y fila de botones con orbe dorado.
- **Hogar de cristal** rehecho: saludo, chips (Hoy, Música, Clima), tarjeta de música de cristal, linterna con lámpara que se enciende, alarma, Wi‑Fi, batería en dial y barra inferior de cristal.
- **Menú cursivo**: panel esmerilado a la izquierda sobre el fondo, día en cursiva grande, íconos y nombres con las proporciones de la referencia; tocar fuera del panel lo cierra.
- **Bloqueo "Año en colores"**: hora grande gris, fecha arriba, cuadrícula de 14 columnas con estrellas en los festivos de Colombia, hoy como anillo, frase en dos colores y botones redondos de linterna y cámara.
- Arreglo: algunas tarjetas con degradado se veían transparentes (la tarjeta amarilla y el fondo del Asistente); ahora salen sólidas.

## Versión 5.2
- Arreglo: el launcher se cerraba al abrir **Asistente**. El orbe dorado de abajo empezaba su entrada con tamaño cero y Android no acepta un degradado de radio cero. Además, si una carátula nueva llegara a fallar al dibujarse, ahora se anota el error y Aura sigue abierta en vez de cerrarse.
- **Bloques**: sin los botones de linterna y cámara; en su lugar una fila de cinco apps con su nombre (WhatsApp, Cámara, Teléfono, Claude y Nequi). Si una no está instalada se pone otra de tus apps, y todas se cambian con el editor de íconos.
- **Bloques**: el día, la fecha y la frase de la tarjeta crema son más grandes; entran con un pequeño salto y al tocarlos se tambalean y cambian de frase, como en la 5.0.

## Versión 5.3
- **Hogar de cristal**: las tarjetas muestran el estado real del teléfono y responden.
  - **Wi‑Fi**: dice si está conectado, encendido sin red o apagado, y cambia en vivo. Al tocarla se abre el panel de Wi‑Fi de Android (desde Android 10 una app no puede prenderlo o apagarlo sola). Faltaba el permiso para leer el estado del Wi‑Fi, por eso siempre decía apagado.
  - **Linterna**: el interruptor la enciende y la apaga de verdad, con un brillo que aparece suave, y sigue el estado real aunque la prendas desde el panel rápido.
  - **Alarma**: muestra la próxima alarma real, el día y cuánto falta; al tocarla abre el reloj.
  - **Batería**: sin interruptor de adorno; un rayo cuando carga y al tocarla abre el consumo de batería.
  - **Música**: los botones estaban cambiados (pausa a la izquierda y anterior en el centro). Ahora es anterior, reproducir o pausar y siguiente; la barra se puede tocar para adelantar y la campana abre los avisos.
- **Ola amarilla**: mismo arreglo en los botones de música.

## Versión 5.4
- **Hogar de cristal, alarma**: al tocar la tarjeta se abre la misma alarma que va a sonar; si el teléfono no lo permite, se abre la lista de alarmas, luego el Reloj de Samsung, el de Google o el de Android, y si no hay ninguno, la pantalla para crear una. La hora se lee también en teléfonos que no la reportan de la forma normal.
- **Hogar de cristal, alarma**: el interruptor que no apagaba nada se cambió por un botón **+** para crear una alarma nueva. Sin alarmas muestra "Sin alarmas próximas".
- **Menú de apps circular**: dos ajustes nuevos en Ajustes › Apps: **Tamaño de los íconos** (60 a 150 %) y **Tamaño de la esfera** (70 a 140 %). Se aplican al momento, en la esfera y en el panal, sin que las burbujas se tapen.

## Versión 5.6

- Consumo y calor: los redibujos de la isla, Auri y otras animaciones se iban acumulando con cada aviso o cambio de batería, hasta dibujarse a 60 cuadros por segundo en vez de 5 a 15. Ahora cada animación tiene un solo redibujo pendiente y se queda en su ritmo.
- Con el cajón de apps abierto, el inicio difuminado de atrás deja de animarse.
- Auri asomado en WhatsApp va fluido solo cuando entra, habla o baila; quieto se dibuja a 10 cuadros.
- Auri con ánimo, popó o suciedad se dibuja a 11 cuadros en vez de 30 cuando no se mueve.

## Versión 5.5

- Avisos junto a la isla: cada notificación llega como un punto con el ícono de su app al lado de la isla, y la isla se pinta de verde con una onda. Tocar el punto o la isla abre el aviso ahí mismo con Responder, Abrir y Descartar; se responde escribiendo debajo sin salir del inicio. Deslizar el aviso o el punto hacia un lado lo descarta, y hacia arriba lo cierra. También funciona en la pantalla de bloqueo (Abrir desbloquea primero). Se apaga o se prueba en Ajustes › Isla.
- Ajustes más simples: arriba queda solo lo esencial (estilo, modo claro u oscuro, color, menú de apps, tu nombre y fondo). Todo lo demás vive en 9 grupos que se abren en la misma pantalla: inicio, apps e íconos, bloqueo, isla, música y asistente, Auri, animaciones y vidrio, modo fácil y niños, batería y sistema. Se quitaron las opciones repetidas y el buscador lleva directo al grupo de cada ajuste.
- Memoria: las vistas previas de los ajustes ocupan máximo 10 MB y se liberan al cerrar los ajustes. En Batería y sistema se ve cuánta memoria usa Aura de verdad.
- Auri ya no se para encima de los textos de los inicios: busca un sitio libre.
- Textos derechos y sin encimarse: tarjeta del clima del estilo 31, encabezado del estilo 36 (ya no queda bajo la cámara), párrafo del estilo 43, y bloqueos "Curva 3·1" y "Verde".
- Los chips de la vista previa de la isla ya no se parten en dos líneas.
