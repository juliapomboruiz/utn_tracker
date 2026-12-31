// @vitest-environment jsdom
import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { fetchMaterias, updateEstadoMateria } from '@/lib/api';
import { Estado, Materia } from '@/types';
import { MateriasProvider, useMaterias } from './MateriasContext';

vi.mock('@/lib/api', () => ({ fetchMaterias: vi.fn(), updateEstadoMateria: vi.fn() }));

const fisica = (estado: Estado) => ({
  id: 3, nombre: 'Física I', estado, correlativasCursar: [], correlativasAprobar: [],
}) as unknown as Materia;

function Seccion({ nombre }: { nombre: string }) {
  const { materias, loading, error, updateEstado, refetch } = useMaterias();
  if (loading) return <p>Cargando</p>;
  if (error) return <button onClick={refetch}>Reintentar</button>;
  return <button onClick={() => updateEstado(3, { estado: 'REGULAR' })}>{nombre}: {materias[0].estado}</button>;
}

const app = (seccion: string) => <MateriasProvider><Seccion key={seccion} nombre={seccion} /></MateriasProvider>;

beforeEach(() => {
  vi.mocked(fetchMaterias).mockReset().mockResolvedValue([fisica('CURSANDO')]);
  vi.mocked(updateEstadoMateria).mockReset().mockResolvedValue(fisica('REGULAR'));
});
afterEach(cleanup);

test('cambiar de sección no vuelve a pedir las materias y conserva lo editado', async () => {
  const { rerender } = render(app('grilla'));
  fireEvent.click(await screen.findByText('grilla: CURSANDO'));
  await screen.findByText('grilla: REGULAR');

  rerender(app('grafo'));

  expect(screen.getByText('grafo: REGULAR')).toBeTruthy(); // al instante, sin pasar por "Cargando"
  expect(fetchMaterias).toHaveBeenCalledTimes(1);
});

test('si la carga falla se puede reintentar', async () => {
  vi.mocked(fetchMaterias).mockRejectedValueOnce(new Error('sin conexión'));
  render(app('grilla'));

  fireEvent.click(await screen.findByText('Reintentar'));

  await screen.findByText('grilla: CURSANDO');
});

test('al volver a entrar se piden de nuevo, para no mostrar los datos de otra cuenta', async () => {
  const { unmount } = render(app('grilla'));
  await screen.findByText('grilla: CURSANDO');
  unmount();

  render(app('grilla'));

  await screen.findByText('grilla: CURSANDO');
  expect(fetchMaterias).toHaveBeenCalledTimes(2);
});
