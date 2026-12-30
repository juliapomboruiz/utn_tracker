import { describe, expect, it } from 'vitest';
import type { Materia } from '@/types';
import { dibujar, hiloDe } from './grafo';

const materia = (id: number, datos: Partial<Materia> = {}): Materia => ({
  id, nombre: `Materia ${id}`, anio: 1, cuatrimestre: 0, esLibre: false, esConfigurable: false,
  correlativasCursar: [], correlativasAprobar: [], estado: 'PENDIENTE', nota: null, anioAcademico: null,
  cuatrimestreCursado: null, esElectiva: false, creditos: 0, excepcion: false, ...datos,
});

// 1 → 2 → 3, y la electiva 101 pide la 2 (aprobada) y además la 1 para rendir
const plan = [
  materia(1),
  materia(2, { anio: 2, correlativasCursar: [1] }),
  materia(3, { anio: 3, correlativasCursar: [2], correlativasAprobar: [2, 1] }),
  materia(4),
  materia(101, { anio: 4, esElectiva: true, correlativasAprobar: [2], correlativasRendir: [1, 2] }),
  materia(102, { anio: 4, esElectiva: true }),
];
const [m1, m2, m3, , e101] = plan;
const resumen = (r: { materia: Materia; requiere: string }[]) => r.map(x => [x.materia.id, x.requiere]);

describe('hiloDe', () => {
  it('muestra lo que necesita y lo que habilita', () => {
    const hilo = hiloDe(m2, plan);
    expect(resumen(hilo.necesita)).toEqual([[1, 'cursada']]);
    expect(resumen(hilo.habilita)).toEqual([[3, 'aprobada'], [101, 'aprobada']]);
  });
  it('si se pide cursada y aprobada, informa una sola vez la más exigente', () => {
    expect(resumen(hiloDe(m3, plan).necesita)).toEqual([[1, 'aprobada'], [2, 'aprobada']]);
  });
  it('para rendir solo agrega lo que no se pedía antes', () => {
    expect(hiloDe(e101, plan).paraRendir).toEqual([m1]);
  });
});

describe('dibujar', () => {
  const marcadas = (d: ReturnType<typeof dibujar>) => d.nodos.filter(n => n.delHilo).map(n => n.materia.id);

  it('sin una materia elegida no resalta nada ni muestra electivas', () => {
    const d = dibujar(plan, null, 900);
    expect(marcadas(d)).toEqual([]);
    expect(d.nodos.map(n => n.materia.id)).toEqual([1, 4, 2, 3]);
  });
  it('resalta la elegida, sus correlativas y las electivas relacionadas', () => {
    const d = dibujar(plan, m2, 900);
    expect(marcadas(d)).toEqual([1, 2, 3, 101]);
    expect(d.lineas.filter(l => l.delHilo).map(l => [l.desde, l.hasta])).toEqual([[1, 2], [2, 3], [2, 101]]);
  });
  it('deja las líneas del hilo al final, para que queden encima', () => {
    expect(dibujar(plan, m2, 900).lineas.at(-1)?.delHilo).toBe(true);
    expect(dibujar(plan, m2, 900).lineas[0].delHilo).toBe(false);
  });
  it('usa todo el ancho y nada más', () => {
    const d = dibujar(plan, m2, 900);
    expect(Math.max(...d.nodos.map(n => n.x)) + d.anchoNodo).toBeCloseTo(900);
  });
});
