import { NextRequest } from 'next/server';
import { describe, expect, it } from 'vitest';
import { proxy } from './proxy';

const pedir = (ruta: string, cookie?: string) =>
  proxy(new NextRequest(`https://utn.example${ruta}`, { headers: cookie ? { cookie } : {} }));
const SESION = '__Host-sesion=x';

describe('proxy', () => {
  it.each(['/grilla', '/grafo', '/asistente', '/cuenta', '/lo-que-sea'])('sin sesión, %s lleva al ingreso', ruta => {
    expect(pedir(ruta).headers.get('location')).toBe('https://utn.example/login');
  });

  it('la cookie de la versión anterior no cuenta como sesión', () => {
    expect(pedir('/grilla', 'token=x').headers.get('location')).toBe('https://utn.example/login');
  });

  it('con sesión, el ingreso lleva a la grilla', () => {
    expect(pedir('/login', SESION).headers.get('location')).toBe('https://utn.example/grilla');
    expect(pedir('/grilla', SESION).headers.get('location')).toBeNull();
  });

  it('la privacidad se puede leer con o sin sesión', () => {
    expect(pedir('/privacidad').headers.get('location')).toBeNull();
    expect(pedir('/privacidad', SESION).headers.get('location')).toBeNull();
  });

  it('salir borra la cookie aunque el backend no haya respondido', () => {
    const res = pedir('/login?salir', SESION);
    expect(res.headers.get('location')).toBe('https://utn.example/login');
    expect(res.headers.get('set-cookie')).toMatch(/__Host-sesion=;.*Max-Age=0/);
  });

  it('cada página lleva una política con un código distinto y sin permitir scripts sueltos', () => {
    const csp = () => pedir('/login').headers.get('content-security-policy')!;
    expect(csp()).toMatch(/script-src 'self' 'nonce-[\w-]{36}';/);
    expect(csp()).toContain("frame-ancestors 'none'");
    expect(csp()).not.toBe(csp());
  });
});
