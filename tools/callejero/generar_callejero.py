"""
Genera app/src/main/assets/callejero.db: el callejero que Senda lleva DENTRO de la app.

La app nunca se conecta a ningún servicio: este script se ejecuta una vez (o cuando se
quiera actualizar el callejero) en el ordenador de desarrollo y el resultado se incluye en el APK.

Fuente: CartoCiudad, Instituto Geográfico Nacional (IGN / CNIG). Licencia CC BY 4.0.
  Portales (calle + número + código postal + coordenadas) descargados del servicio
  OGC API Features: https://api-features.idee.es/collections/address

Solo se descargan los municipios con estaciones de Metro (lista MUNICIPIOS).

También incluye las estaciones de Metro y Metro Ligero, con sus líneas, de los datos abiertos
del Consorcio Regional de Transportes de Madrid (CRTM): capas «M4_Estaciones» y «M10_Estaciones».
Licencia: https://www.crtm.es/licencia-de-uso/ (hay que citar al CRTM como fuente).

Uso (solo necesita Python 3, sin librerías extra):
    python tools/callejero/generar_callejero.py
Los datos descargados se guardan en tools/callejero/cache/ para no repetir la descarga;
bórralos para volver a bajar los datos actualizados.
"""

import csv
import io
import json
import os
import sqlite3
import sys
import time
import unicodedata
import urllib.parse
import urllib.request
import zipfile

AQUI = os.path.dirname(os.path.abspath(__file__))
CACHE = os.path.join(AQUI, "cache")
SALIDA = os.path.normpath(os.path.join(AQUI, "..", "..", "app", "src", "main", "assets", "callejero.db"))
API = "https://api-features.idee.es/collections/address/items"
POR_PAGINA = 10000

# Municipios con estaciones de Metro de Madrid o Metro Ligero, por su código INE
MUNICIPIOS = {
    "079": "Madrid", "006": "Alcobendas", "134": "San Sebastián de los Reyes", "049": "Coslada",
    "130": "San Fernando de Henares", "123": "Rivas-Vaciamadrid", "014": "Arganda del Rey",
    "065": "Getafe", "074": "Leganés", "007": "Alcorcón", "092": "Móstoles", "058": "Fuenlabrada",
    "115": "Pozuelo de Alarcón", "022": "Boadilla del Monte", "106": "Parla",
}

# Estaciones del CRTM (servicio ArcGIS de datos abiertos): capa -> prefijo de las líneas
CRTM = "https://services5.arcgis.com/UxADft6QPcvFyDU1/arcgis/rest/services/{}/FeatureServer/0/query"
REDES = {"M4_Red": "", "M10_Red": "ML"}  # Metro: "1", "R"... ; Metro Ligero: "ML1"...

# Si el filtro por nombre del servicio no encuentra un municipio (pasa con algunos nombres
# con tilde), se descarga su zona (lon_min, lat_min, lon_max, lat_max) y se filtra aquí.
ZONAS = {
    "San Sebastián de los Reyes": (-3.72, 40.52, -3.50, 40.70),
    "Boadilla del Monte": (-3.95, 40.36, -3.82, 40.45),
}

# Palabras que van en minúscula al poner los nombres bonitos ("Calle de la Princesa")
MINUSCULAS = {"de", "del", "la", "las", "el", "los", "y", "e", "a", "al", "en"}
# Números romanos que van en mayúscula ("Isabel II", "Jaime I")
ROMANOS = {"i", "ii", "iii", "iv", "vi", "vii", "viii", "ix", "x", "xi", "xii", "xiii"}


def pedir(url):
    """Descarga JSON con reintentos (el servicio a veces tarda o devuelve resultados vacíos)."""
    for intento in range(6):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "generador-callejero/1.0"})
            with urllib.request.urlopen(req, timeout=180) as r:
                return json.load(r)
        except Exception as e:  # noqa: BLE001 - reintentamos cualquier fallo de red
            espera = 5 * (intento + 1)
            print(f"   fallo ({e}); reintento en {espera}s", flush=True)
            time.sleep(espera)
    raise SystemExit(f"No se pudo descargar {url}")


def filtro(municipio, por_zona):
    if por_zona:
        return {"bbox": ",".join(str(c) for c in ZONAS[municipio])}
    return {"component_AdminUnitName_4": municipio}


