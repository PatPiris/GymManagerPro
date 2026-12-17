package ia;

import DAO.ReglaIaDAO;
import modelo.AlumnoModelo;
import modelo.EjercicioModelo;
import modelo.ReglaIaModelo;
import modelo.PlanSemanalModelo;
import org.json.JSONArray;
import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Motor de generación de planes de entrenamiento y nutrición usando la API de Gemini.
 * Genera plan de entrenamiento + plan nutricional semanal (7 días) adaptado a Paraguay.
 */
public class MotorIA {

    private static final Logger LOGGER = Logger.getLogger(MotorIA.class.getName());

    private static final String GEMINI_MODEL_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=";

    /** Dias que debe traer el plan nutricional semanal. */
    private static final int DIAS_SEMANA = 7;
    /** Veces que se llama a la IA si el plan nutricional llega incompleto. */
    private static final int MAX_INTENTOS = 2;

    public MotorIA() {}

    // API pública

    public PlanGenerado generarPlan(AlumnoModelo alumno,
                                    List<EjercicioModelo> ejerciciosDisponibles) throws MotorIAException {

        validarAlumno(alumno);
        String apiKey = obtenerApiKey();

        ReglaIaModelo regla = obtenerRegla(alumno.getObjetivo());
        MacrosCalculados macros = calcularMacros(regla, alumno);

        String prompt = construirPrompt(alumno, ejerciciosDisponibles, macros);
        String payload = construirPayload(prompt);

        // Si la IA devuelve menos de 7 dias completos, se reintenta; si sigue incompleto
        // se avisa con un error claro en lugar de guardar un plan nutricional cortado.
        int diasCompletos = 0;
        MotorIAException ultimoError = null;
        for (int intento = 1; intento <= MAX_INTENTOS; intento++) {
            try {
                String respuestaRaw = llamarApi(apiKey, payload);
                String textoGenerado = extraerTextoDeRespuesta(respuestaRaw);
                String jsonPuro = extraerJSON(textoGenerado);
                PlanGenerado plan = parsearPlanGenerado(jsonPuro);

                diasCompletos = contarDiasCompletos(plan.getPlanSemanal());
                if (diasCompletos >= DIAS_SEMANA) {
                    return plan;
                }
                LOGGER.warning("Plan nutricional incompleto: " + diasCompletos + " de "
                        + DIAS_SEMANA + " dias (intento " + intento + " de " + MAX_INTENTOS + ").");
                ultimoError = null;
            } catch (MotorIAException e) {
                LOGGER.log(Level.WARNING, "Fallo al generar el plan (intento " + intento + " de " + MAX_INTENTOS + ")", e);
                ultimoError = e;
            }
        }
        if (ultimoError != null) throw ultimoError;
        throw new MotorIAException("La IA devolvió el plan nutricional incompleto (" + diasCompletos
                + " de " + DIAS_SEMANA + " días con todas las comidas). Volvé a generar el plan.");
    }

    /** Cuenta los dias distintos que traen las 5 comidas con texto. */
    private int contarDiasCompletos(List<PlanSemanalModelo> planSemanal) {
        Set<String> dias = new HashSet<>();
        for (PlanSemanalModelo ps : planSemanal) {
            String dia = ps.getDia() == null ? "" : ps.getDia().trim().toLowerCase();
            if (dia.isEmpty()) continue;
            if (vacio(ps.getDesayuno()) || vacio(ps.getMediaManana()) || vacio(ps.getAlmuerzo())
                    || vacio(ps.getMerienda()) || vacio(ps.getCena())) continue;
            dias.add(dia);
        }
        return dias.size();
    }

    private static boolean vacio(String v) {
        return v == null || v.trim().isEmpty();
    }

    // Validación

    private void validarAlumno(AlumnoModelo alumno) {
        if (alumno == null) {
            throw new IllegalArgumentException("El alumno no puede ser nulo.");
        }
    }

