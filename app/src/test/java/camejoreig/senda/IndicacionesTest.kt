package camejoreig.senda

import camejoreig.senda.datos.Icono
import camejoreig.senda.datos.Indicacion
import camejoreig.senda.datos.Momento
import camejoreig.senda.datos.Paso
import camejoreig.senda.datos.Ruta
import camejoreig.senda.datos.TipoMomento
import camejoreig.senda.datos.TipoPaso
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Dónde se colocan las indicaciones propias dentro de los pasos calculados del viaje. */
class IndicacionesTest {
    // Pasos como los que genera el itinerario: andar, entrar, tren, transbordo, tren, salir, andar
    private val pasos = listOf(
        Paso("Ve andando hasta la estación de Sol.", Icono.CAMINAR),
        Paso("Entra en la estación de Sol y pasa el torno.", Icono.TORNO, estacion = "Sol"),
        Paso("Sube al tren.", Icono.TREN, tipo = TipoPaso.SUBIR, estacion = "Sol"),
        Paso("Bájate en Callao.", Icono.SALIDA, tipo = TipoPaso.BAJAR, estacion = "Callao"),
        Paso("En Callao, cambia a la línea 5.", Icono.TRANSBORDO, tipo = TipoPaso.TRANSBORDO, estacion = "Callao"),
        Paso("Ve al andén de la línea 5.", Icono.ANDEN, tipo = TipoPaso.ANDEN, estacion = "Callao"),
        Paso("Bájate en Ópera.", Icono.SALIDA, tipo = TipoPaso.BAJAR, estacion = "Ópera"),
        Paso("Sal de la estación de Ópera.", Icono.SALIDA, estacion = "Ópera"),
        Paso("Ve andando hasta tu destino.", Icono.CAMINAR),
    )

    private val antes = Momento(TipoMomento.ANTES_DE_ENTRAR)
    private val transbordo1 = Momento(TipoMomento.TRANSBORDO, 1)
    private val alSalir = Momento(TipoMomento.AL_SALIR)

    private fun ruta(vararg ind: Indicacion) = Ruta("r", "Prueba", pasos = pasos, indicaciones = ind.toList())

    @Test
    fun sinIndicacionesLosPasosNoCambian() {
        assertEquals(pasos, ruta().pasosViaje())
    }

    @Test
    fun cadaIndicacionVaEnSuSitio() {
        val v = ruta(
            Indicacion(antes, "Entra por la boca de la calle Mayor."),
            Indicacion(transbordo1, "Sigue el pasillo largo."),
            Indicacion(alSalir, "Sal por la salida de Arenal."),
        ).pasosViaje().map { it.texto }
        assertEquals("Entra por la boca de la calle Mayor.", v[1]) // justo antes del torno
        assertEquals("Entra en la estación de Sol y pasa el torno.", v[2])
        assertEquals("Sigue el pasillo largo.", v[6]) // justo después de «cambia a la línea 5»
        assertEquals("Ve al andén de la línea 5.", v[7])
        assertEquals("Sal por la salida de Arenal.", v[10]) // justo después de «Sal de la estación»
        assertEquals("Ve andando hasta tu destino.", v[11])
    }

    @Test
    fun variasEnElMismoMomentoMantienenSuOrden() {
        val v = ruta(Indicacion(alSalir, "Primero"), Indicacion(alSalir, "Segundo")).pasosViaje().map { it.texto }
        assertEquals(listOf("Primero", "Segundo"), v.subList(8, 10)) // justo después de «Sal de la estación»
    }

    @Test
    fun lasIndicacionesSonPasosPropiosYLaFotoEsOpcional() {
        val v = ruta(Indicacion(alSalir, "Solo frase"), Indicacion(alSalir, "", foto = "/fotos/salida.jpg")).pasosViaje()
        val propios = v.filter { it.propia }
        assertEquals(2, propios.size)
        assertEquals(null, propios[0].foto)
        assertEquals("/fotos/salida.jpg", propios[1].foto)
    }

    @Test
    fun momentosDeLaRuta() {
        val m = ruta().momentos()
        assertEquals(listOf(antes to "Sol", transbordo1 to "Callao", alSalir to "Ópera"), m)
        assertEquals("Al cambiar de línea en Callao", m[1].first.titulo(m[1].second))
    }

    @Test
    fun siElMomentoYaNoExisteVaAlFinal() {
        val v = ruta(Indicacion(Momento(TipoMomento.TRANSBORDO, 3), "Transbordo que ya no está")).pasosViaje()
        assertTrue(v.last().propia)
        assertEquals(pasos.size + 1, v.size)
    }
}
