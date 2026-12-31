import { NextResponse } from 'next/server';
import type { NextRequest } from 'next/server';

/** La crea el backend al entrar. Acá solo se mira si está: quien decide si vale es el backend. */
const COOKIE = '__Host-sesion';
const DE_INGRESO = ['/login', '/register'];
const PARA_TODOS = ['/privacidad'];

export function proxy(request: NextRequest) {
  const { pathname, searchParams } = request.nextUrl;
  const haySesion = !!request.cookies.get(COOKIE)?.value;

  if (pathname === '/login' && searchParams.has('salir')) {
    // JavaScript no puede borrar la cookie. Si el backend no llegó a hacerlo, se borra acá
    const respuesta = NextResponse.redirect(new URL('/login', request.url));
    respuesta.cookies.set(COOKIE, '', { path: '/', maxAge: 0, httpOnly: true, secure: true, sameSite: 'lax' });
    return respuesta;
  }
  if (pathname === '/') return NextResponse.redirect(new URL(haySesion ? '/grilla' : '/login', request.url));
  if (DE_INGRESO.includes(pathname)) {
    if (haySesion) return NextResponse.redirect(new URL('/grilla', request.url));
  } else if (!haySesion && !PARA_TODOS.includes(pathname)) {
    return NextResponse.redirect(new URL('/login', request.url));
  }

  // Next lee el nonce de este encabezado y se lo pone a sus propios scripts
  const politica = politicaDeContenido(crypto.randomUUID());
  const encabezados = new Headers(request.headers);
  encabezados.set('Content-Security-Policy', politica);
  const respuesta = NextResponse.next({ request: { headers: encabezados } });
  respuesta.headers.set('Content-Security-Policy', politica);
  return respuesta;
}

/**
 * Le dice al navegador qué puede ejecutar la página: solo los scripts que llevan el código de un solo uso
 * (nonce) de este pedido. Si alguien lograra meter un script, no lo tendría y no correría.
 */
export function politicaDeContenido(nonce: string): string {
  const desarrollo = process.env.NODE_ENV === 'development'; // React usa eval para mostrar mejor los errores
  return [
    "default-src 'self'",
    `script-src 'self' 'nonce-${nonce}'${desarrollo ? " 'unsafe-eval'" : ''}`,
    `style-src 'self' ${desarrollo ? "'unsafe-inline'" : `'nonce-${nonce}'`}`,
    "style-src-attr 'unsafe-inline'", // las posiciones del grafo van en atributos style
    "img-src 'self' data:",
    "connect-src 'self'",             // un script ajeno tampoco tendría adónde mandar datos
    "object-src 'none'",
    "base-uri 'none'",
    "form-action 'self'",
    "frame-ancestors 'none'",         // ninguna otra web puede mostrar la app adentro
  ].join('; ');
}

export const config = {
  // Todas las páginas. Quedan afuera los archivos estáticos, los pedidos al backend y las precargas
  matcher: [{
    source: '/((?!api/|health|_next/static|_next/image|icon.svg).*)',
    missing: [{ type: 'header', key: 'next-router-prefetch' }, { type: 'header', key: 'purpose', value: 'prefetch' }],
  }],
};