def contar(municipio, por_zona=False):
    q = urllib.parse.urlencode({"f": "json", "limit": 1, **filtro(municipio, por_zona)})
    return pedir(f"{API}?{q}").get("numberMatched") or 0


def descargar(municipio):
    """Devuelve la lista de portales del municipio, usando la caché si existe."""
    os.makedirs(CACHE, exist_ok=True)
    archivo = os.path.join(CACHE, f"{normalizar(municipio).replace(' ', '_')}.json")
    if os.path.exists(archivo):
        with open(archivo, encoding="utf-8") as f:
            return json.load(f)

    # A veces el servicio devuelve 0 de forma puntual: se reintenta antes de rendirse
    total = 0
    for _ in range(3):
        total = contar(municipio)
        if total:
            break
        time.sleep(10)
    por_zona = not total and municipio in ZONAS
    if por_zona:
        print("   el filtro por nombre no funciona; se descarga por zona", flush=True)
        total = contar(municipio, por_zona=True)
    if not total:
        raise SystemExit(f"CartoCiudad no devuelve portales para «{municipio}»")

    portales = []
    for offset in range(0, total, POR_PAGINA):
        q = urllib.parse.urlencode({
            "f": "json", "limit": POR_PAGINA, "offset": offset, **filtro(municipio, por_zona),
        })
        datos = pedir(f"{API}?{q}")
        for _ in range(5):  # a veces devuelve una página vacía aunque haya datos: se repite
            if datos["features"]:
                break
            time.sleep(10)
            datos = pedir(f"{API}?{q}")
        for f in datos["features"]:
            p = f["properties"]
            if por_zona and normalizar(p.get("component_AdminUnitName_4") or "") != normalizar(municipio):
                continue  # la zona incluye trozos de municipios vecinos
            x, y = f["geometry"]["coordinates"][:2]
            portales.append([
                p.get("component_ThoroughfareName") or "",
                p.get("locator_designator_addressNumber") or "",
                p.get("component_PostalDescriptor") or "",
                round(y, 6), round(x, 6),
            ])
        print(f"   {municipio}: {min(offset + POR_PAGINA, total)}/{total}", flush=True)
        time.sleep(1)  # sin prisa: no saturar el servicio público

    if not portales:  # nunca se guarda en caché un municipio vacío
        raise SystemExit(f"CartoCiudad no ha devuelto portales para «{municipio}»; prueba más tarde")
    with open(archivo, "w", encoding="utf-8") as f:
        json.dump(portales, f, ensure_ascii=False)
    return portales


def normalizar(texto):
    """Minúsculas y sin tildes, para buscar sin importar cómo se escriba."""
    t = unicodedata.normalize("NFD", texto.lower())
    t = "".join(c for c in t if unicodedata.category(c) != "Mn")
    return " ".join("".join(c if c.isalnum() else " " for c in t).split())


def bonito(nombre):
    """'CALLE DE LA PRINCESA' -> 'Calle de la Princesa'; 'ISABEL II' -> 'Isabel II'."""
    def palabra(k, w):
        if w in ROMANOS and k > 0:
            return w.upper()
        if k > 0 and w in MINUSCULAS:
            return w
        # Con guion, cada parte en mayúscula: "San Fermín-Orcasur"
        return "-".join(p[:1].upper() + p[1:] for p in w.split("-"))
    return " ".join(palabra(k, w) for k, w in enumerate(nombre.lower().split()))


def descargar_estaciones(capa):
    """Estaciones de una red del CRTM (todas caben en una página), usando la caché si existe."""
    os.makedirs(CACHE, exist_ok=True)
    archivo = os.path.join(CACHE, f"estaciones_{capa}.json")
    if os.path.exists(archivo):
        with open(archivo, encoding="utf-8") as f:
            return json.load(f)
    print(f"- Estaciones {capa}", flush=True)
    q = urllib.parse.urlencode({
        "where": "FECHAFIN IS NULL",  # solo las que siguen abiertas
        "outFields": "IDESTACION,DENOMINACION,LINEAS,CODIGOMUNICIPIO,CODIGOPOSTAL",
        "returnGeometry": "true", "outSR": 4326, "resultRecordCount": 2000, "f": "json",
    })
    datos = pedir(f"{CRTM.format(capa)}?{q}")
    if datos.get("exceededTransferLimit") or not datos.get("features"):
        raise SystemExit(f"Respuesta inesperada del CRTM para {capa}")
    estaciones = [
        {**f["attributes"], "lat": f["geometry"]["y"], "lon": f["geometry"]["x"]}
        for f in datos["features"]
    ]
    with open(archivo, "w", encoding="utf-8") as f:
        json.dump(estaciones, f, ensure_ascii=False)
    return estaciones


