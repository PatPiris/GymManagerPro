package controller;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Arma informes "a medida": el usuario elige que campos ver, como filtrar, ordenar y
 * agrupar, y esta clase genera la consulta SQL, las filas ya formateadas y el JRXML
 * (plantilla de JasperReports) correspondiente. No depende de la API de servlets ni de
 * JasperReports, asi que se puede probar sola.
 *
 * El catalogo de campos de cada proceso se lee de la propia base (information_schema),
 * de modo que el usuario ve TODOS los campos reales de la tabla, aunque se agreguen
 * columnas nuevas mas adelante.
 *
 * Seguridad: nunca se concatena texto del usuario al SQL sin validar. Los campos se
 * eligen por "key" y se traducen a expresiones del catalogo; los ids se parsean como
 * enteros; estados y modos se validan contra listas fijas; textos libres se escapan.
 */
public class InformeBuilder {

    // Tipos

    public static final String[] TIPOS = {
        "pagos", "alumnos", "planes_entrenamiento", "planes_nutricionales", "evaluaciones", "seguimiento"
    };

    /** Dias de vigencia de un plan, contando el dia de asignacion (4 semanas = 28 dias -> +27). */
    public static int DIAS_VIGENCIA = 27;

    public static final int MAX_FILAS = 5000;
    public static final int MAX_COLUMNAS = 14;
    public static final int MAX_DIAS_SEGUIMIENTO = 366;

    private static final Pattern EXCLUIR = Pattern.compile("(?i).*(pass|clave|contrasen|token|hash|salt|qr_|foto|imagen).*");
    private static final Pattern ENUM_OK = Pattern.compile("^[A-Za-z0-9_ ]{1,40}$");
    private static final Set<String> TEXTO_AGRUPABLE = setDe("estado", "evaluador", "metodo_pago", "tipo_pago",
            "forma_pago", "genero", "sexo", "tipo", "tipo_dia", "comida");
    private static final Set<String> ESTADOS_PAGO = setDe("PAGADO", "PENDIENTE", "VENCIDO", "A_VENCER");
    private static final Set<String> ESTADOS_ALUMNO = setDe("ACTIVO", "INACTIVO");
    private static final Set<String> ESTADOS_PLAN = setDe("ACTIVO", "INACTIVO", "VIGENTE", "VENCIDO");

    private static final Map<String, String> ETIQUETAS = new HashMap<>();
    static {
        String[][] e = {
            {"nombre", "Nombre"}, {"apellido", "Apellido"}, {"documento", "Documento (CI)"},
            {"fecha_nacimiento", "Fecha de nacimiento"}, {"telefono", "Teléfono"}, {"email", "Email"},
            {"direccion", "Dirección"}, {"contacto_emergencia_nombre", "Contacto de emergencia"},
            {"contacto_emergencia_telefono", "Tel. de emergencia"}, {"peso", "Peso (kg)"}, {"altura", "Altura"},
            {"objetivo", "Objetivo"}, {"nivel", "Nivel"}, {"dias_disponibles", "Días disponibles"},
            {"restricciones_medicas", "Restricciones médicas"}, {"restricciones_alimentarias", "Restricciones alimentarias"},
            {"fecha_ingreso", "Fecha de ingreso"}, {"activo", "Estado"}, {"observaciones", "Observaciones"},
            {"descripcion", "Descripción"}, {"monto", "Monto (Gs.)"}, {"fecha_pago", "Fecha de pago"},
            {"fecha_vencimiento", "Vencimiento"}, {"estado", "Estado"}, {"numero_factura", "N° de factura"},
            {"metodo_pago", "Método de pago"}, {"fecha_asignacion", "Fecha de asignación"},
            {"fecha_creacion", "Fecha de creación"}, {"calorias_diarias", "Calorías por día"},
            {"imc", "IMC"}, {"porcentaje_grasa", "% de grasa"}, {"evaluador", "Evaluador"},
            {"fecha_evaluacion", "Fecha de evaluación"}, {"masa_muscular", "Masa muscular"},
            {"alumno", "Alumno"}, {"vigencia", "Vigencia del plan"}, {"vence", "Vence el"},
            {"dias_atraso", "Días de atraso"}, {"mes", "Mes"}, {"ejercicios", "Cant. de ejercicios"},
            {"comidas", "Cant. de comidas"}, {"fecha", "Fecha"}, {"tipo", "Tipo"},
            {"planificados", "Planificados"}, {"cumplidos", "Cumplidos"}, {"porcentaje", "% de cumplimiento"}
        };
        for (String[] p : e) ETIQUETAS.put(p[0], p[1]);
    }

    // Modelo

    public static class Campo {
        public String key, label, expr;
        /** TEXT, ENUM, INT, NUM, DATE, TS, BOOL */
        public String cat;
        public boolean defecto, agrupable, numerico, pk, total;
    }

    private static class TipoCfg {
        String tabla, alias, fechaExpr, titulo, fechaAyuda;
        boolean joinAlumno;
        String[] defectos;
    }

    public static class Resultado {
        public String jrxml;
        public List<Map<String, ?>> filas = new ArrayList<>();
        public Map<String, Object> parametros = new HashMap<>();
        public int registros;
        public String nombreArchivo;
    }

    public static class ErrorInforme extends Exception {
        public ErrorInforme(String m) { super(m); }
    }

    private static TipoCfg cfg(String tipo) throws ErrorInforme {
        TipoCfg c = new TipoCfg();
        switch (tipo) {
            case "pagos":
                c.tabla = "pagos"; c.alias = "p"; c.joinAlumno = true;
                c.fechaExpr = "COALESCE(p.fecha_pago, p.fecha_vencimiento)";
                c.titulo = "Pagos / Facturación";
                c.fechaAyuda = "Fecha de pago (o de vencimiento si aún no se pagó)";
                c.defectos = new String[]{"id_pago", "alumno", "descripcion", "monto", "fecha_pago", "fecha_vencimiento", "estado", "numero_factura"};
                break;
            case "alumnos":
                c.tabla = "alumnos"; c.alias = "a"; c.joinAlumno = false;
                c.fechaExpr = "a.fecha_ingreso::date";
                c.titulo = "Alumnos";
                c.fechaAyuda = "Fecha de ingreso";
                c.defectos = new String[]{"id_alumno", "nombre", "apellido", "documento", "telefono", "objetivo", "nivel", "fecha_ingreso", "activo"};
                break;
            case "planes_entrenamiento":
                c.tabla = "planes_entrenamiento"; c.alias = "pe"; c.joinAlumno = true;
                c.fechaExpr = "pe.fecha_asignacion::date";
                c.titulo = "Planes de Entrenamiento";
                c.fechaAyuda = "Fecha de asignación del plan";
                c.defectos = new String[]{"id_plan_entrenamiento", "alumno", "nombre", "objetivo", "nivel", "fecha_asignacion", "vigencia", "activo", "ejercicios"};
                break;
            case "planes_nutricionales":
                c.tabla = "planes_nutricionales"; c.alias = "pn"; c.joinAlumno = true;
                c.fechaExpr = "pn.fecha_asignacion::date";
                c.titulo = "Planes Nutricionales";
                c.fechaAyuda = "Fecha de asignación del plan";
                c.defectos = new String[]{"id_plan_nutricional", "alumno", "nombre", "objetivo", "calorias_diarias", "fecha_asignacion", "vigencia", "activo", "comidas"};
                break;
            case "evaluaciones":
                c.tabla = "evaluaciones_fisicas"; c.alias = "e"; c.joinAlumno = true;
                c.fechaExpr = "e.fecha_evaluacion::date";
                c.titulo = "Evaluaciones Físicas";
                c.fechaAyuda = "Fecha de la evaluación";
                c.defectos = null; // todos los campos
                break;
            case "seguimiento":
                c.titulo = "Cumplimiento Diario (ejercicios y dieta)";
                c.fechaAyuda = "Período a evaluar (solo días dentro de la vigencia del plan y hasta hoy)";
                break;
            default:
                throw new ErrorInforme("Informe no disponible para tipo='" + tipo + "'");
        }
        return c;
    }

