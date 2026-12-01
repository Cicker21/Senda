package camejoreig.senda.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import camejoreig.senda.Voz
import camejoreig.senda.datos.posicionDe
import camejoreig.senda.ui.theme.LocalExtra
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Box
import camejoreig.senda.datos.Ajustes
import camejoreig.senda.datos.Repositorio
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import camejoreig.senda.datos.diaYMinutoActual
import camejoreig.senda.datos.ordenarParaAhora
import kotlinx.coroutines.delay

/**
 * InicioScreen: menú principal.
 * - Arriba, fijo (no se mueve al bajar): «Ayuda» (un toque, para la persona) y «Apoyo»
 *   (mantener pulsado, para la persona de apoyo), y el título «¿A dónde vas?».
 * - Debajo, lo único que se desplaza: el viaje a medias (si lo hay) y las rutas guardadas.
 * - Si todavía no hay rutas: «Crear mi primera ruta», grande.
 */
@Composable
fun InicioScreen(
    repo: Repositorio,
    voz: Voz,
    empezar: (rutaId: String) -> Unit,
    continuar: () -> Unit,
    abrirCreador: () -> Unit,
    abrirApoyo: () -> Unit,
    abrirAyuda: () -> Unit,
) {
    val ajustes = repo.ajustes ?: Ajustes()
    // Cada toque corto en «Apoyo» suma 1: así el aviso se vuelve a enseñar aunque ya estuviera visible
    var toquesApoyo by remember { mutableIntStateOf(0) }
    var verAviso by remember { mutableIntStateOf(0) } // 0 = oculto

    // Día y hora del móvil, para subir arriba las rutas que tocan ahora. Se mira cada 30 segundos
    // mientras Inicio está abierto (y de nuevo cada vez que se vuelve a Inicio).
    var ahora by remember { mutableStateOf(diaYMinutoActual()) }
    LaunchedEffect(Unit) {
        while (true) { delay(30_000); ahora = diaYMinutoActual() }
    }
    // Fondo de las rutas que tocan ahora: un poco más oscuro que el fondo y que el resto de rutas
    val fondo = MaterialTheme.colorScheme.background
    val fondoAhora = lerp(fondo, Color.Black, if (fondo.luminance() < 0.5f) 0.45f else 0.08f)

    LaunchedEffect(toquesApoyo) {
        if (toquesApoyo == 0) return@LaunchedEffect
        verAviso = toquesApoyo
        if (ajustes.leerEnVozAlta) voz.decir(avisoMantener(ajustes.aperturaApoyo.segundos))
        delay(4000)
        verAviso = 0
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // ----- Barra fija de arriba -----
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Mitad del ancho para cada botón: con letra grande ninguno deja sin sitio al otro
            BotonIcono("Ayuda", Icons.AutoMirrored.Filled.Help, abrirAyuda, Modifier.weight(1f))
            Spacer(Modifier.size(12.dp))
            // El tiempo que hay que mantenerlo se elige en Ajustes (0 = un toque normal)
            BotonMantener(
                "Apoyo", Icons.Filled.Lock,
                alCompletar = abrirApoyo, alTocar = { toquesApoyo++ },
                modifier = Modifier.weight(1f),
                segundos = ajustes.aperturaApoyo.segundos,
            )
        }
        if (verAviso != 0) {
            Text(
                avisoMantener(ajustes.aperturaApoyo.segundos),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primary).padding(12.dp),
            )
        }
        Text(
            "¿A dónde vas?",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        // ----- Lo que se desplaza -----
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Viaje a medias: se ofrece seguir donde se quedó
            val v = repo.viaje
            val enCurso = v?.let { repo.ruta(it.rutaId) }
            if (v != null && enCurso != null) {
                // Número del paso tal como se ve en el viaje (con el ajuste de paradas elegido)
                val visibles = enCurso.pasosVisibles(ajustes.verParadas)
                item { BotonGrande("Seguir con «${enCurso.nombre}» (paso ${visibles.posicionDe(v.paso) + 1})", continuar) }
            }

            if (repo.rutas.isEmpty()) {
                // Sin rutas la app no sirve todavía: crear la primera va con un toque normal
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            "Todavía no tienes rutas. Prepara la primera con tu persona de apoyo.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        BotonGrande("Crear mi primera ruta", abrirCreador)
                    }
                }
            }

            items(ordenarParaAhora(repo.rutas, ahora.first, ahora.second), key = { it.first.id }) { (r, tocaAhora) ->
                OutlinedButton(
                    onClick = { empezar(r.id) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
                    shape = RoundedCornerShape(20.dp),
                    // La que toca ahora: fondo más oscuro y borde más grueso del color principal
                    border = if (tocaAhora) BorderStroke(4.dp, MaterialTheme.colorScheme.primary)
                    else BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                    colors = if (tocaAhora) ButtonDefaults.outlinedButtonColors(containerColor = fondoAhora)
                    else ButtonDefaults.outlinedButtonColors(),
                    // Menos margen que un botón normal: con letra grande el nombre necesita el ancho
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        // Dibujo elegido para la ruta (casa, trabajo, médico...)
                        Box(
                            Modifier.clip(RoundedCornerShape(20.dp)).background(LocalExtra.current.fondoIcono),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                r.iconoVisible.vector(), contentDescription = r.iconoVisible.etiqueta,
                                tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(12.dp).size(40.dp),
                            )
                        }
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            if (tocaAhora) {
                                Text("Para ahora", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            // Con letra muy grande, si una palabra no cabe se parte con guion («Encarna-ción»)
                            Text(r.nombre, style = MaterialTheme.typography.titleLarge.copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph), color = MaterialTheme.colorScheme.onSurface)
                            Text(r.resumen(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
