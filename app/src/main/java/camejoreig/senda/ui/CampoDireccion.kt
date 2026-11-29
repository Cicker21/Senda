package camejoreig.senda.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import camejoreig.senda.datos.Callejero
import camejoreig.senda.datos.Callejero.Sugerencia
import camejoreig.senda.datos.Direccion
import camejoreig.senda.datos.Icono
import kotlinx.coroutines.delay

/**
 * Cuadro de texto que SOLO admite sitios reales: direcciones (calle + número) o
 * estaciones de Metro y Metro Ligero.
 *
 * Mientras se escribe salen sugerencias del callejero que va dentro de la app:
 *   - Estaciones: al tocar una, queda elegida.
 *   - Calles: al tocar una, se completa el nombre y se pide el número del portal.
 *   - Direcciones completas: al tocar una, queda elegida.
 * Lo escrito a mano nunca se guarda tal cual, así que no se puede guardar un sitio que no existe.
 */
@Composable
fun CampoDireccion(
    callejero: Callejero,
    etiqueta: String,
    elegir: (Direccion) -> Unit,
    modifier: Modifier = Modifier,
) {
    var texto by remember { mutableStateOf(TextFieldValue("")) }
    var sugerencias by remember { mutableStateOf<List<Sugerencia>>(emptyList()) }
    var buscado by remember { mutableStateOf("") } // texto para el que ya hay resultado

    // Se busca un momento después de dejar de escribir, para no buscar en cada letra
    LaunchedEffect(texto.text) {
        delay(200)
        sugerencias = callejero.buscar(texto.text)
        buscado = texto.text
    }

    val escrito = texto.text.trim()
    val tieneNumero = Regex("""\d+\s*$""").containsMatchIn(escrito)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = texto,
            onValueChange = { texto = it },
            label = { Text(etiqueta) },
            placeholder = { Text("Ej.: Calle de la Princesa, 3 o Metro Sol") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Search),
            modifier = Modifier.fillMaxWidth(),
        )

        // Ayuda según lo que falta, con frases cortas
        val hayCalles = sugerencias.any { it is Sugerencia.Calle }
        val ayuda = when {
            escrito.length < 2 -> "Escribe una calle o una estación de Metro."
            buscado != texto.text -> null // todavía buscando
            sugerencias.isEmpty() && tieneNumero -> "No encuentro ese número en esa calle. Revisa el número."
            sugerencias.isEmpty() -> "No lo encuentro. Prueba a escribirlo de otra forma."
            hayCalles -> "Toca tu estación o tu calle. Si es una calle, después escribe el número."
            else -> "Toca el sitio correcto."
        }
        if (ayuda != null) Text(ayuda, color = MaterialTheme.colorScheme.onSurfaceVariant)

        sugerencias.forEach { s ->
            when (s) {
                is Sugerencia.Estacion -> BotonOpcion(
                    elegido = false,
                    onClick = { elegir(s.direccion) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icono.TREN.vector(), contentDescription = null, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.size(12.dp))
                    Linea(s.direccion.titulo, "${s.direccion.textoLineas} · ${s.direccion.municipio}")
                }
                is Sugerencia.Calle -> BotonOpcion(
                    elegido = false,
                    onClick = {
                        val nuevo = "${s.nombre}, "
                        texto = TextFieldValue(nuevo, selection = TextRange(nuevo.length))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Linea(s.nombre, "${s.municipio} · números del ${s.desde} al ${s.hasta}")
                }
                is Sugerencia.Portal -> BotonOpcion(
                    elegido = false,
                    onClick = { elegir(s.direccion) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Linea(s.direccion.corta, "${s.direccion.municipio} · ${s.direccion.cp}")
                }
            }
        }
    }
}

/** Texto principal y, debajo, el detalle en gris. */
@Composable
private fun Linea(principal: String, detalle: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(principal, style = MaterialTheme.typography.titleMedium)
        Text(detalle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Sitio ya elegido, con botón para cambiarlo. */
@Composable
fun DireccionElegida(titulo: String, direccion: Direccion, cambiar: (() -> Unit)?) {
    Tarjeta {
        Text(titulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(direccion.corta, style = MaterialTheme.typography.titleLarge)
        Text(
            if (direccion.esEstacion) "${direccion.textoLineas} · ${direccion.municipio}" else direccion.municipio,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (cambiar != null) BotonBorde("Cambiar", cambiar, Modifier.fillMaxWidth())
    }
}
