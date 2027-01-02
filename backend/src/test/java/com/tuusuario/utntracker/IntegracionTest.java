package com.tuusuario.utntracker;

import com.tuusuario.utntracker.documentos.Fragmento;
import com.tuusuario.utntracker.dto.ProgresoDTO;
import com.tuusuario.utntracker.repository.FragmentoRepository;
import com.tuusuario.utntracker.repository.FragmentoRepository.Clave;
import com.tuusuario.utntracker.repository.UsoAsistenteRepository;
import com.tuusuario.utntracker.service.ProgresoService;
import jakarta.servlet.http.Cookie;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * La app completa contra un PostgreSQL real, en un contenedor que se crea y se borra solo.
 * Que arranque ya prueba algo: Hibernate valida que las entidades coincidan con las migraciones.
 * Sin Docker, estos tests se saltean; en GitHub Actions corren siempre.
 */
@SpringBootTest(properties = {
        "jwt.secret=Y2xhdmUtc29sby1wYXJhLXRlc3RzLWNvbi1iYXN0YW50ZS1sYXJnbw==",
        "app.contrasenas.filtradas-url=http://127.0.0.1:1/", // nadie escucha ahí: los tests no salen a internet
        "spring.datasource.username=se-reemplaza",
        "spring.datasource.password=se-reemplaza"
})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class IntegracionTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(
            DockerImageName.parse("pgvector/pgvector:pg17").asCompatibleSubstituteFor("postgres"));

    @Autowired JdbcClient jdbc;
    @Autowired Flyway flyway;
    @Autowired MockMvc mockMvc;
    @Autowired UsoAsistenteRepository usoAsistente;
    @Autowired FragmentoRepository fragmentos;
    @Autowired ProgresoService progreso;

    @Test
    @DisplayName("en una base vacía, las migraciones crean el esquema y cargan el plan")
    void baseNueva() {
        assertThat(contar(jdbc, "materia")).isEqualTo(61);
        assertThat(contar(jdbc, "correlatividad")).isEqualTo(227);
    }

    @Test
    @DisplayName("todas las tablas quedan con RLS, también la de Flyway")
    void rlsEnTodasLasTablas() {
        var sinRls = jdbc.sql("""
                SELECT relname FROM pg_class
                WHERE relkind = 'r' AND relnamespace = 'public'::regnamespace AND NOT relrowsecurity
                """).query(String.class).list();

        assertThat(sinRls).isEmpty();
    }

    @Test
    @DisplayName("en una base que ya tenía tablas (producción), Flyway no las recrea ni toca los datos")
    void baseAnteriorAFlyway() {
        jdbc.sql("CREATE DATABASE anterior").update();
        var anterior = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl().replace("/" + POSTGRES.getDatabaseName(), "/anterior"),
                POSTGRES.getUsername(), POSTGRES.getPassword());
        new ResourceDatabasePopulator(
                new ClassPathResource("db/migration/V1__esquema.sql"),
                new ClassPathResource("db/migration/V2__plan_2023.sql")).execute(anterior);
        var base = JdbcClient.create(anterior);
        base.sql("INSERT INTO usuario (email, password, nombre) VALUES ('a@example.com', 'x', 'Ana')").update();

        // La misma configuración de la app, apuntando a la otra base
        Flyway.configure().configuration(flyway.getConfiguration()).dataSource(anterior).load().migrate();

        assertThat(contar(base, "usuario")).isEqualTo(1);
        assertThat(contar(base, "materia")).isEqualTo(61);
        assertThat(base.sql("SELECT type FROM flyway_schema_history WHERE version = '2'")
                .query(String.class).single()).isEqualTo("BASELINE");
    }

    @Test
    @DisplayName("los roles de la API de Supabase pierden los permisos, también sobre las tablas futuras")
    void rolesDeSupabase() {
        jdbc.sql("CREATE DATABASE supabase").update();
        var supabase = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl().replace("/" + POSTGRES.getDatabaseName(), "/supabase"),
                POSTGRES.getUsername(), POSTGRES.getPassword());
        var base = JdbcClient.create(supabase);
        for (String rol : List.of("anon", "authenticated", "service_role")) {
            base.sql("CREATE ROLE " + rol).update();
            base.sql("ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON TABLES TO " + rol).update();
        }
        var hastaLaV7 = Flyway.configure().configuration(flyway.getConfiguration()).dataSource(supabase).target("7").load();
        hastaLaV7.migrate();
        assertThat(tablasVisibles(base)).isPositive(); // el punto de partida es el de Supabase

        Flyway.configure().configuration(flyway.getConfiguration()).dataSource(supabase).load().migrate();
        base.sql("CREATE TABLE futura (id INT)").update();

        assertThat(tablasVisibles(base)).isZero();
    }

    private static int tablasVisibles(JdbcClient base) {
        return base.sql("""
                SELECT count(*) FROM pg_class c, unnest(ARRAY['anon', 'authenticated', 'service_role']) rol
                WHERE c.relkind = 'r' AND c.relnamespace = 'public'::regnamespace
                  AND has_table_privilege(rol, c.oid, 'SELECT, INSERT, UPDATE, DELETE, TRUNCATE')
                """).query(Integer.class).single();
    }

    @Test
    @DisplayName("un alumno se registra, choca con una correlativa, la regulariza y avanza")
    void recorridoDeUnAlumno() throws Exception {
        Cookie sesion = sesion(registrar("ana@example.com", "una frase bien larga").andExpect(status().isNoContent()));

        cambiarEstado(sesion, 1, "APROBADA").andExpect(status().isOk());
        cambiarEstado(sesion, 3, "CURSANDO").andExpect(status().isOk());
        cambiarEstado(sesion, 10, "CURSANDO").andExpect(status().isConflict())
                .andExpect(jsonPath("$.faltantes[0].nombre").value("Física I"));

        cambiarEstado(sesion, 3, "REGULAR").andExpect(status().isOk());
        cambiarEstado(sesion, 10, "CURSANDO").andExpect(status().isOk())
                .andExpect(jsonPath("$.excepcion").value(false));

        ProgresoDTO avance = progreso.getProgreso("ana@example.com");
        assertThat(avance.obligatorias()).isEqualTo(36);
        assertThat(avance.obligatoriasAprobadas()).isEqualTo(1);
        assertThat(avance.regulares()).isEqualTo(1);
        assertThat(avance.cursando()).isEqualTo(1);
    }

    @Test
    @DisplayName("el registro no acepta contraseñas cortas, ni dos cuentas con el mismo email en mayúsculas, ni elegir el rol")
    void registroSeguro() throws Exception {
        registrar("eva@example.com", "x").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("La contraseña tiene que tener al menos 15 caracteres. Puede ser una frase."));
        registrar("Eva@Example.com", "una frase bien larga\",\"rol\":\"ADMIN").andExpect(status().isNoContent());
        registrar("eva@example.com", "una frase bien larga").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("El email ya está registrado"));

        assertThat(jdbc.sql("SELECT rol FROM usuario WHERE email = 'eva@example.com'").query(String.class).single())
                .isEqualTo("USER");
    }

    @Test
    @DisplayName("después de 5 contraseñas malas, ni la correcta entra hasta que pase la espera")
    void fuerzaBruta() throws Exception {
        registrar("ivo@example.com", "una frase bien larga").andExpect(status().isNoContent());
        for (int i = 0; i < 5; i++) entrar("ivo@example.com", "mala" + i).andExpect(status().isUnauthorized());

        entrar("ivo@example.com", "una frase bien larga").andExpect(status().isTooManyRequests());
    }

    @Test
    @DisplayName("la cookie alcanza para entrar, y al cerrar sesión una copia del token deja de servir")
    void cerrarSesion() throws Exception {
        registrar("pia@example.com", "una frase bien larga");
        Cookie celular = sesion(entrar("pia@example.com", "una frase bien larga"));
        Cookie compu = sesion(entrar("pia@example.com", "una frase bien larga"));
        mockMvc.perform(get("/api/cuenta").cookie(compu)).andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/logout").cookie(compu)).andExpect(status().isNoContent())
                .andExpect(cookie().maxAge("__Host-sesion", 0));

        mockMvc.perform(get("/api/cuenta").cookie(compu)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/cuenta").cookie(celular)).andExpect(status().isUnauthorized());
        entrar("pia@example.com", "una frase bien larga").andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("cambiar la contraseña pide la actual, cierra las otras sesiones y deja abierta esta")
    void cambiarContrasena() throws Exception {
        Cookie otra = sesion(registrar("teo@example.com", "una frase bien larga"));
        Cookie esta = sesion(entrar("teo@example.com", "una frase bien larga"));

        cambiarContrasena(esta, "no es esta", "otra frase bien larga").andExpect(status().isForbidden());
        cambiarContrasena(esta, "una frase bien larga", "corta").andExpect(status().isBadRequest());
        Cookie nueva = sesion(cambiarContrasena(esta, "una frase bien larga", "otra frase bien larga")
                .andExpect(status().isNoContent()));

        mockMvc.perform(get("/api/cuenta").cookie(nueva)).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("teo@example.com"));
        mockMvc.perform(get("/api/cuenta").cookie(esta)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/cuenta").cookie(otra)).andExpect(status().isUnauthorized());
        entrar("teo@example.com", "una frase bien larga").andExpect(status().isUnauthorized());
        entrar("teo@example.com", "otra frase bien larga").andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("borrar la cuenta pide la contraseña y no deja nada, sin tocar las demás")
    void borrarCuenta() throws Exception {
        registrar("vecina@example.com", "una frase bien larga");
        Cookie sesion = sesion(registrar("fede@example.com", "una frase bien larga"));
        long id = idDe("fede@example.com");
        usoAsistente.sumarPregunta("fede@example.com", LocalDate.of(2027, 1, 16), 5);

        borrarCuenta(sesion, "no es esta").andExpect(status().isForbidden());
        assertThat(filasDe(id)).isEqualTo(1 + 61 + 1); // la cuenta, sus materias y un día de asistente
        borrarCuenta(sesion, "una frase bien larga").andExpect(status().isNoContent())
                .andExpect(cookie().maxAge("__Host-sesion", 0));

        assertThat(filasDe(id)).isZero();
        assertThat(filasDe(idDe("vecina@example.com"))).isEqualTo(1 + 61);
        registrar("fede@example.com", "una frase bien larga").andExpect(status().isNoContent());
        // Una copia de la sesión anterior no abre la cuenta nueva, aunque tenga el mismo email
        mockMvc.perform(get("/api/cuenta").cookie(sesion)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("la cookie se ignora si el pedido lo disparó otra página")
    void pedidoDeOtroSitio() throws Exception {
        registrar("sol@example.com", "una frase bien larga");
        Cookie sesion = sesion(entrar("sol@example.com", "una frase bien larga"));

        mockMvc.perform(get("/api/cuenta").cookie(sesion).header("Sec-Fetch-Site", "same-origin")).andExpect(status().isOk());
        mockMvc.perform(get("/api/cuenta").cookie(sesion).header("Sec-Fetch-Site", "cross-site")).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/materias/1/estado").cookie(sesion).header("Origin", "https://otro.example")
                .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"CURSANDO\"}")).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("un pedido enorme se rechaza sin procesarlo")
    void pedidoEnorme() throws Exception {
        registrar("a".repeat(70_000), "una frase bien larga").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("El pedido no tiene el formato esperado"));
    }

    @Test
    @DisplayName("con 30 pedidos a la vez, el límite de 5 preguntas se respeta igual")
    void limiteConPedidosSimultaneos() {
        jdbc.sql("INSERT INTO usuario (email, password, nombre) VALUES ('leo@example.com', 'x', 'Leo')").update();
        LocalDate hoy = LocalDate.of(2027, 1, 15);

        long aceptados = IntStream.range(0, 30).parallel()
                .mapToObj(i -> usoAsistente.sumarPregunta("leo@example.com", hoy, 5))
                .filter(Optional::isPresent).count();

        assertThat(aceptados).isEqualTo(5);
        assertThat(usoAsistente.totalDelDia(hoy)).isEqualTo(5);
        assertThat(usoAsistente.sumarPregunta("leo@example.com", hoy.plusDays(1), 5)).contains(1);
    }

    @Test
    @DisplayName("un texto se guarda con su vector, se reemplaza al corregirlo y se borra")
    void fragmentosConVector() {
        var clave = new Clave("Ord. 1", "Notas");
        fragmentos.guardar(new Fragmento("Notas", null, "Ord. 1", "https://a", "Con 4."), "h1", new float[768]);
        float[] vector = new float[768];
        vector[0] = 0.5f;
        vector[1] = -1.5e-5f; // Java lo escribe en notación científica
        fragmentos.guardar(new Fragmento("Notas", "8.2", "Ord. 1", "https://a", "Con 6."), "h2", vector);

        assertThat(fragmentos.huellas()).containsExactly(Map.entry(clave, "h2"));
        assertThat(jdbc.sql("SELECT texto || ' ' || punto FROM documento_fragmento").query(String.class).single())
                .isEqualTo("Con 6. 8.2");
        assertThat(jdbc.sql("SELECT embedding::text FROM documento_fragmento").query(String.class).single())
                .startsWith("[0.5,-1.5e-05,0,");

        fragmentos.borrar(clave);
        assertThat(fragmentos.huellas()).isEmpty();
    }

    @Test
    @DisplayName("la búsqueda devuelve los textos cercanos, en orden, y descarta los que no se parecen")
    void busquedaPorSignificado() {
        fragmentos.guardar(new Fragmento("Lejano", "3", "Ord. 2", "https://a", "c"), "h", vector(0, 1));
        fragmentos.guardar(new Fragmento("Cercano", null, "Ord. 2", "https://a", "b"), "h", vector(0.9f, 0.4f));
        fragmentos.guardar(new Fragmento("Igual", "1", "Ord. 2", "https://a", "a"), "h", vector(1, 0));

        assertThat(fragmentos.masCercanos(vector(1, 0), 0.32, 4)).containsExactly(
                new Fragmento("Igual", "1", "Ord. 2", "https://a", "a"),
                new Fragmento("Cercano", null, "Ord. 2", "https://a", "b"));
        assertThat(fragmentos.masCercanos(vector(1, 0), 0.32, 1)).hasSize(1);

        fragmentos.huellas().keySet().forEach(fragmentos::borrar);
    }

    private static float[] vector(float x, float y) {
        float[] vector = new float[768];
        vector[0] = x;
        vector[1] = y;
        return vector;
    }

    private ResultActions registrar(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"X\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)));
    }

    private ResultActions entrar(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)));
    }

    private static Cookie sesion(ResultActions respuesta) {
        return respuesta.andReturn().getResponse().getCookie("__Host-sesion");
    }

    private ResultActions cambiarContrasena(Cookie sesion, String actual, String nueva) throws Exception {
        return mockMvc.perform(put("/api/cuenta/contrasena").cookie(sesion).contentType(MediaType.APPLICATION_JSON)
                .content("{\"actual\":\"%s\",\"nueva\":\"%s\"}".formatted(actual, nueva)));
    }

    private ResultActions borrarCuenta(Cookie sesion, String password) throws Exception {
        return mockMvc.perform(post("/api/cuenta/borrar").cookie(sesion).contentType(MediaType.APPLICATION_JSON)
                .content("{\"password\":\"%s\"}".formatted(password)));
    }

    private long idDe(String email) {
        return jdbc.sql("SELECT id FROM usuario WHERE email = :email").param("email", email).query(Long.class).single();
    }

    private int filasDe(long usuarioId) {
        return jdbc.sql("""
                SELECT (SELECT count(*) FROM usuario WHERE id = :id)
                     + (SELECT count(*) FROM materia_estado WHERE usuario_id = :id)
                     + (SELECT count(*) FROM uso_asistente WHERE usuario_id = :id)
                """).param("id", usuarioId).query(Integer.class).single();
    }

    private ResultActions cambiarEstado(Cookie sesion, int materia, String estado) throws Exception {
        return mockMvc.perform(put("/api/materias/{id}/estado", materia)
                .cookie(sesion)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"estado\":\"%s\"}".formatted(estado)));
    }

    private static int contar(JdbcClient jdbc, String tabla) {
        return jdbc.sql("SELECT count(*) FROM " + tabla).query(Integer.class).single();
    }
}
