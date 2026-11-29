package camejoreig.senda.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import camejoreig.senda.datos.IconoRuta

/**
 * Después de guardar una ruta: cambiarle el nombre y elegir un dibujo para reconocerla en el inicio.
 * El nombre viene ya puesto ("Claudio Coello - Sol"); se puede dejar así.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalizarRuta(
    nombre: String,
    cambiarNombre: (String) -> Unit,
    icono: IconoRuta,
    elegirIcono: (IconoRuta) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("¿Cómo quieres llamarla?", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            nombre, cambiarNombre,
            label = { Text("Nombre de la ruta") },
            placeholder = { Text("Ej.: Al trabajo") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )

        Text("Elige un dibujo para reconocerla", style = MaterialTheme.typography.headlineSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            IconoRuta.entries.forEach { ic ->
                BotonOpcion(
                    elegido = icono == ic,
                    onClick = { elegirIcono(ic) },
                    modifier = Modifier.width(96.dp),
                    relleno = PaddingValues(6.dp),
                ) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(ic.vector(), contentDescription = null, modifier = Modifier.size(36.dp))
                        Text(ic.etiqueta, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}
