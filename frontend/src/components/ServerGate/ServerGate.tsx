'use client';

import { ReactNode, useEffect, useState } from 'react';
import { esperarServidor } from '@/lib/serverStatus';
import DespertandoServidor from './DespertandoServidor';

type Estado = 'consultando' | 'despertando' | 'listo' | 'sin-respuesta';

/** Si el backend contesta antes de esto, no mostramos ningún aviso. */
const DEMORA_AVISO_MS = 2_000;

/**
 * Muestra la app apenas se abre y, si el backend tarda, la reemplaza por el aviso.
 * Cuando el servidor despierta, la página se vuelve a montar y pide sus datos de nuevo.
 */
export default function ServerGate({ children }: { children: ReactNode }) {
  const [estado, setEstado] = useState<Estado>('consultando');
  const [intento, setIntento] = useState(0);

  useEffect(() => {
    const control = new AbortController();
    const aviso = setTimeout(() => setEstado('despertando'), DEMORA_AVISO_MS);

    esperarServidor({ signal: control.signal }).then(ok => {
      if (control.signal.aborted) return; // el componente ya se desmontó
      clearTimeout(aviso);
      setEstado(ok ? 'listo' : 'sin-respuesta');
    });

    return () => {
      clearTimeout(aviso);
      control.abort();
    };
  }, [intento]);

  if (estado === 'despertando' || estado === 'sin-respuesta') {
    return (
      <DespertandoServidor
        sinRespuesta={estado === 'sin-respuesta'}
        onReintentar={() => {
          setEstado('despertando');
          setIntento(n => n + 1);
        }}
      />
    );
  }

  return <>{children}</>;
}
