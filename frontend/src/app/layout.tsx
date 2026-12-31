import type { Metadata } from 'next';
import { Encode_Sans } from 'next/font/google';
import './globals.css';
import { connection } from 'next/server';
import { Providers } from '@/components/Providers';

// La misma tipografía que usa el sitio de la facultad
const encodeSans = Encode_Sans({ subsets: ['latin'] });

export const metadata: Metadata = {
  title: 'UTN Tracker',
  description: 'Seguí tu avance en Ingeniería en Sistemas de Información, UTN Santa Fe, Plan 2023',
};

export default async function RootLayout({ children }: { children: React.ReactNode }) {
  // Cada página se arma al pedirla: el código de un solo uso de la CSP no puede quedar en un HTML guardado
  await connection();
  return (
    <html lang="es">
      <body className={encodeSans.className}>
        <Providers>{children}</Providers>
      </body>
    </html>
  );
}
