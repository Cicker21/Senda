package camejoreig.senda.datos

import java.util.PriorityQueue
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Itinerario: cómo ir del origen al destino en Metro / Metro Ligero.
 *
 *   1. Estación más cercana al origen (si el origen no es ya una estación).
 *   2. Estación más cercana al destino (si el destino no es ya una estación).
 *   3. Entre las dos, el camino con MENOS TRANSBORDOS; si hay empate, el de menos paradas.
 *
 * Todo se calcula en el móvil con los datos de callejero.db (sin conexión).
 */

/** Una línea tal como la ve el viajero: "1", "10", "R", "ML4", con sus colores oficiales. */
data class Linea(val nombre: String, val color: Long, val colorTexto: Long) {
    val esLigero get() = nombre.startsWith("ML")

    /** "línea 6" o "Metro Ligero 4" */
    val texto get() = if (esLigero) "Metro Ligero ${nombre.removePrefix("ML")}" else "línea $nombre"
}

/** Un trozo del viaje en un mismo tren. */
data class Tramo(
    val linea: Linea,
    val circular: Boolean,
    val desde: Direccion,   // estación donde se sube
    val hasta: Direccion,   // estación donde se baja
    val hacia: String,      // lo que pone en el andén: final de la línea o, si es circular, la siguiente estación
    val estaciones: List<Direccion>, // todas, en orden, desde [desde] hasta [hasta] (las dos incluidas)
) {
    val paradas get() = estaciones.size - 1
}

