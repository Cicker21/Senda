package camejoreig.senda.ui

import androidx.compose.foundation.layout.Arrangement
import camejoreig.senda.datos.nombrePorDefecto
import camejoreig.senda.datos.iconoPorDefecto
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import camejoreig.senda.datos.Direccion
import camejoreig.senda.datos.Repositorio
import camejoreig.senda.datos.Ruta
import camejoreig.senda.ui.theme.LocalExtra
import java.util.UUID

/*
 * CreadorScreen: crear y cambiar rutas.
 * Una ruta son dos sitios reales (calle y número, o estación de Metro), elegidos del callejero: primero el origen y luego el destino.
 * Está pensado para hacerlo junto a la persona de apoyo.
 */

/** Lista de rutas guardadas, con botón para editar cada una o crear una nueva. */
@Composable
fun CreadorScreen(repo: Repositorio, editar: (ruta: Ruta, esNueva: Boolean) -> Unit, listo: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Mis rutas", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            BotonBorde("Listo", listo)
        }
        Text(
            "Preparad la ruta juntos: primero desde dónde salís y después a dónde vais. Puede ser una calle o una estación de Metro.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        repo.rutas.forEach { r ->
            Tarjeta {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(r.iconoVisible.vector(), contentDescription = r.iconoVisible.etiqueta, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.nombre, style = MaterialTheme.typography.titleLarge)
                        Text(r.resumen(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    BotonBorde("Cambiar", { editar(r, false) })
                }
            }
        }
        BotonGrande("+ Nueva ruta", {
            editar(Ruta(id = "r" + UUID.randomUUID(), nombre = ""), true)
        })
        // Atribución que pide la licencia CC BY 4.0 del callejero
        Text(
            "Calles: CartoCiudad © Instituto Geográfico Nacional (CC BY 4.0). Estaciones: Consorcio Regional de Transportes de Madrid (CRTM).",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** "Calle A, 1 → Calle B, 2" o, en rutas antiguas sin direcciones, cuántos pasos tiene. */
fun Ruta.resumen(): String {
    val o = origen
    val d = destino
    return if (o != null && d != null) "${o.corta} → ${d.corta}" else "${pasos.size} pasos"
}

/** Qué sitio se está escribiendo en el editor. */
private enum class Campo { ORIGEN, DESTINO }

/**
 * Editor de una ruta. Solo se piden dos cosas, una detrás de otra:
 *   1. desde dónde sales   2. a dónde vas
 * Con las dos, se pasa a otra ventana con el ITINERARIO completo (estaciones, líneas y
 * transbordos), y desde ahí se guarda. Después de guardarla se puede cambiar el nombre
 * (por defecto "Claudio Coello - Sol") y elegir un dibujo.
 * Los cambios se hacen sobre una copia y solo se guardan al pulsar "Guardar ruta".
 */
@Composable
fun EditorRutaScreen(repo: Repositorio, original: Ruta, esNueva: Boolean, cerrar: () -> Unit) {
    var origen by remember { mutableStateOf(original.origen) }
    var destino by remember { mutableStateOf(original.destino) }
    // Se empieza por lo primero que falte; si no falta nada, directamente en el itinerario
    var editando by remember {
        mutableStateOf(
            when {
                original.origen == null -> Campo.ORIGEN
                original.destino == null -> Campo.DESTINO
                else -> null
            }
        )
    }
    var aviso by remember { mutableStateOf("") }
    // Ruta ya guardada: se pasa a la ventana de nombre y dibujo
    var guardada by remember { mutableStateOf<Ruta?>(null) }
    val o = origen
    val d = destino

    guardada?.let { r ->
        PantallaPersonalizar(repo, r, cerrar)
        return
    }

    // Cada ventana empieza arriba del todo
    val scroll = remember(editando) { ScrollState(0) }
    Column(Modifier.fillMaxSize().verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    editando == null && o != null && d != null -> "Tu itinerario"
                    esNueva -> "Nueva ruta"
                    else -> "Cambiar ruta"
                },
                style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f),
            )
            BotonBorde("Cancelar", cerrar)
        }

        when {
            // ----- 1. Origen -----
            editando == Campo.ORIGEN || o == null -> {
                Text("1. ¿Desde dónde sales?", style = MaterialTheme.typography.headlineSmall)
                CampoDireccion(repo.callejero, "Calle o estación de salida", elegir = {
                    if (it == destino) {
                        aviso = "Esa es la llegada. Elige otro sitio de salida."
                    } else {
                        origen = it; aviso = ""
                        editando = if (destino == null) Campo.DESTINO else null
                    }
                })
                if (aviso.isNotEmpty()) Text(aviso, color = MaterialTheme.colorScheme.error)
                if (o != null && d != null) BotonBorde("Dejar como estaba", { editando = null; aviso = "" }, Modifier.fillMaxWidth())
            }

            // ----- 2. Destino -----
            editando == Campo.DESTINO || d == null -> {
                DireccionElegida("Sales de", o, cambiar = { editando = Campo.ORIGEN; aviso = "" })
                Text("2. ¿A dónde vas?", style = MaterialTheme.typography.headlineSmall)
                CampoDireccion(repo.callejero, "Calle o estación de llegada", elegir = {
                    if (it == origen) {
                        aviso = "Esa es la salida. Elige otro sitio de llegada."
                    } else {
                        destino = it; aviso = ""; editando = null
                    }
                })
                if (aviso.isNotEmpty()) Text(aviso, color = MaterialTheme.colorScheme.error)
                if (d != null) BotonBorde("Dejar como estaba", { editando = null; aviso = "" }, Modifier.fillMaxWidth())
            }

            // ----- 3. Itinerario completo -----
            else -> PantallaItinerario(repo, original, esNueva, o, d,
                cambiarOrigen = { editando = Campo.ORIGEN },
                cambiarDestino = { editando = Campo.DESTINO },
                guardado = { guardada = it },
                cerrar = cerrar,
            )
        }
    }
}

