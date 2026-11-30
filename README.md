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
    A[inicio.kt] --> B{¿Existen datos de usuario?}
    B -->|Sí| C[main.kt]
    B -->|No| D[guia.kt]
    D --> E[Mostrar preguntas]
    E --> F{¿Formulario completado?}
    F -->|No| E
    F -->|Sí| G[Guardar configuración] & A
    G --> H[(Datos)]
    C --> I[Iniciar Ruta]
    C --> J[Ajustes]
    C --> O[Crear ruta]
    J --> G
    K[Comprobar estado del metro]
    L[Mostrar trayecto]
    I --> M
    M --> K
    K --> L
    M[orquestador.kt]
    N[creador.kt] --> P
    O --> N
    P{¿Formulario completado?}
    P -->|Si| G
    P -->|No| C

```

## Normas
- El primer commit deberá contener únicamente un proyecto estándar vacío.
- Se utilizará la convención Conventional Commits ``feat\refactor\fix\chore\...`` para nombrar los commits.
- Los mensajes deberán ser descriptivos, concisos y representar fielmente los cambios realizados.
- Se priorizarán varios commits pequeños y específicos frente a uno de gran tamaño.

## Explicación breve de las actividades
### inicio.kt
Tal como su nombre indica es un punto de inicio, será una actividad vacía inicial, que actuará como puente.
### guia.kt
Dependiendo del tipo de usuario, y mediante un formulario, se determinará que ajustes son mejores para el usuario final. (Problemas de visión)
### main.kt
Menú principal con las rutas guardadas (se desplaza si hay muchas). Arriba, fijos:
- **Ayuda**: prácticas interactivas para aprender a usar Senda (hacer un viaje, crear una ruta, letra y colores).
- **Apoyo**: para la persona de apoyo (crear o cambiar rutas y Ajustes). Se abre manteniéndolo pulsado; el tiempo se elige en Ajustes.
### creador.kt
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
### orquestador.kt
Se encarga de la parte importante del proyecto, revisar los datos y dibujar el trayecto parada por parada, con ayudas visuales.

## Caraterísticas
Android ?+ API ??
Mapa de ...

## Permisos de la aplicación
``Storage`` ...
``Location`` ...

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
