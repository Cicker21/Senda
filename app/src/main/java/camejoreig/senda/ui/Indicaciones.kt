package camejoreig.senda.ui

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import camejoreig.senda.datos.Icono
import camejoreig.senda.datos.Indicacion
import camejoreig.senda.datos.Momento
import camejoreig.senda.datos.Paso
import camejoreig.senda.datos.Repositorio
import kotlinx.coroutines.launch

/*
 * Indicaciones propias de una ruta.
 *
 * El itinerario del Metro lo calcula la app (subir, paradas, bajar): para eso ya están las pantallas
 * y la voz del propio tren. Donde no hay carteles es antes de entrar, en los pasillos de los
 * transbordos y al salir. Ahí la persona de apoyo puede añadir indicaciones propias:
 * una frase corta, una foto del sitio, o las dos. La foto no es obligatoria.
 */

/** Dibujos que se pueden elegir para una indicación sin foto. */
private val DIBUJOS = listOf(Icono.CAMINAR, Icono.ESCALERA, Icono.SALIDA, Icono.TRANSBORDO, Icono.TORNO, Icono.CASA, Icono.TRABAJO)

/**
 * Lista de momentos de la ruta con sus indicaciones, y un formulario para añadir más.
 * [momentos] = los momentos que tiene esta ruta, con el nombre de su estación.
 */
@Composable
fun EditorIndicaciones(
    repo: Repositorio,
    momentos: List<Pair<Momento, String>>,
    indicaciones: List<Indicacion>,
    cambiar: (List<Indicacion>) -> Unit,
) {
    // Momento en el que se está escribiendo una indicación nueva (null = ninguno)
    var anadiendo by remember { mutableStateOf<Momento?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Indicaciones propias (opcional)", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Subir y bajarse del tren ya lo guía la app. Aquí podéis añadir ayudas donde no hay carteles: " +
                "antes de entrar, en los transbordos y al salir. Una frase, una foto o las dos.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        momentos.forEach { (momento, estacion) ->
            Tarjeta {
                Text(momento.titulo(estacion), style = MaterialTheme.typography.titleLarge)
                indicaciones.filter { it.momento == momento }.forEach { ind ->
                    FilaIndicacion(ind, borrar = { cambiar(indicaciones - ind) })
                }
                if (anadiendo == momento) {
                    FormularioIndicacion(
                        repo = repo,
                        guardar = { texto, icono, foto ->
                            cambiar(indicaciones + Indicacion(momento, texto, icono, foto))
                            anadiendo = null
                        },
                        cancelar = { anadiendo = null },
                    )
                } else {
                    BotonBorde("+ Añadir indicación", { anadiendo = momento }, Modifier.fillMaxWidth())
                }
            }
        }

        // Indicaciones de un momento que ya no existe (p. ej., se cambió la ruta y ya no tiene ese transbordo)
        val sueltas = indicaciones.filter { ind -> momentos.none { it.first == ind.momento } }
        if (sueltas.isNotEmpty()) {
            Tarjeta {
                Text("De la ruta anterior", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Este momento ya no está en la ruta. Se enseñan al final del viaje: bórralas si ya no sirven.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                sueltas.forEach { ind -> FilaIndicacion(ind, borrar = { cambiar(indicaciones - ind) }) }
            }
        }
    }
}

/**
 * Una indicación ya añadida. Con foto: la foto arriba a todo el ancho y debajo la frase.
 * Sin foto: el dibujo pequeño a la izquierda y la frase al lado. El botón de borrar siempre abajo a la derecha.
 */
@Composable
private fun FilaIndicacion(ind: Indicacion, borrar: () -> Unit) {
    // La foto se lee del disco solo cuando cambia
    val foto = remember(ind.foto) {
        ind.foto?.let { runCatching { BitmapFactory.decodeFile(it)?.asImageBitmap() }.getOrNull() }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (foto != null) {
            Image(
                bitmap = foto,
                contentDescription = "Foto del sitio",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(20.dp)),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (foto == null) {
                VisualPaso(Paso(ind.texto, ind.icono, null), tamano = 32.dp)
                Spacer(Modifier.size(12.dp))
            }
            Text(ind.texto.ifBlank { "(solo foto)" }, modifier = Modifier.weight(1f))
            TextButton(onClick = borrar) { Text("Borrar", color = MaterialTheme.colorScheme.error) }
        }
    }
}

/** Formulario para una indicación nueva: frase y foto opcionales (al menos una de las dos), y un dibujo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormularioIndicacion(
    repo: Repositorio,
    guardar: (texto: String, icono: Icono, foto: String?) -> Unit,
    cancelar: () -> Unit,
) {
    var texto by remember { mutableStateOf("") }
    var icono by remember { mutableStateOf(Icono.CAMINAR) }
    var foto by remember { mutableStateOf<String?>(null) }
    val ambito = rememberCoroutineScope()
    // Elegir una foto de la galería; se guarda una copia reducida dentro de la app
    val elegirFoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) ambito.launch { repo.guardarFoto(uri)?.let { foto = it } }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            texto, { texto = it },
            label = { Text("Qué tiene que hacer (frase corta)") },
            placeholder = { Text("Ej.: Sal por la salida de la calle Mayor.") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            minLines = 2, modifier = Modifier.fillMaxWidth(),
        )

        val f = foto
        if (f != null) {
            VisualPaso(Paso("", icono, f), tamano = 100.dp, modifier = Modifier.fillMaxWidth())
            BotonBorde("Quitar foto", { foto = null }, Modifier.fillMaxWidth())
        } else {
            // Sin foto se enseña un dibujo: se puede elegir cuál
            Text("Dibujo", style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DIBUJOS.forEach { ic ->
                    BotonOpcion(
                        elegido = icono == ic, onClick = { icono = ic },
                        modifier = Modifier.size(64.dp), relleno = PaddingValues(0.dp),
                    ) { Icon(ic.vector(), contentDescription = ic.etiqueta, modifier = Modifier.size(32.dp)) }
                }
            }
        }
        BotonBorde(
            if (f == null) "Añadir foto del sitio (opcional)" else "Cambiar foto",
            { elegirFoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            Modifier.fillMaxWidth(),
        )

        // Vale con frase, con foto o con las dos; vacía no se puede guardar
        val valida = texto.isNotBlank() || f != null
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BotonGrande("Añadir", { guardar(texto.trim(), icono, f) }, Modifier.weight(1f), enabled = valida)
            BotonBorde("Cancelar", cancelar, Modifier.weight(1f))
        }
        if (!valida) {
            Text(
                "Escribe una frase o añade una foto.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
