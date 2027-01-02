package com.tuusuario.utntracker.service;

import com.tuusuario.utntracker.domain.Materia;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lee el plan para los tests: el que carga la app (las migraciones V2 y V4) y la tabla de referencia (plan-2023.csv). */
public final class PlanDeEstudios {

    /** Lo que pide una materia, con las correlativas identificadas por id. */
    record Fila(String nombre, Set<Integer> cursadas, Set<Integer> aprobadas, Set<Integer> aprobadasParaRendir) {}

    private static final Pattern MATERIA = Pattern.compile(
            "(?m)^\\((\\d+), '([^']+)', (\\d), (\\d), (TRUE|FALSE), (TRUE|FALSE), (TRUE|FALSE), (\\d+)\\)");
    private static final Pattern CORRELATIVA = Pattern.compile("\\((\\d+), (\\d+), '(CURSAR|APROBAR|RENDIR)'\\)");
    private static final Pattern NO_SE_DICTAN = Pattern.compile("SET se_dicta = FALSE WHERE id IN \\(([^)]+)\\)");

    private PlanDeEstudios() {}

    /** Las materias tal como quedan al aplicar las migraciones, con sus correlativas enlazadas. */
    public static Map<Integer, Materia> deLaApp() {
        String sql = leer("/db/migration/V2__plan_2023.sql")
                + leer("/db/migration/V4__rendir_proyecto_final.sql");
        Map<Integer, Materia> plan = new TreeMap<>();

        for (Matcher m = MATERIA.matcher(sql); m.find(); ) {
            var materia = new Materia();
            materia.setId(Integer.valueOf(m.group(1)));
            materia.setNombre(m.group(2));
            materia.setAnio(Integer.valueOf(m.group(3)));
            materia.setCuatrimestre(Integer.valueOf(m.group(4)));
            materia.setEsElectiva(Boolean.valueOf(m.group(7)));
            materia.setCreditos(Integer.valueOf(m.group(8)));
            plan.put(materia.getId(), materia);
        }
        for (Matcher m = CORRELATIVA.matcher(sql); m.find(); ) {
            Materia materia = plan.get(Integer.valueOf(m.group(1)));
            Materia correlativa = plan.get(Integer.valueOf(m.group(2)));
            switch (m.group(3)) {
                case "CURSAR"  -> materia.getCorrelativasCursar().add(correlativa);
                case "APROBAR" -> materia.getCorrelativasAprobar().add(correlativa);
                case "RENDIR"  -> materia.getCorrelativasRendir().add(correlativa);
                default -> throw new IllegalStateException("Tipo de correlatividad desconocido: " + m.group(3));
            }
        }
        for (Matcher m = NO_SE_DICTAN.matcher(sql); m.find(); ) {
            for (String id : m.group(1).split(", ")) plan.get(Integer.valueOf(id)).setSeDicta(false);
        }
        return plan;
    }

    static Map<Integer, Fila> deReferencia() {
        Map<Integer, Fila> filas = new TreeMap<>();
        leer("/plan-2023.csv").lines()
                .filter(linea -> Character.isDigit(linea.charAt(0)))
                .map(linea -> linea.split(";", -1))
                .forEach(c -> filas.put(Integer.valueOf(c[0]), new Fila(c[1], ids(c[2]), ids(c[3]), ids(c[4]))));
        return filas;
    }

    static Fila fila(Materia m) {
        return new Fila(m.getNombre(), ids(m.getCorrelativasCursar()),
                ids(m.getCorrelativasAprobar()), ids(m.getCorrelativasRendir()));
    }

    private static Set<Integer> ids(String celda) {
        List<Integer> ids = new ArrayList<>();
        for (String id : celda.split(" ")) if (!id.isBlank()) ids.add(Integer.valueOf(id));
        return new TreeSet<>(ids);
    }

    private static Set<Integer> ids(Set<Materia> materias) {
        return new TreeSet<>(materias.stream().map(Materia::getId).toList());
    }

    private static String leer(String recurso) {
        try (InputStream in = PlanDeEstudios.class.getResourceAsStream(recurso)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
