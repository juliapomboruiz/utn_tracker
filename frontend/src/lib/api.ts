import { Materia, Estado } from '@/types';

/** La escucha AuthContext, que cierra la sesión y lleva al ingreso. */
export const SESION_VENCIDA = 'sesion-vencida';

/**
 * Pedido al backend. No hay que agregar el token: el navegador manda la cookie de sesión,
 * que el código de la página no puede leer.
 */
export async function pedir(ruta: string, opciones: { method?: string; body?: unknown } = {}): Promise<Response> {
  const res = await fetch(`/api${ruta}`, {
    method: opciones.method ?? 'GET',
    headers: { 'Content-Type': 'application/json' },
    body: opciones.body === undefined ? undefined : JSON.stringify(opciones.body),
  });
  // En /auth un 401 es una contraseña equivocada, no una sesión vencida
  if (res.status === 401 && !ruta.startsWith('/auth/')) window.dispatchEvent(new Event(SESION_VENCIDA));
  return res;
}

export async function fetchMaterias(): Promise<Materia[]> {
  const res = await pedir('/materias');
  if (!res.ok) throw new Error('Error al cargar materias');
  return res.json();
}

export async function updateEstadoMateria(
  materiaId: number,
  nuevoEstado: Estado,
  nota?: number | null,
  anio?: number | null,
  cuatrimestre?: number | null,
  excepcion?: boolean
): Promise<Materia> {
  const res = await pedir(`/materias/${materiaId}/estado`, {
    method: 'PUT',
    body: {
      estado: nuevoEstado,
      nota: nota,
      anioAcademico: anio,
      cuatrimestreCursado: cuatrimestre,
      excepcion: excepcion ?? false,
    },
  });

  if (!res.ok) {
    const errorText = await res.text();
    console.error(`Error ${res.status} del servidor:`, errorText);
    throw new Error(`Error ${res.status}: ${errorText || 'Fallo desconocido'}`);
  }

  return res.json();
}
