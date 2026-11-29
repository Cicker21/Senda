package camejoreig.senda

import camejoreig.senda.datos.Direccion
import camejoreig.senda.datos.Linea
import camejoreig.senda.datos.Red
import camejoreig.senda.datos.Ruta
import camejoreig.senda.datos.TipoPaso
import camejoreig.senda.datos.posicionDe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas del cálculo del itinerario con una red pequeña inventada:
 *
 *   Línea 1:  A - B - C - D - E          (ida y vuelta)
 *   Línea 2:      B ------- X - E        (ida y vuelta)  -> A..E con 1 transbordo pero menos paradas
 *   Línea 6:  C - P - Q - R (circular)   -> para ir de C a R es mejor dar la vuelta "hacia atrás"
 *
 * Las estaciones están en una fila (cada una 0,01° más al este) salvo X, P, Q y R.
 */
class ItinerarioTest {
    private fun est(nombre: String, lon: Double, lat: Double = 40.0) =
        Direccion(nombre, 0, "Madrid", "", lat, lon, lineas = listOf("1"))

    private val nombres = listOf("A", "B", "C", "D", "E", "X", "P", "Q", "R")
    private val estaciones = listOf(
        est("A", 0.00), est("B", 0.01), est("C", 0.02), est("D", 0.03), est("E", 0.04),
        est("X", 0.03, 40.01), est("P", 0.02, 39.99), est("Q", 0.03, 39.98), est("R", 0.01, 39.98),
    )
    private fun i(n: String) = nombres.indexOf(n)
    private fun rec(linea: String, circular: Boolean, vararg ns: String) =
        Red.Recorrido(Linea(linea, 0xFF000000, 0xFFFFFFFF), circular, ns.map { i(it) }.toIntArray())

    private val red = Red(
        estaciones,
        listOf(
            rec("1", false, "A", "B", "C", "D", "E"), rec("1", false, "E", "D", "C", "B", "A"),
            rec("2", false, "B", "X", "E"), rec("2", false, "E", "X", "B"),
            rec("6", true, "C", "P", "Q", "R"), rec("6", true, "R", "Q", "P", "C"),
        ),
    )

    private fun calle(lon: Double, lat: Double = 40.0) = Direccion("Calle Prueba", 1, "Madrid", "", lat, lon)

    @Test
    fun sinTransbordoAunqueHayaMasParadas() {
        // A -> E: la línea 1 directa (4 paradas, 0 transbordos) gana a 1+2 (3 paradas, 1 transbordo)
        val it = red.itinerario(estaciones[i("A")], estaciones[i("E")])!!
        assertEquals(0, it.transbordos)
        assertEquals(1, it.tramos.size)
        assertEquals("E", it.tramos[0].hacia)
        assertEquals(4, it.tramos[0].paradas)
    }

    @Test
    fun conTransbordo() {
        // A -> X: hay que cambiar en B a la línea 2
        val it = red.itinerario(estaciones[i("A")], estaciones[i("X")])!!
        assertEquals(1, it.transbordos)
        assertEquals(listOf("1", "2"), it.tramos.map { t -> t.linea.nombre })
        assertEquals("B", it.tramos[0].hasta.nombre)
        assertEquals("B", it.tramos[1].desde.nombre)
        assertEquals("E", it.tramos[1].hacia)
    }

    @Test
    fun circularPorElCaminoCorto() {
        // C -> R en la circular: 1 parada en el sentido C-R-Q-P, en vez de 3 en el otro
        val it = red.itinerario(estaciones[i("C")], estaciones[i("R")])!!
        assertEquals(1, it.tramos.size)
        assertTrue(it.tramos[0].circular)
        assertEquals(1, it.tramos[0].paradas)
        assertEquals("R", it.tramos[0].hacia)
    }

    @Test
    fun estacionMasCercanaYAndar() {
        // Calle junto a A (algo al oeste) hasta calle junto a D
        val it = red.itinerario(calle(-0.001), calle(0.031))!!
        assertEquals("A", it.subida.nombre)
        assertEquals("D", it.bajada.nombre)
        assertTrue(it.metrosAntes in 50..120)
        assertTrue(it.metrosDespues in 50..120)
        // Pasos: andar, torno, andén, subir, siguiente B (sigue), siguiente C (amarillo),
        // siguiente D (rojo), bajar en D, salir, andar
        val pasos = it.pasos()
        assertEquals(
            listOf(
                TipoPaso.NORMAL, TipoPaso.NORMAL, TipoPaso.ANDEN, TipoPaso.SUBIR,
                TipoPaso.PARADA, TipoPaso.ATENTO, TipoPaso.PROXIMA_BAJADA, TipoPaso.BAJAR,
                TipoPaso.NORMAL, TipoPaso.NORMAL,
            ),
            pasos.map { p -> p.tipo },
        )
        assertEquals(listOf("B", "C", "D"), pasos.subList(4, 7).map { p -> p.estacion })
        assertTrue(pasos.subList(4, 7).all { p -> p.texto.startsWith("Siguiente: ") })
        assertEquals(listOf("A", "B", "C", "D"), it.tramos[0].estaciones.map { e -> e.nombre })
    }

