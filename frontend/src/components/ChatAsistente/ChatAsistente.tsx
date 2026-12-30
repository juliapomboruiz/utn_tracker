'use client';

import { FormEvent, KeyboardEvent, useEffect, useRef, useState } from 'react';
import { aBloques, Fragmento, Fuente, MAXIMO_CARACTERES, preguntarAsistente } from '@/lib/asistente';
import estilos from './ChatAsistente.module.css';

type Mensaje = { autor: 'alumno' | 'asistente' | 'error'; texto: string; fuentes?: Fuente[] };

const EJEMPLOS = [
  '¿Qué puedo cursar el próximo cuatrimestre?',
  '¿Qué me falta para cursar Diseño de Sistemas?',
  '¿Cómo vengo con la carrera?',
  '¿Cuántas veces puedo desaprobar un final?',
];

export default function ChatAsistente() {
  const [mensajes, setMensajes]   = useState<Mensaje[]>([]);
  const [pregunta, setPregunta]   = useState('');
  const [esperando, setEsperando] = useState(false);
  const [restantes, setRestantes] = useState<number | null>(null);
  const final = useRef<HTMLDivElement>(null);
  const campo = useRef<HTMLTextAreaElement>(null);

  useEffect(() => {
    if (mensajes.length > 0) final.current?.scrollIntoView({ block: 'end' });
  }, [mensajes, esperando]);

  async function preguntar(texto: string) {
    const limpia = texto.trim();
    if (!limpia || esperando) return;

    setMensajes(previos => [...previos, { autor: 'alumno', texto: limpia }]);
    setPregunta('');
    setEsperando(true);
    try {
      const { respuesta, fuentes, preguntasRestantes } = await preguntarAsistente(limpia);
      setMensajes(previos => [...previos, { autor: 'asistente', texto: respuesta, fuentes }]);
      setRestantes(preguntasRestantes);
    } catch (e) {
      setMensajes(previos => [...previos, { autor: 'error', texto: (e as Error).message }]);
      setPregunta(limpia); // para que no tenga que escribirla otra vez
    } finally {
      setEsperando(false);
      campo.current?.focus();
    }
  }

  function enviar(e: FormEvent) {
    e.preventDefault();
    preguntar(pregunta);
  }

  /** Enter envía y Shift + Enter baja de línea. Mientras se compone un acento, Enter no envía. */
  function alTeclear(e: KeyboardEvent) {
    if (e.key === 'Enter' && !e.shiftKey && !e.nativeEvent.isComposing) {
      e.preventDefault();
      preguntar(pregunta);
    }
  }

  return (
    <main className={estilos.chat}>
      <div className={estilos.mensajes} role="log" aria-label="Conversación con el asistente">
        {mensajes.length === 0 && (
          <div className={estilos.inicio}>
            <h1>Preguntale a tu plan de estudios</h1>
            <p>Responde con tus materias cargadas, el Plan 2023 y el reglamento de estudios.</p>
            <div className={estilos.ejemplos}>
              {EJEMPLOS.map(ejemplo => (
                <button key={ejemplo} type="button" onClick={() => preguntar(ejemplo)}>{ejemplo}</button>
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
        Usa Gemini, de Google: no escribas datos personales. Cada pregunta se responde por separado.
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