def leer_estaciones():
    """
    Estaciones de Metro y Metro Ligero con sus líneas. El CRTM da una fila por cada parte de la
    estación (p. ej. Sol sale 3 veces): las que tienen el mismo nombre y están cerca se juntan,
    también entre Metro y Metro Ligero (p. ej. Colonia Jardín).
    """
    estaciones = []  # dicts: nombre, lineas (set), municipio, cp, lat, lon, ids (códigos del CRTM)
    for capa, prefijo in REDES.items():
        for e in descargar_estaciones(capa):
            municipio = MUNICIPIOS.get(e.get("CODIGOMUNICIPIO") or "")
            if municipio is None and e.get("DENOMINACION"):
                print(f"   municipio desconocido ({e.get('CODIGOMUNICIPIO')}), se omite: {e['DENOMINACION']}")
                continue
            if not (e.get("DENOMINACION") or "").strip():
                continue  # fila sin nombre: no se puede ofrecer
            nombre = bonito(e["DENOMINACION"].strip())
            lineas = {prefijo + li.strip() for li in (e.get("LINEAS") or "").split(",") if li.strip()}
            if not lineas:
                continue
            lat, lon = e["lat"], e["lon"]
            # Mismo nombre a menos de ~400 m: es la misma estación
            igual = next((x for x in estaciones if normalizar(x["nombre"]) == normalizar(nombre)
                          and abs(x["lat"] - lat) < 0.004 and abs(x["lon"] - lon) < 0.005), None)
            if igual:
                igual["lineas"] |= lineas
                igual["ids"].add(e["IDESTACION"])
            else:
                estaciones.append({"nombre": nombre, "lineas": lineas, "municipio": municipio,
                                   "cp": e.get("CODIGOPOSTAL") or "", "lat": lat, "lon": lon,
                                   "ids": {e["IDESTACION"]}})
    return estaciones


def descargar_tramos(capa):
    """Tramos de las líneas (qué estación va después de cuál), usando la caché si existe."""
    os.makedirs(CACHE, exist_ok=True)
    archivo = os.path.join(CACHE, f"tramos_{capa}.json")
    if os.path.exists(archivo):
        with open(archivo, encoding="utf-8") as f:
            return json.load(f)
    print(f"- Tramos {capa}", flush=True)
    q = urllib.parse.urlencode({
        "where": "FECHAFIN IS NULL",
        "outFields": "MODO,CODIGOITINERARIO,NUMEROLINEAUSUARIO,SENTIDO,TIPOITINERARIO,CODIGOESTACION,NUMEROORDEN",
        "returnGeometry": "false", "resultRecordCount": 2000, "f": "json",
    })
    datos = pedir(f"{CRTM.format(capa)[:-len('/0/query')]}/4/query?{q}")
    if datos.get("exceededTransferLimit") or not datos.get("features"):
        raise SystemExit(f"Respuesta inesperada del CRTM (tramos) para {capa}")
    tramos = [f["attributes"] for f in datos["features"]]
    with open(archivo, "w", encoding="utf-8") as f:
        json.dump(tramos, f, ensure_ascii=False)
    return tramos


def nombre_linea(codigo, prefijo):
    """'10a' -> '10', '12-1' -> '12', '9B' -> '9', 'R' -> 'R'; en Metro Ligero '4-1' -> 'ML4'."""
    base = codigo.split("-")[0].rstrip("abAB") or codigo
    return prefijo + base


