package camejoreig.senda.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import camejoreig.senda.Voz
import camejoreig.senda.datos.Ajustes
import camejoreig.senda.datos.DuracionCelebracion
import camejoreig.senda.datos.IconoRuta
import camejoreig.senda.datos.Repositorio
import camejoreig.senda.datos.Ruta

/*
 * Navegación de la app (sigue el diagrama del README):
 *
 *   ¿Hay ajustes guardados?
 *     No -> GuiaScreen (primera vez) -> guarda ajustes -> InicioScreen
 *     Sí -> InicioScreen
 *   InicioScreen -> Viaje (Orquestador) | AyudaScreen | ApoyoScreen (mantener pulsado)
 *   ApoyoScreen  -> CreadorScreen | AjustesScreen
 *   Al salir de Creador, Ajustes o Ayuda se vuelve siempre al inicio.
 *
 * Para no añadir dependencias, la navegación es una simple variable de estado
 * ("pantalla"). Si la app crece mucho se puede pasar a Navigation Compose.
 */

/** Todas las pantallas a las que se puede ir. */
sealed interface Pantalla {
    data object Inicio : Pantalla
    data object Viaje : Pantalla
    data object Perdido : Pantalla
    data object Personal : Pantalla
    /** [icono] = el dibujo de la ruta que se acaba de terminar (null si no se sabe). */
    data class Llegada(val icono: IconoRuta?) : Pantalla
    data object Creador : Pantalla
    data class Editor(val ruta: Ruta, val esNueva: Boolean) : Pantalla
    data object CambiarAjustes : Pantalla
    data object Ayuda : Pantalla
    data object Apoyo : Pantalla
}

@Composable
fun SendaApp(repo: Repositorio, voz: Voz) {
    // Primera vez: no hay ajustes guardados -> guía de configuración
    val ajustes = repo.ajustes
    if (ajustes == null) {
        GuiaScreen(
            inicial = Ajustes(),
            voz = voz,
            guardar = { repo.guardarAjustes(it) }, // al guardarse, repo.ajustes deja de ser null y se ve el inicio
        )
        return
    }

    // Si había un viaje a medias, la app se abre directamente en ese paso
    var pantalla by remember { mutableStateOf<Pantalla>(if (repo.viaje != null) Pantalla.Viaje else Pantalla.Inicio) }

    // Si se está en una pantalla de viaje pero ya no hay viaje (p. ej. se borró la ruta), se enseña el inicio
    val enViaje = pantalla == Pantalla.Viaje || pantalla == Pantalla.Perdido || pantalla == Pantalla.Personal
    val hayViaje = repo.viaje?.let { repo.ruta(it.rutaId) } != null
    val actual = if (enViaje && !hayViaje) Pantalla.Inicio else pantalla

    // Botón "atrás" del sistema
    BackHandler(enabled = actual != Pantalla.Inicio) {
        pantalla = when (actual) {
            Pantalla.Perdido, Pantalla.Personal -> Pantalla.Viaje
            is Pantalla.Editor -> Pantalla.Creador
            else -> Pantalla.Inicio // el viaje queda guardado y se puede seguir desde el inicio
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.safeDrawingPadding().padding(16.dp)) {
            when (val p = actual) {
                Pantalla.Inicio -> InicioScreen(
                    repo = repo,
                    voz = voz,
                    empezar = { id -> repo.empezar(id); pantalla = Pantalla.Viaje },
                    continuar = { pantalla = Pantalla.Viaje },
                    abrirCreador = { pantalla = Pantalla.Creador },
                    abrirApoyo = { pantalla = Pantalla.Apoyo },
                    abrirAyuda = { pantalla = Pantalla.Ayuda },
                )
                Pantalla.Viaje -> ViajeScreen(
                    repo = repo, voz = voz,
                    perdido = { pantalla = Pantalla.Perdido },
                    llegada = {
                        // El dibujo se coge antes de terminar, que es cuando se olvida qué ruta era
                        val icono = repo.viaje?.let { repo.ruta(it.rutaId) }?.iconoVisible
                        repo.terminar(); pantalla = Pantalla.Llegada(icono)
                    },
                    salir = { repo.terminar(); pantalla = Pantalla.Inicio },
                )
                Pantalla.Perdido -> PerdidoScreen(
                    repo = repo,
                    volverAlPaso = { pantalla = Pantalla.Viaje },
                    personal = { pantalla = Pantalla.Personal },
                )
                Pantalla.Personal -> PersonalScreen(repo = repo, voz = voz, volver = { pantalla = Pantalla.Viaje })
                is Pantalla.Llegada -> LlegadaScreen(
                    icono = p.icono,
                    inicio = { pantalla = Pantalla.Inicio },
                    celebrar = repo.ajustes?.celebrar ?: true,
                    duracionMs = (repo.ajustes?.duracionCelebracion ?: DuracionCelebracion.CORTA).milisegundos,
                )
                Pantalla.Creador -> CreadorScreen(
                    repo = repo,
                    editar = { r, nueva -> pantalla = Pantalla.Editor(r, nueva) },
                    listo = { pantalla = Pantalla.Inicio },
                )
                is Pantalla.Editor -> EditorRutaScreen(
                    repo = repo, original = p.ruta, esNueva = p.esNueva,
                    cerrar = { pantalla = Pantalla.Creador },
                )
                Pantalla.Apoyo -> ApoyoScreen(
                    inicio = { pantalla = Pantalla.Inicio },
                    abrirCreador = { pantalla = Pantalla.Creador },
                    abrirAjustes = { pantalla = Pantalla.CambiarAjustes },
                )
                Pantalla.Ayuda -> AyudaScreen(repo = repo, voz = voz, volver = { pantalla = Pantalla.Inicio })
                Pantalla.CambiarAjustes -> AjustesScreen(repo, voz, volver = { pantalla = Pantalla.Inicio })
            }
        }
    }
}
