import { describe, expect, it } from 'vitest';
import type { Materia } from '@/types';
import { agruparElectivas, anioActual, resumir } from './plan';
import { getEstadoVisual } from './correlatividades';

let id = 0;
const materia = (datos: Partial<Materia>): Materia => ({
  id: ++id, nombre: `Materia ${id}`, anio: 1, cuatrimestre: 0, esLibre: false, esConfigurable: false,
  correlativasCursar: [], correlativasAprobar: [], estado: 'PENDIENTE', nota: null, anioAcademico: null,
  cuatrimestreCursado: null, esElectiva: false, creditos: 0, excepcion: false, ...datos,
});
const electiva = (datos: Partial<Materia>) => materia({ esElectiva: true, creditos: 6, ...datos });

describe('resumir', () => {
  it('cuenta aparte las obligatorias y las horas de electivas', () => {
    const r = resumir([
      materia({ estado: 'APROBADA', nota: 8 }), materia({ estado: 'REGULAR' }),
      electiva({ estado: 'APROBADA', nota: 7 }), electiva({ estado: 'APROBADA', creditos: 8, nota: 9 }),
    ]);
    expect(r).toMatchObject({ aprobadas: 1, obligatorias: 2, horasElectivas: 7, regulares: 1, promedio: '8,00' });
  });

  it('una electiva que todavía se cursa no suma horas, pero sí cuenta como cursando', () => {
    expect(resumir([electiva({ estado: 'CURSANDO' })])).toMatchObject({ horasElectivas: 0, cursando: 1 });
  });

  it('sin notas no inventa un promedio', () => {
    expect(resumir([materia({ estado: 'APROBADA' })]).promedio).toBeNull();
  });
});

describe('anioActual', () => {
  it('es el año más alto que está cursando', () => {
    expect(anioActual([materia({ anio: 2, estado: 'CURSANDO' }), materia({ anio: 3, estado: 'CURSANDO' })])).toBe(3);
  });
  it('si no cursa nada, es el primero sin terminar', () => {
    expect(anioActual([materia({ anio: 1, estado: 'APROBADA' }), materia({ anio: 2 }), materia({ anio: 3 })])).toBe(2);
  });
  it('con todo aprobado muestra quinto', () => {
    expect(anioActual([materia({ anio: 1, estado: 'APROBADA' })])).toBe(5);
  });
});

describe('agruparElectivas', () => {
  const base = materia({ nombre: 'Base' });
  const lista = [
    base,
    electiva({ nombre: 'Hecha', estado: 'APROBADA' }),
    electiva({ nombre: 'Libre de requisitos' }),
    electiva({ nombre: 'Bloqueada', correlativasCursar: [base.id] }),
    electiva({ nombre: 'Vieja', seDicta: false }),
    electiva({ nombre: 'Vieja hecha', seDicta: false, estado: 'APROBADA' }),
  ];
  const grupos = agruparElectivas(lista, m => getEstadoVisual(m, lista));

  it('pone cada electiva en un solo grupo', () => {
    expect(grupos.map(g => [g.titulo, g.materias.map(m => m.nombre)])).toEqual([
      ['Hechas y en curso', ['Hecha', 'Vieja hecha']],
      ['Podés cursar', ['Libre de requisitos']],
      ['Todavía te faltan correlativas', ['Bloqueada']],
      ['Ya no se dictan', ['Vieja']],
    ]);
  });

  it('no muestra grupos vacíos', () => {
    expect(agruparElectivas([base], () => 'PENDIENTE')).toEqual([]);
  });
});
