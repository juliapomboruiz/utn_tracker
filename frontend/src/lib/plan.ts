import type { EstadoVisual, Materia } from '@/types';

export const ANIOS = [1, 2, 3, 4, 5] as const;
export const HORAS_REQUERIDAS = 20;

const NOMBRES_ANIO = ['Primer año', 'Segundo año', 'Tercer año', 'Cuarto año', 'Quinto año'];
export const nombreAnio = (anio: number) => NOMBRES_ANIO[anio - 1] ?? `Año ${anio}`;

/** 0 = anual. El orden es el que se muestra dentro de cada año. */
export const CUATRIMESTRES = [
  { valor: 0, titulo: 'Anuales' },
  { valor: 1, titulo: 'Primer cuatrimestre' },
  { valor: 2, titulo: 'Segundo cuatrimestre' },
] as const;

/** La base guarda créditos, que son el doble de las horas que publica la facultad. */
export const horasDe = (m: Materia) => m.creditos / 2;

const aprobada = (m: Materia) => m.estado === 'APROBADA';

export interface Resumen {
  aprobadas: number;
  obligatorias: number;
  horasElectivas: number;
  cursando: number;
  regulares: number;
  promedio: string | null; // null = todavía no hay notas
}

export function resumir(materias: Materia[]): Resumen {
  const obligatorias = materias.filter(m => !m.esElectiva);
  const notas = materias.filter(aprobada).flatMap(m => (m.nota === null ? [] : [m.nota]));
  return {
    aprobadas: obligatorias.filter(aprobada).length,
    obligatorias: obligatorias.length,
    horasElectivas: materias.filter(m => m.esElectiva && aprobada(m)).reduce((t, m) => t + horasDe(m), 0),
    // Acá cuentan también las electivas: es la carga total del alumno
    cursando: materias.filter(m => m.estado === 'CURSANDO').length,
    regulares: materias.filter(m => m.estado === 'REGULAR').length,
    promedio: notas.length === 0
      ? null
      : (notas.reduce((a, b) => a + b, 0) / notas.length).toFixed(2).replace('.', ','),
  };
}

/** Año que se abre primero en el celular: el más alto que está cursando o, si no cursa, el primero sin terminar. */
export function anioActual(materias: Materia[]): number {
  const obligatorias = materias.filter(m => !m.esElectiva);
  const cursando = obligatorias.filter(m => m.estado === 'CURSANDO').map(m => m.anio);
  if (cursando.length > 0) return Math.max(...cursando);
  return ANIOS.find(a => obligatorias.some(m => m.anio === a && !aprobada(m))) ?? 5;
}

export interface GrupoElectivas { titulo: string; materias: Materia[]; }

/** Las electivas no dependen de un año, así que se agrupan por lo que el alumno puede hacer con cada una. */
export function agruparElectivas(materias: Materia[], estadoVisual: (m: Materia) => EstadoVisual): GrupoElectivas[] {
  const electivas = materias.filter(m => m.esElectiva);
  const empezada = (m: Materia) => m.estado !== 'PENDIENTE';
  const seDicta = (m: Materia) => m.seDicta !== false;
  return [
    { titulo: 'Hechas y en curso', materias: electivas.filter(empezada) },
    { titulo: 'Podés cursar', materias: electivas.filter(m => estadoVisual(m) === 'DISPONIBLE') },
    { titulo: 'Todavía te faltan correlativas', materias: electivas.filter(m => seDicta(m) && estadoVisual(m) === 'PENDIENTE') },
    { titulo: 'Ya no se dictan', materias: electivas.filter(m => !seDicta(m) && !empezada(m)) },
  ].filter(g => g.materias.length > 0);
}