    @Test
    fun pasosConTransbordoYColorDeLinea() {
        // A -> X: línea 1 hasta B (1 parada) y línea 2 hasta X (1 parada)
        val pasos = red.itinerario(estaciones[i("A")], estaciones[i("X")])!!.pasos()
        val tipos = pasos.map { it.tipo }
        assertEquals(
            listOf(
                TipoPaso.NORMAL, TipoPaso.ANDEN, TipoPaso.SUBIR, TipoPaso.PROXIMA_BAJADA, TipoPaso.BAJAR,
                TipoPaso.TRANSBORDO, TipoPaso.ANDEN, TipoPaso.SUBIR, TipoPaso.PROXIMA_BAJADA, TipoPaso.BAJAR,
                TipoPaso.NORMAL,
            ),
            tipos,
        )
        // Subir y transbordo llevan la línea a la que se va (para su color)
        assertEquals("1", pasos[2].linea?.nombre)
        assertEquals("2", pasos[5].linea?.nombre)
        assertEquals("2", pasos[7].linea?.nombre)
    }

    @Test
    fun soloTransbordosOcultaLasParadas() {
        val itinerario = red.itinerario(calle(-0.001), calle(0.031))!!
        val ruta = Ruta("r", "Prueba", pasos = itinerario.pasos())
        val todas = ruta.pasosVisibles(verParadas = true)
        val solo = ruta.pasosVisibles(verParadas = false)
        assertEquals(10, todas.size)
        // Se oculta la parada normal (B); los avisos amarillo y rojo se ven siempre
        assertEquals(9, solo.size)
        assertTrue(solo.none { it.value.tipo.esParadaIntermedia })
        assertTrue(solo.any { it.value.tipo == TipoPaso.ATENTO })
        // Si el viaje iba en la parada oculta (posición 4), sigue en el siguiente paso visible: el aviso amarillo
        assertEquals(TipoPaso.ATENTO, solo[solo.posicionDe(4)].value.tipo)
    }

    @Test
    fun siOrigenEsEstacionNoSeAnda() {
        val it = red.itinerario(estaciones[i("B")], calle(0.041))!!
        assertEquals(0, it.metrosAntes)
        assertEquals("B", it.subida.nombre)
    }

    @Test
    fun sinConexionDevuelveNull() {
        // Una estación suelta, sin trenes que la unan al resto (como el Metro Ligero de Parla)
        val aislada = Red(
            estaciones + est("Z", 1.0),
            red.recorridos + Red.Recorrido(Linea("ML4", 0, 0), true, intArrayOf(estaciones.size)),
        )
        assertNull(aislada.itinerario(estaciones[i("A")], est("Z", 1.0)))
    }

    @Test
    fun siempreDiceLaDireccionDelTren() {
        // A -> X: línea 1 dirección E y, tras el transbordo en B, línea 2 dirección E
        val pasos = red.itinerario(estaciones[i("A")], estaciones[i("X")])!!.pasos()
        val delTren = pasos.filter { it.linea != null }
        assertTrue(delTren.isNotEmpty())
        assertTrue(delTren.all { it.direccion == "E" })
        // Al ir al andén, al subir y al cambiar de línea, la frase dice la dirección
        pasos.filter { it.tipo == TipoPaso.ANDEN || it.tipo == TipoPaso.SUBIR || it.tipo == TipoPaso.TRANSBORDO }
            .forEach { p -> assertTrue(p.texto, "dirección E" in p.texto) }
    }

    @Test
    fun lasFrasesNoDanPorHechoDondeEstas() {
        // Las frases dicen a qué estación vas, nunca dónde estás ahora
        val prohibidas = listOf("aquí", "estás en", "te quedan", "dentro de", "ya has llegado", "unos 1 ")
        val pasos = red.itinerario(calle(-0.001), calle(0.031))!!.pasos() +
            red.itinerario(estaciones[i("A")], estaciones[i("X")])!!.pasos()
        pasos.forEach { p ->
            prohibidas.forEach { f -> assertTrue("«${p.texto}» contiene «$f»", f !in p.texto.lowercase()) }
        }
        // Cada aviso y cada bajada nombra la estación en la que hay que bajarse
        pasos.filter { it.tipo == TipoPaso.ATENTO || it.tipo == TipoPaso.PROXIMA_BAJADA || it.tipo == TipoPaso.BAJAR }
            .forEach { p -> assertTrue(p.texto, Regex("""\b[DXB]\b""").containsMatchIn(p.texto)) }
    }

    @Test
    fun mismaEstacionCercanaVaAndando() {
        val it = red.itinerario(calle(0.0101), calle(0.0099))!!
        assertTrue(it.tramos.isEmpty())
        assertEquals(1, it.pasos().size)
    }
}
