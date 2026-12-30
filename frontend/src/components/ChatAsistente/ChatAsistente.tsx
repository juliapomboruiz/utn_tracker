'use client';

import { FormEvent, KeyboardEvent, useEffect, useRef, useState, useSyncExternalStore } from 'react';
import { aBloques, Fragmento, Fuente, MAXIMO_CARACTERES } from '@/lib/asistente';
import { empezarOtra, leer, preguntar, suscribir, VACIA } from '@/lib/conversacion';
import estilos from './ChatAsistente.module.css';

const EJEMPLOS = [
  '¿Qué puedo cursar el próximo cuatrimestre?',
  '¿Qué me falta para cursar Diseño de Sistemas?',
  '¿Cómo vengo con la carrera?',
  '¿Cuántas veces puedo desaprobar un final?',
];

export default function ChatAsistente() {
  const { mensajes, esperando, restantes } = useSyncExternalStore(suscribir, leer, () => VACIA);
  const [pregunta, setPregunta] = useState('');
  const final = useRef<HTMLDivElement>(null);
  const campo = useRef<HTMLTextAreaElement>(null);

  useEffect(() => {
    if (mensajes.length > 0) final.current?.scrollIntoView({ block: 'end' });
  }, [mensajes, esperando]);

  async function hacer(texto: string) {
    if (!texto.trim() || esperando) return;
    setPregunta('');
    const salioBien = await preguntar(texto);
    if (!salioBien) setPregunta(texto.trim()); // para que no tenga que escribirla otra vez
    campo.current?.focus();
  }

  function otra() {
    empezarOtra();
    campo.current?.focus();
  }

  function enviar(e: FormEvent) {
    e.preventDefault();
    hacer(pregunta);
  }

  /** Enter envía y Shift + Enter baja de línea. Mientras se compone un acento, Enter no envía. */
  function alTeclear(e: KeyboardEvent) {
    if (e.key === 'Enter' && !e.shiftKey && !e.nativeEvent.isComposing) {
      e.preventDefault();
      hacer(pregunta);
    }
  }

  return (
    <main className={estilos.chat}>
      {mensajes.length > 0 && (
        <button type="button" className={estilos.otra} onClick={otra}>Nueva conversación</button>
      )}
      <div className={estilos.mensajes} role="log" aria-label="Conversación con el asistente">
        {mensajes.length === 0 && (
          <div className={estilos.inicio}>
            <h1>Preguntale a tu plan de estudios</h1>
            <p>Responde con tus materias cargadas, el Plan 2023 y el reglamento de estudios.</p>
            <div className={estilos.ejemplos}>
              {EJEMPLOS.map(ejemplo => (
                <button key={ejemplo} type="button" onClick={() => hacer(ejemplo)}>{ejemplo}</button>
              ))}
            </div>
          </div>
        )}
        {mensajes.map((m, i) => (
          <div key={i} className={estilos[m.autor]}>
            {m.autor === 'asistente' ? <Respuesta texto={m.texto} fuentes={m.fuentes ?? []} /> : m.texto}
          </div>
        ))}
        {esperando && <div className={estilos.esperando}>Buscando la respuesta…</div>}
      </div>

      <form className={estilos.formulario} onSubmit={enviar}>
        <textarea
          ref={campo}
          value={pregunta}
          onChange={e => setPregunta(e.target.value)}
          onKeyDown={alTeclear}
          maxLength={MAXIMO_CARACTERES}
          rows={2}
          placeholder="Escribí tu pregunta"
          aria-label="Tu pregunta"
          aria-describedby="aviso-asistente"
        />
        <button type="submit" disabled={esperando || !pregunta.trim()}>Preguntar</button>
      </form>
      <p id="aviso-asistente" className={estilos.aviso}>
        {restantes !== null && (
          <strong>{restantes === 1 ? 'Te queda 1 pregunta hoy. ' : `Te quedan ${restantes} preguntas hoy. `}</strong>
        )}
        Usa Gemini, de Google: no escribas datos personales. Tiene en cuenta tus últimas 3 preguntas.
        Puede equivocarse, así que confirmá lo importante con la facultad.
      </p>
      {/* Va debajo del formulario fijo: así, al bajar hasta acá, no tapa el último mensaje */}
      <div ref={final} />
    </main>
  );
}

function Respuesta({ texto, fuentes }: { texto: string; fuentes: Fuente[] }) {
  return (
    <>
      {aBloques(texto).map((bloque, i) => bloque.tipo === 'parrafo'
        ? <p key={i}><Linea fragmentos={bloque.contenido} /></p>
        : <ul key={i}>{bloque.items.map((item, j) => <li key={j}><Linea fragmentos={item} /></li>)}</ul>)}
      {fuentes.length > 0 && (
        <div className={estilos.fuentes}>
          {fuentes.length === 1 ? 'Fuente:' : 'Fuentes:'}
          <ul>
            {fuentes.map(f => (
              <li key={f.titulo}><a href={f.url} target="_blank" rel="noopener noreferrer">{f.titulo}</a></li>
            ))}
          </ul>
        </div>
      )}
    </>
  );
}

function Linea({ fragmentos }: { fragmentos: Fragmento[] }) {
  return <>{fragmentos.map((f, i) => f.negrita ? <strong key={i}>{f.texto}</strong> : f.texto)}</>;
}
