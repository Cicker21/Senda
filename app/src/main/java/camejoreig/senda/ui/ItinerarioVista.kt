package camejoreig.senda.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import camejoreig.senda.datos.Callejero
import camejoreig.senda.datos.Direccion
import camejoreig.senda.datos.Icono
import camejoreig.senda.datos.Itinerario
import camejoreig.senda.datos.Linea
import camejoreig.senda.datos.Tramo
import camejoreig.senda.ui.theme.LocalExtra

/** Resultado de calcular el itinerario: todavía calculando, calculado, o error. */
sealed interface EstadoItinerario {
    data object Calculando : EstadoItinerario
    data class Listo(val itinerario: Itinerario) : EstadoItinerario
    data object SinCamino : EstadoItinerario // no se puede llegar en Metro
    data object Error : EstadoItinerario
}

/** Calcula el itinerario en segundo plano y lo vuelve a calcular si cambian el origen o el destino. */
@Composable
fun rememberItinerario(callejero: Callejero, origen: Direccion, destino: Direccion): EstadoItinerario {
    val estado by produceState<EstadoItinerario>(EstadoItinerario.Calculando, origen, destino) {
        value = EstadoItinerario.Calculando
        value = when (val c = callejero.itinerario(origen, destino)) {
            is Callejero.Calculo.Listo -> EstadoItinerario.Listo(c.itinerario)
            Callejero.Calculo.SinCamino -> EstadoItinerario.SinCamino
            Callejero.Calculo.SinDatos -> EstadoItinerario.Error
        }
    }
    return estado
}

/**
 * El itinerario completo, de arriba abajo, como se va a hacer:
 * salida -> andar a la estación -> cada tren (con su color) -> andar al destino -> llegada.
 */
@Composable
fun VistaItinerario(it: Itinerario) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(resumen(it), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Punto(Icono.CASA, "Sales de", it.origen)

        if (it.tramos.isEmpty()) {
            Andar("Ve andando hasta ${it.destino.corta}: ${Itinerario.minutos(it.metrosAntes + it.metrosDespues)}.")
        } else {
            if (it.metrosAntes > 0) Andar("Ve andando hasta la estación de ${it.subida.nombre}: ${Itinerario.minutos(it.metrosAntes)}.")
            it.tramos.forEachIndexed { k, t ->
                if (k > 0) Transbordo(Itinerario.textoTransbordo(it.tramos[k - 1], t))
                TarjetaTramo(t)
            }
            if (it.metrosDespues > 0) Andar("Sal del Metro y ve andando hasta ${it.destino.corta}: ${Itinerario.minutos(it.metrosDespues)}.")
        }

        Punto(Icono.TRABAJO, "Llegas a", it.destino)
    }
}

private fun resumen(it: Itinerario): String = when {
    it.tramos.isEmpty() -> "Se va andando, sin Metro."
    it.transbordos == 0 -> "Sin transbordos · ${Itinerario.textoParadas(it.paradas)}"
    it.transbordos == 1 -> "1 transbordo · ${Itinerario.textoParadas(it.paradas)}"
    else -> "${it.transbordos} transbordos · ${Itinerario.textoParadas(it.paradas)}"
}

@Composable
private fun Punto(icono: Icono, titulo: String, d: Direccion) {
    Tarjeta {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(if (d.esEstacion) Icono.TREN.vector() else icono.vector(), contentDescription = null, modifier = Modifier.size(32.dp))
            Spacer(Modifier.size(12.dp))
            Column {
                Text(titulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(d.corta, style = MaterialTheme.typography.titleLarge)
                Text(d.municipio, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Fila sencilla para los trozos andando. */
@Composable
private fun Andar(texto: String) {
    Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icono.CAMINAR.vector(), contentDescription = null, modifier = Modifier.size(28.dp))
        Spacer(Modifier.size(12.dp))
        Text(texto, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun Transbordo(texto: String) {
    Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icono.TRANSBORDO.vector(), contentDescription = null, modifier = Modifier.size(28.dp))
        Spacer(Modifier.size(12.dp))
        Text(texto, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
    }
}

/** Un tren: insignia con el color de la línea, dirección, dónde subir y dónde bajar. */
@Composable
private fun TarjetaTramo(t: Tramo) {
    val color = Color(t.linea.color)
    Card(
        border = BorderStroke(3.dp, color),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InsigniaLinea(t.linea)
                Spacer(Modifier.size(12.dp))
                Column {
                    Text(t.linea.texto.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleLarge)
                    Text(
                        if (t.circular) "Circular · dirección ${t.hacia}" else "Dirección ${t.hacia}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Text(Itinerario.textoParadas(t.paradas), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            // Todas las estaciones del tramo: subir (color de la línea), seguir (gris) y bajar (rojo)
            val extra = LocalExtra.current
            t.estaciones.forEachIndexed { k, e ->
                val (punto, texto, negrita) = when (k) {
                    0 -> Triple(color, "Sube en ${e.nombre}", true)
                    t.estaciones.lastIndex -> Triple(extra.bajar, "Bájate en ${e.nombre}", true)
                    t.estaciones.lastIndex - 1 -> Triple(extra.preparar, e.nombre, false) // aviso: la siguiente te bajas
                    else -> Triple(MaterialTheme.colorScheme.outline, e.nombre, false)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Hueco fijo para el punto, así todos los nombres empiezan a la misma altura
                    Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                        if (k == t.estaciones.lastIndex - 1 && k > 0) {
                            // Aviso «atento»: el mismo ojo que en el viaje, para no depender solo del color
                            Icon(Icons.Filled.Visibility, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                        } else {
                            Box(Modifier.size(if (negrita) 16.dp else 10.dp).background(punto, CircleShape))
                        }
                    }
                    Spacer(Modifier.size(12.dp))
                    Text(
                        texto,
                        style = if (negrita) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                        fontWeight = if (negrita) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

/** Círculo con el número de la línea y su color oficial, como en los carteles del Metro. */
@Composable
fun InsigniaLinea(linea: Linea, tamano: Int = 48) {
    Box(
        Modifier
            .size(tamano.dp)
            .background(Color(linea.color), CircleShape)
            .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape) // la línea R es blanca
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Text(linea.nombre, color = Color(linea.colorTexto), fontWeight = FontWeight.Bold, fontSize = (tamano * 0.38).sp)
    }
}
