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

/** Correlativas de la materia que todavía no se cumplen. */
function correlativasFaltantes(m: Materia, materias: Materia[]): Faltante[] {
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
    ...faltantes(m.correlativasCursar, 'cursada', CUMPLE_CURSADA),
    ...faltantes(m.correlativasAprobar, 'aprobada', ['APROBADA']),
  ];
}

/** Correlativas que faltan para pasar la materia al estado elegido. */
export function calcularFaltantes(m: Materia, estado: Estado, materias: Materia[]): Faltante[] {
  return estado === 'PENDIENTE' ? [] : correlativasFaltantes(m, materias);
}

/** Una materia pendiente se muestra DISPONIBLE si no le falta ninguna correlativa. */
export function getEstadoVisual(m: Materia, materias: Materia[]): EstadoVisual {
  if (m.estado !== 'PENDIENTE') return m.estado;
  return correlativasFaltantes(m, materias).length === 0 ? 'DISPONIBLE' : 'PENDIENTE';
}
