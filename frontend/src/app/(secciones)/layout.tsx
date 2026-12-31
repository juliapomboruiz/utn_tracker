import { ReactNode } from 'react';
import { MateriasProvider } from '@/context/MateriasContext';

/** Next conserva este layout al pasar de una sección a otra, y con él las materias ya cargadas. */
export default function SeccionesLayout({ children }: { children: ReactNode }) {
  return <MateriasProvider>{children}</MateriasProvider>;
}
