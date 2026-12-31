'use client';

import { useEffect, useMemo, useRef, useState } from 'react';
import { ESTADO_NOMBRE, EstadoVisual, Materia } from '@/types';
import { dibujar, hiloDe, NODO, Relacion } from '@/lib/grafo';
import { ANIOS, nombreAnio } from '@/lib/plan';
import EstadoIcono from '@/components/EstadoIcono/EstadoIcono';
import estilos from './GrafoCorrelativas.module.css';

interface Props {
  materias: Materia[];
  getEstadoVisual: (m: Materia) => EstadoVisual;
  onEditar: (m: Materia) => void;
}

/** Con más que estas no se listan una por una: es el caso de Proyecto Final, que pide todas. */
const MAXIMO_PARA_RENDIR = 24;

/**
 * Un clic deja fija la materia y su hilo; editar el estado es un botón aparte.
 * Pasar el mouse solo muestra una vista previa, y únicamente si no hay ninguna fija.
 */
export default function GrafoCorrelativas({ materias, getEstadoVisual, onEditar }: Props) {
  const [fijaId, setFijaId] = useState<number | null>(null);
  const [previaId, setPreviaId] = useState<number | null>(null);
  const [lienzo, ancho] = useAncho();

  const elegidaId = fijaId ?? previaId;
  const elegida = materias.find(m => m.id === elegidaId) ?? null;
  const { nodos, lineas, anchoNodo, alto } = useMemo(() => dibujar(materias, elegida, ancho), [materias, elegida, ancho]);
  const hilo = useMemo(() => elegida && hiloDe(elegida, materias), [elegida, materias]);

  function fijar(id: number | null) {
    setFijaId(id);
    setPreviaId(null);
  }

  useEffect(() => {
    const soltar = (e: KeyboardEvent) => {
      // Con la ficha abierta, Escape la cierra a ella y el hilo queda
      if (e.key === 'Escape' && !document.querySelector('[role="dialog"]')) fijar(null);
    };
    document.addEventListener('keydown', soltar);
    return () => document.removeEventListener('keydown', soltar);
  }, []);

  const lista = (relaciones: Relacion[], vacia: string) => relaciones.length === 0
    ? <p className={estilos.vacia}>{vacia}</p>
    : (
      <ul>
        {relaciones.map(({ materia, requiere }) => (
          <li key={materia.id}>
            <button type="button" onClick={() => fijar(materia.id)}>
              <EstadoIcono estado={getEstadoVisual(materia)} />
              <span className={estilos.nombre}>{materia.nombre}</span>
              <span className={estilos.requiere}>{requiere}</span>
            </button>
          </li>
        ))}
      </ul>
    );

  return (
    <main className={estilos.pagina}>
      <h1>Correlatividades</h1>
      <p className={estilos.ayuda}>
        Hacé clic en una materia para dejar fijo su hilo. Línea llena: tiene que estar cursada. Línea cortada: aprobada.
      </p>

      <select className={estilos.selector} aria-label="Materia" value={fijaId ?? ''}
        onChange={e => fijar(e.target.value ? Number(e.target.value) : null)}>
        <option value="">Elegí una materia</option>
        {ANIOS.map(a => (
          <optgroup key={a} label={nombreAnio(a)}>
            {materias.filter(m => !m.esElectiva && m.anio === a).map(m => <option key={m.id} value={m.id}>{m.nombre}</option>)}
          </optgroup>
        ))}
        <optgroup label="Electivas">
          {materias.filter(m => m.esElectiva).map(m => <option key={m.id} value={m.id}>{m.nombre}</option>)}
        </optgroup>
      </select>

      <div className={estilos.cuerpo}>
        <div ref={lienzo} className={estilos.lienzo} style={{ height: alto }}
          onClick={e => { if (e.target === e.currentTarget) fijar(null); }}>
          {ancho > 0 && (
            <>
              {[...ANIOS.map(nombreAnio), 'Electivas'].map((titulo, i) => (
                <span key={titulo} className={estilos.columna} style={{ left: i * (anchoNodo + NODO.margen) }}>{titulo}</span>
              ))}
              {!nodos.some(n => n.materia.esElectiva) && (
                <p className={estilos.sinElectivas} style={{ left: 5 * (anchoNodo + NODO.margen), top: NODO.titulo, width: anchoNodo }}>
                  {elegida ? 'Ninguna en este hilo.' : 'Aparecen acá las del hilo que elijas.'}
                </p>
              )}
              <svg className={estilos.lineas} width={ancho} height={alto} aria-hidden>
                {lineas.map(l => (
                  <path key={`${l.desde}-${l.hasta}`} d={l.trazo} className={l.delHilo ? estilos[l.requiere] : estilos.fondo}
                    strokeDasharray={l.requiere === 'aprobada' ? '7 5' : undefined} />
                ))}
              </svg>
              {nodos.map(({ materia, x, y, delHilo }) => (
                <button key={materia.id} type="button" data-estado={getEstadoVisual(materia)}
                  className={[estilos.nodo, elegida && !delHilo ? estilos.lejos : ''].join(' ')}
                  style={{ left: x, top: y, width: anchoNodo, height: NODO.alto }}
                  aria-pressed={materia.id === fijaId}
                  onClick={() => fijar(materia.id === fijaId ? null : materia.id)}
                  onMouseEnter={() => setPreviaId(materia.id)}
                  onMouseLeave={() => setPreviaId(null)}>
                  <span>{materia.nombre}</span>
                </button>
              ))}
            </>
          )}
        </div>

        <section className={estilos.panel} aria-live="polite">
          {elegida && hilo ? (
            <>
              <div className={estilos.elegida}>
                <h2>{elegida.nombre}</h2>
                <p>{ESTADO_NOMBRE[getEstadoVisual(elegida)]}</p>
              </div>
              <div className={estilos.acciones}>
                <button type="button" className="boton" onClick={() => onEditar(elegida)}>Cambiar estado</button>
                {fijaId !== null && <button type="button" className="enlace" onClick={() => fijar(null)}>Soltar</button>}
              </div>
              <div className={estilos.necesita}>
                <h3>Para cursarla necesitás</h3>
                {lista(hilo.necesita, 'No pide ninguna materia.')}
                {hilo.paraRendir.length > 0 && (
                  <>
                    <h3>Para rendirla, además</h3>
                    {hilo.paraRendir.length > MAXIMO_PARA_RENDIR
                      ? <p className={estilos.vacia}>Todas las demás obligatorias aprobadas y las 20 horas de electivas.</p>
                      : lista(hilo.paraRendir.map(materia => ({ materia, requiere: 'aprobada' as const })), '')}
                  </>
                )}
              </div>
              <div className={estilos.habilita}>
                <h3>Después te habilita</h3>
                {lista(hilo.habilita, 'No habilita ninguna materia.')}
              </div>
            </>
          ) : <p className={estilos.vacia}>Elegí una materia para ver qué necesita y qué habilita.</p>}
        </section>
      </div>
    </main>
  );
}

/** Ancho disponible para dibujar. En celular el lienzo está oculto y vale 0, así que no se dibuja nada. */
function useAncho() {
  const ref = useRef<HTMLDivElement>(null);
  const [ancho, setAncho] = useState(0);
  useEffect(() => {
    if (!ref.current) return;
    const observador = new ResizeObserver(([e]) => setAncho(Math.floor(e.contentRect.width)));
    observador.observe(ref.current);
    return () => observador.disconnect();
  }, []);
  return [ref, ancho] as const;
}
