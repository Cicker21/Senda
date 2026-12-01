# SENDA

## ¿Qué es?
 
`Senda` como nombre comercial.

Aplicación destinada a personas con discapacidad intelectual que permite desplazarse por la red metropolitana de Madrid, ofreciendo asistencia durante el trayecto para evitar que se pierdan y ayudarles a llegar puntualmente en la medida de lo posible.

## ¿Qué se busca y qué se evita?

### Se busca

- Que la aplicación sea intuitiva y fácil de utilizar para cualquier tipo de persona.
- Que se pueda adaptar visualmente a usuarios específicos.
- Que funcione correctamente, minimizando errores y contemplando el control de excepciones.
- Que mantenga su funcionalidad y compatibilidad a largo plazo (`LTS`).
- Garantizar la privacidad y el control de los datos del usuario.

### Se evita

- Florituras, elementos innecesarios y distracciones.
- El uso de APIs y cualquier coste repercutido al usuario final.

## Diseño: Apartados técnicos
``Diagrama intuitivo``

```mermaid
flowchart TD
    A["MainActivity.kt<br/>SendaApp.kt"] --> B{"¿Hay ajustes guardados?"}
    B -->|No| GU["GuiaScreen.kt<br/>7 preguntas"]
    GU --> AJ[("Repositorio.kt<br/>datos.json")]
    B -->|Sí| VC{"¿Viaje a medias?"}
    VC -->|Sí| V
    VC -->|No| I["InicioScreen.kt<br/>rutas guardadas"]

    I -->|Tocar una ruta| V["Orquestador.kt<br/>ViajeScreen: un paso por pantalla"]
    I -->|Ayuda| AY["AyudaScreen.kt<br/>prácticas interactivas"]
    I -->|Apoyo, mantener pulsado| AP["ApoyoScreen.kt"]

    AY --> AY1["Hacer un viaje"]
    AY --> AY2["Crear una ruta"]
    AY --> AY3["Letra y colores"]

    AP --> CR["CreadorScreen.kt<br/>mis rutas"]
    AP --> AJS["AjustesScreen.kt"]
    AJS --> AJ

    CR --> OD["CampoDireccion.kt<br/>origen y destino"]
    OD --> CA[("Callejero.kt<br/>callejero.db sin conexión")]
    CA --> IT["Itinerario.kt<br/>Dijkstra: menos transbordos"]
    IT --> IV["ItinerarioVista.kt<br/>ver y guardar"]
    IV --> PR["PersonalizarRuta.kt<br/>nombre y dibujo"]
    PR --> IN["Indicaciones.kt<br/>frase y foto opcionales"]
    IN --> HO["Horario.kt<br/>días y horas opcionales"]
    HO --> AJ

    AJ -.->|ruta y pasos| V
    V --> CP["CartelPaso.kt<br/>líneas, paradas y avisos"]
    V --> VZ["Voz.kt<br/>lectura en voz alta"]
    V -->|Me he perdido| PE["PerdidoScreen"]
    PE -->|Volver a un paso| V
    PE --> PS["PersonalScreen<br/>tarjeta para el personal del Metro"]
    PE --> CT["Llamar o WhatsApp<br/>al contacto"]
    V -->|He llegado| LL["LlegadaScreen<br/>dibujo de la ruta"]
    LL --> CE["Celebracion.kt<br/>confeti"]
    LL --> I
```

## Explicación breve de las actividades
### MainActivity.kt y SendaApp.kt
Punto de inicio. Si es la primera vez abre la guía; si había un viaje a medias, vuelve a ese paso; si no, abre el inicio.
### GuiaScreen.kt
La primera vez, 7 preguntas sencillas eligen los ajustes que mejor van a cada persona: tamaño de letra, contraste, colores, dibujos grandes, voz, paradas y contacto. Se pueden cambiar después en Ajustes.
### InicioScreen.kt
Menú principal con las rutas guardadas (se desplaza si hay muchas). Las rutas que tocan a esta hora (ver «Horas de la ruta») salen las primeras y resaltadas. Arriba, fijos:
- **Ayuda**: prácticas interactivas para aprender a usar Senda (hacer un viaje, crear una ruta, letra y colores).
- **Apoyo**: para la persona de apoyo (crear o cambiar rutas y Ajustes). Se abre manteniéndolo pulsado; el tiempo se elige en Ajustes.
### CreadorScreen.kt
Formulario creador de viajes: solo se pide el origen y después el destino. Solo se pueden elegir sitios reales del callejero: direcciones (calle y número de portal) o estaciones de Metro y Metro Ligero.

