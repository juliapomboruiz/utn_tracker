# Cómo funciona el asistente

Este documento tiene el detalle. El resumen está en el [README](../README.md#asistente).

## Las consultas

El modelo elige entre las seis consultas de solo lectura de [`HerramientasCarrera`](../backend/src/main/java/com/tuusuario/utntracker/asistente/HerramientasCarrera.java): materias disponibles, requisitos de una materia, requisitos de la práctica supervisada, materias por estado, progreso y búsqueda en documentos.

## Uso y seguridad

- **Con límite de uso.** El cupo gratuito de Gemini es uno solo para toda la app: cada usuario tiene 20 preguntas por día y hay un tope total de 150. Contar la pregunta y comprobar el límite es una única sentencia SQL, así que varios pedidos a la vez no pueden pasarse.
- **La respuesta se dibuja como texto.** El frontend solo reconoce párrafos, listas y negritas: si el modelo devolviera HTML, se vería escrito y no se ejecutaría.
- **Es opcional.** Sin `GEMINI_API_KEY` la app funciona igual y el asistente responde `503`.
- **La configuración también se prueba.** En producción Gemini rechazaba una clave correcta: el starter de Spring AI creaba el cliente antes de que Spring reemplazara los `${...}`, y a Google le llegaba ese texto en lugar de la clave. En las pruebas no se veía, porque ahí la clave la agregaba la red. [`ConfiguracionGeminiTest`](../backend/src/test/java/com/tuusuario/utntracker/asistente/ConfiguracionGeminiTest.java) arma el cliente con la configuración real y verifica qué clave usa.

## Búsqueda en el plan y el reglamento (RAG)

Para preguntas como *"¿cuántas veces puedo desaprobar un final?"*, el modelo pide `buscarEnDocumentos`. Java convierte la pregunta en un vector, una lista de números que representa su significado, y PostgreSQL devuelve los cuatro textos más parecidos. Busca dos veces, con lo que escribió el alumno y con lo que pidió el modelo, y junta los resultados. El modelo responde solo con eso y el chat muestra la fuente con su link.

- **La cita la arma Java.** El modelo recibe los textos numerados y termina su respuesta con los números que usó. Java los cambia por la norma, el punto y el link, y descarta los que no existen: el modelo no puede inventar una ordenanza.
- **El límite de parecido se midió.** Con 38 preguntas, el texto correcto quedó siempre a menos de 0,31 de distancia, y lo que no tenía nada que ver, a más de 0,34. Ese es el límite: si nada lo alcanza, Java le dice al modelo que no hay información.
- **Sin índice.** Son 95 textos: compararlos todos es inmediato y no se pierde ninguno.

## Evaluación

Los tests comunes simulan el modelo, así que no dicen si responde bien. Para eso hay [58 preguntas](../backend/src/test/resources/evaluacion-asistente.json) sobre alumnos inventados, con lo que cada respuesta tiene que decir, lo que no y qué fuente tiene que citar. Algunas no tienen respuesta en los documentos, para comprobar que no inventa, y otras siguen una conversación. Se corren a mano contra Gemini, porque usan internet y cupo:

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
| No contaba las electivas entre lo que falta para rendir Proyecto Final | No son correlativas sino un total de horas, y Java no lo mandaba | Java suma las horas que faltan a la misma lista. En un campo aparte, el modelo a veces no los nombraba |
| No sabía cuántas horas suma una electiva, aunque la consulta lo devolvía | El modelo elige la consulta por su descripción, y ninguna hablaba de esas horas: buscaba en el reglamento | Las dos descripciones lo aclaran |
| Una de cada cinco veces, que no sabía si se puede ver un examen desaprobado | El modelo buscaba con palabras sueltas, distintas cada vez, y a veces el texto correcto quedaba quinto | Java busca también con la pregunta original, que no cambia |

El promedio inventado apareció en una corrida que había dado todo bien: la evaluación no lo controlaba y se vio leyendo las respuestas. Por eso ahora hay una pregunta sobre el promedio y otra regla que marca cualquier número con decimales.

Las últimas 20 preguntas se escribieron cuando las primeras 30 ya daban todas bien. El asistente se había corregido con esas 30, así que acertarlas no decía cómo le iba a ir con otras. En la primera corrida con las nuevas acertó 18 de 20: una falla era real y la otra, un control demasiado estricto. La respuesta equivocada sobre DESO, en cambio, había pasado los controles y se vio al leerla.
