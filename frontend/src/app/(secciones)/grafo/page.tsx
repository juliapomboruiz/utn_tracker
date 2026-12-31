'use client';

import { useState } from 'react';
import { useMaterias } from '@/context/MateriasContext';
import Aviso from '@/components/Aviso/Aviso';
import Cabecera from '@/components/Cabecera/Cabecera';
import EditarEstadoModal from '@/components/EditarEstadoModal/EditarEstadoModal';
import GrafoCorrelativas from '@/components/GrafoCorrelativas/GrafoCorrelativas';
import { Materia } from '@/types';

export default function GrafoPage() {
  const { materias, loading, error, getEstadoVisual, updateEstado, refetch } = useMaterias();
  const [editando, setEditando] = useState<Materia | null>(null);

  return (
    <>
      <Cabecera activa="grafo" />
      {loading || error ? <Aviso error={error} onReintentar={refetch} /> : (
        <GrafoCorrelativas materias={materias} getEstadoVisual={getEstadoVisual} onEditar={setEditando} />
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