    public static String ayudaFecha(String tipo) throws ErrorInforme { return cfg(tipo).fechaAyuda; }

    // Catalogo de campos

    public static List<Campo> catalogo(Connection con, String tipo) throws SQLException, ErrorInforme {
        TipoCfg c = cfg(tipo);
        List<Campo> lista = new ArrayList<>();

        if ("seguimiento".equals(tipo)) {
            lista.add(campo("fecha", "DATE", "t.fecha", true));
            lista.add(campo("alumno", "TEXT", "", true));
            lista.add(campo("tipo", "TEXT", "", true));
            lista.add(campo("planificados", "INT", "", true));
            lista.add(campo("cumplidos", "INT", "", true));
            lista.add(campo("porcentaje", "TEXT", "", true));
            lista.get(1).agrupable = true;
            lista.get(2).agrupable = true;
            for (Campo f : lista) f.defecto = true;
            return lista;
        }

        List<String[]> cols = new ArrayList<>();
        String sql = "SELECT column_name, data_type FROM information_schema.columns "
                   + "WHERE table_schema = ANY (current_schemas(false)) AND table_name = ? ORDER BY ordinal_position";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, c.tabla);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) cols.add(new String[]{rs.getString(1), rs.getString(2)});
            }
        }
        if (cols.isEmpty()) throw new ErrorInforme("No se encontró la tabla '" + c.tabla + "' en la base de datos");

        String pkName = cols.get(0)[0].startsWith("id_") ? cols.get(0)[0] : null;
        Campo pk = null;
        List<Campo> resto = new ArrayList<>();
        Set<String> existentes = new HashSet<>();
        for (String[] col : cols) {
            String n = col[0];
            existentes.add(n);
            if (EXCLUIR.matcher(n).matches()) continue;
            boolean esPk = n.equals(pkName);
            if (!esPk && n.startsWith("id_")) continue;   // claves foraneas: no aportan al lector
            if (c.joinAlumno && n.equals("id_alumno")) continue;
            Campo f = campo(n, categoria(col[1]), c.alias + "." + n, false);
            if ("ENUM".equals(f.cat)) f.expr = c.alias + "." + n + "::text";
            if (esPk) { f.pk = true; f.label = "ID"; pk = f; }
            if ("pagos".equals(tipo) && n.equals("estado")) {
                f.expr = "CASE WHEN p.estado = 'PENDIENTE' AND p.fecha_vencimiento < CURRENT_DATE THEN 'VENCIDO' ELSE p.estado END";
            }
            if (!esPk) resto.add(f);
        }
        if (pk != null) lista.add(pk);

        if (c.joinAlumno) {
            Campo al = campo("alumno", "TEXT", "(al.nombre || ' ' || al.apellido)", true);
            al.agrupable = true;
            lista.add(al);
        }
        lista.addAll(resto);

        // Campos calculados utiles
        if (existentes.contains("fecha_asignacion")) {
            String asig = c.alias + ".fecha_asignacion::date";
            Campo vig = campo("vigencia", "TEXT", "CASE WHEN CURRENT_DATE > " + asig + " + " + DIAS_VIGENCIA
                    + " THEN 'Vencido' WHEN " + c.alias + ".activo = true AND CURRENT_DATE >= " + asig + " THEN 'Vigente'"
                    + " WHEN " + c.alias + ".activo = true THEN 'Sin iniciar' ELSE 'Inactivo' END", true);
            vig.agrupable = true;
            lista.add(vig);
            lista.add(campo("vence", "DATE", asig + " + " + DIAS_VIGENCIA, true));
        }
        if ("planes_entrenamiento".equals(tipo)) {
            lista.add(campo("ejercicios", "INT", "(SELECT COUNT(*) FROM detalle_plan_entrenamiento d WHERE d.id_plan_entrenamiento = pe.id_plan_entrenamiento)", true));
        }
        if ("planes_nutricionales".equals(tipo)) {
            lista.add(campo("comidas", "INT", "(SELECT COUNT(*) FROM detalle_plan_nutricional d WHERE d.id_plan_nutricional = pn.id_plan_nutricional)", true));
        }
        if ("pagos".equals(tipo)) {
            lista.add(campo("dias_atraso", "INT", "CASE WHEN p.estado = 'PENDIENTE' AND p.fecha_vencimiento < CURRENT_DATE THEN (CURRENT_DATE - p.fecha_vencimiento) ELSE 0 END", true));
        }
        Campo mes = campo("mes", "TEXT", "to_char(" + c.fechaExpr + ", 'YYYY-MM')", true);
        mes.agrupable = true;
        lista.add(mes);

        // Defaults, agrupables y totales
        Set<String> def = c.defectos == null ? null : setDe(c.defectos);
        for (Campo f : lista) {
            f.defecto = def == null ? !"mes".equals(f.key) && !"vence".equals(f.key) && !"vigencia".equals(f.key)
                                    : def.contains(f.key);
            f.numerico = ("INT".equals(f.cat) || "NUM".equals(f.cat)) && !f.pk;
            f.total = f.numerico && (f.key.contains("monto") || f.key.contains("importe"));
            if ("ENUM".equals(f.cat) || "BOOL".equals(f.cat) || TEXTO_AGRUPABLE.contains(f.key)) f.agrupable = true;
        }
        return lista;
    }

    private static Campo campo(String key, String cat, String expr, boolean virtual) {
        Campo f = new Campo();
        f.key = key;
        f.cat = cat;
        f.expr = expr;
        f.label = etiqueta(key);
        return f;
    }

    private static String etiqueta(String key) {
        String e = ETIQUETAS.get(key);
        if (e != null) return e;
        String t = key.replace('_', ' ').trim();
        return t.isEmpty() ? key : Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }

    private static String categoria(String dataType) {
        String d = dataType == null ? "" : dataType.toLowerCase();
        if (d.equals("date")) return "DATE";
        if (d.startsWith("timestamp")) return "TS";
        if (d.equals("integer") || d.equals("bigint") || d.equals("smallint")) return "INT";
        if (d.equals("numeric") || d.equals("double precision") || d.equals("real")) return "NUM";
        if (d.equals("boolean")) return "BOOL";
        if (d.equals("user-defined")) return "ENUM";
        return "TEXT";
    }

    // Construccion del informe

    /**
     * @param p parametros del pedido: campos (keys separadas por coma), modo (detallado|resumido),
     *          desde, hasta, alumno, estado, dias, objetivo, nivel, evaluador, tipoSeg,
     *          agrupar, calculo (AMBOS|PROMEDIO|TOTAL), orden, dir (asc|desc)
     */
    public static Resultado construir(Connection con, String tipo, Map<String, String> p,
                                      String generadoPor, String rutaLogo) throws SQLException, ErrorInforme {
        TipoCfg c = cfg(tipo);
        boolean resumido = !"detallado".equals(p.get("modo"));
        List<Campo> catalogo = catalogo(con, tipo);
        Map<String, Campo> porKey = new LinkedHashMap<>();
        for (Campo f : catalogo) porKey.put(f.key, f);

        // Campos elegidos (en el orden del catalogo)
        Set<String> pedidos = new HashSet<>();
        String campos = def(p.get("campos")).trim();
        if (!campos.isEmpty()) for (String k : campos.split(",")) pedidos.add(k.trim());
        List<Campo> elegidos = new ArrayList<>();
        for (Campo f : catalogo) if (pedidos.contains(f.key)) elegidos.add(f);
        if (elegidos.isEmpty()) for (Campo f : catalogo) if (f.defecto) elegidos.add(f);
        if (!resumido && elegidos.size() > MAX_COLUMNAS) {
            throw new ErrorInforme("Elegí como máximo " + MAX_COLUMNAS + " campos para que el informe sea legible");
        }

        // Fechas (opcionales)
        Date[] rango = rangoFechas(tipo, p);
        Date desde = rango[0];
        Date hasta = rango[1];
        int dias = diasAVencer(p);
        String estado = def(p.get("estado")).trim().toUpperCase();

        List<String> textos = new ArrayList<>();
        Resultado r = new Resultado();

        if ("seguimiento".equals(tipo)) {
            construirSeguimiento(con, p, desde, hasta, resumido, elegidos, textos, r);
            desde = r.parametros.get("_desde") != null ? (Date) r.parametros.get("_desde") : desde;
            hasta = r.parametros.get("_hasta") != null ? (Date) r.parametros.get("_hasta") : hasta;
            r.parametros.remove("_desde");
            r.parametros.remove("_hasta");
        } else {
            // Filtros
            StringBuilder where = new StringBuilder(armarWhere(con, tipo, c, p, estado, dias, textos));
            if (desde != null) where.append(" AND ").append(c.fechaExpr).append(" >= ?");
            if (hasta != null) where.append(" AND ").append(c.fechaExpr).append(" <= ?");

            String from = " FROM " + c.tabla + " " + c.alias
                    + (c.joinAlumno ? " LEFT JOIN alumnos al ON al.id_alumno = " + c.alias + ".id_alumno" : "")
                    + " WHERE 1 = 1" + where;

            if (resumido) construirResumen(con, p, c, porKey, elegidos, from, desde, hasta, textos, r);
            else construirDetalle(con, p, c, porKey, elegidos, from, desde, hasta, r);
        }

        // Parametros y plantilla
        String periodo = periodoTexto(desde, hasta);
        r.parametros.put("TITULO", "Informe " + (resumido ? "Resumido" : "Detallado") + " de " + c.titulo);
        r.parametros.put("PERIODO", periodo);
        r.parametros.put("FILTROS_TXT", textos.isEmpty() ? "Sin filtros adicionales" : String.join("  ·  ", textos));
        r.parametros.put("GENERADO_POR", generadoPor);
        r.parametros.put("LOGO", rutaLogo == null ? "" : rutaLogo);
        r.parametros.put("TOTAL_TXT", "Total de registros: " + r.registros);

        String sufijo = (desde != null ? fmt2(desde) : "inicio") + "_a_" + (hasta != null ? fmt2(hasta) : "hoy");
        r.nombreArchivo = "informe_" + tipo + "_" + (resumido ? "resumido" : "detallado") + "_" + sufijo + ".pdf";
        return r;
    }

    // Filtros compartidos (informes estandar y personalizados)

    private static Date[] rangoFechas(String tipo, Map<String, String> p) throws ErrorInforme {
        Date desde = parseFecha(p.get("desde"));
        Date hasta = parseFecha(p.get("hasta"));
        int dias = diasAVencer(p);
        boolean aVencer = "pagos".equals(tipo) && "A_VENCER".equals(def(p.get("estado")).trim().toUpperCase());
        if (aVencer) {
            LocalDate hoy = LocalDate.now();
            desde = Date.valueOf(hoy);
            hasta = Date.valueOf(hoy.plusDays(dias));
        }
        if (desde != null && hasta != null && desde.after(hasta)) {
            throw new ErrorInforme("La fecha 'desde' no puede ser posterior a 'hasta'");
        }
        return new Date[]{desde, hasta};
    }

    private static int diasAVencer(Map<String, String> p) {
        int dias = entero(p.get("dias"), 7);
        return (dias < 1 || dias > 365) ? 7 : dias;
    }

    /** Fragmento " AND ..." con los filtros elegidos (alumno, estado, objetivo, nivel, evaluador). */
    private static String armarWhere(Connection con, String tipo, TipoCfg c, Map<String, String> p, String estado,
                                     int dias, List<String> textos) {
        StringBuilder where = new StringBuilder();
        String alias = c.alias != null ? c.alias : "a";
        int idAlumno = entero(p.get("alumno"), 0);
        if (idAlumno > 0) {
            where.append(" AND ").append(alias).append(".id_alumno = ").append(idAlumno);
            textos.add("Alumno: " + nombreAlumno(con, idAlumno));
        }
        switch (tipo) {
            case "pagos": filtrosPagos(estado, dias, where, textos); break;
            case "alumnos":
                if (ESTADOS_ALUMNO.contains(estado)) {
                    where.append("ACTIVO".equals(estado) ? " AND a.activo = true" : " AND a.activo = false");
                    textos.add("Estado: " + ("ACTIVO".equals(estado) ? "Activo" : "Inactivo"));
                }
                filtroEnum(p, "objetivo", "a.objetivo", "Objetivo", where, textos);
                filtroEnum(p, "nivel", "a.nivel", "Nivel", where, textos);
                break;
            case "planes_entrenamiento":
                filtroEstadoPlan(estado, "pe", where, textos);
                filtroEnum(p, "objetivo", "pe.objetivo", "Objetivo", where, textos);
                filtroEnum(p, "nivel", "pe.nivel", "Nivel", where, textos);
                break;
            case "planes_nutricionales":
                filtroEstadoPlan(estado, "pn", where, textos);
                filtroEnum(p, "objetivo", "pn.objetivo", "Objetivo", where, textos);
                break;
            case "evaluaciones": {
                String ev = def(p.get("evaluador")).trim();
                if (!ev.isEmpty() && ev.length() <= 80) {
                    where.append(" AND e.evaluador = '").append(ev.replace("'", "''")).append("'");
                    textos.add("Evaluador: " + ev);
                }
                break;
            }
            default: break;
        }
        return where.toString();
    }

    private static String filtroTipoSeguimiento(Map<String, String> p, List<String> textos) {
        String tipoSeg = def(p.get("tipoSeg")).trim().toUpperCase();
        if ("ENTRENAMIENTO".equals(tipoSeg)) { textos.add("Solo entrenamiento"); return " AND t.tipo = 'ENTRENAMIENTO'"; }
        if ("NUTRICION".equals(tipoSeg)) { textos.add("Solo alimentación"); return " AND t.tipo = 'NUTRICION'"; }
        return "";
    }

    // Informes ESTANDAR (plantillas .jrxml fijas)

    public static class Estandar {
        public String archivo;
        public String nombrePdf;
        public Map<String, Object> parametros = new HashMap<>();
    }

    /** Prepara parametros y nombre de plantilla para los .jrxml fijos (informes estandar). */
    public static Estandar estandar(Connection con, String tipo, String modo, Map<String, String> p,
                                    String generadoPor, String rutaLogo) throws SQLException, ErrorInforme {
        TipoCfg c = cfg(tipo);
        boolean resumido = !"detallado".equals(modo);
        Estandar e = new Estandar();
        String base;
        switch (tipo) {
            case "pagos": base = "Pagos"; break;
            case "alumnos": base = "Alumnos"; break;
            case "planes_entrenamiento": base = "PlanesEntrenamiento"; break;
            case "planes_nutricionales": base = "PlanesNutricionales"; break;
            case "evaluaciones": base = "Evaluaciones"; break;
            default: base = "Seguimiento";
        }
        e.archivo = "Informe" + base + (resumido ? "Resumido" : "Detallado") + ".jrxml";

        Date[] rango = rangoFechas(tipo, p);
        Date desde = rango[0], hasta = rango[1];
        List<String> textos = new ArrayList<>();
        String estado = def(p.get("estado")).trim().toUpperCase();

        if ("seguimiento".equals(tipo)) {
            LocalDate hoy = LocalDate.now();
            LocalDate d = desde != null ? desde.toLocalDate() : hoy.minusDays(29);
            LocalDate h = hasta != null ? hasta.toLocalDate() : hoy;
            if (d.isAfter(h)) throw new ErrorInforme("La fecha 'desde' no puede ser posterior a 'hasta'");
            if (ChronoUnit.DAYS.between(d, h) > MAX_DIAS_SEGUIMIENTO) {
                throw new ErrorInforme("El informe de cumplimiento admite como máximo " + MAX_DIAS_SEGUIMIENTO + " días de rango");
            }
            desde = Date.valueOf(d);
            hasta = Date.valueOf(h);
            e.parametros.put("FILTRO", armarWhere(con, tipo, c, p, estado, 7, textos));
            e.parametros.put("FILTRO_TIPO", filtroTipoSeguimiento(p, textos));
            e.parametros.put("DIAS_VIGENCIA", String.valueOf(DIAS_VIGENCIA));
            e.parametros.put("DESDE", desde);
            e.parametros.put("HASTA", hasta);
        } else {
            e.parametros.put("FILTRO", armarWhere(con, tipo, c, p, estado, diasAVencer(p), textos));
            e.parametros.put("DESDE", desde != null ? desde : Date.valueOf("1900-01-01"));
            e.parametros.put("HASTA", hasta != null ? hasta : Date.valueOf("2999-12-31"));
            e.parametros.put("DIAS_VIGENCIA", String.valueOf(DIAS_VIGENCIA));
        }
        e.parametros.put("PERIODO", periodoTexto(desde, hasta));
        e.parametros.put("FILTROS_TXT", textos.isEmpty() ? "Sin filtros adicionales" : String.join("  ·  ", textos));
        e.parametros.put("GENERADO_POR", generadoPor);
        e.parametros.put("LOGO", rutaLogo == null ? "" : rutaLogo);
        e.nombrePdf = "informe_" + tipo + "_" + (resumido ? "resumido" : "detallado") + "_"
                + (desde != null ? fmt2(desde) : "inicio") + "_a_" + (hasta != null ? fmt2(hasta) : "hoy") + ".pdf";
        return e;
    }

    private static String periodoTexto(Date desde, Date hasta) {
        if (desde != null && hasta != null) return "Del " + fmt(desde) + " al " + fmt(hasta);
        if (desde != null) return "Desde el " + fmt(desde);
        if (hasta != null) return "Hasta el " + fmt(hasta);
        return "Todas las fechas";
    }

    // Detalle

    private static void construirDetalle(Connection con, Map<String, String> p, TipoCfg c, Map<String, Campo> porKey,
                                         List<Campo> elegidos, String from, Date desde, Date hasta, Resultado r)
            throws SQLException, ErrorInforme {
        StringBuilder sel = new StringBuilder();
        for (int i = 0; i < elegidos.size(); i++) {
            if (i > 0) sel.append(", ");
            sel.append(elegidos.get(i).expr).append(" AS c").append(i);
        }
        String sql = "SELECT " + sel + from + " ORDER BY " + orden(p, c, porKey) + " LIMIT " + (MAX_FILAS + 1);

        BigDecimal[] sumas = new BigDecimal[elegidos.size()];
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            asignarFechas(ps, desde, hasta);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    if (r.registros >= MAX_FILAS) throw new ErrorInforme(
                            "El informe supera " + MAX_FILAS + " filas. Acotá el período o aplicá más filtros.");
                    Map<String, Object> fila = new HashMap<>();
                    for (int i = 0; i < elegidos.size(); i++) {
                        Campo f = elegidos.get(i);
                        Object v = rs.getObject(i + 1);
                        fila.put("c" + i, formatear(f, v));
                        if (f.total && v instanceof Number) {
                            BigDecimal b = new BigDecimal(v.toString());
                            sumas[i] = sumas[i] == null ? b : sumas[i].add(b);
                        }
                    }
                    r.filas.add(fila);
                    r.registros++;
                }
            }
        }
        List<Col> cols = new ArrayList<>();
        for (int i = 0; i < elegidos.size(); i++) {
            Campo f = elegidos.get(i);
            Col col = new Col();
            col.label = f.label;
            col.peso = peso(f);
            col.align = alinear(f);
            if (sumas[i] != null) col.total = numero(sumas[i], f.cat);
            cols.add(col);
        }
        r.jrxml = Plantilla.generar(cols, r.parametros);
    }

    // Resumen (agrupado)

    private static void construirResumen(Connection con, Map<String, String> p, TipoCfg c, Map<String, Campo> porKey,
                                         List<Campo> elegidos, String from, Date desde, Date hasta, List<String> textos, Resultado r)
            throws SQLException, ErrorInforme {
        Campo g = porKey.get(def(p.get("agrupar")));
        if (g == null || !g.agrupable) {
            // por defecto: el primer campo agrupable segun un orden de preferencia
            g = null;
            for (String k : new String[]{"estado", "objetivo", "vigencia", "evaluador", "tipo", "alumno"}) {
                Campo f = porKey.get(k);
                if (f != null && f.agrupable) { g = f; break; }
            }
            if (g == null) for (Campo f : porKey.values()) if (f.agrupable && !"mes".equals(f.key)) { g = f; break; }
            if (g == null) g = porKey.get("mes");
        }
        if (g == null) throw new ErrorInforme("Este informe no tiene campos por los que agrupar");

        String calculo = def(p.get("calculo")).toUpperCase();
        boolean promedioSolo = "PROMEDIO".equals(calculo);
        boolean totalSolo = "TOTAL".equals(calculo);
        boolean ambos = "AMBOS".equals(calculo);
        List<Campo> nums = new ArrayList<>();
        for (Campo f : elegidos) if (f.numerico && !f.key.equals(g.key)) nums.add(f);

        StringBuilder sel = new StringBuilder(g.expr + " AS g, COUNT(*) AS n");
        for (int i = 0; i < nums.size(); i++) {
            sel.append(", AVG(").append(nums.get(i).expr).append(") AS a").append(i);
            sel.append(", SUM(").append(nums.get(i).expr).append(") AS s").append(i);
        }
        String sql = "SELECT " + sel + from + " GROUP BY " + g.expr + " ORDER BY " + g.expr;

        List<Col> cols = new ArrayList<>();
        Col cg = new Col(); cg.label = g.label; cg.peso = 2.0; cg.align = "Left"; cols.add(cg);
        Col cn = new Col(); cn.label = "Cantidad"; cn.peso = 1.0; cn.align = "Center"; cols.add(cn);
        List<int[]> map = new ArrayList<>();   // [indice num, 0=prom|1=suma]
        for (int i = 0; i < nums.size(); i++) {
            Campo nf = nums.get(i);
            // sin eleccion explicita: promedio siempre; total solo si tiene sentido sumarlo (montos)
            boolean prom = !totalSolo;
            boolean tot = totalSolo || ambos || (!promedioSolo && nf.total);
            if (prom) { Col x = new Col(); x.label = "Promedio de " + minus(nums.get(i).label); x.peso = 1.3; x.align = "Right"; cols.add(x); map.add(new int[]{i, 0}); }
            if (tot)  { Col x = new Col(); x.label = "Total de " + minus(nums.get(i).label);    x.peso = 1.3; x.align = "Right"; cols.add(x); map.add(new int[]{i, 1}); }
        }
        BigDecimal[] sumasCol = new BigDecimal[cols.size()];
        long totalN = 0;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            asignarFechas(ps, desde, hasta);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> fila = new HashMap<>();
                    String gv = formatear(g, rs.getObject("g"));
                    fila.put("c0", "-".equals(gv) ? "(sin dato)" : gv);
                    long n = rs.getLong("n");
                    totalN += n;
                    fila.put("c1", String.valueOf(n));
                    for (int k = 0; k < map.size(); k++) {
                        int idx = map.get(k)[0];
                        boolean esSuma = map.get(k)[1] == 1;
                        BigDecimal v = rs.getBigDecimal((esSuma ? "s" : "a") + idx);
                        fila.put("c" + (k + 2), v == null ? "-" : numero(v, esSuma ? nums.get(idx).cat : "NUM"));
                        if (esSuma && v != null) {
                            sumasCol[k + 2] = sumasCol[k + 2] == null ? v : sumasCol[k + 2].add(v);
                        }
                    }
                    r.filas.add(fila);
                    r.registros++;
                }
            }
        }
        cn.total = String.valueOf(totalN);
        for (int k = 0; k < map.size(); k++) {
            if (sumasCol[k + 2] != null) cols.get(k + 2).total = numero(sumasCol[k + 2], nums.get(map.get(k)[0]).cat);
        }
        textos.add("Agrupado por: " + g.label);
        r.jrxml = Plantilla.generar(cols, r.parametros);
        r.registros = (int) totalN;   // "Total de registros" = registros reales incluidos
    }

    // Seguimiento (cumplimiento diario)

    private static void construirSeguimiento(Connection con, Map<String, String> p, Date desde, Date hasta,
                                             boolean resumido, List<Campo> elegidos, List<String> textos, Resultado r)
            throws SQLException, ErrorInforme {
        LocalDate hoy = LocalDate.now();
        LocalDate d = desde != null ? desde.toLocalDate() : hoy.minusDays(29);
        LocalDate h = hasta != null ? hasta.toLocalDate() : hoy;
        if (d.isAfter(h)) throw new ErrorInforme("La fecha 'desde' no puede ser posterior a 'hasta'");
        if (ChronoUnit.DAYS.between(d, h) > MAX_DIAS_SEGUIMIENTO) {
            throw new ErrorInforme("El informe de cumplimiento admite como máximo " + MAX_DIAS_SEGUIMIENTO + " días de rango");
        }
        r.parametros.put("_desde", Date.valueOf(d));
        r.parametros.put("_hasta", Date.valueOf(h));

        String filtroAlumno = armarWhere(con, "seguimiento", cfg("seguimiento"), p, "", 7, textos);
        String filtroTipo = filtroTipoSeguimiento(p, textos);

        String cte = "WITH dias AS (SELECT g::date AS fecha FROM generate_series(?::date, LEAST(?::date, CURRENT_DATE), INTERVAL '1 day') g), "
            + cteTipo("entrenamiento", "ENTRENAMIENTO", "planes_entrenamiento", "id_plan_entrenamiento", "detalle_plan_entrenamiento",
                      "d.dia_semana = EXTRACT(ISODOW FROM di.fecha)::int", filtroAlumno) + ", "
            + cteTipo("nutricion", "NUTRICION", "planes_nutricionales", "id_plan_nutricional", "detalle_plan_nutricional",
                      "(d.dia_semana = EXTRACT(ISODOW FROM di.fecha)::int OR d.dia_semana IS NULL)", filtroAlumno) + ", "
            + "todo AS (SELECT * FROM entrenamiento UNION ALL SELECT * FROM nutricion) ";

        String sql;
        if (resumido) {
            sql = cte + "SELECT a.nombre || ' ' || a.apellido AS alumno, "
                + "CASE t.tipo WHEN 'ENTRENAMIENTO' THEN 'Entrenamiento' ELSE 'Alimentación' END AS tipo, "
                + "SUM(t.planificados)::bigint AS planificados, SUM(t.cumplidos)::bigint AS cumplidos, NULL::date AS fecha "
                + "FROM todo t JOIN alumnos a ON a.id_alumno = t.id_alumno WHERE t.planificados > 0" + filtroTipo
                + " GROUP BY a.id_alumno, a.nombre, a.apellido, t.tipo ORDER BY a.apellido, a.nombre, t.tipo";
        } else {
            sql = cte + "SELECT a.nombre || ' ' || a.apellido AS alumno, "
                + "CASE t.tipo WHEN 'ENTRENAMIENTO' THEN 'Entrenamiento' ELSE 'Alimentación' END AS tipo, "
                + "t.planificados::bigint AS planificados, t.cumplidos::bigint AS cumplidos, t.fecha AS fecha "
                + "FROM todo t JOIN alumnos a ON a.id_alumno = t.id_alumno WHERE t.planificados > 0" + filtroTipo
                + " ORDER BY t.fecha, a.apellido, a.nombre, t.tipo";
        }

        // Campos a mostrar (en resumen no existe la fecha)
        List<Campo> mostrar = new ArrayList<>();
        for (Campo f : elegidos) if (!(resumido && "fecha".equals(f.key))) mostrar.add(f);
        if (mostrar.isEmpty()) throw new ErrorInforme("Elegí al menos un campo para el informe");

        long totPlan = 0, totCump = 0;
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(d));
            ps.setDate(2, Date.valueOf(h));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    if (r.registros >= MAX_FILAS) throw new ErrorInforme("El informe supera " + MAX_FILAS + " filas. Acotá el período.");
                    long pl = rs.getLong("planificados"), cu = rs.getLong("cumplidos");
                    totPlan += pl; totCump += cu;
                    Map<String, Object> fila = new HashMap<>();
                    for (int i = 0; i < mostrar.size(); i++) {
                        String k = mostrar.get(i).key, v;
                        switch (k) {
                            case "fecha": Date fd = rs.getDate("fecha"); v = fd == null ? "-" : sdf.format(fd); break;
                            case "alumno": v = rs.getString("alumno"); break;
                            case "tipo": v = rs.getString("tipo"); break;
                            case "planificados": v = String.valueOf(pl); break;
                            case "cumplidos": v = String.valueOf(cu); break;
                            default: v = porcentaje(cu, pl);
                        }
                        fila.put("c" + i, v);
                    }
                    r.filas.add(fila);
                    r.registros++;
                }
            }
        }
        List<Col> cols = new ArrayList<>();
        for (Campo f : mostrar) {
            Col col = new Col();
            col.label = f.label;
            col.peso = "alumno".equals(f.key) ? 2.2 : 1.2;
            col.align = "alumno".equals(f.key) ? "Left" : "Center";
            if ("planificados".equals(f.key)) col.total = String.valueOf(totPlan);
            if ("cumplidos".equals(f.key)) col.total = String.valueOf(totCump);
            if ("porcentaje".equals(f.key)) col.total = porcentaje(totCump, totPlan);
            cols.add(col);
        }
        r.jrxml = Plantilla.generar(cols, r.parametros);
    }

    private static String cteTipo(String nombre, String tipo, String tablaPlan, String pk, String tablaDet,
                                  String diaCond, String filtroAlumno) {
        return nombre + " AS (SELECT a.id_alumno, di.fecha, '" + tipo + "'::text AS tipo, "
            + "(SELECT COUNT(*) FROM " + tablaDet + " d WHERE d." + pk + " = pl.id_plan AND " + diaCond + ") AS planificados, "
            + "(SELECT COUNT(*) FROM seguimiento_diario s JOIN " + tablaDet + " d ON d.id_detalle = s.id_detalle AND d." + pk
            + " = pl.id_plan WHERE s.id_alumno = a.id_alumno AND s.tipo = '" + tipo + "' AND s.fecha = di.fecha "
            + "AND s.cumplido = true AND " + diaCond + ") AS cumplidos "
            + "FROM alumnos a CROSS JOIN dias di JOIN LATERAL (SELECT p." + pk + " AS id_plan, p.fecha_asignacion::date AS desde "
            + "FROM " + tablaPlan + " p WHERE p.id_alumno = a.id_alumno AND p.activo = true AND p.fecha_asignacion::date <= di.fecha "
            + "ORDER BY p.fecha_asignacion DESC, p." + pk + " DESC LIMIT 1) pl ON di.fecha <= pl.desde + " + DIAS_VIGENCIA
            + " WHERE 1 = 1" + filtroAlumno + ")";
    }

    private static String porcentaje(long cumplidos, long planificados) {
        return planificados == 0 ? "-" : Math.round(100.0 * cumplidos / planificados) + "%";
    }

    // Filtros

    private static void filtrosPagos(String estado, int dias, StringBuilder w, List<String> t) {
        if (!ESTADOS_PAGO.contains(estado)) return;
        switch (estado) {
            case "PAGADO": w.append(" AND p.estado = 'PAGADO'"); t.add("Estado: Pagado"); break;
            case "PENDIENTE": w.append(" AND p.estado = 'PENDIENTE'"); t.add("Estado: Pendiente"); break;
            case "VENCIDO":
                w.append(" AND (p.estado = 'VENCIDO' OR (p.estado = 'PENDIENTE' AND p.fecha_vencimiento < CURRENT_DATE))");
                t.add("Estado: Vencido");
                break;
            default:
                w.append(" AND p.estado = 'PENDIENTE' AND p.fecha_vencimiento BETWEEN CURRENT_DATE AND CURRENT_DATE + ").append(dias);
                t.add("Pagos a vencer en los próximos " + dias + " días");
        }
    }

    private static void filtroEstadoPlan(String estado, String a, StringBuilder w, List<String> t) {
        if (!ESTADOS_PLAN.contains(estado)) return;
        String asig = a + ".fecha_asignacion::date";
        switch (estado) {
            case "ACTIVO": w.append(" AND ").append(a).append(".activo = true"); t.add("Estado: Activo"); break;
            case "INACTIVO": w.append(" AND ").append(a).append(".activo = false"); t.add("Estado: Inactivo"); break;
            case "VIGENTE":
                w.append(" AND ").append(a).append(".activo = true AND CURRENT_DATE BETWEEN ").append(asig)
                 .append(" AND ").append(asig).append(" + ").append(DIAS_VIGENCIA);
                t.add("Plan vigente");
                break;
            default:
                w.append(" AND CURRENT_DATE > ").append(asig).append(" + ").append(DIAS_VIGENCIA);
                t.add("Plan vencido");
        }
    }

    private static void filtroEnum(Map<String, String> p, String param, String columna, String etiqueta,
                                   StringBuilder w, List<String> t) {
        String v = def(p.get(param)).trim();
        if (v.isEmpty() || !ENUM_OK.matcher(v).matches()) return;
        w.append(" AND ").append(columna).append("::text = '").append(v).append("'");
        t.add(etiqueta + ": " + v.replace('_', ' '));
    }

    private static String nombreAlumno(Connection con, int id) {
        try (PreparedStatement ps = con.prepareStatement("SELECT nombre || ' ' || apellido FROM alumnos WHERE id_alumno = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return rs.getString(1); }
        } catch (SQLException ignore) { }
        return "#" + id;
    }

    private static String orden(Map<String, String> p, TipoCfg c, Map<String, Campo> porKey) {
        Campo o = porKey.get(def(p.get("orden")));
        String dir = "desc".equalsIgnoreCase(def(p.get("dir"))) ? " DESC" : " ASC";
        if (o != null) return o.expr + dir + " NULLS LAST";
        Campo pk = null;
        for (Campo f : porKey.values()) if (f.pk) { pk = f; break; }
        return (c.fechaExpr != null ? c.fechaExpr + " ASC NULLS LAST, " : "") + (pk != null ? pk.expr : "1");
    }

    private static void asignarFechas(PreparedStatement ps, Date desde, Date hasta) throws SQLException {
        int i = 1;
        if (desde != null) ps.setDate(i++, desde);
        if (hasta != null) ps.setDate(i, hasta);
    }

    // Formato de valores

    private static final DecimalFormatSymbols SIMBOLOS = new DecimalFormatSymbols(new Locale("es", "PY"));

    private static String formatear(Campo f, Object v) {
        if (v == null) return "-";
        switch (f.cat) {
            case "DATE": return v instanceof Date ? new SimpleDateFormat("dd/MM/yyyy").format((Date) v) : v.toString();
            case "TS":   return v instanceof Timestamp ? new SimpleDateFormat("dd/MM/yyyy HH:mm").format((Timestamp) v) : v.toString();
            case "BOOL": {
                boolean b = v instanceof Boolean ? (Boolean) v : "t".equals(v.toString());
                return "activo".equals(f.key) ? (b ? "Activo" : "Inactivo") : (b ? "Sí" : "No");
            }
            case "INT":  return f.pk || f.key.startsWith("id") ? v.toString() : numero(new BigDecimal(v.toString()), "INT");
            case "NUM":  return numero(new BigDecimal(v.toString()), "NUM");
            case "ENUM": return humanizar(v.toString());
            default: {
                String s = v.toString().trim();
                return s.isEmpty() ? "-" : s;
            }
        }
    }

    private static String numero(BigDecimal v, String cat) {
        DecimalFormat df = new DecimalFormat("INT".equals(cat) ? "#,##0" : "#,##0.##", SIMBOLOS);
        return df.format(v);
    }

    private static String humanizar(String s) {
        StringBuilder sb = new StringBuilder();
        for (String w : s.replace('_', ' ').toLowerCase().split(" ")) {
            if (w.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return sb.toString();
    }

    private static String minus(String s) { return s.isEmpty() ? s : Character.toLowerCase(s.charAt(0)) + s.substring(1); }

    private static double peso(Campo f) {
        if (f.pk) return 0.55;
        switch (f.cat) {
            case "BOOL": return 0.9;
            case "DATE": return 1.0;
            case "TS":   return 1.2;
            case "INT":
            case "NUM":  return 0.95;
            case "ENUM": return 1.25;
            default:
        }
        String k = f.key;
        if (k.equals("alumno") || k.equals("nombre") || k.equals("descripcion") || k.equals("direccion") || k.equals("email")) return 2.0;
        if (k.startsWith("restricciones") || k.equals("observaciones")) return 2.6;
        if (k.startsWith("contacto")) return 1.6;
        return 1.2;
    }

    private static String alinear(Campo f) {
        if (f.pk) return "Center";
        switch (f.cat) {
            case "NUM": case "INT": return f.total ? "Right" : "Center";
            case "DATE": case "TS": case "BOOL": case "ENUM": return "Center";
            default: return "Left";
        }
    }

    // Utilidades

    private static Date parseFecha(String s) throws ErrorInforme {
        if (s == null || s.trim().isEmpty()) return null;
        try { return Date.valueOf(s.trim()); }
        catch (IllegalArgumentException e) { throw new ErrorInforme("Formato de fecha inválido. Use yyyy-MM-dd"); }
    }

    private static String fmt(Date d) { return new SimpleDateFormat("dd/MM/yyyy").format(d); }
    private static String fmt2(Date d) { return new SimpleDateFormat("yyyy-MM-dd").format(d); }
    private static String def(String v) { return v == null ? "" : v; }

    private static int entero(String v, int porDefecto) {
        try { return Integer.parseInt(v == null ? "" : v.trim()); } catch (NumberFormatException e) { return porDefecto; }
    }

    private static Set<String> setDe(String... v) {
        Set<String> s = new HashSet<>();
        for (String x : v) s.add(x);
        return s;
    }

    // Plantilla JRXML

    static class Col {
        String label, align = "Left", total;
        double peso = 1.0;
    }

    /** Genera el JRXML con una columna por campo elegido. Todos los campos son String ya formateados. */
    static class Plantilla {

        static String generar(List<Col> cols, Map<String, Object> parametros) {
            int n = cols.size();
            boolean horizontal = n > 5;
            int ancho = horizontal ? 782 : 535;
            int fuente = n <= 6 ? 9 : (n <= 9 ? 8 : 7);

            double suma = 0;
            for (Col c : cols) suma += c.peso;
            int[] w = new int[n];
            int usado = 0;
            for (int i = 0; i < n; i++) {
                w[i] = (int) Math.floor(ancho * cols.get(i).peso / suma);
                usado += w[i];
            }
            w[n - 1] += ancho - usado;   // el resto va a la ultima columna

            StringBuilder s = new StringBuilder();
            s.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            s.append("<jasperReport xmlns=\"http://jasperreports.sourceforge.net/jasperreports\"\n");
            s.append("              xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\n");
            s.append("              xsi:schemaLocation=\"http://jasperreports.sourceforge.net/jasperreports http://jasperreports.sourceforge.net/xsd/jasperreport.xsd\"\n");
            s.append("              name=\"InformeDinamico\" ");
            s.append(horizontal ? "pageWidth=\"842\" pageHeight=\"595\" orientation=\"Landscape\"" : "pageWidth=\"595\" pageHeight=\"842\"");
            s.append(" columnWidth=\"").append(ancho).append("\" leftMargin=\"30\" rightMargin=\"30\" topMargin=\"30\" bottomMargin=\"30\"");
            s.append(" whenNoDataType=\"AllSectionsNoDetail\">\n\n");

            for (String p : new String[]{"TITULO", "PERIODO", "FILTROS_TXT", "GENERADO_POR", "LOGO", "TOTAL_TXT"}) {
                s.append("    <parameter name=\"").append(p).append("\" class=\"java.lang.String\"/>\n");
            }
            s.append("\n");
            for (int i = 0; i < n; i++) s.append("    <field name=\"c").append(i).append("\" class=\"java.lang.String\"/>\n");

            // Titulo
            s.append("\n    <title>\n        <band height=\"94\">\n");
            s.append("            <image scaleImage=\"RetainShape\" hAlign=\"Left\" vAlign=\"Middle\" onErrorType=\"Blank\">\n");
            s.append("                <reportElement x=\"0\" y=\"0\" width=\"56\" height=\"56\"/>\n");
            s.append("                <imageExpression><![CDATA[$P{LOGO}]]></imageExpression>\n            </image>\n");
            s.append(texto("staticText", 0, 0, ancho, 24, "Center", 16, true, false, "GymManagerPro", null));
            s.append(texto("textField", 0, 26, ancho, 20, "Center", 13, true, false, null, "$P{TITULO}"));
            s.append(texto("textField", 0, 50, ancho, 16, "Center", 9, false, false, null, "\"Período: \" + $P{PERIODO}"));
            s.append(texto("textField", 0, 68, ancho, 14, "Center", 8, false, true, null, "\"Filtros: \" + $P{FILTROS_TXT}"));
            s.append("            <line>\n                <reportElement x=\"0\" y=\"88\" width=\"").append(ancho).append("\" height=\"1\"/>\n            </line>\n");
            s.append("        </band>\n    </title>\n\n");

            // Encabezado de columnas
            s.append("    <columnHeader>\n        <band height=\"30\">\n");
            int x = 0;
            for (int i = 0; i < n; i++) {
                s.append("            <staticText>\n");
                s.append("                <reportElement x=\"").append(x).append("\" y=\"0\" width=\"").append(w[i]).append("\" height=\"30\" backcolor=\"#E8E8E8\" mode=\"Opaque\"/>\n");
                s.append("                <box><bottomPen lineWidth=\"0.5\"/></box>\n");
                s.append("                <textElement textAlignment=\"").append(cols.get(i).align.equals("Right") ? "Center" : cols.get(i).align)
                 .append("\" verticalAlignment=\"Middle\"><font size=\"").append(fuente).append("\" isBold=\"true\"/></textElement>\n");
                s.append("                <text><![CDATA[").append(cols.get(i).align.equals("Left") ? " " : "").append(cols.get(i).label).append("]]></text>\n");
                s.append("            </staticText>\n");
                x += w[i];
            }
            s.append("        </band>\n    </columnHeader>\n\n");

            // Detalle
            s.append("    <detail>\n        <band height=\"20\">\n");
            x = 0;
            for (int i = 0; i < n; i++) {
                s.append("            <textField isStretchWithOverflow=\"true\" isBlankWhenNull=\"true\">\n");
                s.append("                <reportElement stretchType=\"RelativeToTallestObject\" x=\"").append(x).append("\" y=\"0\" width=\"").append(w[i]).append("\" height=\"20\"/>\n");
                s.append("                <box topPadding=\"2\" bottomPadding=\"2\" leftPadding=\"3\" rightPadding=\"3\"><bottomPen lineWidth=\"0.25\" lineColor=\"#DDDDDD\"/></box>\n");
                s.append("                <textElement textAlignment=\"").append(cols.get(i).align).append("\" verticalAlignment=\"Middle\"><font size=\"").append(fuente - 1 < 7 ? 7 : fuente - 1).append("\"/></textElement>\n");
                s.append("                <textFieldExpression><![CDATA[$F{c").append(i).append("}]]></textFieldExpression>\n");
                s.append("            </textField>\n");
                x += w[i];
            }
            s.append("        </band>\n    </detail>\n\n");

            // Pie de pagina
            s.append("    <pageFooter>\n        <band height=\"20\">\n");
            s.append(texto("textField", 0, 0, ancho, 16, "Center", 7, false, true, null,
                    "\"Generado por: \" + $P{GENERADO_POR} + \"  |  \" + new java.text.SimpleDateFormat(\"dd/MM/yyyy HH:mm\").format(new java.util.Date()) + \"  |  GymManagerPro  |  Pág. \" + $V{PAGE_NUMBER}"));
            s.append("        </band>\n    </pageFooter>\n\n");

            // Resumen: totales + mensaje sin datos
            s.append("    <summary>\n        <band height=\"60\">\n");
            s.append("            <line>\n                <reportElement x=\"0\" y=\"0\" width=\"").append(ancho).append("\" height=\"1\"/>\n            </line>\n");
            boolean hayTotales = false;
            x = 0;
            for (int i = 0; i < n; i++) {
                if (cols.get(i).total != null) {
                    hayTotales = true;
                    s.append(texto("textField", x, 6, w[i], 18, cols.get(i).align.equals("Left") ? "Left" : cols.get(i).align, fuente, true, false, null,
                            "\"" + cols.get(i).total.replace("\\", "\\\\").replace("\"", "\\\"") + "\""));
                }
                x += w[i];
            }
            s.append(texto("textField", 0, 28, ancho, 18, "Left", 10, true, false, null, "$P{TOTAL_TXT}"));
            s.append("            <textField>\n");
            s.append("                <reportElement x=\"0\" y=\"44\" width=\"").append(ancho).append("\" height=\"16\">\n");
            s.append("                    <printWhenExpression><![CDATA[$V{REPORT_COUNT}.intValue() == 0]]></printWhenExpression>\n");
            s.append("                </reportElement>\n");
            s.append("                <textElement textAlignment=\"Center\"><font size=\"10\" isItalic=\"true\"/></textElement>\n");
            s.append("                <textFieldExpression><![CDATA[\"No se encontraron registros con los filtros seleccionados.\"]]></textFieldExpression>\n");
            s.append("            </textField>\n");
            s.append("        </band>\n    </summary>\n\n</jasperReport>\n");
            return s.toString();
        }

        private static String texto(String tipo, int x, int y, int w, int h, String align, int size, boolean bold,
                                    boolean italic, String fijo, String expr) {
            StringBuilder s = new StringBuilder();
            s.append("            <").append(tipo).append(">\n");
            s.append("                <reportElement x=\"").append(x).append("\" y=\"").append(y).append("\" width=\"").append(w).append("\" height=\"").append(h).append("\"/>\n");
            s.append("                <textElement textAlignment=\"").append(align).append("\"><font size=\"").append(size).append("\"");
            if (bold) s.append(" isBold=\"true\"");
            if (italic) s.append(" isItalic=\"true\"");
            s.append("/></textElement>\n");
            if (fijo != null) s.append("                <text><![CDATA[").append(fijo).append("]]></text>\n");
            else s.append("                <textFieldExpression><![CDATA[").append(expr).append("]]></textFieldExpression>\n");
            s.append("            </").append(tipo).append(">\n");
            return s.toString();
        }
    }
}
