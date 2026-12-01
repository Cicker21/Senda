package camejoreig.senda.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import camejoreig.senda.datos.Franja

/*
 * Horas en las que se suele hacer un viaje (opcional).
 * A esas horas la ruta sale la primera en Inicio, resaltada: así, un lunes a las 8,
 * «Al trabajo» está arriba del todo sin tener que buscarla.
 */

/** Letra de cada día en los botones: L M X J V S D. */
private val LETRAS_DIAS = listOf("L", "M", "X", "J", "V", "S", "D")

/** Cuánto sube o baja la hora con cada toque de + o −. */
private const val PASO_MINUTOS = 15

/** Lista de franjas de la ruta y formulario para añadir otra. */
@Composable
fun EditorHorario(franjas: List<Franja>, cambiar: (List<Franja>) -> Unit, modifier: Modifier = Modifier) {
    var anadiendo by remember { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("¿Cuándo sueles hacer este viaje? (opcional)", style = MaterialTheme.typography.headlineSmall)
        Text(
            "A esas horas, esta ruta saldrá la primera en el inicio y resaltada. " +
                "Por ejemplo: al trabajo, de lunes a viernes por la mañana.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Tarjeta {
            franjas.forEach { f ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(f.texto(), modifier = Modifier.weight(1f))
                    TextButton(onClick = { cambiar(franjas - f) }) {
                        Text("Borrar", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            if (anadiendo) {
                FormularioFranja(
                    guardar = { cambiar(franjas + it); anadiendo = false },
                    cancelar = { anadiendo = false },
                )
            } else {
                BotonBorde(
                    if (franjas.isEmpty()) "+ Elegir días y horas" else "+ Añadir otras horas",
                    { anadiendo = true }, Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Formulario de una franja: los días y las horas de empezar y de terminar. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormularioFranja(guardar: (Franja) -> Unit, cancelar: () -> Unit) {
    var dias by remember { mutableStateOf(Franja.LABORABLES) }
    var desde by remember { mutableIntStateOf(7 * 60 + 30) }
    var hasta by remember { mutableIntStateOf(9 * 60 + 30) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Días", style = MaterialTheme.typography.titleLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LETRAS_DIAS.forEachIndexed { k, letra ->
                val dia = k + 1
                val elegido = dia in dias
                BotonOpcion(
                    elegido = elegido,
                    onClick = { dias = if (elegido) dias - dia else dias + dia },
                    modifier = Modifier.size(56.dp).semantics {
                        contentDescription = Franja.NOMBRES_DIAS[k] + if (elegido) ", elegido" else ""
                    },
                    relleno = PaddingValues(0.dp),
                ) { Text(letra, style = MaterialTheme.typography.titleLarge) }
            }
        }
        // Atajos para lo más habitual
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonBorde("De lunes a viernes", { dias = Franja.LABORABLES })
            BotonBorde("Todos los días", { dias = (1..7).toSet() })
        }

        SelectorHora("Desde", desde) { desde = it }
        SelectorHora("Hasta", hasta) { hasta = it }

        val valida = dias.isNotEmpty() && desde != hasta
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BotonGrande("Añadir", { guardar(Franja(dias, desde, hasta)) }, Modifier.weight(1f), enabled = valida)
            BotonBorde("Cancelar", cancelar, Modifier.weight(1f))
        }
        if (!valida) {
            Text(
                if (dias.isEmpty()) "Elige al menos un día." else "La hora de empezar y la de terminar no pueden ser la misma.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Hora con botones grandes de − y + (de 15 en 15 minutos), sin relojes difíciles de manejar. */
@Composable
private fun SelectorHora(titulo: String, minuto: Int, cambiar: (Int) -> Unit) {
    val dia = 24 * 60
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(titulo, style = MaterialTheme.typography.titleLarge)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BotonOpcion(
                elegido = false, onClick = { cambiar((minuto - PASO_MINUTOS + dia) % dia) },
                modifier = Modifier.size(64.dp).semantics { contentDescription = "$titulo: 15 minutos antes" },
                relleno = PaddingValues(0.dp),
            ) { Text("−", style = MaterialTheme.typography.headlineMedium) }
            Text(
                Franja.hora(minuto),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).semantics { contentDescription = "$titulo las ${Franja.hora(minuto)}" },
            )
            BotonOpcion(
                elegido = false, onClick = { cambiar((minuto + PASO_MINUTOS) % dia) },
                modifier = Modifier.size(64.dp).semantics { contentDescription = "$titulo: 15 minutos después" },
                relleno = PaddingValues(0.dp),
            ) { Text("+", style = MaterialTheme.typography.headlineMedium) }
        }
    }
}
