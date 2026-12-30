import { Fuente, Intercambio, preguntarAsistente } from './asistente';

export type Mensaje = { autor: 'alumno' | 'asistente' | 'error'; texto: string; fuentes?: Fuente[] };

export interface Conversacion {
  mensajes: Mensaje[];
  esperando: boolean;
  restantes: number | null;
}

const CLAVE = 'conversacion-asistente';
const ANTERIORES = 3;
const MAXIMO_RESPUESTA = 4000;
export const VACIA: Conversacion = { mensajes: [], esperando: false, restantes: null };

/**
 * La conversación vive afuera del componente: si el alumno cambia de pestaña mientras espera,
 * la respuesta llega igual. sessionStorage la conserva al recargar, y el navegador la borra al
 * cerrar la pestaña. No va a localStorage porque la computadora puede ser compartida.
 */
let actual: Conversacion | null = null;
const oyentes = new Set<() => void>();

export function suscribir(oyente: () => void) {
  oyentes.add(oyente);
  return () => { oyentes.delete(oyente); };
}

export function leer(): Conversacion {
  actual ??= guardada();
  return actual;
}

/** Devuelve true si salió bien. */
export async function preguntar(texto: string): Promise<boolean> {
  const pregunta = texto.trim();
  if (!pregunta || leer().esperando) return false;

  const anteriores = intercambios(leer().mensajes).slice(-ANTERIORES);
  const enviada = cambiar({ mensajes: [...leer().mensajes, { autor: 'alumno', texto: pregunta }], esperando: true });
  try {
    const { respuesta, fuentes, preguntasRestantes } = await preguntarAsistente(pregunta, anteriores);
    // Si mientras tanto empezó otra conversación o cerró sesión, esta respuesta ya no va
    if (leer() !== enviada) return true;
    cambiar({
      mensajes: [...enviada.mensajes, { autor: 'asistente', texto: respuesta, fuentes }],
      esperando: false, restantes: preguntasRestantes,
    });
    return true;
  } catch (e) {
    if (leer() !== enviada) return true;
    cambiar({ mensajes: [...enviada.mensajes, { autor: 'error', texto: (e as Error).message }], esperando: false });
    return false;
  }
}

export function empezarOtra() {
  cambiar({ mensajes: [], esperando: false });
}

/** Al cerrar sesión no tiene que quedar nada para quien entre después. */
export function borrarConversacion() {
  cambiar(VACIA);
}

/** Las preguntas que tuvieron respuesta. Las que fallaron no le sirven al modelo. */
export function intercambios(mensajes: Mensaje[]): Intercambio[] {
  return mensajes.flatMap((m, i) => {
    const siguiente = mensajes[i + 1];
    return m.autor === 'alumno' && siguiente?.autor === 'asistente'
      ? [{ pregunta: m.texto, respuesta: siguiente.texto.slice(0, MAXIMO_RESPUESTA) }]
      : [];
  });
}

function cambiar(cambios: Partial<Conversacion>): Conversacion {
  actual = { ...leer(), ...cambios };
  try {
    const { mensajes, restantes } = actual;
    if (mensajes.length > 0) sessionStorage.setItem(CLAVE, JSON.stringify({ mensajes, restantes }));
    else sessionStorage.removeItem(CLAVE);
  } catch { /* sin almacenamiento, el chat funciona igual hasta recargar */ }
  oyentes.forEach(avisar => avisar());
  return actual;
}

function guardada(): Conversacion {
  try {
    const { mensajes, restantes } = JSON.parse(sessionStorage.getItem(CLAVE) ?? '');
    // Si recargó mientras esperaba, quedó una pregunta sin respuesta
    if (mensajes.at(-1).autor === 'alumno') {
      mensajes.push({ autor: 'error', texto: 'Se recargó la página antes de recibir la respuesta. Volvé a preguntar.' });
    }
    return { mensajes, esperando: false, restantes };
  } catch {
    return VACIA;
  }
}
