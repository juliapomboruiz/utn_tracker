import type { Metadata } from 'next';
import { Encode_Sans } from 'next/font/google';
import './globals.css';
import { Providers } from '@/components/Providers';

// La misma tipografía que usa el sitio de la facultad
const encodeSans = Encode_Sans({ subsets: ['latin'] });

export const metadata: Metadata = {
  title: 'UTN Tracker',
  description: 'Seguí tu avance en Ingeniería en Sistemas de Información, UTN Santa Fe, Plan 2023',
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="es">
      <body className={encodeSans.className}>
        <Providers>{children}</Providers>
      </body>
    </html>
  );
}
