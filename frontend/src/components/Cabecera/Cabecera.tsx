'use client';

import Link from 'next/link';
import { useAuth } from '@/context/AuthContext';
import estilos from './Cabecera.module.css';

type Seccion = 'grilla' | 'grafo' | 'asistente' | 'cuenta';

const SECCIONES: { clave: Seccion; nombre: string }[] = [
  { clave: 'grilla', nombre: 'Materias' },
  { clave: 'grafo', nombre: 'Correlatividades' },
  { clave: 'asistente', nombre: 'Asistente' },
];

/** En computadora el menú va arriba. En celular, abajo, al alcance del pulgar: es el mismo menú, ubicado con CSS. */
export default function Cabecera({ activa }: { activa: Seccion }) {
  const { logout } = useAuth();
  return (
    <header className={estilos.cabecera}>
      <div className={estilos.interior}>
        <span className={estilos.marca}>UTN Tracker</span>
        <nav className={estilos.menu} aria-label="Secciones">
          {SECCIONES.map(s => (
            // prefetch: sin esto, Next pediría cada sección al servidor recién al hacer clic
            <Link key={s.clave} href={`/${s.clave}`} prefetch aria-current={s.clave === activa ? 'page' : undefined}>{s.nombre}</Link>
          ))}
        </nav>
        <Link href="/cuenta" className={estilos.cuenta} aria-current={activa === 'cuenta' ? 'page' : undefined}>Mi cuenta</Link>
        <button type="button" className={estilos.salir} onClick={logout}>Cerrar sesión</button>
      </div>
    </header>
  );
}
