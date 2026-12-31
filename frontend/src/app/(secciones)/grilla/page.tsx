'use client';

import { useState } from 'react';
import { useMaterias } from '@/context/MateriasContext';
import Aviso from '@/components/Aviso/Aviso';
import Cabecera from '@/components/Cabecera/Cabecera';
import Cifras from '@/components/Cifras/Cifras';
import EditarEstadoModal from '@/components/EditarEstadoModal/EditarEstadoModal';
import GrillaCarrera from '@/components/GrillaCarrera/GrillaCarrera';
import { Materia } from '@/types';

export default function GrillaPage() {
  const { materias, loading, error, getEstadoVisual, updateEstado, refetch } = useMaterias();
  const [editando, setEditando] = useState<Materia | null>(null);

  return (
    <>
      <Cabecera activa="grilla" />
      {loading || error ? <Aviso error={error} onReintentar={refetch} /> : (
        <>
          <Cifras materias={materias} />
          <GrillaCarrera materias={materias} getEstadoVisual={getEstadoVisual} onClickMateria={setEditando} />
        </>
      )}
      {editando && (
        <EditarEstadoModal
          materia={editando}
          materias={materias}
          onSave={async payload => {
            await updateEstado(editando.id, payload);
            setEditando(null);
          }}
          onClose={() => setEditando(null)}
        />
      )}
    </>
  );
}
