import { EstadoVisual } from '@/types';

/** Un círculo que se va completando a medida que avanza la materia: así el estado no depende solo del color. */
export default function EstadoIcono({ estado }: { estado: EstadoVisual }) {
  return (
    <svg width="18" height="18" viewBox="0 0 20 20" aria-hidden style={{ flex: 'none' }}>
      {estado === 'PENDIENTE' && <circle cx="10" cy="10" r="7.5" fill="none" stroke="#7b849b" strokeWidth="1.5" />}
      {estado === 'DISPONIBLE' && <circle cx="10" cy="10" r="7" fill="none" stroke="#000044" strokeWidth="3" />}
      {estado === 'CURSANDO' && <>
        <circle cx="10" cy="10" r="7.5" fill="none" stroke="#000044" strokeWidth="2" />
        <path d="M10 2.5a7.5 7.5 0 0 0 0 15z" fill="#f8b000" stroke="#000044" strokeWidth="2" />
      </>}
      {estado === 'REGULAR' && <circle cx="10" cy="10" r="7.5" fill="#7db8ff" stroke="#000044" strokeWidth="2" />}
      {estado === 'APROBADA' && <>
        <circle cx="10" cy="10" r="8.5" fill="#000a6f" />
        <path d="M6 10.3l2.8 2.8L14 7.6" fill="none" stroke="#fff" strokeWidth="2" />
      </>}
    </svg>
  );
}
