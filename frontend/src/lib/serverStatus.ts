import { API_BASE } from '@/lib/api';

interface Opciones {
  /** Cuánto esperar cada intento antes de cortarlo. */
  timeoutMs?: number;
  /** Pausa entre intentos. */
  pausaMs?: number;
  /** Cuánto insistir en total antes de rendirse. */
  limiteMs?: number;
  signal?: AbortSignal;
}

const esperar = (ms: number) => new Promise(resolve => setTimeout(resolve, ms));

/**
 * Pregunta una vez si el backend está listo.
 * Un 5xx significa "todavía no": Render está arrancando o la base no responde.
 * Cualquier otra respuesta alcanza para saber que el servidor está despierto.
 */
async function responde(timeoutMs: number): Promise<boolean> {
  const control = new AbortController();
  const timer = setTimeout(() => control.abort(), timeoutMs);
  try {
    const res = await fetch(`${API_BASE}/health`, { cache: 'no-store', signal: control.signal });
    return res.status < 500;
  } catch {
    return false; // sin conexión, bloqueado por CORS (página de espera de Render) o timeout
  } finally {
    clearTimeout(timer);
  }
}

/** Insiste con /health hasta que el backend responda. Devuelve false si se agotó el tiempo. */
export async function esperarServidor({
  timeoutMs = 15_000,
  pausaMs = 3_000,
  limiteMs = 180_000,
  signal,
}: Opciones = {}): Promise<boolean> {
  const inicio = Date.now();
  while (!signal?.aborted) {
    if (await responde(timeoutMs)) return true;
    if (Date.now() - inicio + pausaMs >= limiteMs) return false;
    await esperar(pausaMs);
  }
  return false;
}
