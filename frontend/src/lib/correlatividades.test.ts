import { describe, expect, it } from 'vitest';
import type { Estado, Materia } from '@/types';
import { calcularFaltantes, getEstadoVisual } from './correlatividades';

function materia(id: number, estado: Estado, extra: Partial<Materia> = {}): Materia {
  return {
    id, nombre: `Materia ${id}`, anio: 1, cuatrimestre: 1, esLibre: false, esConfigurable: false,
    correlativasCursar: [], correlativasAprobar: [], estado, nota: null, anioAcademico: null,
    cuatrimestreCursado: null, esElectiva: false, creditos: 0, excepcion: false, ...extra,
  };
}

describe('correlativa que tiene que estar cursada', () => {
  const fisica2 = materia(10, 'PENDIENTE', { correlativasCursar: [3] });

  it.each<[Estado, 'DISPONIBLE' | 'PENDIENTE']>([
    ['PENDIENTE', 'PENDIENTE'],
    ['CURSANDO', 'PENDIENTE'],
    ['REGULAR', 'DISPONIBLE'],
    ['APROBADA', 'DISPONIBLE'],
  ])('con Física I %s, Física II queda %s', (estadoFisica1, esperado) => {
    expect(getEstadoVisual(fisica2, [materia(3, estadoFisica1), fisica2])).toBe(esperado);
  });
});

describe('correlativa que tiene que estar aprobada', () => {
  const economia = materia(18, 'PENDIENTE', { correlativasAprobar: [1] });

  it.each<[Estado, 'DISPONIBLE' | 'PENDIENTE']>([
    ['CURSANDO', 'PENDIENTE'],
    ['REGULAR', 'PENDIENTE'],
    ['APROBADA', 'DISPONIBLE'],
  ])('con la correlativa %s queda %s', (estado, esperado) => {
    expect(getEstadoVisual(economia, [materia(1, estado), economia])).toBe(esperado);
  });
});

describe('getEstadoVisual', () => {
  it('sin correlativas, una materia pendiente está disponible', () => {
    const m = materia(1, 'PENDIENTE');
    expect(getEstadoVisual(m, [m])).toBe('DISPONIBLE');
  });

  it('respeta el estado registrado por excepción aunque falten correlativas', () => {
    const m = materia(10, 'CURSANDO', { correlativasCursar: [3], excepcion: true });
    expect(getEstadoVisual(m, [materia(3, 'CURSANDO'), m])).toBe('CURSANDO');
  });
});

describe('calcularFaltantes', () => {
  const m = materia(10, 'PENDIENTE', { correlativasCursar: [3], correlativasAprobar: [1] });

  it('informa cada correlativa que falta, con lo que pide y cómo está', () => {
    expect(calcularFaltantes(m, 'CURSANDO', [materia(3, 'CURSANDO'), materia(1, 'REGULAR'), m])).toEqual([
      { id: 3, nombre: 'Materia 3', requiere: 'cursada', actual: 'CURSANDO' },
      { id: 1, nombre: 'Materia 1', requiere: 'aprobada', actual: 'REGULAR' },
    ]);
  });

  it('volver a Pendiente nunca pide correlativas', () => {
    expect(calcularFaltantes(m, 'PENDIENTE', [m])).toEqual([]);
  });
});

describe('electivas que piden algo distinto para rendir', () => {
  // Métodos Ágiles: DSI cursada para cursar y aprobada para rendir
  const agiles = materia(114, 'PENDIENTE', { correlativasCursar: [23], correlativasRendir: [23] });
  const conDsi = (estado: Estado) => [materia(23, estado), agiles];

  it('con DSI regular se puede cursar', () => {
    expect(getEstadoVisual(agiles, conDsi('REGULAR'))).toBe('DISPONIBLE');
    expect(calcularFaltantes(agiles, 'CURSANDO', conDsi('REGULAR'))).toEqual([]);
    expect(calcularFaltantes(agiles, 'REGULAR', conDsi('REGULAR'))).toEqual([]);
  });

  it('para aprobarla, DSI tiene que estar aprobada', () => {
    expect(calcularFaltantes(agiles, 'APROBADA', conDsi('REGULAR'))).toEqual([
      { id: 23, nombre: 'Materia 23', requiere: 'aprobada', actual: 'REGULAR' },
    ]);
    expect(calcularFaltantes(agiles, 'APROBADA', conDsi('APROBADA'))).toEqual([]);
  });

  it('una obligatoria pide lo mismo para cursar y para rendir', () => {
    const fisica2 = materia(10, 'PENDIENTE', { correlativasCursar: [3] });
    expect(calcularFaltantes(fisica2, 'APROBADA', [materia(3, 'REGULAR'), fisica2])).toEqual([]);
  });

  it('no repite una correlativa pedida cursada y aprobada', () => {
    const m = materia(115, 'PENDIENTE', { correlativasCursar: [15], correlativasAprobar: [15] });
    expect(calcularFaltantes(m, 'CURSANDO', [materia(15, 'CURSANDO'), m])).toHaveLength(1);
  });
});

describe('electiva que ya no se dicta', () => {
  it('nunca aparece disponible, aunque no le falten correlativas', () => {
    const m = materia(112, 'PENDIENTE', { seDicta: false });
    expect(getEstadoVisual(m, [m])).toBe('PENDIENTE');
  });

  it('se puede registrar y conserva su estado si ya la hiciste', () => {
    const m = materia(112, 'APROBADA', { seDicta: false });
    expect(getEstadoVisual(m, [m])).toBe('APROBADA');
    expect(calcularFaltantes(m, 'APROBADA', [m])).toEqual([]);
  });
});
