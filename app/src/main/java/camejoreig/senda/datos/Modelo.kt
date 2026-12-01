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

/**
 * Qué tipo de paso es. Durante el viaje:
 *   - ANDEN, SUBIR, PARADA, BAJAR, TRANSBORDO -> se marcan con el color de la línea (borde e insignia).
 *   - Solo los AVISOS llevan el fondo de color:
 *       ATENTO          -> amarillo: te bajas dentro de dos paradas
 *       PROXIMA_BAJADA  -> rojo: la próxima parada es la tuya
 */
enum class TipoPaso {
    NORMAL,         // andar, pasar el torno, salir... (y los pasos escritos a mano)
    ANDEN,          // ir al andén de una línea
    SUBIR,          // subirse al tren
    PARADA,         // "Siguiente: Serrano": una estación en la que NO hay que bajarse
    ATENTO,         // aviso amarillo: la próxima parada es la de antes de bajarse
    PROXIMA_BAJADA, // aviso rojo: la próxima parada es en la que hay que bajarse
    BAJAR,          // bajarse del tren
    TRANSBORDO;     // cambiar de línea

    /** Paradas que se ocultan con "solo transbordos". Los avisos (amarillo y rojo) se ven siempre. */
    val esParadaIntermedia get() = this == PARADA

    val esAviso get() = this == ATENTO || this == PROXIMA_BAJADA
}

