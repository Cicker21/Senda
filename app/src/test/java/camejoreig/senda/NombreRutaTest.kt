package camejoreig.senda

import camejoreig.senda.datos.Direccion
import camejoreig.senda.datos.IconoRuta
import camejoreig.senda.datos.Ruta
import camejoreig.senda.datos.iconoPorDefecto
import camejoreig.senda.datos.nombreCorto
import camejoreig.senda.datos.nombrePorDefecto
import org.junit.Assert.assertEquals
import org.junit.Test

/** Nombre e icono que se proponen al guardar una ruta. */
class NombreRutaTest {
    private fun calle(nombre: String, numero: Int = 12) = Direccion(nombre, numero, "Madrid", "28001", 40.4, -3.7)
    private fun estacion(nombre: String) = Direccion(nombre, 0, "Madrid", "28013", 40.4, -3.7, lineas = listOf("1"))

    @Test
    fun ejemploClaudioCoelloSol() {
        assertEquals("Claudio Coello - Sol", nombrePorDefecto(calle("Calle Claudio Coello"), estacion("Sol")))
    }

    @Test
    fun quitaCalleYSusParticulas() {
        assertEquals("Manojo de Rosas", calle("Calle del Manojo de Rosas").nombreCorto)
        assertEquals("Princesa", calle("Calle de la Princesa").nombreCorto)
        assertEquals("Rosas", calle("Calle de las Rosas").nombreCorto)
        assertEquals("Olivos", calle("Calle de los Olivos").nombreCorto)
        assertEquals("Pez", calle("Calle de Pez").nombreCorto)
    }

    @Test
    fun dejaOtrosTiposDeVia() {
        // "Avenida", "Plaza"... ayudan a reconocer el sitio
        assertEquals("Avenida America", calle("Avenida America").nombreCorto)
        assertEquals("Plaza de España", calle("Plaza de España").nombreCorto)
    }

    @Test
    fun noRompeNombresQueEmpiezanPorCalle() {
        // "Callejón" no es "Calle": no se toca
        assertEquals("Callejon del Gato", calle("Callejon del Gato").nombreCorto)
    }

    @Test
    fun estacionSinMetroDosEstaciones() {
        assertEquals("Moncloa - Sol", nombrePorDefecto(estacion("Moncloa"), estacion("Sol")))
    }

    @Test
    fun iconoPorDefectoYRutasAntiguas() {
        assertEquals(IconoRuta.METRO, iconoPorDefecto(estacion("Sol")))
        assertEquals(IconoRuta.LUGAR, iconoPorDefecto(calle("Calle Claudio Coello")))
        // Ruta antigua sin icono guardado: se ve el que se propone según el destino
        assertEquals(IconoRuta.METRO, Ruta("r", "Vieja", destino = estacion("Sol")).iconoVisible)
        assertEquals(IconoRuta.CASA, Ruta("r", "Nueva", icono = IconoRuta.CASA).iconoVisible)
    }
}