def leer_recorridos(estacion_de_id):
    """
    Recorridos de cada línea y sentido: lista ordenada de estaciones (ids de la tabla estacion).

    El CRTM da un tramo por cada estación de llegada (NUMEROORDEN 2, 3...), así que falta la
    primera estación de cada sentido: se toma del otro sentido de la misma línea (su última).
    Las líneas circulares (6, 12, ML4) solo traen un recorrido por sentido ("6-1", "6-2"):
    son anillos y la primera estación es la misma que la última.

    Partes de una misma línea en las que hay que cambiar de tren (10a/10b, 7a/7b, 9A/9B)
    se guardan por separado, así cuentan como transbordo, igual que en la realidad.
    """
    itinerarios = {}  # (capa, código de línea, sentido) -> lista de estaciones
    for capa, prefijo in REDES.items():
        por_itinerario = {}
        for t in descargar_tramos(capa):
            if str(t.get("TIPOITINERARIO")) != "1":
                continue  # solo el recorrido principal de cada línea
            clave = (capa, t["NUMEROLINEAUSUARIO"], str(t["SENTIDO"]))
            est = estacion_de_id.get(f"{t['MODO']}_{t['CODIGOESTACION']}")
            if est is None:
                raise SystemExit(f"Tramo con estación desconocida: {t}")
            por_itinerario.setdefault(clave, []).append((t["NUMEROORDEN"], est))
        for clave, lista in por_itinerario.items():
            itinerarios[clave] = [e for _, e in sorted(lista)]

    recorridos = []  # (linea, codigo, color/None, circular, [estaciones])
    for (capa, codigo, sentido), lista in sorted(itinerarios.items()):
        prefijo = REDES[capa]
        otro = itinerarios.get((capa, codigo, "2" if sentido == "1" else "1"))
        if otro:
            lista = [otro[-1]] + lista  # se añade la primera estación, que falta
            circular = False
        else:
            circular = True  # anillo: después de la última vuelve a la primera
        recorridos.append((nombre_linea(codigo, prefijo), f"{prefijo}{codigo}-{sentido}", circular, lista))
    return recorridos


# Colores oficiales de las líneas: se leen de routes.txt de los GTFS oficiales del CRTM
GTFS = {
    "metro": "https://crtm.maps.arcgis.com/sharing/rest/content/items/5c7f2951962540d69ffe8f640d94c246/data",
    "ligero": "https://www.arcgis.com/sharing/rest/content/items/aaed26cc0ff64b0c947ac0bc3e033196/data",
}


def leer_colores():
    """{'1': ('2DBEF0', 'FFFFFF'), 'ML1': (...), ...}: color de fondo y de letra de cada línea."""
    colores = {}
    for red, url in GTFS.items():
        os.makedirs(CACHE, exist_ok=True)
        zip_ = os.path.join(CACHE, f"gtfs_{red}.zip")
        if not os.path.exists(zip_):
            print(f"- GTFS {red} (colores)", flush=True)
            req = urllib.request.Request(url, headers={"User-Agent": "generador-callejero/1.0"})
            with urllib.request.urlopen(req, timeout=300) as r, open(zip_ + ".tmp", "wb") as f:
                f.write(r.read())
            os.replace(zip_ + ".tmp", zip_)
        with zipfile.ZipFile(zip_) as z, z.open("routes.txt") as f:
            for r in csv.DictReader(io.TextIOWrapper(f, encoding="utf-8-sig")):
                colores[r["route_short_name"]] = (r.get("route_color") or "FFFFFF", r.get("route_text_color") or "000000")
    return colores


def orden_linea(linea):
    """Metro primero (1, 2, ... 12, R) y después Metro Ligero (ML1...)."""
    if linea.isdigit():
        return (0, int(linea), linea)
    if linea.startswith("ML"):
        return (2, int(linea[2:] or 0), linea)
    return (1, 0, linea)


