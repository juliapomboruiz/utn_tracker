import { pedir } from './api';

export const LARGO_MINIMO = 15;

export interface Cuenta { nombre: string; email: string; }

const SIN_CONEXION = 'No pudimos conectarnos con el servidor. Revisá tu conexión y probá de nuevo.';

export const entrar = (email: string, password: string) =>
  enviar('/auth/login', { email, password }, 'No pudimos iniciar sesión. Probá de nuevo.');

export const registrar = (nombre: string, email: string, password: string) =>
  enviar('/auth/register', { nombre, email, password }, 'No se pudo crear la cuenta. Probá de nuevo.');

export const cambiarContrasena = (actual: string, nueva: string) =>
  enviar('/cuenta/contrasena', { actual, nueva }, 'No se pudo cambiar la contraseña. Probá de nuevo.', 'PUT');

export const borrarCuenta = (password: string) =>
  enviar('/cuenta/borrar', { password }, 'No se pudo borrar la cuenta. Probá de nuevo.');

export async function leerCuenta(): Promise<Cuenta> {
  const res = await pedir('/cuenta');
  if (!res.ok) throw new Error('No pudimos cargar tus datos.');
  return res.json();
}

/** Si algo falla, lanza un Error cuyo mensaje se le puede mostrar tal cual a la persona. */
async function enviar(ruta: string, datos: object, errorGeneral: string, method = 'POST'): Promise<void> {
  let res: Response;
  try {
    res = await pedir(ruta, { method, body: datos });
  } catch {
    throw new Error(SIN_CONEXION);
  }
  if (res.ok) return;
  // El backend manda { error } o, si hay campos mal completados, { errores: { campo: mensaje } }
  const cuerpo = await res.json().catch(() => null);
  const primerCampo = cuerpo?.errores && Object.values<string>(cuerpo.errores)[0];
  throw new Error(cuerpo?.error || primerCampo || errorGeneral);
}
