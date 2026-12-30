'use client';

import { useState } from 'react';
import { ESTADO_NOMBRE, EstadoVisual, Materia } from '@/types';
import { agruparElectivas, anioActual, ANIOS, CUATRIMESTRES, nombreAnio } from '@/lib/plan';
import MateriaBloque from '@/components/MateriaBloque/MateriaBloque';
import estilos from './GrillaCarrera.module.css';

interface Props {
  materias: Materia[];
  getEstadoVisual: (m: Materia) => EstadoVisual;
  onClickMateria: (m: Materia) => void;
}

const REFERENCIA: EstadoVisual[] = ['APROBADA', 'REGULAR', 'CURSANDO', 'DISPONIBLE', 'PENDIENTE'];

/**
 * En computadora se ven los cinco años juntos; en celular, uno por vez. Los dos menús cambian
 * el mismo valor y el CSS decide cuál se ve: así no hay que averiguar el tamaño de la pantalla en JavaScript.
 */
export default function GrillaCarrera({ materias, getEstadoVisual, onClickMateria }: Props) {
  const [anio, setAnio] = useState(() => anioActual(materias));
  const [electivas, setElectivas] = useState(false);

  const bloque = (m: Materia) => (
    <MateriaBloque key={m.id} materia={m} estado={getEstadoVisual(m)} onClick={() => onClickMateria(m)} />
  );

  return (
    <main className={estilos.grilla}>
      <div className={estilos.barra}>
        <div className={estilos.solapas} role="group" aria-label="Qué materias ver">
          <button type="button" aria-pressed={!electivas} onClick={() => setElectivas(false)}>Obligatorias</button>
          <button type="button" aria-pressed={electivas} onClick={() => setElectivas(true)}>Electivas</button>
        </div>
        <ul className={estilos.referencia} aria-label="Referencia de colores">
          {REFERENCIA.map(e => <li key={e} data-estado={e}>{ESTADO_NOMBRE[e]}</li>)}
        </ul>
      </div>

      <div className={estilos.anios} role="group" aria-label="Qué año ver">
        {ANIOS.map(a => (
          <button key={a} type="button" aria-label={nombreAnio(a)} aria-pressed={!electivas && a === anio}
            onClick={() => { setAnio(a); setElectivas(false); }}>{a}°</button>
        ))}
        <button type="button" aria-label="Electivas" aria-pressed={electivas} onClick={() => setElectivas(true)}>Elec.</button>
      </div>

      {electivas
        ? agruparElectivas(materias, getEstadoVisual).map(g => (
          <section key={g.titulo} className={estilos.grupo}>
            <h2>{g.titulo}</h2>
            <div className={estilos.electivas}>{g.materias.map(bloque)}</div>
          </section>
        ))
        : (
          <div className={estilos.columnas}>
            {ANIOS.map(a => {
              const delAnio = materias.filter(m => !m.esElectiva && m.anio === a);
              return (
                <section key={a} className={a === anio ? undefined : estilos.otroAnio}>
                  <h2>
                    {nombreAnio(a)}{' '}
                    <span className={estilos.total}>{delAnio.filter(m => m.estado === 'APROBADA').length}/{delAnio.length}</span>
                  </h2>
                  {CUATRIMESTRES.map(({ valor, titulo }) => {
                    const lista = delAnio.filter(m => m.cuatrimestre === valor);
                    return lista.length > 0 && (
                      <div key={valor} className={estilos.cuatrimestre}><h3>{titulo}</h3>{lista.map(bloque)}</div>
                    );
                  })}
                </section>
              );
            })}
          </div>
        )}
    </main>
  );
}
