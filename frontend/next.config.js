// El navegador le habla siempre a este mismo sitio, y Next le pasa los pedidos al backend. Al ser un solo
// origen, la cookie de sesión es propia: los navegadores bloquean las de terceros.
const BACKEND = (process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080').replace(/\/+$/, '').replace(/\/api$/, '');

// La política de contenido (CSP) está en src/proxy.ts, porque cambia en cada pedido
const ENCABEZADOS = [
  { key: 'X-Content-Type-Options', value: 'nosniff' },
  { key: 'X-Frame-Options', value: 'DENY' },
  { key: 'Referrer-Policy', value: 'strict-origin-when-cross-origin' },
  { key: 'Cross-Origin-Opener-Policy', value: 'same-origin' },
  { key: 'Permissions-Policy', value: 'camera=(), microphone=(), geolocation=(), payment=(), usb=()' },
];

/** @type {import('next').NextConfig} */
const nextConfig = {
  poweredByHeader: false,
  async rewrites() {
    return [
      { source: '/api/:ruta*', destination: `${BACKEND}/api/:ruta*` },
      { source: '/health', destination: `${BACKEND}/health` },
    ];
  },
  async headers() {
    return [{ source: '/:ruta*', headers: ENCABEZADOS }];
  },
};

module.exports = nextConfig;
