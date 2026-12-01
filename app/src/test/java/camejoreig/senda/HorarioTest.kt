package camejoreig.senda

import camejoreig.senda.datos.Franja
import camejoreig.senda.datos.Ruta
import camejoreig.senda.datos.ordenarParaAhora
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Horas en las que una ruta sale la primera en Inicio. */
class HorarioTest {
    private fun h(hora: Int, min: Int = 0) = hora * 60 + min
    private val manana = Franja(Franja.LABORABLES, desde = h(7), hasta = h(9, 30))

    @Test fun entreSemanaPorLaMananaToca() {
        assertTrue(manana.incluye(1, h(7)))      // lunes 7:00
        assertTrue(manana.incluye(5, h(9, 29)))  // viernes 9:29
    }

    @Test fun fueraDeHoraNoToca() {
        assertFalse(manana.incluye(3, h(6, 59)))
        assertFalse(manana.incluye(3, h(9, 30))) // la hora final ya no cuenta
        assertFalse(manana.incluye(3, h(18)))
    }

    @Test fun elFinDeSemanaNoToca() {
        assertFalse(manana.incluye(6, h(8)))
        assertFalse(manana.incluye(7, h(8)))
    }

    @Test fun franjaQueCruzaLaMedianoche() {
        val noche = Franja(setOf(5), desde = h(22), hasta = h(1)) // viernes de 22:00 a 1:00
        assertTrue(noche.incluye(5, h(23)))
        assertTrue(noche.incluye(6, h(0, 30))) // ya es sábado, pero empezó el viernes
        assertFalse(noche.incluye(6, h(23)))
        assertFalse(noche.incluye(5, h(0, 30)))
    }

    @Test fun lasRutasQueTocanVanPrimeroYElRestoEnSuOrden() {
        val casa = Ruta("1", "A casa")
        val trabajo = Ruta("2", "Al trabajo", franjas = listOf(manana))
        val medico = Ruta("3", "Al médico")
        val orden = ordenarParaAhora(listOf(casa, trabajo, medico), dia = 2, minuto = h(8))
        assertEquals(listOf("2" to true, "1" to false, "3" to false), orden.map { it.first.id to it.second })
        // A otra hora, el orden de siempre y nada resaltado
        val tarde = ordenarParaAhora(listOf(casa, trabajo, medico), dia = 2, minuto = h(17))
        assertEquals(listOf("1", "2", "3"), tarde.map { it.first.id })
        assertTrue(tarde.none { it.second })
    }

    @Test fun textoClaro() {
        assertEquals("De lunes a viernes, de 7:00 a 9:30", manana.texto())
        assertEquals("Lunes, miércoles y viernes, de 16:00 a 17:15", Franja(setOf(5, 1, 3), h(16), h(17, 15)).texto())
    }
}
