import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { aBloques, preguntarAsistente } from './asistente';

const respuesta = (status: number, cuerpo: unknown) => new Response(JSON.stringify(cuerpo), { status });

describe('preguntarAsistente', () => {
  const fetchMock = vi.fn();

  beforeEach(() => {
    fetchMock.mockReset();
    vi.stubGlobal('fetch', fetchMock);
    vi.stubGlobal('localStorage', { getItem: () => 'un-token' });
  });

  afterEach(() => vi.unstubAllGlobals());

  it('manda la pregunta y lo anterior, con la sesión en el encabezado', async () => {
    const anteriores = [{ pregunta: '¿Puedo cursar Física II?', respuesta: 'No.' }];
    const fuentes = [{ titulo: 'Ordenanza 1549, punto 7.1.2', url: 'https://example.com/1549.pdf' }];
    fetchMock.mockResolvedValue(respuesta(200, { respuesta: 'Física II', fuentes, preguntasRestantes: 19 }));

    await expect(preguntarAsistente('¿y para rendirla?', anteriores))
      .resolves.toEqual({ respuesta: 'Física II', fuentes, preguntasRestantes: 19 });

    const [url, opciones] = fetchMock.mock.calls[0];
    expect(url).toMatch(/\/api\/asistente$/);
    expect(opciones.headers.Authorization).toBe('Bearer un-token');
    expect(JSON.parse(opciones.body)).toEqual({ pregunta: '¿y para rendirla?', anteriores });
  });

  it.each([429, 503])('con un %i muestra el mensaje del backend', async status => {
    fetchMock.mockResolvedValue(respuesta(status, { error: 'Mensaje del backend' }));
    await expect(preguntarAsistente('Hola', [])).rejects.toThrow('Mensaje del backend');
  });

  it('avisa si la sesión venció', async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 403 }));
    await expect(preguntarAsistente('Hola', [])).rejects.toThrow('Tu sesión venció');
  });

  it('da un mensaje entendible si no hay conexión o el error no trae detalle', async () => {
    fetchMock.mockRejectedValueOnce(new TypeError('Failed to fetch'));
    await expect(preguntarAsistente('Hola', [])).rejects.toThrow('No pudimos conectarnos');

    fetchMock.mockResolvedValueOnce(new Response('<html>', { status: 502 }));
    await expect(preguntarAsistente('Hola', [])).rejects.toThrow('No pudimos obtener una respuesta');
  });
});

describe('aBloques', () => {
  it('separa párrafos, listas y negritas', () => {
    expect(aBloques('Podés cursar:\n\n- **Física II** (anual)\n- Economía\n\nSuerte.')).toEqual([
      { tipo: 'parrafo', contenido: [{ texto: 'Podés cursar:', negrita: false }] },
      { tipo: 'lista', items: [
        [{ texto: 'Física II', negrita: true }, { texto: ' (anual)', negrita: false }],
        [{ texto: 'Economía', negrita: false }],
      ] },
      { tipo: 'parrafo', contenido: [{ texto: 'Suerte.', negrita: false }] },
    ]);
  });

  it('deja el HTML como texto común', () => {
    expect(aBloques('<b>hola</b>'))
      .toEqual([{ tipo: 'parrafo', contenido: [{ texto: '<b>hola</b>', negrita: false }] }]);
  });
});
