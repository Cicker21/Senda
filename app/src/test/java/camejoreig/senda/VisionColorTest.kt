package camejoreig.senda

import androidx.compose.ui.graphics.Color
import camejoreig.senda.datos.TemaColor
import camejoreig.senda.datos.VisionColor
import camejoreig.senda.ui.theme.coloresExtra
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Colores para quien ve los colores distinto: los textos se leen bien y lo que hay que distinguir
 * se sigue distinguiendo al simular cada tipo de daltonismo (matrices de Machado, Oliveira y Fernandes, 2009).
 */
class VisionColorTest {
    private fun lineal(c: Float) = if (c <= 0.04045f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    private fun rgb(c: Color) = doubleArrayOf(lineal(c.red), lineal(c.green), lineal(c.blue))
    private fun luminancia(v: DoubleArray) = 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2]
    private fun contraste(a: Color, b: Color): Double {
        val la = luminancia(rgb(a)); val lb = luminancia(rgb(b))
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    private val matrices = mapOf(
        VisionColor.ROJO_VERDE to listOf(
            // protanopía y deuteranopía: tienen que funcionar las dos
            arrayOf(doubleArrayOf(0.152286, 1.052583, -0.204868), doubleArrayOf(0.114503, 0.786281, 0.099216), doubleArrayOf(-0.003882, -0.048116, 1.051998)),
            arrayOf(doubleArrayOf(0.367322, 0.860646, -0.227968), doubleArrayOf(0.280085, 0.672501, 0.047413), doubleArrayOf(-0.011820, 0.042940, 0.968881)),
        ),
        VisionColor.AZUL_AMARILLO to listOf(
            arrayOf(doubleArrayOf(1.255528, -0.076749, -0.178779), doubleArrayOf(-0.078411, 0.930809, 0.147602), doubleArrayOf(0.004733, 0.691367, 0.303900)),
        ),
    )

    /** Cómo lo ve la persona: con la matriz de su tipo, o en grises si no ve colores. */
    private fun simular(c: Color, vision: VisionColor, m: Array<DoubleArray>?): DoubleArray {
        val v = rgb(c)
        if (vision == VisionColor.SIN_COLORES) { val y = luminancia(v); return doubleArrayOf(y, y, y) }
        if (m == null) return v
        return DoubleArray(3) { i -> (m[i][0] * v[0] + m[i][1] * v[1] + m[i][2] * v[2]).coerceIn(0.0, 1.0) }
    }

    /** Diferencia entre dos colores en CIELAB (ΔE 1976): por encima de ~30 se distinguen sin dudar. */
    private fun diferencia(a: DoubleArray, b: DoubleArray): Double {
        fun lab(v: DoubleArray): DoubleArray {
            val x = (0.4124 * v[0] + 0.3576 * v[1] + 0.1805 * v[2]) / 0.95047
            val y = luminancia(v)
            val z = (0.0193 * v[0] + 0.1192 * v[1] + 0.9505 * v[2]) / 1.08883
            fun f(t: Double) = if (t > 0.008856) t.pow(1.0 / 3) else 7.787 * t + 16.0 / 116
            return doubleArrayOf(116 * f(y) - 16, 500 * (f(x) - f(y)), 200 * (f(y) - f(z)))
        }
        val p = lab(a); val q = lab(b)
        return sqrt((0 until 3).sumOf { (p[it] - q[it]).pow(2) })
    }

    @Test fun losTextosSeLeenBienEnTodosLosModos() {
        for (vision in VisionColor.entries) for (oscuro in listOf(false, true)) for (contraste in listOf(false, true)) {
            val e = coloresExtra(TemaColor.MELOCOTON, oscuro, contraste, vision)
            listOf(e.ok to e.okTexto, e.ayuda to e.ayudaTexto, e.preparar to e.prepararTexto, e.bajar to e.bajarTexto).forEach { (fondo, texto) ->
                val c = contraste(fondo, texto)
                assertTrue("$vision oscuro=$oscuro contraste=$contraste: $c", c >= 4.5)
            }
        }
    }

    @Test fun loQueHayQueDistinguirSeDistingue() {
        val tarjetas = mapOf(false to Color.White, true to Color(0xFF2A1F1C)) // tarjeta normal en claro y en oscuro
        for (vision in VisionColor.entries - VisionColor.NORMAL) for (oscuro in listOf(false, true)) {
            val e = coloresExtra(TemaColor.MELOCOTON, oscuro, contraste = false, vision = vision)
            for (m in matrices[vision] ?: listOf(null)) {
                fun d(a: Color, b: Color) = diferencia(simular(a, vision, m), simular(b, vision, m))
                val minimo = 25.0
                assertTrue("$vision oscuro=$oscuro: avanzar / ayuda", d(e.ok, e.ayuda) >= minimo)
                assertTrue("$vision oscuro=$oscuro: atento / bájate", d(e.preparar, e.bajar) >= minimo)
                assertTrue("$vision oscuro=$oscuro: atento / tarjeta", d(e.preparar, tarjetas.getValue(oscuro)) >= minimo)
                assertTrue("$vision oscuro=$oscuro: bájate / tarjeta", d(e.bajar, tarjetas.getValue(oscuro)) >= minimo)
            }
        }
    }

    @Test fun conColoresNormalesNoCambiaNada() {
        assertTrue(coloresExtra(TemaColor.AZUL, false, false) == coloresExtra(TemaColor.AZUL, false, false, VisionColor.NORMAL))
    }
}