Con los dos, se abre la ventana del **itinerario** completo (se calcula en el móvil, sin conexión):
1. La estación más cercana al origen (si el origen no es ya una estación).
2. La estación más cercana al destino (si el destino no es ya una estación).
3. El camino entre las dos con **menos transbordos** (si empatan, el de menos paradas).

Después de guardar se puede **cambiar el nombre** de la ruta y **elegir un dibujo** (casa, trabajo, estudios, médico, compras…) para reconocerla en el inicio. El nombre por defecto es «origen - destino» sin «Calle» ni «Metro»: *Calle Claudio Coello, 12* y *Metro Sol* → **Claudio Coello - Sol**.

Al guardar, el itinerario se convierte en los pasos del viaje. Subirse y bajarse son pasos distintos y **cada estación es un paso** («Siguiente: Serrano»):

| Paso | Cómo se ve |
|---|---|
| Ir al andén, subir al tren, cambiar de línea, bajarse | Borde e insignia con el color oficial de la línea |
| «Siguiente: Serrano. Sigue en el tren hasta Bilbao» | Borde e insignia con el color de la línea |
| **Aviso amarillo**: «Siguiente: Tribunal. Atento, después viene Bilbao: ahí te bajas» | Fondo amarillo |
| **Aviso rojo**: «Siguiente: Bilbao. Prepárate, ahí te bajas» | Fondo rojo |

Solo los avisos llevan el fondo de color. Las frases nunca dan por hecho dónde está la persona: siempre dicen a qué estación va. En la guía y en Ajustes se elige si se ven **todas las paradas** o **solo subir, bajar y transbordos**. Los avisos amarillo y rojo se ven siempre.

**Indicaciones propias.** Después de guardar la ruta, la persona de apoyo puede añadir indicaciones donde no hay carteles: **antes de entrar** en el Metro, en cada **transbordo** y **al salir**. Cada una es una frase corta, una foto del sitio o las dos (la foto es opcional). En el viaje aparecen solas en su sitio, como un paso más. Se guardan aparte del itinerario, así que no se pierden si se vuelve a calcular la ruta.

**Horas de la ruta.** La última opción al configurar una ruta es elegir los días y las horas en que se suele hacer (por ejemplo, al trabajo de lunes a viernes de 7:30 a 9:30). A esas horas la ruta sale la primera en el inicio, con el fondo un poco más oscuro, borde del color principal y la etiqueta «Para ahora». Se pueden poner varias franjas, o ninguna. No hay calendario de festivos: un festivo entre semana cuenta como un día más.
### Orquestador.kt
La parte central: enseña el viaje paso a paso, con dibujo o foto, frase, colores de la línea y voz.
- **Me he perdido**: calma, volver al último sitio conocido, una tarjeta para enseñar al personal del Metro, o avisar al contacto (llamar o WhatsApp). Solo se avisa si la persona lo pulsa.
- **¡Has llegado!**: con el dibujo de la ruta y confeti (se puede quitar o elegir corto o largo en Ajustes).
### AyudaScreen.kt
Prácticas interactivas, sin salir de la app y sin guardar nada si no se quiere: hacer un viaje de prueba, crear una ruta y elegir letra y colores.
### AjustesScreen.kt
Letra, colores (melocotón, azul, salvia, lavanda), pantalla clara u oscura o según el móvil, más contraste, daltonismo, dibujos grandes, voz, paradas, confeti, contacto y tiempo para abrir «Apoyo».

**Daltonismo.** Ninguno, rojo y verde (protanopía y deuteranopía), azul y amarillo (tritanopía) o visión sin colores (acromatopsia). Solo cambian los colores que avisan de algo: el botón de avanzar, el de pedir ayuda y los avisos «atento» y «bájate en la siguiente». El tema, claro u oscuro y «Más contraste» se siguen eligiendo igual. Los colores se comprobaron simulando cada tipo de daltonismo (en `VisionColorTest`) y todos los textos tienen un contraste de 4,5 : 1 o más. Además, los avisos llevan siempre su propio dibujo (un ojo y una campana), así que nunca se distinguen solo por el color. Android también tiene «Corrección de color» en Accesibilidad.

## Características
- Android 7.0 o superior (API 24). Compilada para API 37.
- Kotlin y Jetpack Compose, sin librerías externas aparte de las de Android.
- Funciona sin conexión: no hay servidor, cuentas ni APIs.

