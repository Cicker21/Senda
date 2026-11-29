package camejoreig.senda.datos

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.Normalizer

/**
 * Callejero: busca calles y portales reales SIN conexión y SIN APIs.
 *
 * Los datos van dentro de la app (assets/callejero.db). Salen de CartoCiudad, del
 * Instituto Geográfico Nacional (IGN/CNIG), con licencia CC BY 4.0, y se generan con
 * tools/callejero/generar_callejero.py. Solo incluyen los municipios con Metro.
 *
 * Así solo se pueden guardar direcciones que existen: la persona elige una sugerencia,
 * no escribe la dirección libre.
 */
class Callejero(private val ctx: Context) {

    /** Lo que se ofrece mientras se escribe. */
    sealed interface Sugerencia {
        /** Calle sin número: al tocarla se completa el texto y se pide el número. */
        data class Calle(val nombre: String, val municipio: String, val desde: Int, val hasta: Int) : Sugerencia

        /** Dirección completa y real: se puede guardar. */
        data class Portal(val direccion: Direccion) : Sugerencia

        /** Estación de Metro o Metro Ligero: también se puede guardar. */
        data class Estacion(val direccion: Direccion) : Sugerencia
    }

    private var db: SQLiteDatabase? = null

    /**
     * Abre la base de datos. Android no puede abrirla directamente desde los assets, así que
     * se copia una vez a la carpeta privada de la app (y otra vez si la app trae una versión nueva).
     */
    @Synchronized
    private fun abrir(): SQLiteDatabase? {
        db?.let { return it }
        return runCatching {
            val archivo = File(ctx.noBackupFilesDir, NOMBRE)
            val tamanoAsset = ctx.assets.openFd(NOMBRE).use { it.length }
            // Se vuelve a copiar si la app se ha actualizado después de la copia (puede traer otro callejero)
            @Suppress("DEPRECATION")
            val actualizada = ctx.packageManager.getPackageInfo(ctx.packageName, 0).lastUpdateTime
            if (!archivo.exists() || archivo.length() != tamanoAsset || archivo.lastModified() < actualizada) {
                val tmp = File(archivo.path + ".tmp")
                ctx.assets.open(NOMBRE).use { entrada -> tmp.outputStream().use { entrada.copyTo(it) } }
                archivo.delete()
                tmp.renameTo(archivo)
            }
            SQLiteDatabase.openDatabase(archivo.path, null, SQLiteDatabase.OPEN_READONLY)
        }.getOrNull()?.also { db = it }
    }

    /**
     * Busca lo que se ha escrito, por ejemplo "princesa 3", "calle huesca, 42 alcobendas" o "metro sol".
     * - Primero, las estaciones de Metro y Metro Ligero que coincidan.
     * - Sin número: después, calles (con los números que tienen).
     * - Con número: después, solo direcciones que existen de verdad.
     */
    suspend fun buscar(texto: String, limite: Int = 8): List<Sugerencia> = withContext(Dispatchers.IO) {
        val palabras = normalizar(texto).split(' ').filter { it.isNotEmpty() }
        if (palabras.sumOf { it.length } < 2) return@withContext emptyList()
        val bd = abrir() ?: return@withContext emptyList()
        val estaciones = buscarEstaciones(bd, palabras, limite = 3)

        // El número es la última palabra que sea solo cifras (si hay más palabras además de ella)
        val posNumero = palabras.indexOfLast { p -> p.all { it.isDigit() } }
        val numero = if (posNumero >= 0 && palabras.size > 1) palabras[posNumero].toIntOrNull() else null
        val calle = if (numero != null) palabras.filterIndexed { k, _ -> k != posNumero } else palabras
        if (calle.sumOf { it.length } < 2) return@withContext estaciones
        estaciones + buscarCalles(bd, calle, numero, limite - estaciones.size)
    }

    /** Cada palabra tiene que aparecer al principio de alguna palabra del nombre o del municipio. */
    private fun condicion(palabras: List<String>, tabla: String) =
        palabras.joinToString(" AND ") { "(' ' || $tabla.busqueda) LIKE ?" }

    private fun patrones(palabras: List<String>) = palabras.map { "% ${it.replace("%", "").replace("_", "")}%" }

    /** Estaciones; en la búsqueda también están las palabras "metro" y "estacion". */
    private fun buscarEstaciones(bd: SQLiteDatabase, palabras: List<String>, limite: Int): List<Sugerencia> =
        bd.rawQuery(
            """SELECT e.nombre, e.lineas, e.municipio, e.cp, e.lat, e.lon FROM estacion e
               WHERE ${condicion(palabras, "e")}
               ORDER BY length(e.busqueda) LIMIT $limite""",
            patrones(palabras).toTypedArray(),
        ).use { c ->
            buildList {
                while (c.moveToNext()) add(
                    Sugerencia.Estacion(
                        Direccion(
                            nombre = c.getString(0), numero = 0, municipio = c.getString(2), cp = c.getString(3).orEmpty(),
                            lat = c.getInt(4) / 1e6, lon = c.getInt(5) / 1e6, lineas = c.getString(1).split(','),
                        )
                    )
                )
            }
        }

