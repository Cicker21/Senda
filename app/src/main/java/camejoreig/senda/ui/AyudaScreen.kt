package camejoreig.senda.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import camejoreig.senda.Voz
import camejoreig.senda.datos.Ajustes
import camejoreig.senda.datos.Direccion
import camejoreig.senda.datos.Icono
import camejoreig.senda.datos.Franja
import camejoreig.senda.datos.Indicacion
import camejoreig.senda.datos.IconoRuta
import camejoreig.senda.datos.Itinerario
import camejoreig.senda.datos.Linea
import camejoreig.senda.datos.Paso
import camejoreig.senda.datos.Repositorio
import camejoreig.senda.datos.Ruta
import camejoreig.senda.datos.TamanoLetra
import camejoreig.senda.datos.TemaColor
import camejoreig.senda.datos.VisionColor
import camejoreig.senda.datos.TipoPaso
import camejoreig.senda.datos.iconoPorDefecto
import camejoreig.senda.datos.nombrePorDefecto
import camejoreig.senda.ui.theme.LocalExtra
import camejoreig.senda.ui.theme.SendaTheme
import camejoreig.senda.ui.theme.esquema
import camejoreig.senda.ui.theme.fondoIcono
import java.util.UUID

/*
 * AyudaScreen: tutoriales INTERACTIVOS para aprender a usar Senda.
 *
 * Primero se ve un menú con las prácticas. Al abrir una, la persona hace las cosas de verdad,
 * paso a paso:
 *   - Arriba siempre hay una INSTRUCCIÓN corta (se puede escuchar).
 *   - Debajo aparece solo lo necesario para ese paso, y el botón que hay que tocar
 *     parpadea con un borde (resaltado).
 *   - No se avanza hasta que la persona hace lo que se le pide.
 *
 * Prácticas:
 *   1. Hacer un viaje   -> viaje de prueba en la línea 1 (dirección, paradas y avisos), incluido "Me he perdido"
 *                          y una indicación propia de la persona de apoyo al salir.
 *   2. Crear una ruta   -> abre «Apoyo», elige origen y destino (calle o estación), ve el itinerario,
 *                          ponle nombre y dibujo, añade indicaciones propias y las horas en que se suele
 *                          hacer (las dos opcionales) y decide si guardarla.
 *   3. Letra y colores  -> abre «Apoyo» y prueba tamaño de letra, colores, contraste y daltonismo;
 *                          al final decide si guardarlos.
 */

// ---------------------------------------------------------------
// Menú de prácticas
// ---------------------------------------------------------------

private enum class Practica(val titulo: String, val detalle: String, val dibujo: ImageVector) {
    VIAJE("Hacer un viaje", "Practica un viaje de prueba", Icono.TREN.vector()),
    CREAR("Crear una ruta", "Mejor con tu persona de apoyo", Icons.Filled.Add),
    AJUSTES("Letra y colores", "Elige cómo ves mejor la app", Icons.Filled.FormatSize),
}

@Composable
fun AyudaScreen(repo: Repositorio, voz: Voz, volver: () -> Unit) {
    var abierta by remember { mutableStateOf<Practica?>(null) }
    val actual = abierta

    if (actual == null) {
        MenuPracticas(abrir = { abierta = it }, volver = volver)
        return
    }
    // El botón "atrás" del móvil vuelve al menú de prácticas, no a la pantalla de inicio
    BackHandler { abierta = null }
    val cerrar = { abierta = null }
    when (actual) {
        Practica.VIAJE -> PracticaViaje(repo, voz, cerrar)
        Practica.CREAR -> PracticaCrearRuta(repo, voz, cerrar)
        Practica.AJUSTES -> PracticaAjustes(repo, voz, cerrar)
    }
}