/** Ventana del itinerario: lo enseña completo y permite guardarlo, cambiar la salida o la llegada, o borrar. */
@Composable
private fun PantallaItinerario(
    repo: Repositorio, original: Ruta, esNueva: Boolean, origen: Direccion, destino: Direccion,
    cambiarOrigen: () -> Unit, cambiarDestino: () -> Unit, guardado: (Ruta) -> Unit, cerrar: () -> Unit,
) {
    var confirmarBorrado by remember { mutableStateOf(false) }
    when (val estado = rememberItinerario(repo.callejero, origen, destino)) {
        EstadoItinerario.Calculando -> Text("Buscando el mejor camino…", style = MaterialTheme.typography.bodyLarge)
        EstadoItinerario.SinCamino -> Text(
            "No se puede llegar solo en Metro entre estos dos sitios. Cambia la salida o la llegada.",
            color = MaterialTheme.colorScheme.error,
        )
        EstadoItinerario.Error -> Text(
            "No he podido calcular el itinerario. Prueba otra vez o cambia la salida o la llegada.",
            color = MaterialTheme.colorScheme.error,
        )
        is EstadoItinerario.Listo -> {
            VistaItinerario(estado.itinerario)
            BotonGrande("Guardar ruta", {
                // Nombre por defecto ("Claudio Coello - Sol"); si la ruta ya existía con los mismos sitios, se mantiene el suyo
                val mismosSitios = !esNueva && original.origen == origen && original.destino == destino && original.nombre.isNotBlank()
                val ruta = original.copy(
                    nombre = if (mismosSitios) original.nombre else nombrePorDefecto(origen, destino),
                    origen = origen, destino = destino, pasos = estado.itinerario.pasos(),
                    icono = original.icono ?: iconoPorDefecto(destino),
                )
                repo.guardarRuta(ruta)
                guardado(ruta)
            }, fondo = LocalExtra.current.ok, letra = LocalExtra.current.okTexto)
        }
    }
    BotonBorde("Cambiar la salida", cambiarOrigen, Modifier.fillMaxWidth())
    BotonBorde("Cambiar la llegada", cambiarDestino, Modifier.fillMaxWidth())

    if (!esNueva) {
        // Sin ventanas emergentes: se pide un segundo toque para borrar
        TextButton(onClick = {
            if (confirmarBorrado) {
                repo.borrarRuta(original.id); cerrar()
            } else {
                confirmarBorrado = true
            }
        }, modifier = Modifier.fillMaxWidth()) {
            Text(
                if (confirmarBorrado) "Toca otra vez para borrarla del todo" else "Borrar esta ruta",
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/**
 * Después de guardar: elegir otro nombre y un dibujo para la ruta, y añadir indicaciones propias.
 * La ruta ya está guardada; aquí se cambian el nombre, el dibujo y las indicaciones propias al tocar "Listo".
 */
@Composable
private fun PantallaPersonalizar(repo: Repositorio, ruta: Ruta, cerrar: () -> Unit) {
    var nombre by remember { mutableStateOf(ruta.nombre) }
    var icono by remember { mutableStateOf(ruta.iconoVisible) }
    var indicaciones by remember { mutableStateOf(ruta.indicaciones) }
    var franjas by remember { mutableStateOf(ruta.franjas) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("¡Ruta guardada!", style = MaterialTheme.typography.headlineMedium)
        Text(ruta.resumen(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        PersonalizarRuta(nombre, { nombre = it }, icono, { icono = it })
        // Indicaciones propias (frase y/o foto) antes de entrar, en los transbordos y al salir: ver Indicaciones.kt
        EditorIndicaciones(repo, ruta.momentos(), indicaciones, cambiar = { indicaciones = it })
        // Horas en las que la ruta sale la primera en Inicio: ver Horario.kt
        EditorHorario(franjas, cambiar = { franjas = it })
        BotonGrande("Listo", {
            val o = ruta.origen
            val d = ruta.destino
            val porDefecto = if (o != null && d != null) nombrePorDefecto(o, d) else ruta.nombre
            repo.guardarRuta(ruta.copy(nombre = nombre.trim().ifBlank { porDefecto }, icono = icono, indicaciones = indicaciones, franjas = franjas))
            cerrar()
        }, fondo = LocalExtra.current.ok, letra = LocalExtra.current.okTexto)
    }
}
