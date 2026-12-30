import { useMemo } from 'react';
import { Materia } from '@/types';
import { HORAS_REQUERIDAS, resumir } from '@/lib/plan';
import estilos from './Cifras.module.css';

export default function Cifras({ materias }: { materias: Materia[] }) {
  const r = useMemo(() => resumir(materias), [materias]);
  return (
    <div className={estilos.franja}>
      <dl className={estilos.cifras}>
        <div className={estilos.principal}><dt>obligatorias aprobadas</dt><dd>{r.aprobadas}<span>/{r.obligatorias}</span></dd></div>
        <div className={estilos.principal}><dt>horas de electivas</dt><dd>{r.horasElectivas}<span>/{HORAS_REQUERIDAS}</span></dd></div>
        <div><dt>cursando</dt><dd>{r.cursando}</dd></div>
        <div><dt>regulares</dt><dd>{r.regulares}</dd></div>
        <div><dt>promedio</dt><dd>{r.promedio ?? 'Sin notas'}</dd></div>
      </dl>
    </div>
  );
}
