'use client';

import { createContext, ReactNode, useCallback, useContext, useEffect, useState } from 'react';
import { Materia, EstadoVisual, UpdateEstadoPayload } from '@/types';
import { fetchMaterias as apiFetchMaterias, updateEstadoMateria } from '@/lib/api';
import { getEstadoVisual as calcularEstadoVisual } from '@/lib/correlatividades';

type Materias = ReturnType<typeof useCargarMaterias>;

const MateriasContext = createContext<Materias | null>(null);

/**
 * Las materias se piden una sola vez y las comparten todas las secciones. Antes cada una
 * las volvía a pedir al abrirse, y cambiar de sección mostraba otra vez "Cargando".
 * Vive en el layout de (secciones): al cerrar sesión se desmonta y los datos no pasan a otra cuenta.
 */
export function MateriasProvider({ children }: { children: ReactNode }) {
  return <MateriasContext.Provider value={useCargarMaterias()}>{children}</MateriasContext.Provider>;
}

export function useMaterias(): Materias {
  const materias = useContext(MateriasContext);
  if (!materias) throw new Error('useMaterias se usa dentro de MateriasProvider');
  return materias;
}

function useCargarMaterias() {
  const [materias, setMaterias] = useState<Materia[]>([]);
  const [loading, setLoading]   = useState(true);
  const [error, setError]       = useState<string | null>(null);

  const fetchMaterias = useCallback(async () => {
    try {
      setLoading(true);
      setError(null);
      const data = await apiFetchMaterias();
      setMaterias(data);
    } catch (e: any) {
      setError(e.message ?? 'Error al cargar materias');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchMaterias();
  }, [fetchMaterias]);

  const getEstadoVisual = useCallback(
    (m: Materia): EstadoVisual => calcularEstadoVisual(m, materias),
    [materias]
  );

  const updateEstado = useCallback(async (
    id: number,
    payload: UpdateEstadoPayload
  ) => {
    try {
      const updated = await updateEstadoMateria(
        id,
        payload.estado,
        payload.nota,
        payload.anioAcademico,
        payload.cuatrimestreCursado,
        payload.excepcion
      );
      setMaterias(prev => prev.map(m => m.id === id ? updated : m));
      return updated;
    } catch (error) {
      console.error('Error al actualizar estado:', error);
      throw error;
    }
  }, []);

  return {
    materias,
    loading,
    error,
    getEstadoVisual,
    updateEstado,
    refetch: fetchMaterias,
  };
}
