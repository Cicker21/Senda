package camejoreig.senda.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * Colores de Senda. Hay cuatro juegos: claro, oscuro y sus versiones de alto contraste.
 * Se usan siempre los mismos colores (no los "dinámicos" del fondo de pantalla de Android 12+)
 * para que la app se vea igual en todos los móviles y el usuario la reconozca.
 */

/**
 * Colores con significado propio:
 *   verde = avanzar (y "sigue en el tren"), naranja = pedir ayuda (no rojo, para no asustar),
 *   amarillo = prepárate (la próxima te bajas), rojo = bájate aquí (como un semáforo).
 */
data class ColoresExtra(
    val ok: Color,
    val okTexto: Color,
    val ayuda: Color,
    val ayudaTexto: Color,
    val fondoIcono: Color,
    val preparar: Color,
    val prepararTexto: Color,
    val bajar: Color,
    val bajarTexto: Color,
)

val Claro = lightColorScheme(
    primary = Color(0xFF1F4FBF), onPrimary = Color.White,
    background = Color(0xFFF5F7FA), onBackground = Color(0xFF14213A),
    surface = Color.White, onSurface = Color(0xFF14213A),
    onSurfaceVariant = Color(0xFF4A5873), outline = Color(0xFFD5DCE8),
)
val Oscuro = darkColorScheme(
    primary = Color(0xFF7AA2FF), onPrimary = Color(0xFF0B1430),
    background = Color(0xFF0F1522), onBackground = Color(0xFFEEF2F9),
    surface = Color(0xFF182133), onSurface = Color(0xFFEEF2F9),
    onSurfaceVariant = Color(0xFFB3BED2), outline = Color(0xFF2C3850),
)

// Alto contraste: blanco y negro puros con bordes marcados
val ClaroContraste = lightColorScheme(
    primary = Color(0xFF002B80), onPrimary = Color.White,
    background = Color.White, onBackground = Color.Black,
    surface = Color.White, onSurface = Color.Black,
    onSurfaceVariant = Color.Black, outline = Color.Black,
)
val OscuroContraste = darkColorScheme(
    primary = Color(0xFFFFE14D), onPrimary = Color.Black,
    background = Color.Black, onBackground = Color.White,
    surface = Color.Black, onSurface = Color.White,
    onSurfaceVariant = Color.White, outline = Color.White,
)

val ExtraClaro = ColoresExtra(
    Color(0xFF157A46), Color.White, Color(0xFFC45A00), Color.White, Color(0xFFE6EDF9),
    preparar = Color(0xFFF2C200), prepararTexto = Color.Black, bajar = Color(0xFFC62828), bajarTexto = Color.White,
)
val ExtraOscuro = ColoresExtra(
    Color(0xFF2FA96A), Color(0xFF04140B), Color(0xFFFF9640), Color(0xFF1D0D00), Color(0xFF22304A),
    preparar = Color(0xFFFFD54F), prepararTexto = Color.Black, bajar = Color(0xFFFF6B6B), bajarTexto = Color(0xFF2A0000),
)
val ExtraClaroContraste = ColoresExtra(
    Color(0xFF00602F), Color.White, Color(0xFF9E3D00), Color.White, Color.White,
    preparar = Color(0xFFFFD000), prepararTexto = Color.Black, bajar = Color(0xFF9B0000), bajarTexto = Color.White,
)
val ExtraOscuroContraste = ColoresExtra(
    Color(0xFF3DDC84), Color.Black, Color(0xFFFFA040), Color.Black, Color.Black,
    preparar = Color(0xFFFFE14D), prepararTexto = Color.Black, bajar = Color(0xFFFF5A5A), bajarTexto = Color.Black,
)
