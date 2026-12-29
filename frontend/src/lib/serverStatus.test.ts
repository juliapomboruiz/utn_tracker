import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { esperarServidor } from './serverStatus';

const respuesta = (status: number) => new Response('{}', { status });

describe('esperarServidor', () => {
  const fetchMock = vi.fn();

  beforeEach(() => {
    vi.useFakeTimers();
    fetchMock.mockReset();
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.unstubAllGlobals();
  });

  it('devuelve true en el primer intento si el servidor está despierto', async () => {
    fetchMock.mockResolvedValue(respuesta(200));

    await expect(esperarServidor()).resolves.toBe(true);
    expect(fetchMock).toHaveBeenCalledTimes(1);
  });

  it('insiste mientras el servidor arranca', async () => {
    fetchMock
      .mockRejectedValueOnce(new TypeError('Failed to fetch'))
      .mockResolvedValueOnce(respuesta(503))
      .mockResolvedValueOnce(respuesta(200));

    const resultado = esperarServidor({ pausaMs: 1_000 });
    await vi.advanceTimersByTimeAsync(2_000);

    await expect(resultado).resolves.toBe(true);
    expect(fetchMock).toHaveBeenCalledTimes(3);
  });

  it('corta un pedido que queda colgado y vuelve a probar', async () => {
    fetchMock
      .mockImplementationOnce((_url, { signal }) => new Promise((_, reject) => {
        signal.addEventListener('abort', () => reject(new DOMException('Aborted', 'AbortError')));
      }))
      .mockResolvedValueOnce(respuesta(200));

    const resultado = esperarServidor({ timeoutMs: 5_000, pausaMs: 1_000 });
    await vi.advanceTimersByTimeAsync(6_000);

    await expect(resultado).resolves.toBe(true);
  });

  it('se rinde cuando se agota el tiempo', async () => {
    fetchMock.mockResolvedValue(respuesta(503));

    const resultado = esperarServidor({ pausaMs: 1_000, limiteMs: 5_000 });
    await vi.advanceTimersByTimeAsync(5_000);

    await expect(resultado).resolves.toBe(false);
  });

  it('no bloquea la app si el backend todavía no tiene /health', async () => {
    fetchMock.mockResolvedValue(respuesta(403));

    await expect(esperarServidor()).resolves.toBe(true);
  });
});
