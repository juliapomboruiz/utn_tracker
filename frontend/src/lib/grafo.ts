import type { Materia } from '@/types';
import { ANIOS, CUATRIMESTRES } from './plan';

export type Requiere = 'cursada' | 'aprobada';
export interface Relacion { materia: Materia; requiere: Requiere; }

export interface Hilo {
  necesita: Relacion[];
  /** Lo que se suma recién para rendir (electivas y Proyecto Final). */
  paraRendir: Materia[];
  habilita: Relacion[];
}

/** Si una correlativa se pide cursada y también aprobada, vale la más exigente. */
function requisito(m: Materia, id: number): Requiere | null {
  if (m.correlativasAprobar.includes(id)) return 'aprobada';
  return m.correlativasCursar.includes(id) ? 'cursada' : null;
}

/** Lo que necesita una materia y lo que habilita, un paso para cada lado. */
export function hiloDe(elegida: Materia, materias: Materia[]): Hilo {
  const relaciones = (requiere: (x: Materia) => Requiere | null) => materias.flatMap(materia => {
    const r = requiere(materia);
    return r ? [{ materia, requiere: r }] : [];
  });
  return {
    necesita: relaciones(x => requisito(elegida, x.id)),
    paraRendir: materias.filter(x =>
      elegida.correlativasRendir?.includes(x.id) && !elegida.correlativasAprobar.includes(x.id)),
    habilita: relaciones(x => requisito(x, elegida.id)),
  };
}

export const NODO = { alto: 54, separacion: 12, margen: 18, titulo: 34 };

export interface Linea { desde: number; hasta: number; requiere: Requiere; delHilo: boolean; trazo: string; }
export interface Dibujo {
  nodos: { materia: Materia; x: number; y: number; delHilo: boolean }[];
  lineas: Linea[];
  anchoNodo: number;
  alto: number;
}

/**
 * Ubica una columna por año. La sexta es para las electivas y muestra solo las del hilo elegido:
 * con todas a la vez, las líneas no se podrían seguir.
 */
export function dibujar(materias: Materia[], elegida: Materia | null, ancho: number): Dibujo {
  const hilo = elegida && hiloDe(elegida, materias);
  const ids = new Set(hilo ? [elegida, ...[...hilo.necesita, ...hilo.habilita].map(r => r.materia)].map(m => m.id) : []);
  const orden = (m: Materia) => CUATRIMESTRES.findIndex(c => c.valor === m.cuatrimestre);

  const columnas = [
    ...ANIOS.map(a => materias.filter(m => !m.esElectiva && m.anio === a).sort((p, q) => orden(p) - orden(q))),
    materias.filter(m => m.esElectiva && ids.has(m.id)),
  ];
  const paso = (ancho + NODO.margen) / columnas.length;
  const anchoNodo = paso - NODO.margen;
  const nodos = columnas.flatMap((columna, c) => columna.map((materia, f) => ({
    materia, x: c * paso, y: NODO.titulo + f * (NODO.alto + NODO.separacion), delHilo: ids.has(materia.id),
  })));

  const porId = new Map(nodos.map(n => [n.materia.id, n]));
  const lineas = nodos.flatMap(destino => nodos.flatMap(origen => {
    const requiere = requisito(destino.materia, origen.materia.id);
    if (!requiere) return [];
    const delHilo = elegida !== null && (destino.materia.id === elegida.id || origen.materia.id === elegida.id);
    if (!delHilo && (destino.materia.esElectiva || origen.materia.esElectiva)) return [];
    return [{ desde: origen.materia.id, hasta: destino.materia.id, requiere, delHilo, trazo: curva(porId.get(origen.materia.id)!, destino, anchoNodo) }];
  }));

  return {
    nodos, anchoNodo,
    // Las del hilo van al final para que queden encima
    lineas: lineas.sort((a, b) => Number(a.delHilo) - Number(b.delHilo)),
    alto: NODO.titulo + Math.max(1, ...columnas.map(c => c.length)) * (NODO.alto + NODO.separacion),
  };
}

function curva(a: { x: number; y: number }, b: { x: number; y: number }, anchoNodo: number): string {
  const medio = NODO.alto / 2;
  const [y1, y2] = [a.y + medio, b.y + medio];
  if (a.x === b.x) { // misma columna (dos electivas): rodea por la derecha
    const x = a.x + anchoNodo;
    return `M${x} ${y1} C${x + 30} ${y1} ${x + 30} ${y2} ${x} ${y2}`;
  }
  const x1 = a.x + anchoNodo;
  const tiron = Math.max((b.x - x1) / 2, 14);
  return `M${x1} ${y1} C${x1 + tiron} ${y1} ${b.x - tiron} ${y2} ${b.x} ${y2}`;
}
