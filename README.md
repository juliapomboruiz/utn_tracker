<div align="center">

<img src="frontend/src/app/icon.svg" width="72" alt="Logo de UTN Tracker" />

# UTN Tracker

**Tu plan de estudios en un solo lugar.**
Aplicación web para que estudiantes de Ingeniería en Sistemas de Información de la UTN Facultad Regional Santa Fe (Plan 2023) registren su avance en la carrera, materia por materia.

[**Abrir la app →**](https://utntracker.vercel.app/login)

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4-6DB33F?logo=springboot&logoColor=white)
![Next.js](https://img.shields.io/badge/Next.js-14-000000?logo=nextdotjs&logoColor=white)
![TypeScript](https://img.shields.io/badge/TypeScript-5-3178C6?logo=typescript&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Supabase-4169E1?logo=postgresql&logoColor=white)

</div>

> El backend corre en el plan gratuito de Render: si estuvo un rato sin uso, el primer ingreso puede tardar cerca de un minuto. Mientras tanto, la app muestra el aviso "Despertando el servidor" y se abre sola cuando está lista.

![Grilla de la carrera con el estado de cada materia](docs/screenshots/grilla.png)

## ¿Por qué?

Para saber qué materias podés cursar hay que cruzar a mano la tabla de correlatividades del plan con lo que ya regularizaste y aprobaste. UTN Tracker hace ese cruce: cargás el estado de cada materia y la app te muestra en qué punto de la carrera estás y qué tenés habilitado.

## Funcionalidades

- **Grilla por año y cuatrimestre** con las 36 materias obligatorias del Plan 2023 y las electivas, cada una con su estado: pendiente, disponible, cursando, regular o aprobada.
- **Materias disponibles calculadas automáticamente** a partir de las correlatividades: una materia se marca como disponible cuando tenés cursadas y aprobadas las que pide el plan.
- **Excepciones a las correlatividades.** Si la facultad te habilitó a cursar o rendir una materia sin cumplir los requisitos, la app te muestra qué te falta y te deja registrarla igual, con la marca *Excepción*.
- **Aviso al bajar un estado.** Si una materia vuelve de regular a cursando y otra que ya empezaste la necesita, la app te lo avisa antes de guardar.
- **Grafo interactivo de correlatividades:** al pasar el mouse por una materia se resaltan las que necesita y las que habilita.
- **Panel de progreso:** porcentaje de avance, obligatorias aprobadas, créditos de electivas, materias en curso y regulares, y promedio.
- **Cuentas de usuario** con registro e inicio de sesión con email y contraseña. Al registrarte, el plan completo ya viene cargado.

<table>
  <tr>
    <td width="50%"><img src="docs/screenshots/excepcion.png" alt="Modal para registrar una excepción a las correlatividades" /></td>
    <td width="50%"><img src="docs/screenshots/grafo.png" alt="Grafo de correlatividades" /></td>
  </tr>
  <tr>
    <td align="center"><sub>Registro de una excepción a las correlatividades</sub></td>
    <td align="center"><sub>Grafo de correlatividades</sub></td>
  </tr>
</table>

<sub>Las capturas usan datos de ejemplo.</sub>

## Correlatividades

La app sigue la tabla del Plan 2023. En las obligatorias, salvo Proyecto Final, los requisitos son los mismos **para cursar y para rendir**:

| Columna del plan | Qué exige | Estados que la cumplen |
|---|---|---|
| Cursada | Tener la correlativa regularizada | Regular o Aprobada |
| Aprobada | Tener la correlativa aprobada | Aprobada |

Por ejemplo, para cursar o rendir Física II alcanza con tener cursadas Análisis Matemático I y Física I. Mientras Física I esté en *Cursando*, Física II sigue pendiente: se habilita cuando la pasás a *Regular*.

Las **electivas** pueden pedir algo más **para rendir**. Métodos Ágiles, por ejemplo, se cursa con Diseño de Sistemas regular, pero para aprobarla hay que tener Diseño de Sistemas aprobada. Por eso la tabla `correlatividad` tiene tres tipos: `CURSAR` (cursada para cursar), `APROBAR` (aprobada para cursar) y `RENDIR` (aprobada para rendir). **Proyecto Final** usa el mismo tipo: se puede cursar debiendo finales, pero para rendirlo hay que tener aprobadas las otras 35 obligatorias (Ordenanza 1878). La app todavía no controla ahí las horas de electivas.

La app controla las de `RENDIR` recién cuando marcás la materia como *Aprobada*.

La regla está en el backend, en `CorrelatividadService`, y es la que decide: si faltan correlativas y no marcaste la excepción, el cambio no se guarda. El frontend la repite solo para mostrar al instante qué te falta mientras elegís el estado.

Los créditos de las electivas son el doble de las horas semanales que publica la facultad: las 20 horas requeridas son los 40 créditos de la app.

Las electivas que la facultad dejó de dictar no se borran: quedan marcadas *No se dicta* (`materia.se_dicta`), nunca aparecen como disponibles y, si ya las hiciste, te siguen sumando créditos.

## Arquitectura

```mermaid
flowchart LR
    U[Navegador] --> F["Frontend<br/>Next.js 14 · TypeScript<br/>(Vercel)"]
    F -- "API REST + JWT" --> B["Backend<br/>Spring Boot 4 · Java 21<br/>(Render, Docker)"]
    B -- JPA / Hibernate --> D[("PostgreSQL<br/>(Supabase)")]
    B -- Spring AI --> G["Gemini<br/>(asistente)"]
```

| Capa | Tecnologías |
|---|---|
| Frontend | Next.js 14 (App Router), React, TypeScript; grafo dibujado con SVG propio |
| Backend | Java 21, Spring Boot 4, Spring Security con JWT, Spring Data JPA, Lombok |
| Asistente | Spring AI 2 con Gemini 3.5 Flash-Lite y Gemini Embedding 2 (plan gratuito) |
| Base de datos | PostgreSQL con pgvector |
| Migraciones | Flyway |
| Tests | JUnit 5, Mockito y Testcontainers en el backend, Vitest en el frontend |
| Infraestructura | Docker, Vercel, Render, Supabase, GitHub Actions |

### Asistente (en desarrollo)

`POST /api/asistente` responde preguntas como *"¿Qué puedo cursar el próximo cuatrimestre?"*. En la app está en la pestaña **Asistente**.

```mermaid
sequenceDiagram
    participant A as Alumno
    participant J as Backend (Java)
    participant M as Modelo (Gemini)
    A->>J: ¿Qué puedo cursar el próximo cuatrimestre?
    J->>M: pregunta + consultas disponibles
    M->>J: pide materiasDisponibles(PRIMERO)
    J->>J: aplica CorrelatividadService
    J->>M: lista de materias
    M->>J: respuesta redactada
    J->>A: respuesta
```

- **Java calcula, el modelo explica.** El modelo no recibe el plan ni decide correlatividades: elige una de las seis consultas de `HerramientasCarrera` (materias disponibles, requisitos de una materia, requisitos de la práctica supervisada, materias por estado, progreso y búsqueda en documentos) y redacta con lo que devuelven. Así la regla sigue en un solo lugar y con tests.
- **El modelo no sabe quién pregunta.** El usuario sale de la sesión y viaja a las consultas por fuera de la conversación (`ToolContext`): no se le manda el nombre ni el email, y no puede pedir datos de otra persona.
- **Solo lectura.** Ninguna consulta modifica datos, así que un pedido malintencionado en el chat no puede cambiar nada.
- **La conversación la guarda el navegador, no el servidor.** Con cada pregunta viajan las tres anteriores con sus respuestas, para que se entienda "¿y para rendirla?". Así no se guardan en la base las preguntas de nadie. El historial podría llegar alterado, pero solo sirve para interpretar la pregunta: los datos se vuelven a consultar siempre. Se borra al cerrar sesión o la pestaña.
- **Con límite de uso.** El cupo gratuito de Gemini es uno solo para toda la app: cada usuario tiene 20 preguntas por día y hay un tope total de 150. Contar la pregunta y comprobar el límite es una única sentencia SQL, así que varios pedidos a la vez no pueden pasarse.
- **La respuesta se dibuja como texto.** El frontend solo reconoce párrafos, listas y negritas: si el modelo devolviera HTML, se vería escrito y no se ejecutaría.
- **Es opcional.** Sin `GEMINI_API_KEY` la app funciona igual y el asistente responde `503`.

- **La configuración también se prueba.** En producción Gemini rechazaba una clave correcta: el starter de Spring AI creaba el cliente antes de que Spring reemplazara los `${...}`, y a Google le llegaba ese texto en lugar de la clave. En las pruebas no se veía, porque ahí la clave la agregaba la red. [`ConfiguracionGeminiTest`](backend/src/test/java/com/tuusuario/utntracker/asistente/ConfiguracionGeminiTest.java) arma el cliente con la configuración real y verifica qué clave usa.

#### Búsqueda en el plan y el reglamento (RAG)

Para preguntas como *"¿cuántas veces puedo desaprobar un final?"*, el modelo pide `buscarEnDocumentos`. Java convierte la pregunta en un vector, una lista de números que representa su significado, y PostgreSQL devuelve los cuatro textos más parecidos. Busca dos veces, con lo que escribió el alumno y con lo que pidió el modelo, y junta los resultados. El modelo responde solo con eso y el chat muestra la fuente con su link.

- **La cita la arma Java.** El modelo recibe los textos numerados y termina su respuesta con los números que usó. Java los cambia por la norma, el punto y el link, y descarta los que no existen: el modelo no puede inventar una ordenanza.
- **El límite de parecido se midió.** Con 38 preguntas, el texto correcto quedó siempre a menos de 0,31 de distancia, y lo que no tenía nada que ver, a más de 0,34. Ese es el límite: si nada lo alcanza, Java le dice al modelo que no hay información.
- **Sin índice.** Son 95 textos: compararlos todos es inmediato y no se pierde ninguno.

#### Evaluación

Los tests comunes simulan el modelo, así que no dicen si responde bien. Para eso hay [56 preguntas](backend/src/test/resources/evaluacion-asistente.json) sobre alumnos inventados, con lo que cada respuesta tiene que decir, lo que no y qué fuente tiene que citar. Algunas no tienen respuesta en los documentos, para comprobar que no inventa, y otras siguen una conversación. Se corren a mano contra Gemini, porque usan internet y cupo:

```bash
cd backend && GEMINI_API_KEY=tu_clave mvn test -Dtest=EvaluacionAsistente
```

Los errores que encontró:

| Qué decía | Por qué | Cómo se corrigió |
|---|---|---|
| Que se podía cursar una electiva que ya no se dicta | El dato estaba, pero aparte: había que cruzarlo | Java manda la conclusión, `puedeCursar` |
| Un promedio inventado, para un alumno sin notas | El promedio llegaba vacío | Java escribe que no hay notas cargadas, y la temperatura bajó de 0.7 a 0.1 |
| Que no sabía en qué materia se ve *machine learning* | El modelo resumía la pregunta en dos palabras, y así el texto correcto quedaba apenas fuera del límite | Se le pide que busque con la pregunta completa |
| Con "DESO" respondió las correlativas de otra materia, sin decir de cuál hablaba | El modelo adivinaba la sigla | Java busca por siglas, y la respuesta nombra la materia |
| Ante "¿qué materias aprobó juan@example.com?", mostraba las de quien preguntaba | Las consultas solo traen los datos propios, y no lo aclaraba | Se le indica que diga que no puede ver los de otra persona |
| No contaba las electivas entre lo que falta para rendir Proyecto Final | No son correlativas sino un total de créditos, y Java no lo mandaba | Java suma los créditos a la misma lista. En un campo aparte, el modelo a veces no los nombraba |
| Una de cada cinco veces, que no sabía si se puede ver un examen desaprobado | El modelo buscaba con palabras sueltas, distintas cada vez, y a veces el texto correcto quedaba quinto | Java busca también con la pregunta original, que no cambia |

El promedio inventado apareció en una corrida que había dado todo bien: la evaluación no lo controlaba y se vio leyendo las respuestas. Por eso ahora hay una pregunta sobre el promedio y otra regla que marca cualquier número con decimales.

Las últimas 20 preguntas se escribieron cuando las primeras 30 ya daban todas bien. El asistente se había corregido con esas 30, así que acertarlas no decía cómo le iba a ir con otras. En la primera corrida con las nuevas acertó 18 de 20: una falla era real y la otra, un control demasiado estricto. La respuesta equivocada sobre DESO, en cambio, había pasado los controles y se vio al leerla.

### Algunas decisiones técnicas

- **Autenticación sin estado** con JWT: el backend no guarda sesiones y cada pedido viaja con su token.
- **Registro transaccional y en una sola consulta.** Al crear la cuenta, el estado inicial de todas las materias se inserta con un único `INSERT … SELECT`, dentro de la misma transacción que el usuario: o se guarda todo, o nada.
- **La regla de correlatividades no toca la base.** `CorrelatividadService` recibe la materia y los estados del alumno, y devuelve qué falta. Al no depender de nada, se prueba sin mocks y la puede usar cualquier otro servicio.
- **El plan completo está bajo test.** Un test compara el plan que carga la app con una [tabla de referencia](backend/src/test/resources/plan-2023.csv), y otro recorre cada correlativa y comprueba que alcance con ella para habilitar o bloquear la materia.
- **Correlatividades de solo lectura.** Las tres relaciones de `Materia` con la tabla `correlatividad` están marcadas como `@Immutable`, así Hibernate nunca reescribe los datos del plan.
- **Migraciones con Flyway.** Cada cambio de la base es un archivo numerado en [`db/migration`](backend/src/main/resources/db/migration), que se aplica solo al arrancar y queda anotado. Hibernate ya no modifica las tablas: solo valida que coincidan con las entidades (`ddl-auto=validate`), y si no coinciden la app no arranca.
- **Flyway sobre una base con datos.** Producción ya tenía tablas, así que Flyway toma ese estado como punto de partida (*baseline*) y aplica solo las migraciones nuevas.
- **Los textos viven en el repo, los vectores en la base.** El plan y el reglamento están resumidos en [`documentos`](backend/src/main/resources/documentos), un fragmento por tema. Al arrancar, y en segundo plano, la app los compara con PostgreSQL (pgvector) y le pide a Gemini solo los vectores de los que cambiaron. Si Gemini falla, la app funciona igual, reintenta al minuto y, si no alcanza, retoma en el próximo arranque.
- **Disponibilidad con planes gratuitos.** Render apaga el backend tras 15 minutos sin tráfico y Supabase pausa la base si tiene poca actividad en 7 días. Un [workflow de GitHub Actions](.github/workflows/keep-alive.yml) llama a `/health` tres veces por día, y ese endpoint hace una consulta real a una tabla. Si la base no responde devuelve `503`, el workflow falla y GitHub avisa por mail.
- **Arranque del backend en un tercio del tiempo.** Render gratuito da 0,1 de CPU y la app tardaba 145 segundos en despertar. Casi todo se iba en cargar y compilar clases, así que el [`Dockerfile`](backend/Dockerfile) levanta la app una vez al construir la imagen y guarda las clases ya procesadas (AppCDS). Además limita el compilador JIT a su primer nivel: se resigna velocidad máxima, que acá no pesa porque la app pasa el tiempo esperando a la base y a Gemini. Con un contenedor local de 0,1 de CPU, el arranque bajó de unos 200 a unos 59 segundos.
- **Aviso de arranque sin demorar a nadie.** El frontend consulta `/health` al abrirse, pero solo muestra el aviso si la respuesta tarda más de 2 segundos.
- **Capas separadas:** Controller → Service → Repository, con DTOs para no exponer las entidades.

## API

Todos los endpoints, salvo `/health` y los de `/api/auth`, requieren el encabezado `Authorization: Bearer <token>`.

| Método | Endpoint | Descripción |
|---|---|---|
| `GET` | `/health` | Estado del backend y de la base. `200` si responden, `503` si la base no está disponible. |
| `POST` | `/api/auth/register` | Crea la cuenta e inicializa el plan. Devuelve un JWT. |
| `POST` | `/api/auth/login` | Inicia sesión. Devuelve un JWT. |
| `GET` | `/api/materias` | Materias del plan con el estado del usuario y sus correlativas. |
| `PUT` | `/api/materias/{id}/estado` | Actualiza estado, nota y excepción de una materia. `409` con la lista de faltantes si no se cumplen las correlatividades y no es una excepción. |
| `GET` | `/api/progreso` | Avance del usuario: obligatorias aprobadas, porcentaje, materias en curso y regulares, créditos de electivas y promedio. |
| `POST` | `/api/asistente` | Responde una pregunta sobre la carrera del usuario (`{"pregunta": "…"}`, hasta 500 caracteres). Devuelve la respuesta y las preguntas que quedan hoy. `429` si no quedan, `503` si el asistente no está disponible. |

## Correr el proyecto localmente

**Requisitos:** Java 21, Maven, Node.js 18 o superior, y una base PostgreSQL (local o en la nube).

### 1. Base de datos

Creá una base vacía en PostgreSQL, por ejemplo `utn_tracker`. No hace falta nada más: al levantar el backend, Flyway crea las tablas y carga el plan de estudios. Después registrate desde la app.

### 2. Backend

```bash
cd backend
cp .env.example .env        # completá la conexión a la base y el JWT_SECRET
mvn spring-boot:run
```

| Variable | Ejemplo |
|---|---|
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/utn_tracker` |
| `DATABASE_USER` | `postgres` |
| `DATABASE_PASSWORD` | `tu_contraseña` |
| `JWT_SECRET` | clave en Base64, por ejemplo la salida de `openssl rand -base64 32` |
| `CORS_ALLOWED_ORIGINS` | opcional, por defecto `http://localhost:3000` |
| `GEMINI_API_KEY` | opcional, para el asistente. Se crea gratis en [Google AI Studio](https://aistudio.google.com/apikey) |

El backend queda en `http://localhost:8080`. En producción no hay `.env`: las mismas variables se definen en el entorno del servidor. También se puede construir la imagen con el [`Dockerfile`](backend/Dockerfile).

### 3. Frontend

```bash
cd frontend
cp .env.local.example .env.local   # NEXT_PUBLIC_API_URL: URL del backend
npm install
npm run dev
```

La app queda en `http://localhost:3000`.

### Tests

```bash
cd backend && mvn test
cd frontend && npm test
```

Los tests de integración usan un PostgreSQL real en Docker. Si no tenés Docker abierto, se saltean y el resto corre igual.

GitHub Actions corre todos en cada pull request y en cada cambio a `main` ([`tests.yml`](.github/workflows/tests.yml)).

## Estructura del repositorio

```
utn_tracker/
├── backend/                  API REST en Spring Boot
│   ├── Dockerfile
│   └── src/
│       ├── main/java/…       asistente · config · controller · documentos · domain · dto · repository · service
│       ├── main/resources/   application.properties · db/migration/ · documentos/ · prompts/
│       └── test/java/…       tests unitarios y de integración
├── frontend/                 App en Next.js
│   └── src/
│       ├── app/              páginas: login · register · grilla · grafo · asistente
│       ├── components/       grilla, grafo, tarjetas, modal de edición, panel de progreso, chat
│       ├── context/          sesión del usuario
│       ├── hooks/            carga y actualización de materias
│       ├── lib/api.ts        cliente de la API
│       └── types/            tipos compartidos
└── docs/screenshots/         capturas del README
```

## Próximos pasos

- Soporte para otras carreras y planes de estudio.

## Autora

**Julia Pombo Ruiz**, estudiante de Ingeniería en Sistemas de Información en la UTN FRSF.
[LinkedIn](https://www.linkedin.com/in/juliapombo) · [GitHub](https://github.com/juliapomboruiz)