def main():
    print("Descargando portales de CartoCiudad (IGN, CC BY 4.0)...", flush=True)
    vias = {}      # (nombre bonito, municipio) -> id
    portales = {}  # (via, numero) -> (cp, lat, lon)
    for m in MUNICIPIOS.values():
        print(f"- {m}", flush=True)
        for calle, numero, cp, lat, lon in descargar(m):
            if not calle.strip() or not numero.isdigit() or int(numero) <= 0:
                continue  # sin calle o sin número real (p. ej. "0" o "S/N")
            clave = (bonito(calle), m)
            via = vias.setdefault(clave, len(vias) + 1)
            portales.setdefault((via, int(numero)), (cp, round(lat * 1e6), round(lon * 1e6)))

    print("Descargando estaciones y líneas de Metro y Metro Ligero (CRTM)...", flush=True)
    datos_estaciones = leer_estaciones()
    estaciones = [
        (i, e["nombre"], ",".join(sorted(e["lineas"], key=orden_linea)), e["municipio"], e["cp"],
         round(e["lat"] * 1e6), round(e["lon"] * 1e6))
        for i, e in enumerate(datos_estaciones, start=1)
    ]
    estacion_de_id = {crtm: i for i, e in enumerate(datos_estaciones, start=1) for crtm in e["ids"]}
    recorridos = leer_recorridos(estacion_de_id)
    colores = leer_colores()
    for linea, *_ in recorridos:
        if linea not in colores:
            raise SystemExit(f"No hay color para la línea {linea}")

    os.makedirs(os.path.dirname(SALIDA), exist_ok=True)
    if os.path.exists(SALIDA):
        os.remove(SALIDA)
    db = sqlite3.connect(SALIDA)
    db.executescript("""
        CREATE TABLE info (clave TEXT PRIMARY KEY, valor TEXT);
        CREATE TABLE via (id INTEGER PRIMARY KEY, nombre TEXT NOT NULL, municipio TEXT NOT NULL, busqueda TEXT NOT NULL);
        CREATE TABLE portal (
            via INTEGER NOT NULL, numero INTEGER NOT NULL, cp TEXT,
            lat INTEGER NOT NULL, lon INTEGER NOT NULL, -- grados * 1.000.000
            PRIMARY KEY (via, numero)
        ) WITHOUT ROWID;
        CREATE TABLE estacion (
            id INTEGER PRIMARY KEY, nombre TEXT NOT NULL,
            lineas TEXT NOT NULL, -- "1,10,R" o "ML1"
            municipio TEXT NOT NULL, cp TEXT,
            lat INTEGER NOT NULL, lon INTEGER NOT NULL,
            busqueda TEXT NOT NULL
        );
        -- Un recorrido = una línea en un sentido, con sus estaciones en orden (tabla parada)
        CREATE TABLE recorrido (
            id INTEGER PRIMARY KEY,
            linea TEXT NOT NULL,     -- lo que ve el viajero: "10", "R", "ML4"
            codigo TEXT NOT NULL,    -- parte y sentido del CRTM: "10a-1", "ML4-1-1"
            circular INTEGER NOT NULL,
            color TEXT NOT NULL, color_texto TEXT NOT NULL
        );
        CREATE TABLE parada (
            recorrido INTEGER NOT NULL, orden INTEGER NOT NULL, estacion INTEGER NOT NULL,
            PRIMARY KEY (recorrido, orden)
        ) WITHOUT ROWID;
    """)
    db.executemany("INSERT INTO info VALUES (?, ?)", [
        ("fuente", "CartoCiudad - Instituto Geográfico Nacional (IGN/CNIG)"),
        ("licencia", "CC BY 4.0"),
        ("fuente_estaciones", "Consorcio Regional de Transportes de Madrid (CRTM), datos abiertos"),
        ("licencia_estaciones", "https://www.crtm.es/licencia-de-uso/"),
        ("generado", time.strftime("%Y-%m-%d")),
    ])
    db.executemany(
        "INSERT INTO via VALUES (?, ?, ?, ?)",
        ((i, n, m, normalizar(f"{n} {m}")) for (n, m), i in vias.items()),
    )
    db.executemany(
        "INSERT INTO portal VALUES (?, ?, ?, ?, ?)",
        ((v, n, cp, la, lo) for (v, n), (cp, la, lo) in portales.items()),
    )
    db.executemany(
        "INSERT INTO estacion VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
        # "metro" y "estacion" en la búsqueda para que "metro sol" también la encuentre
        ((i, n, li, m, cp, la, lo, normalizar(f"metro estacion {n} {m}")) for i, n, li, m, cp, la, lo in estaciones),
    )
    for r, (linea, codigo, circular, lista) in enumerate(recorridos, start=1):
        color, texto = colores[linea]
        db.execute("INSERT INTO recorrido VALUES (?, ?, ?, ?, ?, ?)", (r, linea, codigo, int(circular), color, texto))
        db.executemany("INSERT INTO parada VALUES (?, ?, ?)", ((r, k, e) for k, e in enumerate(lista)))
    db.commit()
    db.execute("VACUUM")
    db.close()
    mb = os.path.getsize(SALIDA) / 1e6
    print(f"Listo: {len(vias)} calles, {len(portales)} portales, {len(estaciones)} estaciones, {len(recorridos)} recorridos, {mb:.1f} MB -> {SALIDA}")


if __name__ == "__main__":
    sys.exit(main())
