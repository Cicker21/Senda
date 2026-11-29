# RDM

## ¿Qué es?

`RDM` (*Rutas de Metro*) como nombre interno del proyecto.  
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
Mostrará un menu scrolleable, con todos los presets de viajes, ajustes, etc.
### creador.kt
Formulario creador de viajes: solo se pide el origen y después el destino. Solo se pueden elegir sitios reales del callejero: direcciones (calle y número de portal) o estaciones de Metro y Metro Ligero.

Con los dos, se abre la ventana del **itinerario** completo (se calcula en el móvil, sin conexión):
1. La estación más cercana al origen (si el origen no es ya una estación).
2. La estación más cercana al destino (si el destino no es ya una estación).
3. El camino entre las dos con **menos transbordos** (si empatan, el de menos paradas).

Al guardar, el itinerario se convierte en los pasos del viaje.
### orquestador.kt
Se encarga de la parte importante del proyecto, revisar los datos y dibujar el trayecto parada por parada, con ayudas visuales.

## Caraterísticas
Android ?+ API ??
Mapa de ...

## Permisos de la aplicación
``Storage`` ...
``Location`` ...

## Datos: callejero
Las calles, portales y estaciones van **dentro de la app** (`app/src/main/assets/callejero.db`, SQLite): la app no usa APIs ni necesita conexión para buscar direcciones.

- **Fuente:** [CartoCiudad](https://www.cartociudad.es), Instituto Geográfico Nacional (IGN / CNIG). Licencia [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
- **Estaciones, líneas y orden de las estaciones en cada línea:** datos abiertos del [Consorcio Regional de Transportes de Madrid](https://www.crtm.es) (capas de estaciones y tramos de M4_Red y M10_Red; los colores de las líneas, de sus GTFS). [Licencia de uso del CRTM](https://www.crtm.es/licencia-de-uso/): hay que citar al CRTM como fuente.
- **Ámbito:** solo los municipios con estaciones de Metro o Metro Ligero.
- **Generarlo o actualizarlo:** `python tools/callejero/generar_callejero.py` (solo Python 3). El script descarga una vez los portales (servicio OGC API Features de CartoCiudad) y las estaciones (servicio ArcGIS del CRTM) y guarda una caché en `tools/callejero/cache/` (ignorada por git).
