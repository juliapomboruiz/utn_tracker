import { pedir } from './api';

export const LARGO_MINIMO = 15;

export interface Sesion { nombre: string; }

const SIN_CONEXION = 'No pudimos conectarnos con el servidor. Revisá tu conexión y probá de nuevo.';

export const entrar = (email: string, password: string) =>
  enviar('login', { email, password }, 'No pudimos iniciar sesión. Probá de nuevo.');

export const registrar = (nombre: string, email: string, password: string) =>
  enviar('register', { nombre, email, password }, 'No se pudo crear la cuenta. Probá de nuevo.');

/** Si algo falla, lanza un Error cuyo mensaje se le puede mostrar tal cual a la persona. */
async function enviar(ruta: string, datos: object, errorGeneral: string): Promise<Sesion> {
  let res: Response;
  try {
    res = await pedir(`/auth/${ruta}`, { method: 'POST', body: datos });
  } catch {
    throw new Error(SIN_CONEXION);
  }
  if (res.ok) return res.json();
  // El backend manda { error } o, si hay campos mal completados, { errores: { campo: mensaje } }
  const cuerpo = await res.json().catch(() => null);
  const primerCampo = cuerpo?.errores && Object.values<string>(cuerpo.errores)[0];
  throw new Error(cuerpo?.error || primerCampo || errorGeneral);
}
