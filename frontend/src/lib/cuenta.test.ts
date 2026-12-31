import { afterEach, describe, expect, it, vi } from 'vitest';
import { cambiarContrasena, entrar, registrar } from './cuenta';

const responder = (status: number, cuerpo: string) =>
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(cuerpo, { status })));

afterEach(() => vi.unstubAllGlobals());

describe('cuenta', () => {
  it('muestra el mensaje del backend, por ejemplo cuando hay que esperar', async () => {
    responder(429, '{"error":"Hubo demasiados intentos. Probá de nuevo en 1 minuto."}');
    await expect(entrar('a@example.com', 'x')).rejects.toThrow('Probá de nuevo en 1 minuto');
  });

  it('muestra qué campo del registro está mal', async () => {
    responder(400, '{"errores":{"email":"Ese email no es válido"}}');
    await expect(registrar('Ana', 'x', 'y')).rejects.toThrow('Ese email no es válido');
  });

  it('si la respuesta no es JSON, usa un mensaje general', async () => {
    responder(502, '<html>Bad gateway</html>');
    await expect(entrar('a@example.com', 'x')).rejects.toThrow('No pudimos iniciar sesión');
  });

  it('una respuesta sin contenido es que salió bien', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(null, { status: 204 })));
    await expect(cambiarContrasena('una', 'otra')).resolves.toBeUndefined();
    expect(vi.mocked(fetch)).toHaveBeenCalledWith('/api/cuenta/contrasena', expect.objectContaining({ method: 'PUT' }));
  });

  it('distingue un problema de conexión de una contraseña mala', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')));
    await expect(entrar('a@example.com', 'x')).rejects.toThrow('Revisá tu conexión');
  });
});
