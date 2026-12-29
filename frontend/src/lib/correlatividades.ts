import type { Estado, EstadoVisual, Materia } from '@/types';

// Estados que cumplen una correlativa "cursada". CURSANDO no alcanza:
// recién cuenta cuando la materia pasa a REGULAR.
const CUMPLE_CURSADA: Estado[] = ['REGULAR', 'APROBADA'];

export interface Faltante {
  id: number;
  nombre: string;
  requiere: 'cursada' | 'aprobada';
  actual: Estado;
}

/**
 * Correlativas que todavía no se cumplen. Para cursar se miran las cursadas y aprobadas;
 * para rendir se suman las que tienen que estar aprobadas recién al rendir.
 */
function correlativasFaltantes(m: Materia, materias: Materia[], para: 'cursar' | 'rendir'): Faltante[] {
  const aprobadas = Array.from(new Set([
    ...m.correlativasAprobar,
    ...(para === 'rendir' ? m.correlativasRendir ?? [] : []),
  ]));
  // Si una correlativa se pide cursada y también aprobada, alcanza con informar la más exigente
  const cursadas = m.correlativasCursar.filter(id => !aprobadas.includes(id));
  const porId = new Map(materias.map(x => [x.id, x]));
  const faltantes = (ids: number[], requiere: Faltante['requiere'], validos: Estado[]) =>
    ids
      .map(id => ({
        id,
        nombre: porId.get(id)?.nombre ?? `#${id}`,
        requiere,
        actual: porId.get(id)?.estado ?? ('PENDIENTE' as Estado),
      }))
      .filter(f => !validos.includes(f.actual));

  return [
    ...faltantes(cursadas, 'cursada', CUMPLE_CURSADA),
    ...faltantes(aprobadas, 'aprobada', ['APROBADA']),
  ];
}

/** Correlativas que faltan para pasar la materia al estado elegido. */
export function calcularFaltantes(m: Materia, estado: Estado, materias: Materia[]): Faltante[] {
  if (estado === 'PENDIENTE') return [];
  return correlativasFaltantes(m, materias, estado === 'APROBADA' ? 'rendir' : 'cursar');
}

/**
 * Materias ya empezadas o aprobadas que dejarían de cumplir sus correlativas si `m` pasa a `nuevo`.
 * Sirve para avisar, no para bloquear: bajar un estado puede ser corregir un error de carga.
 * Las que ya están registradas por excepción no se informan.
 */
export function materiasAfectadas(m: Materia, nuevo: Estado, materias: Materia[]): Materia[] {
  const conCambio = materias.map(x => (x.id === m.id ? { ...x, estado: nuevo } : x));
  const leFalta = (x: Materia, plan: Materia[]) =>
    calcularFaltantes(x, x.estado, plan).some(f => f.id === m.id);

  return materias.filter(x =>
    x.id !== m.id && !x.excepcion && leFalta(x, conCambio) && !leFalta(x, materias));
}

/** Una materia pendiente se muestra DISPONIBLE si se dicta y no le falta ninguna correlativa. */
export function getEstadoVisual(m: Materia, materias: Materia[]): EstadoVisual {
  if (m.estado !== 'PENDIENTE') return m.estado;
  if (m.seDicta === false) return 'PENDIENTE';
  return correlativasFaltantes(m, materias, 'cursar').length === 0 ? 'DISPONIBLE' : 'PENDIENTE';
}