/** El viaje completo. */
data class Itinerario(
    val origen: Direccion,
    val destino: Direccion,
    val subida: Direccion,     // estación más cercana al origen (o el propio origen si es estación)
    val bajada: Direccion,     // estación más cercana al destino (o el propio destino si es estación)
    val metrosAntes: Int,      // andando del origen a la estación (0 si el origen es estación)
    val metrosDespues: Int,    // andando de la estación al destino (0 si el destino es estación)
    val tramos: List<Tramo>,   // vacío si origen y destino tienen la misma estación más cercana
) {
    val transbordos get() = max(0, tramos.size - 1)
    val paradas get() = tramos.sumOf { it.paradas }

    /**
     * Pasos para el viaje (una acción por pantalla, frases cortas).
     * Se guardan en la ruta para que el viaje funcione sin volver a calcular nada.
     */
    fun pasos(): List<Paso> = buildList {
        if (tramos.isEmpty()) {
            add(Paso("Ve andando hasta ${destino.corta}: ${minutos(metrosAntes + metrosDespues)}.", Icono.CAMINAR))
            return@buildList
        }
        if (metrosAntes > 0) {
            add(Paso("Ve andando hasta la estación de ${subida.nombre}: ${minutos(metrosAntes)}.", Icono.CAMINAR))
        }
        add(Paso("Entra en la estación de ${subida.nombre} y pasa el torno con tu tarjeta.", Icono.TORNO, estacion = subida.nombre))
        tramos.forEachIndexed { k, t ->
            val l = t.linea
            val dir = t.hacia // cada paso del tren lleva la dirección, para coger el tren bueno
            if (k > 0) {
                add(Paso(textoTransbordo(tramos[k - 1], t), Icono.TRANSBORDO, tipo = TipoPaso.TRANSBORDO, linea = l, estacion = t.desde.nombre, direccion = dir))
            }
            add(Paso(textoAnden(t), Icono.ANDEN, tipo = TipoPaso.ANDEN, linea = l, estacion = t.desde.nombre, direccion = dir))
            add(Paso(
                "Sube al tren de la ${l.texto}, dirección $dir. Vas hasta ${t.hasta.nombre}.",
                Icono.TREN, tipo = TipoPaso.SUBIR, linea = l, estacion = t.desde.nombre, direccion = dir,
            ))
            // Un paso por cada estación a la que llega el tren: "Siguiente: Serrano".
            //   - faltan 2 para bajarse -> aviso amarillo (ATENTO)
            //   - la próxima es la tuya -> aviso rojo (PROXIMA_BAJADA)
            //   - el resto              -> PARADA (se pueden ocultar en Ajustes)
            val h = t.hasta.nombre
            for (j in 1..t.paradas) {
                val e = t.estaciones[j].nombre
                val quedan = t.paradas - j + 1 // paradas hasta bajarse, contando la próxima
                add(
                    when (quedan) {
                        1 -> Paso(
                            "Siguiente: $h. Prepárate, ahí te bajas.",
                            Icono.TREN, tipo = TipoPaso.PROXIMA_BAJADA, linea = l, estacion = e, direccion = dir,
                        )
                        2 -> Paso(
                            "Siguiente: $e. Atento, después viene $h: ahí te bajas.",
                            Icono.TREN, tipo = TipoPaso.ATENTO, linea = l, estacion = e, direccion = dir,
                        )
                        else -> Paso(
                            "Siguiente: $e. Sigue en el tren hasta $h.",
                            Icono.TREN, tipo = TipoPaso.PARADA, linea = l, estacion = e, direccion = dir,
                        )
                    }
                )
            }
            add(Paso("Bájate en $h.", Icono.SALIDA, tipo = TipoPaso.BAJAR, linea = l, estacion = h, direccion = dir))
        }
        add(Paso("Sal de la estación de ${bajada.nombre}.", Icono.SALIDA, estacion = bajada.nombre))
        if (metrosDespues > 0) {
            add(Paso("Ve andando hasta ${destino.corta}: ${minutos(metrosDespues)}.", Icono.CAMINAR))
        }
    }

    companion object {
        fun textoAnden(t: Tramo) =
            if (t.circular) "Ve al andén de la ${t.linea.texto}, dirección ${t.hacia}. Es una línea circular."
            else "Ve al andén de la ${t.linea.texto}, dirección ${t.hacia}."

        /** En algunas líneas (7, 9, 10) hay que cambiar de tren sin cambiar de línea. */
        fun textoTransbordo(antes: Tramo, despues: Tramo) =
            if (antes.linea.nombre == despues.linea.nombre)
                "En ${despues.desde.nombre}, cambia de tren y sigue en la ${despues.linea.texto}, dirección ${despues.hacia}."
            else
                "En ${despues.desde.nombre}, cambia a la ${despues.linea.texto}, dirección ${despues.hacia}. Sigue los carteles de la ${despues.linea.texto}."

        fun textoParadas(n: Int) = if (n == 1) "1 parada" else "$n paradas"

        /** Andando, contando que las calles no van en línea recta (unos 70 m por minuto). */
        fun minutos(metros: Int): String {
            val min = max(1, (metros * 1.3 / 70).roundToInt())
            return if (min == 1) "1 minuto" else "unos $min minutos"
        }
    }
}

/**
 * La red de Metro y Metro Ligero cargada en memoria (son pocos datos: ~300 estaciones, 40 recorridos).
 * [recorridos]: cada línea en cada sentido, como lista de índices de [estaciones].
 */