/** Un paso de la ruta: una sola acción, explicada con una frase corta. */
data class Paso(
    val texto: String,
    val icono: Icono = Icono.CAMINAR,
    val foto: String? = null, // ruta del archivo de la foto dentro de la app (o null si no hay)
    val tipo: TipoPaso = TipoPaso.NORMAL,
    val linea: Linea? = null,   // línea de Metro de este paso (para su color), si tiene
    val estacion: String? = null, // estación de este paso; en las paradas, la próxima a la que llega el tren
    val direccion: String? = null, // dirección del tren (lo que pone en el andén y en el tren): "Argüelles"
    val propia: Boolean = false,   // indicación añadida por la persona de apoyo (no calculada)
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

/** Dibujos para reconocer cada ruta en el inicio (se eligen al guardarla). */
enum class IconoRuta(val etiqueta: String) {
    LUGAR("Un sitio"),
    CASA("Casa"),
    TRABAJO("Trabajo"),
    ESTUDIOS("Estudios"),
    MEDICO("Médico"),
    COMPRAS("Compras"),
    COMIDA("Comer"),
    DEPORTE("Deporte"),
    AMIGOS("Amigos y familia"),
    OCIO("Ocio"),
    METRO("Metro"),
}

/**
 * Nombre corto de un sitio para el nombre de la ruta: sin "Calle" (ni "de", "de la"...),
 * sin "Metro" y sin el número. "Calle de Claudio Coello, 12" -> "Claudio Coello"; "Metro Sol" -> "Sol".
 * Otros tipos de vía se dejan, porque ayudan a reconocerla: "Avenida de América", "Plaza de España".
 */
val Direccion.nombreCorto: String
    get() {
        if (esEstacion) return nombre
        val sinCalle = Regex("""^calle\s+(?:(?:de\s+la|de\s+las|de\s+los|del|de)\s+)?""", RegexOption.IGNORE_CASE)
            .replace(nombre.trim(), "")
        return sinCalle.ifBlank { nombre }.replaceFirstChar { it.uppercase() }
    }

/** Nombre que se propone para una ruta nueva: "Claudio Coello - Sol". */
fun nombrePorDefecto(origen: Direccion, destino: Direccion) = "${origen.nombreCorto} - ${destino.nombreCorto}"

/** Una ruta guardada, por ejemplo "Claudio Coello - Sol". */
data class Ruta(
    val id: String,
    val nombre: String,
    val origen: Direccion? = null,
    val destino: Direccion? = null,
    val icono: IconoRuta? = null, // null en rutas antiguas: se usa uno según el destino
    // Pasos del viaje. Se generan con el itinerario al guardar la ruta (ver Itinerario.kt).
    // En las rutas antiguas son los que se escribieron a mano: no se editan, pero se conservan.
    val pasos: List<Paso> = emptyList(),
    // Indicaciones propias (texto y foto) que añade la persona de apoyo en los momentos sin
    // carteles: antes de entrar en el Metro, en los transbordos y al salir. Se guardan aparte de
    // los pasos calculados para no perderlas si se vuelve a calcular el itinerario.
    val indicaciones: List<Indicacion> = emptyList(),
    // Horas en las que se suele hacer este viaje: a esas horas la ruta sale la primera en Inicio, resaltada
    val franjas: List<Franja> = emptyList(),
) {
    /** ¿Es ahora una de las horas de esta ruta? [dia]: 1 = lunes ... 7 = domingo; [minuto]: desde las 0:00. */
    fun tocaAhora(dia: Int, minuto: Int) = franjas.any { it.incluye(dia, minuto) }

    /** El icono elegido o, si no hay, uno que se propone según el destino. */
    val iconoVisible: IconoRuta get() = icono ?: iconoPorDefecto(destino)

    /**
     * Pasos que se enseñan durante el viaje. Si la ruta no tiene pasos propios, se usan
     * dos pasos básicos con las direcciones, hasta que se generen a partir de los datos del Metro.
     */
    fun pasosViaje(): List<Paso> = conIndicaciones(pasos.ifEmpty {
        listOfNotNull(
            origen?.let { Paso("Sales de ${it.corta}.", if (it.esEstacion) Icono.TREN else Icono.CASA) },
            destino?.let { Paso("Vas a ${it.corta}.", if (it.esEstacion) Icono.TREN else Icono.TRABAJO) },
        )
    })

    /** Momentos de esta ruta en los que se pueden añadir indicaciones, con el nombre de su estación. */
    fun momentos(): List<Pair<Momento, String>> = buildList {
        val entrada = pasos.firstOrNull { it.icono == Icono.TORNO }
        if (entrada != null) add(Momento(TipoMomento.ANTES_DE_ENTRAR) to (entrada.estacion ?: ""))
        pasos.filter { it.tipo == TipoPaso.TRANSBORDO }.forEachIndexed { k, p ->
            add(Momento(TipoMomento.TRANSBORDO, k + 1) to (p.estacion ?: ""))
        }
        val salida = pasos.lastOrNull { it.esSalidaDeEstacion }
        if (salida != null) add(Momento(TipoMomento.AL_SALIR) to (salida.estacion ?: ""))
    }

    /**
     * Mete las indicaciones propias en su sitio dentro de los pasos calculados:
     *   - Antes de entrar: justo antes de «Entra en la estación… pasa el torno».
     *   - Transbordo n: justo después del paso que dice dónde cambiar de línea (para explicar los pasillos).
     *   - Al salir: justo después de «Sal de la estación de…» (antes de ir andando al destino).
     * Si la ruta no tiene ese momento (p. ej., rutas antiguas escritas a mano), van al principio o al final.
     */
    private fun conIndicaciones(base: List<Paso>): List<Paso> {
        if (indicaciones.isEmpty()) return base
        fun de(m: Momento) = indicaciones.filter { it.momento == m }.map { it.comoPaso() }
        val antes = Momento(TipoMomento.ANTES_DE_ENTRAR)
        val alSalir = Momento(TipoMomento.AL_SALIR)
        val resultado = mutableListOf<Paso>()
        val puestas = mutableSetOf<Momento>()
        val ultimaSalida = base.indexOfLast { it.esSalidaDeEstacion }
        var transbordo = 0
        base.forEachIndexed { k, p ->
            if (p.icono == Icono.TORNO && antes !in puestas) {
                resultado += de(antes); puestas += antes
            }
            resultado += p
            if (p.tipo == TipoPaso.TRANSBORDO) {
                transbordo++
                val m = Momento(TipoMomento.TRANSBORDO, transbordo)
                resultado += de(m); puestas += m
            }
            if (k == ultimaSalida) {
                resultado += de(alSalir); puestas += alSalir
            }
        }
        // Las que no han encontrado su sitio: las de antes de entrar, al principio; el resto, al final
        val sinSitio = indicaciones.filter { it.momento !in puestas }
        val alPrincipio = sinSitio.filter { it.momento.tipo == TipoMomento.ANTES_DE_ENTRAR }.map { it.comoPaso() }
        val alFinal = sinSitio.filter { it.momento.tipo != TipoMomento.ANTES_DE_ENTRAR }.map { it.comoPaso() }
        return alPrincipio + resultado + alFinal
    }

    /**
     * Pasos que se ven en el viaje según el ajuste [verParadas], con su posición en [pasosViaje].
     * El viaje guarda la posición en la lista completa, así cambiar el ajuste no lo descoloca.
     */
    fun pasosVisibles(verParadas: Boolean): List<IndexedValue<Paso>> =
        pasosViaje().withIndex().filter { verParadas || !it.value.tipo.esParadaIntermedia }
}

/** En qué parte del viaje va una indicación propia. */
enum class TipoMomento { ANTES_DE_ENTRAR, TRANSBORDO, AL_SALIR }

/** Momento concreto del viaje. En los transbordos, [numero] dice cuál (1 = el primero). */
data class Momento(val tipo: TipoMomento, val numero: Int = 0) {
    /** Título para la pantalla de la persona de apoyo: «Antes de entrar en Plaza de España». */
    fun titulo(estacion: String) = when (tipo) {
        TipoMomento.ANTES_DE_ENTRAR -> "Antes de entrar en $estacion"
        TipoMomento.TRANSBORDO -> "Al cambiar de línea en $estacion"
        TipoMomento.AL_SALIR -> "Al salir de $estacion"
    }
}

/**
 * Indicación propia que añade la persona de apoyo: una frase corta y, si quiere, una foto
 * del sitio (la salida buena, el pasillo del transbordo, la puerta del trabajo...).
 */
data class Indicacion(
    val momento: Momento,
    val texto: String,
    val icono: Icono = Icono.CAMINAR,
    val foto: String? = null,
) {
    fun comoPaso() = Paso(texto, icono, foto, propia = true)
}

/** «Sal de la estación de…»: el paso de salir del Metro (no el de bajarse del tren). */
val Paso.esSalidaDeEstacion get() = icono == Icono.SALIDA && tipo == TipoPaso.NORMAL && estacion != null

/** Icono que se propone para una ruta: el del Metro si se va a una estación; si no, uno genérico. */
fun iconoPorDefecto(destino: Direccion?) = if (destino?.esEstacion == true) IconoRuta.METRO else IconoRuta.LUGAR

/**
 * Posición del viaje dentro de los pasos visibles: el paso guardado o, si está oculto
 * (p. ej. una parada con "solo transbordos"), el siguiente que sí se ve.
 */
fun List<IndexedValue<Paso>>.posicionDe(paso: Int): Int =
    indexOfFirst { it.index >= paso }.takeIf { it >= 0 } ?: lastIndex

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
 * Tema de color de la app. Solo cambia el «ambiente» (fondos y botones principales);
 * el verde de «Hecho» y el naranja de «Me he perdido» son iguales en todos.
 */
enum class TemaColor(val etiqueta: String) {
    MELOCOTON("Melocotón"), // el de por defecto: cálido y suave
    AZUL("Azul calma"),
    SALVIA("Salvia"),
    LAVANDA("Lavanda"),
}

/** Claro u oscuro. «Según el móvil» sigue lo que tenga puesto el teléfono (si no tiene, claro). */
enum class ModoColor(val etiqueta: String) {
    SEGUN_MOVIL("Según el móvil"),
    CLARO("Claro"),
    OSCURO("Oscuro"),
}

/**
 * Cuánto rato sigue cayendo confeti desde arriba al llegar. Después, el que ya está cayendo
 * termina de bajar hasta salir por abajo. Los segundos no se enseñan en pantalla, solo «Corta» o «Larga».
 */
enum class DuracionCelebracion(val milisegundos: Int, val etiqueta: String) {
    CORTA(2000, "Corta"),
    LARGA(5000, "Larga"),
}

/**
 * Cómo se abre el botón «Apoyo» del inicio (lo elige la persona de apoyo en Ajustes).
 * Mantenerlo pulsado unos segundos evita que se abra sin querer. 0 segundos = un toque normal.
 */
enum class AperturaApoyo(val segundos: Int, val etiqueta: String) {
    AL_TOQUE(0, "Al momento, con un toque"),
    UN_SEGUNDO(1, "Mantener 1 segundo"),
    DOS_SEGUNDOS(2, "Mantener 2 segundos"),
    TRES_SEGUNDOS(3, "Mantener 3 segundos"),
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
    val verParadas: Boolean = true,      // true: cada parada es un paso; false: solo subir, bajar y transbordos
    val contacto: Contacto = Contacto(),
    val aperturaApoyo: AperturaApoyo = AperturaApoyo.DOS_SEGUNDOS, // solo se cambia en Ajustes
    val tema: TemaColor = TemaColor.MELOCOTON,
    val modo: ModoColor = ModoColor.SEGUN_MOVIL, // solo se cambia en Ajustes
    val celebrar: Boolean = true, // confeti al llegar al destino
    val duracionCelebracion: DuracionCelebracion = DuracionCelebracion.CORTA,
    val visionColor: VisionColor = VisionColor.NORMAL, // colores de los avisos y botones para quien ve los colores distinto
)

/**
 * Daltonismo: cómo ve los colores la persona. Solo cambian los colores que dicen algo (avisos amarillo y rojo,
 * botón verde de avanzar y naranja de pedir ayuda). El tema, claro u oscuro y «Más contraste» se siguen
 * eligiendo igual, con cualquier opción.
 */
enum class VisionColor(val etiqueta: String, val explicacion: String) {
    NORMAL("Ninguno", "Los colores de siempre."),
    ROJO_VERDE("Rojo y verde", "Para quien confunde el rojo y el verde (protanopía y deuteranopía, lo más común)."),
    AZUL_AMARILLO("Azul y amarillo", "Para quien confunde el azul y el amarillo (tritanopía)."),
    SIN_COLORES("Visión sin colores", "Para quien ve en grises (acromatopsia): los avisos se distinguen por lo claros u oscuros que son."),
}

/**
 * Horas en las que se suele hacer un viaje, por ejemplo «de lunes a viernes, de 7:30 a 9:30».
 * [dias]: 1 = lunes ... 7 = domingo. [desde] y [hasta]: minutos desde las 0:00 ([hasta] no se incluye).
 * Si [hasta] es antes que [desde], la franja cruza la medianoche (de 22:00 a 1:00):
 * la parte de después de las 0:00 cuenta como del día en que empezó.
 * No hay calendario de festivos: un festivo entre semana cuenta como un día más.
 */
data class Franja(val dias: Set<Int>, val desde: Int, val hasta: Int) {
    fun incluye(dia: Int, minuto: Int): Boolean =
        if (desde <= hasta) dia in dias && minuto >= desde && minuto < hasta
        else (dia in dias && minuto >= desde) || (diaAnterior(dia) in dias && minuto < hasta)

    /** «De lunes a viernes, de 7:30 a 9:30» */
    fun texto() = "${textoDias(dias)}, de ${hora(desde)} a ${hora(hasta)}"

    companion object {
        val NOMBRES_DIAS = listOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo")
        val LABORABLES = (1..5).toSet()
        private fun diaAnterior(dia: Int) = (dia + 5) % 7 + 1
        fun hora(minuto: Int) = "%d:%02d".format(minuto / 60, minuto % 60)
        fun textoDias(dias: Set<Int>): String = when (dias) {
            (1..7).toSet() -> "Todos los días"
            LABORABLES -> "De lunes a viernes"
            setOf(6, 7) -> "Sábados y domingos"
            else -> dias.sorted().map { NOMBRES_DIAS[it - 1] }.let { n ->
                if (n.size == 1) n[0] else n.dropLast(1).joinToString(", ") + " y " + n.last()
            }.replaceFirstChar { it.uppercase() }
        }
    }
}

/**
 * Rutas en el orden de Inicio: primero las que tocan ahora (en su orden de siempre) y luego el resto.
 * El segundo valor dice si la ruta toca ahora, para resaltarla.
 */
fun ordenarParaAhora(rutas: List<Ruta>, dia: Int, minuto: Int): List<Pair<Ruta, Boolean>> {
    val (ahora, resto) = rutas.partition { it.tocaAhora(dia, minuto) }
    return ahora.map { it to true } + resto.map { it to false }
}

/** Día (1 = lunes ... 7 = domingo) y minuto del día según el reloj del móvil. */
fun diaYMinutoActual(): Pair<Int, Int> {
    val c = java.util.Calendar.getInstance()
    // Calendar empieza la semana en domingo (1); aquí el lunes es 1
    val dia = (c.get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7 + 1
    return dia to c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE)
}
