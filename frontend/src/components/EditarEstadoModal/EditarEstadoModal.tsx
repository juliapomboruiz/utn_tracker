'use client';

import { useEffect, useMemo, useRef, useState } from 'react';
import { Materia, Estado, UpdateEstadoPayload, ESTADO_NOMBRE } from '@/types';
import { calcularFaltantes, materiasAfectadas } from '@/lib/correlatividades';
import { horasDe, nombreAnio } from '@/lib/plan';
import EstadoIcono from '@/components/EstadoIcono/EstadoIcono';
import estilos from './EditarEstadoModal.module.css';

interface Props {
  materia: Materia;
  materias: Materia[];
  onSave: (payload: UpdateEstadoPayload) => Promise<void>;
  onClose: () => void;
}

const OPTS: Estado[] = ['PENDIENTE', 'CURSANDO', 'REGULAR', 'APROBADA'];

const DICTADO = ['anual', 'primer cuatrimestre', 'segundo cuatrimestre'];
const enMinuscula = (e: Estado) => ESTADO_NOMBRE[e].toLowerCase();

export default function EditarEstadoModal({ materia: m, materias, onSave, onClose }: Props) {
  const [estado,   setEstado]   = useState<Estado>(m.estado);
  const [nota,     setNota]     = useState(m.nota !== null ? String(m.nota) : '');
  const [saving,   setSaving]   = useState(false);
  const [excepcion, setExcepcion] = useState<boolean>(m.excepcion);
  const [error,    setError]    = useState(false);
  const ficha = useRef<HTMLDivElement>(null);

  // Al abrir, el foco pasa a la ficha; al cerrar, vuelve a donde estaba. Escape la cierra.
  const cerrar = useRef(onClose);
  cerrar.current = onClose;
  useEffect(() => {
    const anterior = document.activeElement as HTMLElement | null;
    ficha.current?.focus();
    const alTeclear = (e: KeyboardEvent) => { if (e.key === 'Escape') cerrar.current(); };
    document.addEventListener('keydown', alTeclear);
    return () => {
      document.removeEventListener('keydown', alTeclear);
      anterior?.focus();
    };
  }, []);

  const faltantes = useMemo(() => calcularFaltantes(m, estado, materias), [m, estado, materias]);
  const afectadas = useMemo(() => materiasAfectadas(m, estado, materias), [m, estado, materias]);
  const requiereExcepcion = faltantes.length > 0;
  const puedeGuardar = !saving && (!requiereExcepcion || excepcion);

  const hasNota = estado === 'REGULAR' || estado === 'APROBADA';
  const rendir  = m.correlativasRendir ?? [];
  const nombre  = (id: number) => materias.find(x => x.id === id)?.nombre ?? `#${id}`;

  async function handleSave() {
    if (!puedeGuardar) return;
    setSaving(true);
    setError(false);
    try {
      await onSave({
        estado,
        nota: hasNota && nota !== '' ? parseFloat(nota) : null,
        excepcion: requiereExcepcion && excepcion,
      });
    } catch {
      setError(true);
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className={estilos.velo} onClick={e => { if (e.target === e.currentTarget) onClose(); }}>
      <div ref={ficha} className={estilos.ficha} role="dialog" aria-modal="true" aria-labelledby="titulo-ficha" tabIndex={-1}>
        <h2 id="titulo-ficha">{m.nombre}</h2>
        <p className={estilos.dato}>
          {m.esElectiva ? `Electiva de ${horasDe(m)} horas` : `${nombreAnio(m.anio)}, ${DICTADO[m.cuatrimestre]}`}
          {m.esLibre && '. Se puede rendir libre'}
          {m.seDicta === false && '. La facultad ya no la dicta: si la hiciste, las horas te cuentan igual'}
        </p>

        <div className={estilos.opciones} role="group" aria-label="Estado">
          {OPTS.map(opt => (
            <button key={opt} type="button" aria-pressed={estado === opt} onClick={() => setEstado(opt)}>
              <EstadoIcono estado={opt} />{ESTADO_NOMBRE[opt]}
            </button>
          ))}
        </div>

        {hasNota && (
          <label className={estilos.nota}>
            Nota final
            <input type="number" min="1" max="10" step="0.25" inputMode="decimal" placeholder="Del 1 al 10"
              value={nota} onChange={e => setNota(e.target.value)} />
          </label>
        )}

        {requiereExcepcion && (
          <div className={estilos.atencion}>
            <p><strong>No cumplís las correlatividades para marcarla como {enMinuscula(estado)}</strong></p>
            <ul>
              {faltantes.map(f => (
                <li key={`${f.id}-${f.requiere}`}>
                  {f.nombre}: necesitás tenerla {f.requiere === 'cursada' ? 'regular' : 'aprobada'} (está {enMinuscula(f.actual)})
                </li>
              ))}
            </ul>
            <label className={estilos.excepcion}>
              <input type="checkbox" checked={excepcion} onChange={e => setExcepcion(e.target.checked)} />
              <span><strong>Registrar como excepción.</strong> La facultad me habilitó a cursarla o rendirla igual.</span>
            </label>
          </div>
        )}

        {/* Materias que quedarían sin cumplir sus correlativas */}
        {afectadas.length > 0 && (
          <div role="status" className={estilos.atencion}>
            <p><strong>{afectadas.length === 1 ? 'Otra materia necesita' : `Otras ${afectadas.length} materias necesitan`} a esta</strong></p>
            <ul>{afectadas.map(a => <li key={a.id}>{a.nombre} (está {enMinuscula(a.estado)})</li>)}</ul>
            <p>Si guardás, no cambian de estado, pero dejan de cumplir sus correlatividades. Revisalas después.</p>
          </div>
        )}

        {(m.correlativasCursar.length > 0 || m.correlativasAprobar.length > 0 || rendir.length > 0) && (
          <details className={estilos.correlativas}>
            <summary>Ver sus correlatividades</summary>
            {m.correlativasCursar.length > 0 && <p><strong>Cursadas:</strong> {m.correlativasCursar.map(nombre).join(', ')}.</p>}
            {m.correlativasAprobar.length > 0 && <p><strong>Aprobadas:</strong> {m.correlativasAprobar.map(nombre).join(', ')}.</p>}
            {rendir.length > 0 && <p><strong>Aprobadas para rendir:</strong> {rendir.map(nombre).join(', ')}.</p>}
          </details>
        )}

        {error && <p role="alert" className={estilos.atencion}>No se pudo guardar. Revisá tu conexión y probá de nuevo.</p>}

        <div className={estilos.botones}>
          <button type="button" className="boton" onClick={handleSave} disabled={!puedeGuardar}>
            {saving ? 'Guardando…' : requiereExcepcion && excepcion ? 'Guardar como excepción' : 'Guardar cambios'}
          </button>
          <button type="button" className="enlace" onClick={onClose}>Cancelar</button>
        </div>
      </div>
    </div>
  );
}