class Red(
    val estaciones: List<Direccion>,
    val recorridos: List<Recorrido>,
) {
    class Recorrido(val linea: Linea, val circular: Boolean, val paradas: IntArray)

    // Dónde aparece cada estación: (recorrido, posición)
    private val enEstacion: Array<MutableList<IntArray>> = Array(estaciones.size) { mutableListOf() }

    init {
        recorridos.forEachIndexed { r, rec -> rec.paradas.forEachIndexed { k, e -> enEstacion[e].add(intArrayOf(r, k)) } }
    }

    /** Estación más cercana (en línea recta) que tenga trenes. */
    fun masCercana(lat: Double, lon: Double): Int =
        estaciones.indices.filter { enEstacion[it].isNotEmpty() }
            .minBy { distancia(lat, lon, estaciones[it].lat, estaciones[it].lon) }

    /** null si no se puede llegar en Metro (p. ej. el Metro Ligero de Parla no conecta con el resto). */
    fun itinerario(origen: Direccion, destino: Direccion): Itinerario? {
        val a = masCercana(origen.lat, origen.lon)
        val b = masCercana(destino.lat, destino.lon)
        val subida = estaciones[a]
        val bajada = estaciones[b]
        fun metros(d: Direccion, e: Direccion) = if (d.esEstacion) 0 else distancia(d.lat, d.lon, e.lat, e.lon).roundToInt()
        val tramos = if (a == b) emptyList() else camino(a, b) ?: return null
        return Itinerario(
            origen, destino, subida, bajada,
            metrosAntes = metros(origen, subida),
            metrosDespues = metros(destino, bajada),
            tramos = tramos,
        )
    }

    /**
     * Camino con menos transbordos (y, si empatan, menos paradas), con el algoritmo de Dijkstra.
     * Cada nodo es "estar en el recorrido r, en la posición k". Desde ahí se puede:
     *   - seguir en el mismo tren a la siguiente estación  -> +1 parada
     *   - cambiar a otro recorrido en la misma estación    -> +1 transbordo
     */
    private fun camino(a: Int, b: Int): List<Tramo>? {
        val base = recorridos.runningFold(0) { acc, r -> acc + r.paradas.size } // nodo = base[r] + k
        val total = base.last()
        val coste = LongArray(total) { Long.MAX_VALUE }
        val previo = IntArray(total) { -1 }
        val cola = PriorityQueue<LongArray>(compareBy { it[0] }) // [coste, nodo]
        fun nodo(r: Int, k: Int) = base[r] + k
        fun recorridoDe(n: Int): Int = base.indexOfLast { it <= n }.coerceAtMost(recorridos.lastIndex)
        fun ir(n: Int, c: Long, desde: Int) {
            if (c < coste[n]) { coste[n] = c; previo[n] = desde; cola.add(longArrayOf(c, n.toLong())) }
        }

        enEstacion[a].forEach { (r, k) -> ir(nodo(r, k), 0, -1) }
        var fin = -1
        while (cola.isNotEmpty()) {
            val (c, nl) = cola.poll()!!
            val n = nl.toInt()
            if (c > coste[n]) continue
            val r = recorridoDe(n)
            val k = n - base[r]
            val rec = recorridos[r]
            val estacion = rec.paradas[k]
            if (estacion == b) { fin = n; break }
            // Siguiente estación en el mismo tren
            val sig = if (k + 1 < rec.paradas.size) k + 1 else if (rec.circular) 0 else -1
            if (sig >= 0) ir(nodo(r, sig), c + 1, n)
            // Transbordo a otra línea (o a la otra parte de la misma línea) en esta estación
            enEstacion[estacion].forEach { (r2, k2) -> if (r2 != r) ir(nodo(r2, k2), c + TRANSBORDO, n) }
        }
        if (fin < 0) return null // no hay forma de llegar en Metro

        // Se reconstruye el camino y se agrupa en tramos (trozos en el mismo recorrido)
        val nodos = generateSequence(fin) { previo[it].takeIf { p -> p >= 0 } }.toList().reversed()
        val tramos = mutableListOf<Tramo>()
        var i = 0
        while (i < nodos.size) {
            val r = recorridoDe(nodos[i])
            var j = i
            while (j + 1 < nodos.size && recorridoDe(nodos[j + 1]) == r) j++
            val rec = recorridos[r]
            val kDesde = nodos[i] - base[r]
            if (j > i) {
                val hacia = if (rec.circular) estaciones[rec.paradas[(kDesde + 1) % rec.paradas.size]].nombre
                else estaciones[rec.paradas.last()].nombre
                val paso = (i..j).map { n -> estaciones[rec.paradas[nodos[n] - base[r]]] }
                tramos += Tramo(rec.linea, rec.circular, paso.first(), paso.last(), hacia, paso)
            }
            i = j + 1
        }
        return tramos
    }

    companion object {
        /** Un transbordo "pesa" más que cualquier número de paradas: primero se minimizan los transbordos. */
        private const val TRANSBORDO = 100_000L

        /** Distancia en metros entre dos puntos (fórmula del semiverseno). */
        fun distancia(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6_371_000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val h = sin(dLat / 2).let { it * it } +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).let { it * it }
            return 2 * r * asin(sqrt(h))
        }
    }
}
