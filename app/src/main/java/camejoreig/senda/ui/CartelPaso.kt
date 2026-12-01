package camejoreig.senda.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import camejoreig.senda.datos.Paso
import camejoreig.senda.datos.TipoPaso
import camejoreig.senda.ui.theme.LocalExtra

/*
 * Cartel de cada paso del viaje en Metro.
 *   - Pasos normales en el Metro (andén, subir, paradas, bajar, transbordo): fondo normal,
 *     con el COLOR DE LA LÍNEA en el borde y en la insignia.
 *   - Solo los AVISOS llevan el fondo de color:
 *       amarillo -> atento, te bajas dentro de dos paradas
 *       rojo     -> la próxima parada es la tuya
 */

/** Cómo se dibuja el cartel de un paso; null si el paso no tiene cartel (andar, torno...). */
data class EstiloPaso(val fondo: Color, val texto: Color, val borde: Color, val rotulo: String)

@Composable
fun estiloPaso(paso: Paso): EstiloPaso? {
    val extra = LocalExtra.current
    val normal = MaterialTheme.colorScheme.surface
    val letra = MaterialTheme.colorScheme.onSurface
    val colorLinea = paso.linea?.let { Color(it.color) } ?: MaterialTheme.colorScheme.outline
    fun deLinea(rotulo: String) = EstiloPaso(normal, letra, colorLinea, rotulo)
    return when (paso.tipo) {
        TipoPaso.NORMAL -> null
        TipoPaso.ANDEN -> deLinea("Ve al andén")
        TipoPaso.SUBIR -> deLinea("Sube al tren")
        TipoPaso.TRANSBORDO -> deLinea("Cambia de línea")
        TipoPaso.PARADA -> deLinea("Sigue en el tren")
        TipoPaso.BAJAR -> deLinea("Bájate del tren")
        // Avisos: los únicos con fondo de color
        TipoPaso.ATENTO -> EstiloPaso(extra.preparar, extra.prepararTexto, extra.preparar, "Atento: tu parada es la de después")
        TipoPaso.PROXIMA_BAJADA -> EstiloPaso(extra.bajar, extra.bajarTexto, extra.bajar, "Prepárate: la siguiente es tu parada")
    }
}

/** Dibujo de cada aviso: un ojo para «atento» y una campana sonando para «prepárate, bájate en la siguiente». */
fun iconoAviso(tipo: TipoPaso): ImageVector? = when (tipo) {
    TipoPaso.ATENTO -> Icons.Filled.Visibility
    TipoPaso.PROXIMA_BAJADA -> Icons.Filled.NotificationsActive
    else -> null
}

/** Texto del botón para avanzar, según lo que se acaba de hacer. */
fun textoHecho(paso: Paso, ultimo: Boolean): String = when {
    ultimo -> "He llegado ✓"
    paso.tipo == TipoPaso.SUBIR -> "Ya estoy en el tren ✓"
    paso.tipo == TipoPaso.PARADA || paso.tipo.esAviso -> "Siguiente parada ✓"
    paso.tipo == TipoPaso.BAJAR -> "Ya me he bajado ✓"
    else -> "Hecho ✓"
}

/** Cartel grande: rótulo, insignia de la línea y estación. */
@Composable
fun CartelPaso(paso: Paso, modifier: Modifier = Modifier) {
    val estilo = estiloPaso(paso) ?: return
    Card(
        colors = CardDefaults.cardColors(containerColor = estilo.fondo, contentColor = estilo.texto),
        // Borde grueso con el color de la línea (o del aviso)
        border = BorderStroke(4.dp, estilo.borde),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            val linea = paso.linea
            if (linea != null) {
                InsigniaLinea(linea, tamano = 56)
                Spacer(Modifier.size(16.dp))
            } else {
                Icon(paso.icono.vector(), contentDescription = null, modifier = Modifier.size(48.dp))
                Spacer(Modifier.size(16.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Los avisos llevan además un dibujo propio: no se distinguen solo por el color
                    iconoAviso(paso.tipo)?.let {
                        Icon(it, contentDescription = null, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.size(8.dp))
                    }
                    Text(
                        estilo.rotulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                paso.estacion?.let {
                    // En las paradas y avisos, la estación es la PRÓXIMA a la que llega el tren
                    val esProxima = paso.tipo == TipoPaso.PARADA || paso.tipo.esAviso
                    Text(if (esProxima) "Siguiente: $it" else it, style = MaterialTheme.typography.headlineSmall)
                }
                if (linea != null) {
                    // La dirección es lo que hay que buscar en los carteles del andén y en el tren
                    val nombreLinea = linea.texto.replaceFirstChar { it.uppercase() }
                    val dir = paso.direccion
                    val elegirTren = paso.tipo == TipoPaso.ANDEN || paso.tipo == TipoPaso.SUBIR || paso.tipo == TipoPaso.TRANSBORDO
                    Text(
                        if (dir != null) "$nombreLinea · dirección $dir" else nombreLinea,
                        style = if (elegirTren) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                        fontWeight = if (elegirTren) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}