    private fun buscarCalles(bd: SQLiteDatabase, calle: List<String>, numero: Int?, limite: Int): List<Sugerencia> {
        if (limite <= 0) return emptyList()
        val condiciones = condicion(calle, "v")
        val args = patrones(calle)
        return if (numero == null) {
            bd.rawQuery(
                """SELECT v.nombre, v.municipio, MIN(p.numero), MAX(p.numero)
                   FROM via v JOIN portal p ON p.via = v.id
                   WHERE $condiciones
                   GROUP BY v.id ORDER BY length(v.busqueda) LIMIT $limite""",
                args.toTypedArray(),
            ).use { c ->
                buildList {
                    while (c.moveToNext()) add(Sugerencia.Calle(c.getString(0), c.getString(1), c.getInt(2), c.getInt(3)))
                }
            }
        } else {
            bd.rawQuery(
                """SELECT v.nombre, v.municipio, p.cp, p.lat, p.lon
                   FROM via v JOIN portal p ON p.via = v.id AND p.numero = ?
                   WHERE $condiciones
                   ORDER BY length(v.busqueda) LIMIT $limite""",
                (listOf(numero.toString()) + args).toTypedArray(),
            ).use { c ->
                buildList {
                    while (c.moveToNext()) add(
                        Sugerencia.Portal(
                            Direccion(
                                nombre = c.getString(0), numero = numero, municipio = c.getString(1),
                                cp = c.getString(2).orEmpty(), lat = c.getInt(3) / 1e6, lon = c.getInt(4) / 1e6,
                            )
                        )
                    )
                }
            }
        }
    }

    private var red: Red? = null

    /** Carga la red de Metro y Metro Ligero (estaciones y recorridos) la primera vez que se pide. */
    @Synchronized
    private fun red(): Red? {
        red?.let { return it }
        val bd = abrir() ?: return null
        return runCatching {
            val ids = mutableMapOf<Int, Int>() // id en la base de datos -> posición en la lista
            val estaciones = mutableListOf<Direccion>()
            bd.rawQuery("SELECT id, nombre, lineas, municipio, cp, lat, lon FROM estacion ORDER BY id", null).use { c ->
                while (c.moveToNext()) {
                    ids[c.getInt(0)] = estaciones.size
                    estaciones += Direccion(
                        nombre = c.getString(1), numero = 0, municipio = c.getString(3), cp = c.getString(4).orEmpty(),
                        lat = c.getInt(5) / 1e6, lon = c.getInt(6) / 1e6, lineas = c.getString(2).split(','),
                    )
                }
            }
            val paradas = mutableMapOf<Int, MutableList<Int>>()
            bd.rawQuery("SELECT recorrido, estacion FROM parada ORDER BY recorrido, orden", null).use { c ->
                while (c.moveToNext()) paradas.getOrPut(c.getInt(0)) { mutableListOf() } += ids.getValue(c.getInt(1))
            }
            val recorridos = mutableListOf<Red.Recorrido>()
            bd.rawQuery("SELECT id, linea, circular, color, color_texto FROM recorrido ORDER BY id", null).use { c ->
                while (c.moveToNext()) {
                    val linea = Linea(c.getString(1), color(c.getString(3)), color(c.getString(4)))
                    recorridos += Red.Recorrido(linea, c.getInt(2) == 1, paradas[c.getInt(0)].orEmpty().toIntArray())
                }
            }
            Red(estaciones, recorridos)
        }.getOrNull()?.also { red = it }
    }

    /** Resultado de pedir un itinerario. */
    sealed interface Calculo {
        data class Listo(val itinerario: Itinerario) : Calculo
        data object SinCamino : Calculo // no se puede llegar en Metro
        data object SinDatos : Calculo  // no se ha podido leer la red
    }

    /** Itinerario completo de [origen] a [destino]. */
    suspend fun itinerario(origen: Direccion, destino: Direccion): Calculo = withContext(Dispatchers.Default) {
        val red = red() ?: return@withContext Calculo.SinDatos
        red.itinerario(origen, destino)?.let { Calculo.Listo(it) } ?: Calculo.SinCamino
    }

    companion object {
        private const val NOMBRE = "callejero.db"

        /** "2DBEF0" -> 0xFF2DBEF0 (color de Compose). */
        private fun color(hex: String): Long = 0xFF000000 or (hex.toLongOrNull(16) ?: 0xFFFFFF)

        /** Igual que en el script que genera la base de datos: minúsculas, sin tildes ni signos. */
        fun normalizar(texto: String): String =
            Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD)
                .replace(Regex("\\p{Mn}+"), "")
                .map { if (it.isLetterOrDigit()) it else ' ' }
                .joinToString("")
                .split(' ').filter { it.isNotEmpty() }.joinToString(" ")
    }
}
