'use client';
import { ReactNode, useId, useState } from 'react';
import estilos from './Acceso.module.css';

interface Props { titulo: string; children: ReactNode; }

/** Marco de las pantallas de ingreso y registro. */
export default function Acceso({ titulo, children }: Props) {
  return (
    <main className={estilos.acceso}>
      <div className={estilos.presentacion}>
        <p className={estilos.marca}>UTN Tracker</p>
        <p className={estilos.lema}>Tu plan de estudios, materia por materia</p>
        <p>Para estudiantes de Ingeniería en Sistemas de la UTN Santa Fe, Plan 2023.</p>
      </div>
      <div className={estilos.formulario}>
        <h1>{titulo}</h1>
        {children}
      </div>
    </main>
  );
}

interface CampoProps {
  nombre: string;
  tipo: 'text' | 'email' | 'password';
  completar: string;
  valor: string;
  onCambio: (valor: string) => void;
  minimo?: number;
  ayuda?: string;
}

export function Campo({ nombre, tipo, completar, valor, onCambio, minimo, ayuda }: CampoProps) {
  const id = useId();
  const [aLaVista, setALaVista] = useState(false);
  return (
    <div className={estilos.campo}>
      <label htmlFor={id}>{nombre}</label>
      <input id={id} type={aLaVista ? 'text' : tipo} autoComplete={completar} value={valor}
        onChange={e => onCambio(e.target.value)} minLength={minimo} required aria-describedby={ayuda && `${id}-ayuda`} />
      {/* Sin mails no hay cómo recuperar la cuenta: poder revisar lo escrito evita quedarse afuera por un error */}
      {tipo === 'password' && (
        <button type="button" className={estilos.ver} aria-pressed={aLaVista} onClick={() => setALaVista(v => !v)}>
          Mostrar<span className={estilos.oculto}> {nombre.toLowerCase()}</span>
        </button>
      )}
      {ayuda && <span id={`${id}-ayuda`} className={estilos.ayuda}>{ayuda}</span>}
    </div>
  );
}

export function ErrorAcceso({ mensaje }: { mensaje: string }) {
  return mensaje ? <p role="alert" className={estilos.error}>{mensaje}</p> : null;
}

export function AvisoDemora() {
  return <p className={estilos.demora}>Si el servidor estaba inactivo, la primera vez puede tardar hasta un minuto.</p>;
}
