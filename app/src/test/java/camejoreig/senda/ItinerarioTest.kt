package camejoreig.senda

import camejoreig.senda.datos.Direccion
import camejoreig.senda.datos.Linea
import camejoreig.senda.datos.Red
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
        // Pasos: andar, torno, andén, tren, salir, andar
        assertEquals(6, it.pasos().size)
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
    fun mismaEstacionCercanaVaAndando() {
        val it = red.itinerario(calle(0.0101), calle(0.0099))!!
        assertTrue(it.tramos.isEmpty())
        assertEquals(1, it.pasos().size)
    }
}
