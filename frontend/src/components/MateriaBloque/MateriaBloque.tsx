import { ESTADO_NOMBRE, EstadoVisual, Materia } from '@/types';
import { horasDe } from '@/lib/plan';
import estilos from './MateriaBloque.module.css';

interface Props {
  materia: Materia;
  estado: EstadoVisual;
  onClick: () => void;
}

export default function MateriaBloque({ materia: m, estado, onClick }: Props) {
  const detalles = [m.esElectiva && `${horasDe(m)} horas`, m.excepcion && 'Excepción'].filter(Boolean).join(', ');
  const nota = m.estado === 'APROBADA' ? m.nota : null;
  // Una electiva que no se dicta ya está en su grupo: decir además "Pendiente" confunde
  const conEstado = !(m.seDicta === false && estado === 'PENDIENTE');
  return (
    <button type="button" className={estilos.bloque} data-estado={estado} onClick={onClick}>
      <span>
        {m.nombre}
        {detalles && <small className={estilos.detalle}>{detalles}</small>}
      </span>
      {conEstado && <span className={nota === null ? estilos.estado : estilos.estadoConNota}>{ESTADO_NOMBRE[estado]}</span>}
      {nota !== null && <b className={estilos.nota}><span className={estilos.soloLector}>, nota </span>{String(nota).replace('.', ',')}</b>}
    </button>
  );
}