## Permisos de la aplicación
Ninguno. Los datos se guardan en el espacio privado de la app, las fotos se eligen con el selector del sistema (no hace falta permiso de almacenamiento) y no se usa la ubicación. Llamar o abrir WhatsApp lo hace la app del teléfono, después de que la persona lo pulse.

## Fuentes de datos y licencias
Senda **no usa APIs ni necesita conexión**: las calles, los portales, las estaciones y las líneas van dentro de la app, en `app/src/main/assets/callejero.db` (SQLite, unos 9,5 MB). Todo sale de datos abiertos oficiales:

| Fuente | Qué se usa | Licencia |
|---|---|---|
| [CartoCiudad](https://www.cartociudad.es) — Instituto Geográfico Nacional (IGN / CNIG) | Calles y números de portal, con código postal y coordenadas | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |
| [Consorcio Regional de Transportes de Madrid (CRTM)](https://www.crtm.es) — datos abiertos | Estaciones de Metro y Metro Ligero, sus líneas y el orden de las estaciones en cada línea | [Licencia de uso del CRTM](https://www.crtm.es/licencia-de-uso/) |
| GTFS oficiales del CRTM (Metro y Metro Ligero) | Solo los colores oficiales de cada línea | [Licencia de uso del CRTM](https://www.crtm.es/licencia-de-uso/) |

### Cómo citar las fuentes
Las dos licencias obligan a citar la fuente. La app lo hace en «Mis rutas»:

> Calles: CartoCiudad © Instituto Geográfico Nacional (CC BY 4.0). Estaciones: Consorcio Regional de Transportes de Madrid (CRTM).

La licencia del CRTM también pide que los datos derivados se compartan con la misma licencia. Hay que tenerlo en cuenta si algún día se publica `callejero.db` aparte de la app.

### Servicios de los que se descarga
Solo los usa el script de generación, nunca la app:

- **CartoCiudad (portales):** servicio OGC API Features `https://api-features.idee.es/collections/address`.
- **CRTM (estaciones y tramos):** servicios ArcGIS «Datos abiertos: Elementos de la Red de Metro» (`M4_Red`) y «… de la Red de Metro Ligero» (`M10_Red`), en `https://services5.arcgis.com/UxADft6QPcvFyDU1/arcgis/rest/services/`. Capa 0 = estaciones (con el campo `LINEAS`), capa 4 = tramos (orden de las estaciones por línea y sentido).
- **CRTM (colores):** `routes.txt` de los GTFS de Metro y de Metro Ligero.

### Qué hay en `callejero.db`
| Tabla | Contenido |
|---|---|
| `via` / `portal` | 17.422 calles y 341.286 portales (número, código postal y coordenadas) |
| `estacion` | 295 estaciones con sus líneas. Las que el CRTM da por separado y tienen el mismo nombre (p. ej. Sol, una por línea) se juntan en una |
| `recorrido` / `parada` | 40 recorridos: cada línea en cada sentido, con sus estaciones en orden y su color |
| `info` | Fuentes, licencias y fecha de generación |

**Ámbito:** solo los municipios con estaciones de Metro o Metro Ligero: Madrid, Alcobendas, San Sebastián de los Reyes, Coslada, San Fernando de Henares, Rivas-Vaciamadrid, Arganda del Rey, Getafe, Leganés, Alcorcón, Móstoles, Fuenlabrada, Pozuelo de Alarcón, Boadilla del Monte y Parla.

### Generarlo o actualizarlo
```bash
python tools/callejero/generar_callejero.py
```
Solo necesita Python 3, sin librerías extra. Lo descargado se guarda en `tools/callejero/cache/` (ignorada por git) para no repetir la descarga. Para bajar datos nuevos, borra esa carpeta y vuelve a ejecutar el script. Después de cambiar `callejero.db`, las rutas guardadas se recalculan al abrirlas en «Cambiar» y volver a guardarlas.

### Limitaciones conocidas
- Muchos nombres vienen sin tildes en los datos de origen («Calle Alcala», «Leganes Central»). La búsqueda funciona con o sin tildes.
- El Metro Ligero de Parla (ML4) no conecta con el resto de la red: la app avisa de que no se puede llegar solo en Metro.
- Solo se cambia de línea dentro de estaciones con el mismo nombre; los pasillos entre estaciones de nombre distinto no se tienen en cuenta.
- La estación más cercana se calcula en línea recta, sin seguir las calles.
- El GTFS de Metro publicado por el CRTM (versión 27/05/2025) no trae trenes de la línea 3. Por eso las líneas y su orden se toman de las capas de datos abiertos del CRTM, y del GTFS solo los colores.
