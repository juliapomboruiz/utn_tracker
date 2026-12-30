import { beforeEach, describe, expect, it, vi } from 'vitest';
import type { RespuestaAsistente } from './asistente';

vi.mock('./asistente', () => ({ preguntarAsistente: vi.fn() }));

const respuesta = (texto: string): RespuestaAsistente => ({ respuesta: texto, fuentes: [], preguntasRestantes: 19 });

/** Importar de nuevo el módulo es lo que pasa al recargar la página: solo queda lo de sessionStorage. */
async function abrir() {
  vi.resetModules();
  const { preguntarAsistente } = await import('./asistente');
  return { chat: await import('./conversacion'), api: vi.mocked(preguntarAsistente) };
}

describe('conversación', () => {
  beforeEach(() => {
    const datos = new Map<string, string>();
    vi.stubGlobal('sessionStorage', {
      getItem: (k: string) => datos.get(k) ?? null,
      setItem: (k: string, v: string) => datos.set(k, v),
      removeItem: (k: string) => datos.delete(k),
    });
  });

  it('manda las últimas tres preguntas que tuvieron respuesta', async () => {
    const { chat, api } = await abrir();
    api.mockReset();
    for (const n of [1, 2, 3, 4]) {
      api.mockResolvedValueOnce(respuesta(`r${n}`));
      await chat.preguntar(`p${n}`);
    }
    api.mockRejectedValueOnce(new Error('Sin conexión'));
    expect(await chat.preguntar('falla')).toBe(false);
    api.mockResolvedValueOnce(respuesta('r5'));
    await chat.preguntar('p5');

    expect(api.mock.calls[0]).toEqual(['p1', []]);
    expect(api.mock.lastCall).toEqual(['p5', [2, 3, 4].map(n => ({ pregunta: `p${n}`, respuesta: `r${n}` }))]);
  });

  it('sigue después de recargar, y avisa si una pregunta quedó sin respuesta', async () => {
    const antes = await abrir();
    antes.api.mockReset().mockResolvedValueOnce(respuesta('r1')).mockReturnValueOnce(new Promise(() => {}));
    await antes.chat.preguntar('p1');
    antes.chat.preguntar('p2');

    const { mensajes, esperando, restantes } = (await abrir()).chat.leer();
    expect(mensajes.map(m => m.autor)).toEqual(['alumno', 'asistente', 'alumno', 'error']);
    expect({ esperando, restantes }).toEqual({ esperando: false, restantes: 19 });
  });

  it('no manda dos preguntas a la vez', async () => {
    const { chat, api } = await abrir();
    api.mockReset().mockReturnValue(new Promise(() => {}));
    chat.preguntar('p1');
    chat.preguntar('p2');
    expect(api).toHaveBeenCalledTimes(1);
  });

  it('descarta la respuesta si mientras tanto se cerró sesión, y no deja nada guardado', async () => {
    const { chat, api } = await abrir();
    let contestar = (_: RespuestaAsistente) => {};
    api.mockReset().mockReturnValue(new Promise(r => { contestar = r; }));
    const enCurso = chat.preguntar('p1');
    chat.borrarConversacion();
    contestar(respuesta('r1'));
    await enCurso;

    expect(chat.leer()).toEqual(chat.VACIA);
    expect((await abrir()).chat.leer().mensajes).toEqual([]);
  });

  it('con datos guardados que no se entienden, empieza de cero', async () => {
    sessionStorage.setItem('conversacion-asistente', '{"mensajes":');
    expect((await abrir()).chat.leer().mensajes).toEqual([]);
  });
});
