package camejoreig.senda.datos

/*
 * Modelo de datos de Senda.
 * Son clases sencillas (data class) que solo guardan información; no tienen lógica.
 */

/** Pictogramas disponibles para cada paso (se ven cuando el paso no tiene foto). */
enum class Icono(val etiqueta: String) {
    CAMINAR("Caminar"),
    TORNO("Torno / tarjeta"),
    ANDEN("Andén / sentido"),
    TREN("Tren"),
    TRANSBORDO("Transbordo"),
    ESCALERA("Escaleras"),
    SALIDA("Salida"),
    TRABAJO("Trabajo"),
    CASA("Casa"),
}

/** Un paso de la ruta: una sola acción, explicada con una frase corta. */
data class Paso(
    val texto: String,
    val icono: Icono = Icono.CAMINAR,
    val foto: String? = null, // ruta del archivo de la foto dentro de la app (o null si no hay)
)

/**
 * Un sitio real elegido siempre del callejero que va dentro de la app (ver Callejero.kt):
 * una dirección (calle y número) o una estación de Metro / Metro Ligero.
 * Nunca se escribe a mano, así que siempre existe.
 */
data class Direccion(
    val nombre: String,    // "Calle de la Princesa" o, si es estación, "Sol"
    val numero: Int,       // 0 en las estaciones
    val municipio: String, // "Madrid"
    val cp: String,
    val lat: Double,
    val lon: Double,
    val lineas: List<String> = emptyList(), // solo estaciones: "1", "10", "R", "ML1"...
) {
    val esEstacion get() = lineas.isNotEmpty()

    /** "Calle de la Princesa" o "Metro Sol" */
    val titulo get() = if (esEstacion) "Metro $nombre" else nombre

    /** "Calle de la Princesa, 3" o "Metro Sol" */
    val corta get() = if (esEstacion) titulo else "$nombre, $numero"

    /** "Calle de la Princesa, 3 · Madrid" o "Metro Sol · Madrid" */
    val completa get() = "$corta · $municipio"

    /** "Línea 6" o "Líneas 1, 2 y 3" */
    val textoLineas: String
        get() = when (lineas.size) {
            0 -> ""
            1 -> "Línea ${lineas[0]}"
            else -> "Líneas ${lineas.dropLast(1).joinToString(", ")} y ${lineas.last()}"
        }
}

/** Una ruta guardada, por ejemplo "De casa al trabajo". */
data class Ruta(
    val id: String,
    val nombre: String,
    val origen: Direccion? = null,
    val destino: Direccion? = null,
    // Pasos del viaje. Se generan con el itinerario al guardar la ruta (ver Itinerario.kt).
    // En las rutas antiguas son los que se escribieron a mano: no se editan, pero se conservan.
    val pasos: List<Paso> = emptyList(),
) {
    /**
     * Pasos que se enseñan durante el viaje. Si la ruta no tiene pasos propios, se usan
     * dos pasos básicos con las direcciones, hasta que se generen a partir de los datos del Metro.
     */
    fun pasosViaje(): List<Paso> = pasos.ifEmpty {
        listOfNotNull(
            origen?.let { Paso("Sales de ${it.corta}.", if (it.esEstacion) Icono.TREN else Icono.CASA) },
            destino?.let { Paso("Vas a ${it.corta}.", if (it.esEstacion) Icono.TREN else Icono.TRABAJO) },
        )
    }
}

/** Viaje en curso: qué ruta y en qué paso va. Se guarda para retomarlo si se cierra la app. */
data class Viaje(val rutaId: String, val paso: Int)

/** Persona a la que se puede avisar, solo si el usuario lo decide. */
data class Contacto(val nombre: String = "", val telefono: String = "")

/** Tamaño de letra que elige el usuario en la guía. El número multiplica el tamaño base. */
enum class TamanoLetra(val escala: Float, val etiqueta: String) {
    NORMAL(1.0f, "Normal"),
    GRANDE(1.2f, "Grande"),
    MUY_GRANDE(1.4f, "Muy grande"),
}

/**
 * Configuración del usuario, rellenada en la guía la primera vez (GuiaScreen)
 * y modificable después en AjustesScreen.
 */
data class Ajustes(
    val tamanoLetra: TamanoLetra = TamanoLetra.NORMAL,
    val altoContraste: Boolean = false,
    val dibujosGrandes: Boolean = false, // para quien se apoya más en imágenes que en texto
    val leerEnVozAlta: Boolean = false,  // lee cada paso automáticamente al aparecer
    val contacto: Contacto = Contacto(),
)
