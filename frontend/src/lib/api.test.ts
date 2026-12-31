import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { pedir, SESION_VENCIDA } from './api';

describe('pedir', () => {
  const vencida = vi.fn();
  const responder = (status: number) => vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(null, { status })));

  beforeEach(() => {
    vencida.mockReset();
    const ventana = new EventTarget();
    ventana.addEventListener(SESION_VENCIDA, vencida);
    vi.stubGlobal('window', ventana);
  });

  afterEach(() => vi.unstubAllGlobals());

  it('avisa cuando la sesión venció', async () => {
    responder(401);
    await pedir('/materias');
    expect(vencida).toHaveBeenCalledOnce();
  });

  it('una contraseña equivocada no es una sesión vencida', async () => {
    responder(401);
    await pedir('/auth/login', { method: 'POST', body: {} });
    expect(vencida).not.toHaveBeenCalled();
  });

  it('le habla siempre al mismo sitio', async () => {
    responder(200);
    await pedir('/materias');
    expect(vi.mocked(fetch).mock.calls[0][0]).toBe('/api/materias');
  });
});
