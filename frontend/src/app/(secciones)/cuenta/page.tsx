import type { Metadata } from 'next';
import Cabecera from '@/components/Cabecera/Cabecera';
import MiCuenta from '@/components/MiCuenta/MiCuenta';

export const metadata: Metadata = { title: 'Mi cuenta | UTN Tracker' };

export default function CuentaPage() {
  return (
    <>
      <Cabecera activa="cuenta" />
      <MiCuenta />
    </>
  );
}