@Composable
private fun MenuPracticas(abrir: (Practica) -> Unit, volver: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Ayuda", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            BotonIcono("Inicio", Icons.Filled.Home, volver)
        }
        Text("¿Qué quieres practicar?", style = MaterialTheme.typography.titleLarge)
        Practica.entries.forEach { p ->
            OutlinedButton(
                onClick = { abrir(p) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Dibujo(p.dibujo, 40.dp)
                    Spacer(Modifier.size(16.dp))
                    Column {
                        Text(p.titulo, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text(p.detalle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------
// Piezas comunes de las prácticas
// ---------------------------------------------------------------

/**
 * Marco de cada práctica: botón para salir, la instrucción arriba y el contenido debajo.
 * Si el usuario eligió lectura automática, la instrucción se lee cada vez que cambia.
 */
@Composable
private fun MarcoPractica(
    titulo: String,
    instruccion: String,
    voz: Voz,
    ajustes: Ajustes,
    salir: () -> Unit,
    // Botones fijos abajo (como en el viaje de verdad), para que no queden escondidos al desplazar
    abajo: (@Composable () -> Unit)? = null,
    contenido: @Composable () -> Unit,
) {
    LaunchedEffect(instruccion, voz.lista) {
        if (ajustes.leerEnVozAlta) voz.decir(instruccion)
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(titulo, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            BotonBorde("Salir", salir)
        }
        // Instrucción: siempre en el mismo sitio y con el mismo color, para que se reconozca
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.primary).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                instruccion, style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.weight(1f),
            )
            if (voz.lista) {
                IconButton(onClick = { voz.decir(instruccion) }) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Escuchar", tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) { contenido() }
        if (abajo != null) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { abajo() }
        }
    }
}

/** Borde que parpadea alrededor del botón que hay que tocar. */
@Composable
private fun Modifier.resaltado(): Modifier {
    val anim = rememberInfiniteTransition(label = "resaltado")
    val alfa by anim.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "alfa",
    )
    return this
        .border(4.dp, MaterialTheme.colorScheme.primary.copy(alpha = alfa), RoundedCornerShape(20.dp))
        .padding(6.dp)
}

/** Pictograma dentro de un recuadro de color suave. */
@Composable
private fun Dibujo(icono: ImageVector, tamano: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier.clip(RoundedCornerShape(16.dp)).background(LocalExtra.current.fondoIcono),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(12.dp).size(tamano))
    }
}

/** Pantalla final de una práctica. */
@Composable
private fun Felicitacion(texto: String) {
    Spacer(Modifier.size(24.dp))
    Text("¡Muy bien!", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Text(texto, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
}

// ---------------------------------------------------------------
// Práctica 1: hacer un viaje de prueba
// ---------------------------------------------------------------

/** Ruta de prueba genérica (no es una ruta real de Metro). */
// Viaje de prueba en la línea 1 (con su color oficial), para ver todos los tipos de paso
private val LINEA_PRUEBA = Linea("1", 0xFF2DBEF0, 0xFFFFFFFF)
private val PASOS_PRUEBA = listOf(
    Paso("Ve andando hasta la estación de Sol: unos 4 minutos.", Icono.CAMINAR),
    Paso("Entra en la estación de Sol y pasa el torno con tu tarjeta.", Icono.TORNO, estacion = "Sol"),
    Paso("Ve al andén de la línea 1, dirección Pinar de Chamartín.", Icono.ANDEN, tipo = TipoPaso.ANDEN, direccion = "Pinar de Chamartín", linea = LINEA_PRUEBA, estacion = "Sol"),
    Paso("Sube al tren de la línea 1, dirección Pinar de Chamartín. Vas hasta Bilbao.", Icono.TREN, tipo = TipoPaso.SUBIR, direccion = "Pinar de Chamartín", linea = LINEA_PRUEBA, estacion = "Sol"),
    Paso("Siguiente: Gran Vía. Sigue en el tren hasta Bilbao.", Icono.TREN, tipo = TipoPaso.PARADA, direccion = "Pinar de Chamartín", linea = LINEA_PRUEBA, estacion = "Gran Vía"),
    Paso("Siguiente: Tribunal. Atento, después viene Bilbao: ahí te bajas.", Icono.TREN, tipo = TipoPaso.ATENTO, direccion = "Pinar de Chamartín", linea = LINEA_PRUEBA, estacion = "Tribunal"),
    Paso("Siguiente: Bilbao. Prepárate, ahí te bajas.", Icono.TREN, tipo = TipoPaso.PROXIMA_BAJADA, direccion = "Pinar de Chamartín", linea = LINEA_PRUEBA, estacion = "Bilbao"),
    Paso("Bájate en Bilbao.", Icono.SALIDA, tipo = TipoPaso.BAJAR, direccion = "Pinar de Chamartín", linea = LINEA_PRUEBA, estacion = "Bilbao"),
    Paso("Sal de la estación de Bilbao.", Icono.SALIDA, estacion = "Bilbao"),
    // Indicación propia, como las que añade la persona de apoyo donde no hay carteles
    Paso("Sal por la salida de la calle Fuencarral.", Icono.CAMINAR, propia = true),
)

@Composable
private fun PracticaViaje(repo: Repositorio, voz: Voz, salir: () -> Unit) {
    val ajustes = repo.ajustes ?: Ajustes()
    val extra = LocalExtra.current
    var empezado by remember { mutableStateOf(false) }
    var i by remember { mutableIntStateOf(0) }           // paso del viaje de prueba
    var perdido by remember { mutableStateOf(false) }    // se está viendo "Me he perdido"
    var practicoPerdido by remember { mutableStateOf(false) }
    var terminado by remember { mutableStateOf(false) }
    val ultimo = i == PASOS_PRUEBA.lastIndex
    // En el paso 2 se practica "Me he perdido" antes de seguir
    val tocaPerdido = i == 1 && !practicoPerdido

    val instruccion = when {
        terminado -> "Has terminado la práctica."
        !empezado -> "Vamos a practicar un viaje. Es de prueba: no tienes que moverte. Toca «Empezar»."
        perdido -> "Aquí eliges qué hacer. Ahora toca «Ya estoy bien, seguir»."
        tocaPerdido -> "Imagina que te has perdido. Toca el botón naranja «Me he perdido»."
        // Las indicaciones propias van antes que «último»: aquí la última es una de ellas
        PASOS_PRUEBA[i].propia -> "Esta frase la ha puesto tu persona de apoyo, para un sitio sin carteles. Hazle caso y toca «He llegado»."
        ultimo -> "Es el último paso. Toca «He llegado»."
        i == 0 -> "Mira el dibujo y lee la frase. Cuando lo hayas hecho, toca «Hecho»."
        // En el Metro, el color del cartel dice qué hacer
        PASOS_PRUEBA[i].tipo == TipoPaso.ANDEN -> "El borde tiene el color de tu línea. En el Metro, busca ese color y el cartel con la dirección: Pinar de Chamartín."
        PASOS_PRUEBA[i].tipo == TipoPaso.SUBIR -> "Sube al tren de esa línea. Cuando estés dentro, toca el botón."
        PASOS_PRUEBA[i].tipo == TipoPaso.PARADA -> "Aquí ves la siguiente parada. Sigue en el tren y toca el botón cuando el tren llegue a ella."
        PASOS_PRUEBA[i].tipo == TipoPaso.ATENTO -> "El amarillo es un aviso: atento, tu parada es la de después."
        PASOS_PRUEBA[i].tipo == TipoPaso.PROXIMA_BAJADA -> "El rojo es un aviso: prepárate, la siguiente es tu parada."
        PASOS_PRUEBA[i].tipo == TipoPaso.BAJAR -> "Bájate del tren. Cuando estés fuera, toca el botón."
        else -> "Muy bien. Ahora toca «Hecho» para seguir."
    }

    val enUnPaso = empezado && !perdido && !terminado
    val botonesViaje: @Composable () -> Unit = {
        val paso = PASOS_PRUEBA[i]
        // Solo funciona el botón que toca en cada momento (el resaltado)
        BotonGrande(
            texto = textoHecho(paso, ultimo),
            onClick = {
                if (!tocaPerdido) {
                    if (ultimo) terminado = true else i++
                }
            },
            modifier = if (tocaPerdido) Modifier else Modifier.resaltado(),
            fondo = extra.ok, letra = extra.okTexto,
        )
        BotonGrande(
            "Me he perdido",
            { if (tocaPerdido) perdido = true },
            if (tocaPerdido) Modifier.resaltado() else Modifier,
            fondo = extra.ayuda, letra = extra.ayudaTexto,
        )
    }

    MarcoPractica("Hacer un viaje", instruccion, voz, ajustes, salir, abajo = if (enUnPaso) botonesViaje else null) {
        when {
            terminado -> {
                Felicitacion("Ya sabes hacer un viaje con Senda.")
                BotonGrande("Terminar", salir, fondo = extra.ok, letra = extra.okTexto)
            }
            !empezado -> {
                Dibujo(Icono.TREN.vector(), 120.dp)
                BotonGrande("Empezar", { empezado = true }, Modifier.resaltado())
            }
            perdido -> {
                // Versión simplificada de la pantalla "Me he perdido"
                Text("No pasa nada. Para un momento y respira.", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Text(
                    "Desde aquí puedes volver al paso anterior, pedir ayuda al personal del Metro o llamar a tu contacto.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BotonGrande(
                    "Ya estoy bien, seguir",
                    { perdido = false; practicoPerdido = true },
                    Modifier.resaltado(), fondo = extra.ok, letra = extra.okTexto,
                )
            }
            else -> {
                // Versión simplificada de la pantalla de viaje
                val paso = PASOS_PRUEBA[i]
                Text("Paso ${i + 1} de ${PASOS_PRUEBA.size}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                CartelPaso(paso)
                VisualPaso(paso, tamano = 100.dp, modifier = Modifier.fillMaxWidth())
                Text(paso.texto, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                // Los botones van fijos abajo (botonesViaje)
            }
        }
    }
}

// ---------------------------------------------------------------
// Práctica 2: crear una ruta corta
// ---------------------------------------------------------------

@Composable
private fun PracticaCrearRuta(repo: Repositorio, voz: Voz, salir: () -> Unit) {
    val ajustes = repo.ajustes ?: Ajustes()
    val extra = LocalExtra.current
    // Fases: 0 nueva ruta, 1 origen, 2 destino, 3 itinerario y guardar, 4 nombre y dibujo,
    //        5 indicaciones propias y horas (opcionales), 6 fin
    var fase by remember { mutableIntStateOf(0) }
    var origen by remember { mutableStateOf<Direccion?>(null) }
    var destino by remember { mutableStateOf<Direccion?>(null) }
    var itinerario by remember { mutableStateOf<Itinerario?>(null) }
    var nombre by remember { mutableStateOf("") }
    var icono by remember { mutableStateOf(IconoRuta.LUGAR) }
    var indicaciones by remember { mutableStateOf(emptyList<Indicacion>()) }
    var franjas by remember { mutableStateOf(emptyList<Franja>()) }
    // Antes de crear: 0 abrir «Apoyo» manteniendo pulsado, 1 tocar «Crear o cambiar rutas», 2 hecho
    var entrada by remember { mutableIntStateOf(0) }
    var aviso by remember { mutableStateOf("") }

    val instruccion = if (entrada == 0) "Vamos a crear una ruta. Primero ${comoAbrirApoyo(ajustes)}"
    else if (entrada == 1) "Muy bien. Ahora toca «Crear o cambiar rutas»."
    else when (fase) {
        0 -> "Toca «+ Nueva ruta»."
        1 -> "Escribe desde dónde sales: una calle o una estación de Metro. Si es una calle, toca tu calle y escribe el número."
        2 -> "Ahora escribe a dónde vas: una calle o una estación de Metro."
        3 -> "Este es tu camino: qué estación, qué línea y dónde bajarte. Míralo y toca «Guardar ruta»."
        4 -> "Puedes cambiar el nombre de la ruta y elegir un dibujo para reconocerla. Después toca «Siguiente»."
        5 -> "¿Hay algún sitio sin carteles? Por ejemplo, la salida buena. Añade una frase, una foto o las dos. Si no hace falta, toca «Listo»."
        else -> "Has terminado la práctica."
    }

    MarcoPractica("Crear una ruta", instruccion, voz, ajustes, salir) {
        if (entrada < 2) {
            EntradaApoyo(entrada, ajustes.aperturaApoyo.segundos, "Crear o cambiar rutas", Icons.Filled.Edit, avanzar = { entrada++ })
            return@MarcoPractica
        }
        val o = origen
        val d = destino
        when {
            fase == 0 -> BotonGrande("+ Nueva ruta", { fase = 1 }, Modifier.resaltado())
            fase == 1 || o == null -> CampoDireccion(
                repo.callejero, "Calle o estación de salida",
                elegir = { origen = it; fase = 2 },
                modifier = Modifier.resaltado(),
            )
            fase == 2 || d == null -> {
                DireccionElegida("Sales de", o, cambiar = null)
                CampoDireccion(
                    repo.callejero, "Calle o estación de llegada",
                    elegir = {
                        if (it == origen) {
                            aviso = "Esa es la salida. Elige otro sitio."
                        } else {
                            destino = it; aviso = ""; fase = 3
                        }
                    },
                    modifier = Modifier.resaltado(),
                )
                if (aviso.isNotEmpty()) Text(aviso, color = MaterialTheme.colorScheme.error)
            }
            fase == 3 -> when (val estado = rememberItinerario(repo.callejero, o, d)) {
                EstadoItinerario.Calculando -> Text("Buscando el mejor camino…")
                EstadoItinerario.SinCamino, EstadoItinerario.Error -> {
                    Text("No se puede llegar en Metro a ese sitio.", color = MaterialTheme.colorScheme.error)
                    BotonBorde("Elegir otra llegada", { fase = 2 }, Modifier.fillMaxWidth())
                }
                is EstadoItinerario.Listo -> {
                    VistaItinerario(estado.itinerario)
                    BotonGrande("Guardar ruta", {
                        itinerario = estado.itinerario
                        nombre = nombrePorDefecto(o, d)
                        icono = iconoPorDefecto(d)
                        fase = 4
                    }, Modifier.resaltado(), fondo = extra.ok, letra = extra.okTexto)
                }
            }
            fase == 4 -> {
                PersonalizarRuta(nombre, { nombre = it }, icono, { icono = it }, Modifier.resaltado())
                BotonGrande("Siguiente", {
                    nombre = nombre.trim().ifBlank { nombrePorDefecto(o, d) }
                    fase = 5
                }, fondo = extra.ok, letra = extra.okTexto)
            }
            fase == 5 -> {
                // Los mismos momentos que tendrá la ruta de verdad: antes de entrar, transbordos y al salir
                val momentos = Ruta("practica", nombre, pasos = itinerario?.pasos().orEmpty()).momentos()
                Column(Modifier.resaltado()) {
                    EditorIndicaciones(repo, momentos, indicaciones, cambiar = { indicaciones = it })
                }
                EditorHorario(franjas, cambiar = { franjas = it }, Modifier.resaltado())
                BotonGrande("Listo", { fase = 6 }, fondo = extra.ok, letra = extra.okTexto)
            }
            else -> {
                Felicitacion("Has creado la ruta «$nombre».")
                Text("¿Quieres quedártela en tus rutas?", style = MaterialTheme.typography.titleLarge)
                BotonGrande("Sí, guardarla", {
                    repo.guardarRuta(
                        Ruta(
                            id = "r" + UUID.randomUUID(), nombre = nombre, origen = o, destino = d,
                            icono = icono, pasos = itinerario?.pasos().orEmpty(), indicaciones = indicaciones,
                            franjas = franjas,
                        )
                    )
                    salir()
                }, fondo = extra.ok, letra = extra.okTexto)
                BotonBorde("No, era solo práctica", salir, Modifier.fillMaxWidth())
            }
        }
    }
}

// ---------------------------------------------------------------
// Práctica 3: letra y colores
// ---------------------------------------------------------------

@Composable
private fun PracticaAjustes(repo: Repositorio, voz: Voz, salir: () -> Unit) {
    val guardados = repo.ajustes ?: Ajustes()
    var borrador by remember { mutableStateOf(guardados) }
    // Fases: 0 letra, 1 colores, 2 contraste, 3 daltonismo, 4 guardar
    var fase by remember { mutableIntStateOf(0) }
    // Antes: 0 abrir «Apoyo» manteniendo pulsado, 1 tocar «Ajustes», 2 hecho
    var entrada by remember { mutableIntStateOf(0) }

    val instruccion = when {
        entrada == 0 -> "Los ajustes están en «Apoyo». ${comoAbrirApoyo(guardados)}"
        entrada == 1 -> "Muy bien. Ahora toca «Ajustes»."
        fase == 0 -> "Toca el tamaño de letra que lees mejor."
        fase == 1 -> "Mira cómo ha cambiado. Ahora toca los colores que más te gustan."
        fase == 2 -> "¿Lees bien? Si te cuesta, toca «Más contraste». Si no, toca «Normal»."
        fase == 3 -> "¿Ves bien los cuatro colores de los avisos? Si alguno se parece a otro, prueba un tipo de daltonismo. Después toca «Siguiente»."
        else -> "¿Te gusta así? Toca «Guardar» para quedártelo."
    }

    // La práctica se dibuja con el borrador, así se ve el cambio al momento
    SendaTheme(ajustes = borrador) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            MarcoPractica("Letra y colores", instruccion, voz, borrador, salir) {
                if (entrada < 2) {
                    EntradaApoyo(entrada, guardados.aperturaApoyo.segundos, "Ajustes", Icons.Filled.Settings, avanzar = { entrada++ })
                    return@MarcoPractica
                }
                when (fase) {
                    0 -> Column(Modifier.resaltado(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TamanoLetra.entries.forEach { t ->
                            BotonOpcion(
                                elegido = borrador.tamanoLetra == t,
                                onClick = { borrador = borrador.copy(tamanoLetra = t); fase = 1 },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(t.etiqueta, fontSize = (20 * t.escala).sp, modifier = Modifier.weight(1f))
                                Text("Aa", fontSize = (28 * t.escala).sp)
                            }
                        }
                    }
                    1 -> Column(Modifier.resaltado(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Los mismos temas que en Ajustes, cada uno con su muestra de color
                        TemaColor.entries.forEach { t ->
                            BotonOpcion(
                                elegido = borrador.tema == t,
                                onClick = { borrador = borrador.copy(tema = t); fase = 2 },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(
                                    Modifier.size(36.dp).clip(CircleShape).background(fondoIcono(t, oscuro = false)),
                                    contentAlignment = Alignment.Center,
                                ) { Box(Modifier.size(18.dp).clip(CircleShape).background(esquema(t, oscuro = false).primary)) }
                                Spacer(Modifier.size(12.dp))
                                Text(t.etiqueta, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    2 -> Column(Modifier.resaltado(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        BotonOpcion(
                            elegido = !borrador.altoContraste,
                            onClick = { borrador = borrador.copy(altoContraste = false); fase = 3 },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Normal", style = MaterialTheme.typography.labelLarge) }
                        BotonOpcion(
                            elegido = borrador.altoContraste,
                            onClick = { borrador = borrador.copy(altoContraste = true); fase = 3 },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Más contraste", style = MaterialTheme.typography.labelLarge) }
                    }
                    3 -> Column(Modifier.resaltado(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MuestraAvisos()
                        VisionColor.entries.forEach { v ->
                            BotonOpcion(
                                elegido = borrador.visionColor == v,
                                onClick = { borrador = borrador.copy(visionColor = v) },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(v.etiqueta, style = MaterialTheme.typography.labelLarge) }
                        }
                        BotonGrande("Siguiente", { fase = 4 }, fondo = LocalExtra.current.ok, letra = LocalExtra.current.okTexto)
                    }
                    else -> {
                        Text("Así se verá Senda.", style = MaterialTheme.typography.headlineSmall)
                        BotonGrande("Guardar", {
                            repo.guardarAjustes(borrador)
                            salir()
                        }, Modifier.resaltado(), fondo = LocalExtra.current.ok, letra = LocalExtra.current.okTexto)
                        BotonBorde("Probar otra vez", { fase = 0 }, Modifier.fillMaxWidth())
                        BotonBorde("Salir sin guardar", salir, Modifier.fillMaxWidth())
                        Text(
                            "La voz, la pantalla clara u oscura, las paradas, el confeti y tu contacto se cambian en «Apoyo» → «Ajustes».",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------
// Primeros pasos comunes: abrir «Apoyo» y elegir una opción
// ---------------------------------------------------------------

/**
 * Enseña a llegar a una opción de la persona de apoyo, igual que en el inicio:
 * [paso] 0 = abrir «Apoyo» igual que en el inicio: tocarlo o mantenerlo [segundos] segundos
 *           (con el mismo relleno que el botón de verdad), según lo elegido en Ajustes,
 * [paso] 1 = tocar la opción [opcion], dibujada como en la pantalla Apoyo.
 */
@Composable
private fun EntradaApoyo(paso: Int, segundos: Int, opcion: String, icono: ImageVector, avanzar: () -> Unit) {
    var aviso by remember { mutableStateOf(false) }
    if (paso == 0) {
        BotonMantener(
            "Apoyo", Icons.Filled.Lock,
            alCompletar = { aviso = false; avanzar() },
            alTocar = { aviso = true },
            modifier = Modifier.resaltado(),
            segundos = segundos,
        )
        if (aviso) {
            Text(
                "Así no se abre. Deja el dedo encima hasta que el botón se llene.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        OutlinedButton(
            onClick = avanzar,
            modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp).resaltado(),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Dibujo(icono, 32.dp)
                Spacer(Modifier.size(16.dp))
                Text(opcion, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

/** Instrucción para abrir «Apoyo», según cómo esté configurado en Ajustes. */
private fun comoAbrirApoyo(ajustes: Ajustes): String {
    val segundos = ajustes.aperturaApoyo.segundos
    return when (segundos) {
        0 -> "Toca «Apoyo»."
        1 -> "Abre «Apoyo»: mantén el dedo encima 1 segundo, hasta que se llene."
        else -> "Abre «Apoyo»: mantén el dedo encima $segundos segundos, hasta que se llene."
    }
}
