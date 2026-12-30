import { API_BASE } from './api';

export const MAXIMO_CARACTERES = 500;

/** De dónde salió la respuesta. La arma el backend, no el modelo. */
export interface Fuente { titulo: string; url: string; }

export interface RespuestaAsistente {
  respuesta: string;
  fuentes: Fuente[];
  preguntasRestantes: number;
}

/** Algo ya hablado, para que el asistente entienda preguntas como "¿y para rendirla?". */
export interface Intercambio { pregunta: string; respuesta: string; }

const ERROR_GENERAL = 'No pudimos obtener una respuesta. Probá de nuevo en un rato.';

/** Si algo falla, lanza un Error cuyo mensaje se le puede mostrar tal cual al alumno. */
export async function preguntarAsistente(pregunta: string, anteriores: Intercambio[]): Promise<RespuestaAsistente> {
  let res: Response;
  try {
    res = await fetch(`${API_BASE}/api/asistente`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${localStorage.getItem('token') ?? ''}`,
      },
      body: JSON.stringify({ pregunta, anteriores }),
    });
  } catch {
    throw new Error('No pudimos conectarnos con el servidor. Revisá tu conexión y probá de nuevo.');
  }

  if (res.ok) return res.json();
  if (res.status === 401 || res.status === 403) {
    throw new Error('Tu sesión venció. Cerrá sesión y volvé a entrar.');
  }
  // 429 (sin preguntas) y 503 (no disponible) traen un mensaje pensado para el alumno
  const cuerpo = await res.json().catch(() => null);
  throw new Error(cuerpo?.error ?? ERROR_GENERAL);
}

export interface Fragmento { texto: string; negrita: boolean; }
export type Bloque =
  | { tipo: 'parrafo'; contenido: Fragmento[] }
  | { tipo: 'lista'; items: Fragmento[][] };

/**
 * Convierte la respuesta del modelo en datos para dibujar. Solo reconoce lo que usa el asistente
 * (párrafos, listas con guiones y negritas). Lo demás queda como texto: nunca se interpreta HTML.
 */
export function aBloques(texto: string): Bloque[] {
  const bloques: Bloque[] = [];
  for (const linea of texto.split('\n').map(l => l.trim()).filter(Boolean)) {
    const item = linea.match(/^[-*•]\s+(.+)$/);
    if (!item) {
      bloques.push({ tipo: 'parrafo', contenido: aFragmentos(linea.replace(/^#+\s+/, '')) });
      continue;
    }
    const ultimo = bloques[bloques.length - 1];
    if (ultimo?.tipo === 'lista') ultimo.items.push(aFragmentos(item[1]));
    else bloques.push({ tipo: 'lista', items: [aFragmentos(item[1])] });
  }
  return bloques;
}

function aFragmentos(linea: string): Fragmento[] {
  // Con el grupo de captura, split deja lo que estaba entre ** en las posiciones impares
  return linea.split(/\*\*(.+?)\*\*/)
    .map((texto, i) => ({ texto, negrita: i % 2 === 1 }))
    .filter(f => f.texto !== '');
}
