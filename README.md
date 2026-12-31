<div align="center">

<img src="frontend/src/app/icon.svg" width="72" alt="Logo de UTN Tracker" />

# UTN Tracker

**Tu plan de estudios en un solo lugar.**
Aplicación web para que estudiantes de Ingeniería en Sistemas de Información de la UTN Facultad Regional Santa Fe (Plan 2023) registren su avance en la carrera, materia por materia, y le pregunten a un asistente con IA qué pueden cursar y qué dice el reglamento.

[**Abrir la app →**](https://utntracker.vercel.app/login)

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4-6DB33F?logo=springboot&logoColor=white)
![Next.js](https://img.shields.io/badge/Next.js-16-000000?logo=nextdotjs&logoColor=white)
![TypeScript](https://img.shields.io/badge/TypeScript-5-3178C6?logo=typescript&logoColor=white)
![Spring AI](https://img.shields.io/badge/Spring_AI-2-6DB33F?logo=spring&logoColor=white)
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
- **Grafo interactivo de correlatividades:** un clic deja fija una materia, resalta las que necesita y las que habilita, y permite seguir el hilo de una en otra.
- **Resumen de la carrera:** obligatorias aprobadas, horas de electivas, materias en curso y regulares, y promedio.
- **Asistente con IA:** responde sobre tu avance, las correlatividades y el reglamento, con el link a la fuente. Recuerda las últimas preguntas, así que podés seguir la conversación.
- **Pensada también para el celular:** un año por vez, el menú al alcance del pulgar y las correlatividades como lista en lugar de dibujo.
- **Cuentas de usuario** con registro e inicio de sesión con email y contraseña. Al registrarte, el plan completo ya viene cargado.

<table>
  <tr>
    <td width="50%"><img src="docs/screenshots/excepcion.png" alt="Ficha para registrar una excepción a las correlatividades" /></td>
    <td width="50%"><img src="docs/screenshots/grafo.png" alt="Grafo de correlatividades" /></td>
  </tr>
  <tr>
    <td align="center"><sub>Registro de una excepción a las correlatividades</sub></td>
    <td align="center"><sub>Grafo de correlatividades</sub></td>
  </tr>
  <tr>
    <td colspan="2"><img src="docs/screenshots/celular.png" alt="La grilla, las correlatividades y la ficha de una materia en un celular" /></td>
  </tr>
  <tr>
    <td colspan="2" align="center"><sub>La app en el celular</sub></td>
  </tr>
  <tr>
    <td colspan="2"><img src="docs/screenshots/asistente.png" alt="Conversación con el asistente, con la fuente de cada respuesta" /></td>
  </tr>
  <tr>
    <td colspan="2" align="center"><sub>Asistente: respuestas de Gemini tomadas de la evaluación</sub></td>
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

Las electivas se cuentan en horas semanales, como las publica la facultad: hay que completar 20. La base las guarda como créditos, que son el doble, y la conversión está en un solo método (`Materia.getHoras()`) en el backend y otro (`horasDe`) en el frontend.

Las electivas que la facultad dejó de dictar no se borran: quedan en el grupo *Ya no se dictan* (`materia.se_dicta`), nunca aparecen como disponibles y, si ya las hiciste, te siguen sumando horas.

## Arquitectura

```mermaid
flowchart LR
    U[Navegador] --> F["Frontend<br/>Next.js 16 · TypeScript<br/>(Vercel)"]
    F -- "API REST<br/>(cookie de sesión)" --> B["Backend<br/>Spring Boot 4 · Java 21<br/>(Render, Docker)"]
    B -- JPA / Hibernate --> D[("PostgreSQL<br/>(Supabase)")]
    B -- Spring AI --> G["Gemini<br/>(asistente)"]
```

| Capa | Tecnologías |
|---|---|
| Frontend | Next.js 16 (App Router), React 19, TypeScript; grafo dibujado con SVG propio |
| Backend | Java 21, Spring Boot 4, Spring Security con JWT, Spring Data JPA, Lombok |
| Asistente | Spring AI 2 con Gemini 3.5 Flash-Lite y Gemini Embedding 2 (plan gratuito) |
| Base de datos | PostgreSQL con pgvector |
| Migraciones | Flyway |
| Tests | JUnit 5, Mockito y Testcontainers en el backend, Vitest en el frontend |
| Infraestructura | Docker, Vercel, Render, Supabase, GitHub Actions |

### Asistente

Responde preguntas como *"¿Qué puedo cursar el próximo cuatrimestre?"* o *"¿Cuántas veces puedo desaprobar un final?"*.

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

- **Java calcula, el modelo explica.** El modelo no recibe el plan ni decide correlatividades: elige una de las seis consultas disponibles y redacta con lo que devuelven. Así la regla sigue en un solo lugar y con tests.
- **El modelo no sabe quién pregunta.** El usuario sale de la sesión y viaja a las consultas por fuera de la conversación (`ToolContext`): no se le manda el nombre ni el email, y no puede pedir datos de otra persona.
- **Solo lectura.** Ninguna consulta modifica datos, así que un pedido malintencionado en el chat no puede cambiar nada.
- **La conversación la guarda el navegador, no el servidor.** Con cada pregunta viajan las tres anteriores con sus respuestas, para que se entienda "¿y para rendirla?". Así no se guardan en la base las preguntas de nadie. El historial podría llegar alterado, pero solo sirve para interpretar la pregunta: los datos se vuelven a consultar siempre. Se borra al cerrar sesión o la pestaña.
- **Las respuestas de reglamento citan la fuente (RAG).** Java busca con pgvector los textos del plan y del reglamento más parecidos a la pregunta, y el modelo responde solo con eso. La cita la arma Java: el modelo no puede inventar una ordenanza.
- **Se evalúa con 58 preguntas contra el modelo real.** Encontraron errores que los tests con un modelo simulado no podían ver, como un promedio inventado para un alumno sin notas. En la última corrida completa, que tenía 56, acertó 55: la que falló llevó a corregir la búsqueda, y después pasó las cinco veces que se repitió.

El detalle de la búsqueda, la evaluación y cada error corregido está en [Cómo funciona el asistente](docs/asistente.md).

### Algunas decisiones técnicas

- **Sesiones con JWT que se pueden anular.** El token lleva el número de versión que tenía la cuenta al entrar, y el backend lo compara en cada pedido. Cerrar sesión suma uno en la base, y todos los tokens anteriores dejan de valer en el acto. No cuesta una consulta más: la cuenta ya se leía para saber quién hace el pedido.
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
- **Las materias se piden una sola vez.** Las secciones comparten un layout de Next.js que se conserva al navegar y guarda las materias en un contexto de React. Así, pasar de la grilla al grafo no espera al servidor, y un cambio hecho en una sección se ve en la otra. Al cerrar sesión se descartan.
- **El grafo se calcula aparte de lo que se dibuja.** Funciones sin React deciden dónde va cada materia y qué líneas forman el hilo elegido, así que se prueban sin abrir un navegador. El componente solo las muestra.
- **Un solo diseño para dos tamaños.** La grilla de computadora y la de celular son el mismo HTML y el CSS decide qué se ve. Los colores de cada estado están definidos una sola vez, en [`globals.css`](frontend/src/app/globals.css). La paleta usa los azules de la UTN y el amarillo de Ingeniería en Sistemas.
- **Capas separadas:** Controller → Service → Repository, con DTOs para no exponer las entidades.

### Seguridad

- **Límite de intentos al iniciar sesión.** Después de 5 contraseñas malas hay que esperar un minuto, y cada intento nuevo duplica la espera hasta 15 minutos. Se cuenta por cuenta y por conexión, y el intento se registra *antes* de revisar la contraseña: si no, muchos pedidos simultáneos pasarían todos juntos. Los contadores están en memoria porque hay una sola instancia.
- **Contraseñas largas en vez de complicadas.** Se piden 15 caracteres, como recomiendan [OWASP](https://cheatsheetseries.owasp.org/cheatsheets/Authentication_Cheat_Sheet.html) y NIST cuando no hay un segundo factor, y se guardan con BCrypt. Las que ya se filtraron en otros sitios se rechazan consultando [Pwned Passwords](https://haveibeenpwned.com/API/v3#PwnedPasswords), que recibe solo 5 caracteres de la huella, nunca la contraseña.
- **El login no revela quién tiene cuenta:** email inexistente y contraseña equivocada responden lo mismo.
- **La sesión viaja en una cookie que JavaScript no puede leer** (`HttpOnly`), que solo va por HTTPS y que el navegador no manda desde otros sitios (`SameSite`). Como segunda traba contra pedidos falsificados (CSRF), el backend la ignora si `Sec-Fetch-Site` dice que el pedido lo disparó otra página.
- **Cada persona maneja su cuenta.** Puede cambiar la contraseña, que cierra las demás sesiones, y borrar la cuenta con todos sus datos. Las dos cosas piden la contraseña actual, por si alguien encuentra la sesión abierta, y usan el mismo límite de intentos. La página `/privacidad` cuenta qué se guarda, para qué y qué recibe Google.
- **El token lleva el id de la cuenta y no el email.** Un JWT va firmado, no cifrado. Además, si alguien borra su cuenta y la vuelve a crear, una sesión vieja no abre la nueva.
- **El navegador solo le habla a la web, y Next.js le pasa los pedidos al backend.** Vercel y Render son dominios distintos, y los navegadores bloquean las cookies de terceros. Con un solo origen, la cookie es propia.
- **La página solo ejecuta sus propios scripts.** Cada respuesta lleva una política de contenido (CSP) con un código de un solo uso; un script inyectado no lo tiene y el navegador no lo corre. La contra es que las páginas ya no se pueden guardar como HTML fijo: para que cambiar de sección siga siendo instantáneo, el menú las precarga, y las funciones corren en San Pablo.
- **La base tiene dos barreras.** Supabase ofrece una API pública sobre las tablas, que esta app no usa: además de RLS sin políticas, sus roles no tienen permisos. En producción la conexión va siempre cifrada.
- **El contenedor corre sin privilegios** y la app no puede modificar sus propios archivos.
- **Las dependencias se vigilan solas.** Dependabot propone las actualizaciones, CodeQL revisa cada PR y las acciones de GitHub están fijadas por commit.
- **Los logs no guardan datos personales.** El driver de PostgreSQL repite en sus errores la fila que falló; esa parte está desactivada.

## API

Todos los endpoints, salvo `/health` y los de `/api/auth`, necesitan una sesión: la cookie `__Host-sesion`. Sin ella responden `401`.

| Método | Endpoint | Descripción |
|---|---|---|
| `GET` | `/health` | Estado del backend y de la base. `200` si responden, `503` si la base no está disponible. |
| `POST` | `/api/auth/register` | Crea la cuenta, inicializa el plan y abre la sesión. `400` si algún dato no es válido. |
| `POST` | `/api/auth/login` | Inicia sesión: responde `204` con la cookie. `401` si los datos no coinciden, `429` si hubo demasiados intentos. |
| `POST` | `/api/auth/logout` | Cierra la sesión en todos los dispositivos y borra la cookie. |
| `GET` | `/api/cuenta` | Nombre y email de la cuenta. |
| `PUT` | `/api/cuenta/contrasena` | Cambia la contraseña y cierra las demás sesiones. `403` si la actual no es correcta. |
| `POST` | `/api/cuenta/borrar` | Borra la cuenta y todos sus datos. Pide la contraseña. |
| `GET` | `/api/materias` | Materias del plan con el estado del usuario y sus correlativas. |
| `PUT` | `/api/materias/{id}/estado` | Actualiza estado, nota y excepción de una materia. `409` con la lista de faltantes si no se cumplen las correlatividades y no es una excepción. |
| `GET` | `/api/progreso` | Avance del usuario: obligatorias aprobadas, porcentaje, materias en curso y regulares, horas de electivas y promedio. |
| `POST` | `/api/asistente` | Responde una pregunta sobre la carrera del usuario (`{"pregunta": "…", "anteriores": []}`, hasta 500 caracteres y tres intercambios anteriores). Devuelve la respuesta, las fuentes y las preguntas que quedan hoy. `429` si no quedan, `503` si el asistente no está disponible. |

## Correr el proyecto localmente

**Requisitos:** Java 21, Maven, Node.js 22 o superior, y una base PostgreSQL (local o en la nube).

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
cp .env.local.example .env.local   # NEXT_PUBLIC_API_URL: adónde le pasa Next los pedidos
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
│       ├── main/java/…       asistente · config · controller · documentos · domain · dto · repository · seguridad · service
│       ├── main/resources/   application.properties · db/migration/ · documentos/ · prompts/
│       └── test/java/…       tests unitarios y de integración
├── frontend/                 App en Next.js
│   └── src/
│       ├── app/              páginas: login · register · grilla · grafo · asistente · cuenta · privacidad
│       ├── proxy.ts          acceso a las páginas y política de contenido
│       ├── components/       cabecera, resumen, grilla, grafo, ficha de edición, chat
│       ├── context/          sesión del usuario y materias compartidas entre secciones
│       ├── lib/              cliente de la API y cálculos con tests: plan, grafo, correlatividades
│       └── types/            tipos compartidos
└── docs/                     detalle del asistente y capturas
```

## Qué aprendí

- **A no dejarle las reglas a la IA.** Cuando el modelo tenía que deducir algo, a veces inventaba. Mandarle la conclusión ya calculada por Java funcionó mejor que agregarle instrucciones.
- **A medir en lugar de probar a ojo.** Un puntaje perfecto no alcanza: dos respuestas equivocadas pasaron los controles y se vieron recién al leerlas.
- **Para qué sirve cada tipo de test.** Los unitarios cubren la regla de correlatividades, Mockito aísla los servicios y Testcontainers comprueba las migraciones y las consultas en un PostgreSQL real.
- **A cambiar una base que ya está en producción** con migraciones, sin perder los datos de nadie.
- **A trabajar con límites.** Usar solo planes gratuitos obligó a cuidar el tiempo de arranque, el cupo de Gemini y las pausas de la base.

## Próximos pasos

- Controlar en la grilla las horas de electivas que pide Proyecto Final. Hoy los tiene en cuenta el asistente, pero no la grilla.
- Soporte para otras carreras y planes de estudio.

## Autora

**Julia Pombo Ruiz**, estudiante de Ingeniería en Sistemas de Información en la UTN FRSF.
[LinkedIn](https://www.linkedin.com/in/juliapombo) · [GitHub](https://github.com/juliapomboruiz)