    private String obtenerApiKey() {
        String key = System.getenv("GEMINI_API_KEY");
        if (key == null || key.trim().isEmpty()) {
            key = leerClaveDeArchivo();
        }
        if (key == null || key.trim().isEmpty() || key.contains("PEGAR_AQUI")) {
            throw new IllegalStateException(
                "No hay API key de Gemini. Cargala en src/main/resources/gemini.properties "
                + "o en la variable de entorno GEMINI_API_KEY.");
        }
        return key.trim();
    }

    private String leerClaveDeArchivo() {
        try (java.io.InputStream in = MotorIA.class.getResourceAsStream("/gemini.properties")) {
            if (in == null) return null;
            java.util.Properties props = new java.util.Properties();
            props.load(in);
            return props.getProperty("GEMINI_API_KEY");
        } catch (java.io.IOException e) {
            LOGGER.log(Level.WARNING, "No se pudo leer gemini.properties", e);
            return null;
        }
    }

    // Integración con reglas_ia

    private ReglaIaModelo obtenerRegla(String objetivo) {
        try {
            ReglaIaDAO dao = new ReglaIaDAO();
            List<ReglaIaModelo> reglas = dao.listarPorObjetivo(defaultStr(objetivo, "MANTENIMIENTO"));

            for (ReglaIaModelo r : reglas) {
                if (r.isDiasActiva()) return r;
            }
            if (!reglas.isEmpty()) return reglas.get(0);

        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "No se pudo obtener la regla nutricional de la BD. Se usarán defaults.", e);
        }
        return null;
    }

    private MacrosCalculados calcularMacros(ReglaIaModelo regla, AlumnoModelo alumno) {
        double peso   = alumno.getPeso()   != null ? alumno.getPeso().doubleValue()   : 70.0;
        double altura = alumno.getAltura() != null ? alumno.getAltura().doubleValue() : 1.70;

        if (regla == null) {
            LOGGER.warning("Sin regla nutricional: usando macros por defecto.");
            return new MacrosCalculados(2000, "140g", "200g", "65g");
        }

        double tmb = 10 * peso + 6.25 * (altura * 100) - 5 * 25 + 5;
        int calorias = (int) Math.round(tmb * regla.getFactorCalorias().doubleValue());

        String proteinas = String.format("%.0fg", regla.getProteinasPorKg().doubleValue() * peso);
        String carbos    = String.format("%.0fg", regla.getCarbosPorKg().doubleValue()   * peso);
        String grasas    = String.format("%.0fg", regla.getGrasasPorKg().doubleValue()   * peso);

        return new MacrosCalculados(calorias, proteinas, carbos, grasas);
    }

    private static final class MacrosCalculados {
        final int calorias;
        final String proteinas, carbohidratos, grasas;

        MacrosCalculados(int calorias, String proteinas, String carbohidratos, String grasas) {
            this.calorias = calorias;
            this.proteinas = proteinas;
            this.carbohidratos = carbohidratos;
            this.grasas = grasas;
        }
    }

    // Construcción del prompt

    private String construirPrompt(AlumnoModelo alumno, List<EjercicioModelo> ejercicios, MacrosCalculados macros) {
        String nombre         = defaultStr(alumno.getNombre(), "Alumno");
        String apellido       = defaultStr(alumno.getApellido(), "");
        String nombreCompleto = (nombre + " " + apellido).trim();
        String objetivo       = defaultStr(alumno.getObjetivo(), "MANTENIMIENTO");
        String nivel          = defaultStr(alumno.getNivel(), "PRINCIPIANTE");
        int    dias           = (alumno.getDiasDisponibles() != null && alumno.getDiasDisponibles() > 0)
                                    ? alumno.getDiasDisponibles() : 3;
        double peso           = alumno.getPeso()   != null ? alumno.getPeso().doubleValue()   : 70.0;
        double altura         = alumno.getAltura() != null ? alumno.getAltura().doubleValue() : 1.70;

        String listaEjercicios = construirListaEjercicios(ejercicios);

        return new StringBuilder()
            .append("Sos un nutricionista y entrenador personal de Paraguay. Generá un plan para ")
            .append(nombreCompleto).append(" (objetivo: ").append(objetivo)
            .append(", nivel: ").append(nivel).append(", peso: ").append(peso)
            .append("kg, altura: ").append(altura).append("m).\n\n")
            .append("PARTE 1 - RUTINA (").append(dias).append(" días), usando SOLO estos ejercicios:\n")
            .append(listaEjercicios).append("\n")
            .append("PARTE 2 - PLAN NUTRICIONAL SEMANAL (OBLIGATORIO, LOS 7 DÍAS, SIN EXCEPCIÓN):\n")
            .append("Generá el array \"plan_semanal\" con EXACTAMENTE 7 objetos, uno por cada día: ")
            .append("Lunes, Martes, Miércoles, Jueves, Viernes, Sábado, Domingo. ")
            .append("NO OMITAS NINGÚN DÍA. Cada objeto debe tener estos 7 campos, todos con texto (nunca vacío):\n")
            .append("dia, tipo_dia (\"estricto\" para Lun-Vie, \"flexible\" para Sábado, \"libre\" para Domingo), ")
            .append("desayuno, media_manana, almuerzo, merienda, cena.\n")
            .append("REGLAS OBLIGATORIAS DE LA ALIMENTACIÓN:\n")
            .append("1) Cada alimento debe corresponder al momento del día en que se consume en Paraguay. ")
            .append("DESAYUNO y MERIENDA: mate cocido, cocido quemado, café con leche o leche, acompañados de pan, ")
            .append("galleta, chipa, mbejú, tortilla, fruta, yogur o huevo. ")
            .append("NUNCA incluyas en el desayuno ni en la merienda mandioca cocida, arroz, fideos, carne, pollo, ")
            .append("pescado, sopa paraguaya ni guisos: esos alimentos van ÚNICAMENTE en el almuerzo o en la cena.\n")
            .append("2) MEDIA MAÑANA: algo liviano, como una fruta, un yogur o un puñado de maní.\n")
            .append("3) ALMUERZO y CENA: una fuente de proteína (pollo, carne, huevo, pescado como surubí o pacú), ")
            .append("una guarnición (mandioca, arroz, fideos, batata, polenta) y verduras o ensalada.\n")
            .append("4) Toda porción debe llevar una cantidad concreta en gramos, mililitros o unidades: ")
            .append("\"150g de pechuga de pollo\", \"200ml de leche\", \"1 banana mediana\". ")
            .append("Está PROHIBIDO escribir cantidades imprecisas como \"un trozo\", \"una porción\", ")
            .append("\"un pedazo\", \"pequeño\", \"a gusto\" o \"al gusto\".\n")
            .append("5) Está PROHIBIDO usar expresiones vagas como \"sobras\", \"lo que haya\", \"comida casera\", ")
            .append("\"casero\" o \"lo del día anterior\". Nombrá siempre el plato concreto con sus ingredientes.\n")
            .append("6) No incluyas tereré. Las bebidas no se combinan con lácteos en la misma comida.\n")
            .append("7) Usá alimentos disponibles en Paraguay. El sábado y el domingo pueden incluir asado, ")
            .append("chipa guasu o sopa paraguaya, siempre en el almuerzo o la cena.\n")
            .append("Calorías: ").append(macros.calorias).append(" kcal — Proteínas: ").append(macros.proteinas)
            .append(" — Carbohidratos: ").append(macros.carbohidratos).append(" — Grasas: ").append(macros.grasas).append("\n\n")
            .append("Respondé SOLO con este JSON exacto, sin texto extra ni markdown:\n")
            .append("{\n")
            .append("\"alumno\":\"").append(nombreCompleto).append("\",")
            .append("\"objetivo\":\"").append(objetivo).append("\",")
            .append("\"nivel\":\"").append(nivel).append("\",")
            .append("\"calorias_diarias\":").append(macros.calorias).append(",")
            .append("\"macros\":{\"proteinas\":\"").append(macros.proteinas)
            .append("\",\"carbohidratos\":\"").append(macros.carbohidratos)
            .append("\",\"grasas\":\"").append(macros.grasas).append("\"},")
            .append("\"rutina\":[{\"dia\":1,\"tipo\":\"Fuerza\",\"ejercicios\":[{\"idEjercicio\":1,\"nombre\":\"Sentadillas\",\"series\":4,\"repeticiones\":10,\"pesoEstimado\":50.0,\"descanso\":90}]}],")
            .append("\"plan_semanal\":[")
            .append("{\"dia\":\"Lunes\",\"tipo_dia\":\"estricto\",\"desayuno\":\"texto\",\"media_manana\":\"texto\",\"almuerzo\":\"texto\",\"merienda\":\"texto\",\"cena\":\"texto\"},")
            .append("{\"dia\":\"Martes\",\"tipo_dia\":\"estricto\",\"desayuno\":\"texto\",\"media_manana\":\"texto\",\"almuerzo\":\"texto\",\"merienda\":\"texto\",\"cena\":\"texto\"},")
            .append("{\"dia\":\"Miércoles\",\"tipo_dia\":\"estricto\",\"desayuno\":\"texto\",\"media_manana\":\"texto\",\"almuerzo\":\"texto\",\"merienda\":\"texto\",\"cena\":\"texto\"},")
            .append("{\"dia\":\"Jueves\",\"tipo_dia\":\"estricto\",\"desayuno\":\"texto\",\"media_manana\":\"texto\",\"almuerzo\":\"texto\",\"merienda\":\"texto\",\"cena\":\"texto\"},")
            .append("{\"dia\":\"Viernes\",\"tipo_dia\":\"estricto\",\"desayuno\":\"texto\",\"media_manana\":\"texto\",\"almuerzo\":\"texto\",\"merienda\":\"texto\",\"cena\":\"texto\"},")
            .append("{\"dia\":\"Sábado\",\"tipo_dia\":\"flexible\",\"desayuno\":\"texto\",\"media_manana\":\"texto\",\"almuerzo\":\"texto\",\"merienda\":\"texto\",\"cena\":\"texto\"},")
            .append("{\"dia\":\"Domingo\",\"tipo_dia\":\"libre\",\"desayuno\":\"texto\",\"media_manana\":\"texto\",\"almuerzo\":\"texto\",\"merienda\":\"texto\",\"cena\":\"texto\"}")
            .append("],")
            .append("\"nutricion\":{\"desayuno\":\"resumen\",\"almuerzo\":\"resumen\",\"cena\":\"resumen\",\"tips\":\"consejos\"},")
            .append("\"mensaje\":\"mensaje motivacional\"")
            .append("}")
            .toString();
    }

    private String construirListaEjercicios(List<EjercicioModelo> ejercicios) {
        if (ejercicios == null || ejercicios.isEmpty()) {
            return ejerciciosFallback();
        }
        StringBuilder sb = new StringBuilder();
        for (EjercicioModelo ej : ejercicios) {
            sb.append("- ID: ").append(ej.getIdEjercicio())
              .append(", Nombre: ").append(defaultStr(ej.getNombre(), "Sin nombre"))
              .append(", Nivel: ").append(defaultStr(ej.getNivel(), "PRINCIPIANTE"))
              .append(", Grupo muscular: ").append(defaultStr(ej.getGrupoMuscular(), "General"))
              .append(", Objetivo principal: ").append(defaultStr(ej.getObjetivoPrincipal(), "No especificado"));
            String desc = ej.getDescripcion();
            if (desc != null && !desc.isEmpty()) sb.append(", Descripción: ").append(desc);
            sb.append("\n");
        }
        return sb.toString();
    }

    private String ejerciciosFallback() {
        LOGGER.warning("No se recibieron ejercicios. Usando lista de fallback.");
        return "- ID: 1, Nombre: Sentadillas, Nivel: PRINCIPIANTE, Grupo muscular: Piernas, Objetivo principal: Fuerza\n"
             + "- ID: 2, Nombre: Flexiones, Nivel: PRINCIPIANTE, Grupo muscular: Pecho, Objetivo principal: Resistencia\n"
             + "- ID: 3, Nombre: Press de Banca, Nivel: INTERMEDIO, Grupo muscular: Pecho, Objetivo principal: Fuerza\n"
             + "- ID: 4, Nombre: Peso Muerto, Nivel: AVANZADO, Grupo muscular: Espalda, Objetivo principal: Fuerza\n"
             + "- ID: 5, Nombre: Dominadas, Nivel: INTERMEDIO, Grupo muscular: Espalda, Objetivo principal: Fuerza\n"
             + "- ID: 6, Nombre: Curl de Bíceps, Nivel: PRINCIPIANTE, Grupo muscular: Bíceps, Objetivo principal: Hipertrofia\n";
    }

    // Construcción del payload JSON

    private String construirPayload(String prompt) {
        JSONObject part    = new JSONObject().put("text", prompt);
        JSONArray  parts   = new JSONArray().put(part);
        JSONObject content = new JSONObject().put("parts", parts);
        JSONArray  contents= new JSONArray().put(content);
        JSONObject generationConfig = new JSONObject().put("responseMimeType", "application/json");
        return new JSONObject().put("contents", contents)
                               .put("generationConfig", generationConfig)
                               .toString();
    }

    // Llamada HTTP (OkHttp)

    private String llamarApi(String apiKey, String payload) throws MotorIAException {
        try {
            OkHttpClient client = new OkHttpClient.Builder()
                    .connectTimeout(60, TimeUnit.SECONDS)
                    .readTimeout(180, TimeUnit.SECONDS)
                    .writeTimeout(60, TimeUnit.SECONDS)
                    .build();

            MediaType jsonType = MediaType.get("application/json; charset=utf-8");
            RequestBody body = RequestBody.create(payload, jsonType);

            Request request = new Request.Builder()
                    .url(GEMINI_MODEL_URL + apiKey)
                    .post(body)
                    .addHeader("Content-Type", "application/json")
                    .build();

            try (Response response = client.newCall(request).execute()) {
                String responseBody = response.body() != null ? response.body().string() : "";
                if (!response.isSuccessful()) {
                    throw new MotorIAException("Error HTTP " + response.code() + " al llamar a Gemini: " + responseBody);
                }
                return responseBody;
            }
        } catch (MotorIAException e) {
            throw e;
        } catch (Exception e) {
            throw new MotorIAException("Error de red al conectar con Gemini: " + e.getMessage(), e);
        }
    }

    // Procesamiento de respuesta

    private String extraerTextoDeRespuesta(String respuestaRaw) throws MotorIAException {
        try {
            JSONObject root       = new JSONObject(respuestaRaw);
            JSONArray  candidates = root.getJSONArray("candidates");
            if (candidates.length() == 0) throw new MotorIAException("La API de Gemini no devolvió ningún candidato.");
            JSONArray parts = candidates.getJSONObject(0).getJSONObject("content").getJSONArray("parts");
            if (parts.length() == 0) throw new MotorIAException("La respuesta de Gemini no contiene texto.");
            return parts.getJSONObject(0).getString("text");
        } catch (org.json.JSONException e) {
            throw new MotorIAException("Error al parsear la respuesta de Gemini: " + e.getMessage(), e);
        }
    }

    private String extraerJSON(String texto) throws MotorIAException {
        int inicio = texto.indexOf('{');
        int fin    = texto.lastIndexOf('}');
        if (inicio == -1 || fin == -1 || fin < inicio) {
            throw new MotorIAException("No se encontró JSON válido en la respuesta de Gemini: " + texto);
        }
        return texto.substring(inicio, fin + 1);
    }

    // Parseo del plan

    private PlanGenerado parsearPlanGenerado(String jsonStr) throws MotorIAException {
        try {
            JSONObject root = new JSONObject(jsonStr);

            String alumno   = root.optString("alumno", "");
            String objetivo = root.optString("objetivo", "");
            String nivel    = root.optString("nivel", "");
            int calorias    = root.optInt("calorias_diarias", 0);

            JSONObject macrosObj = root.optJSONObject("macros");
            String proteinas     = macrosObj != null ? macrosObj.optString("proteinas",     "0g") : "0g";
            String carbohidratos = macrosObj != null ? macrosObj.optString("carbohidratos", "0g") : "0g";
            String grasas        = macrosObj != null ? macrosObj.optString("grasas",        "0g") : "0g";

            List<DiaRutina> rutina = parsearRutina(root.optJSONArray("rutina"));
            List<PlanSemanalModelo> planSemanal = parsearPlanSemanal(root.optJSONArray("plan_semanal"));

            JSONObject nutricionObj = root.optJSONObject("nutricion");
            String desayuno = nutricionObj != null ? nutricionObj.optString("desayuno", "") : "";
            String almuerzo = nutricionObj != null ? nutricionObj.optString("almuerzo", "") : "";
            String cena     = nutricionObj != null ? nutricionObj.optString("cena",     "") : "";
            String tips     = nutricionObj != null ? nutricionObj.optString("tips",     "") : "";

            String mensaje = root.optString("mensaje", "");

            return new PlanGenerado(alumno, objetivo, nivel, calorias,
                                    proteinas, carbohidratos, grasas,
                                    rutina, planSemanal, desayuno, almuerzo, cena, tips, mensaje);

        } catch (org.json.JSONException e) {
            throw new MotorIAException("Error al parsear el plan generado: " + e.getMessage(), e);
        }
    }

    private List<DiaRutina> parsearRutina(JSONArray rutinaArray) {
        if (rutinaArray == null) return Collections.emptyList();
        List<DiaRutina> rutina = new ArrayList<>();
        for (int i = 0; i < rutinaArray.length(); i++) {
            JSONObject diaObj = rutinaArray.getJSONObject(i);
            int    dia = diaObj.optInt("dia", i + 1);
            String tipo = diaObj.optString("tipo", "Fuerza");
            List<EjercicioPlan> ejercicios = parsearEjercicios(diaObj.optJSONArray("ejercicios"));
            rutina.add(new DiaRutina(dia, tipo, ejercicios));
        }
        return rutina;
    }

    private List<PlanSemanalModelo> parsearPlanSemanal(JSONArray semanalArr) {
        List<PlanSemanalModelo> planSemanal = new ArrayList<>();
        if (semanalArr == null) return planSemanal;
        for (int i = 0; i < semanalArr.length(); i++) {
            JSONObject diaObj = semanalArr.getJSONObject(i);
            PlanSemanalModelo ps = new PlanSemanalModelo();
            ps.setDia(diaObj.optString("dia", ""));
            ps.setTipoDia(diaObj.optString("tipo_dia", "estricto"));
            ps.setDesayuno(diaObj.optString("desayuno", ""));
            ps.setMediaManana(diaObj.optString("media_manana", ""));
            ps.setAlmuerzo(diaObj.optString("almuerzo", ""));
            ps.setMerienda(diaObj.optString("merienda", ""));
            ps.setCena(diaObj.optString("cena", ""));
            planSemanal.add(ps);
        }
        return planSemanal;
    }

    private List<EjercicioPlan> parsearEjercicios(JSONArray ejerciciosArray) {
        if (ejerciciosArray == null) return Collections.emptyList();
        List<EjercicioPlan> lista = new ArrayList<>();
        for (int j = 0; j < ejerciciosArray.length(); j++) {
            JSONObject ejObj = ejerciciosArray.getJSONObject(j);
            lista.add(new EjercicioPlan(
                    ejObj.optInt("idEjercicio", 0),
                    ejObj.optString("nombre", ""),
                    ejObj.optInt("series", 0),
                    ejObj.optInt("repeticiones", 0),
                    ejObj.optDouble("pesoEstimado", 0.0),
                    ejObj.optInt("descanso", 0)
            ));
        }
        return lista;
    }

    // Utilidades

    private static String defaultStr(String value, String defaultValue) {
        return (value != null && !value.isEmpty()) ? value : defaultValue;
    }

    // Excepción personalizada

    public static class MotorIAException extends Exception {
        public MotorIAException(String message) { super(message); }
        public MotorIAException(String message, Throwable cause) { super(message, cause); }
    }

    // Clases de datos (inmutables)

    public static final class PlanGenerado {
        private final String alumno, objetivo, nivel;
        private final int caloriasDiarias;
        private final String proteinas, carbohidratos, grasas;
        private final List<DiaRutina> rutina;
        private final List<PlanSemanalModelo> planSemanal;
        private final String desayuno, almuerzo, cena, tipsNutricion, mensaje;

        public PlanGenerado(String alumno, String objetivo, String nivel, int caloriasDiarias,
                            String proteinas, String carbohidratos, String grasas,
                            List<DiaRutina> rutina, List<PlanSemanalModelo> planSemanal,
                            String desayuno, String almuerzo, String cena,
                            String tipsNutricion, String mensaje) {
            this.alumno = alumno;
            this.objetivo = objetivo;
            this.nivel = nivel;
            this.caloriasDiarias = caloriasDiarias;
            this.proteinas = proteinas;
            this.carbohidratos = carbohidratos;
            this.grasas = grasas;
            this.rutina = Collections.unmodifiableList(new ArrayList<>(rutina));
            this.planSemanal = Collections.unmodifiableList(new ArrayList<>(planSemanal));
            this.desayuno = desayuno;
            this.almuerzo = almuerzo;
            this.cena = cena;
            this.tipsNutricion = tipsNutricion;
            this.mensaje = mensaje;
        }

        public String getAlumno()          { return alumno; }
        public String getObjetivo()        { return objetivo; }
        public String getNivel()           { return nivel; }
        public int    getCaloriasDiarias() { return caloriasDiarias; }
        public String getProteinas()       { return proteinas; }
        public String getCarbohidratos()   { return carbohidratos; }
        public String getGrasas()          { return grasas; }
        public List<DiaRutina> getRutina() { return rutina; }
        public List<PlanSemanalModelo> getPlanSemanal() { return planSemanal; }
        public String getDesayuno()        { return desayuno; }
        public String getAlmuerzo()        { return almuerzo; }
        public String getCena()            { return cena; }
        public String getTipsNutricion()   { return tipsNutricion; }
        public String getMensaje()         { return mensaje; }
    }

    public static final class DiaRutina {
        private final int dia;
        private final String tipo;
        private final List<EjercicioPlan> ejercicios;

        public DiaRutina(int dia, String tipo, List<EjercicioPlan> ejercicios) {
            this.dia = dia;
            this.tipo = tipo;
            this.ejercicios = Collections.unmodifiableList(new ArrayList<>(ejercicios));
        }

        public int    getDia()                     { return dia; }
        public String getTipo()                    { return tipo; }
        public List<EjercicioPlan> getEjercicios() { return ejercicios; }
    }

    public static final class EjercicioPlan {
        private final int idEjercicio, series, repeticiones, descanso;
        private final String nombre;
        private final double pesoEstimado;

        public EjercicioPlan(int idEjercicio, String nombre, int series,
                             int repeticiones, double pesoEstimado, int descanso) {
            this.idEjercicio = idEjercicio;
            this.nombre = nombre;
            this.series = series;
            this.repeticiones = repeticiones;
            this.pesoEstimado = pesoEstimado;
            this.descanso = descanso;
        }

        public int    getIdEjercicio()  { return idEjercicio; }
        public String getNombre()       { return nombre; }
        public int    getSeries()       { return series; }
        public int    getRepeticiones() { return repeticiones; }
        public double getPesoEstimado() { return pesoEstimado; }
        public int    getDescanso()     { return descanso; }
    }
}