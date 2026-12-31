'use client';

import { FormEvent, useEffect, useState } from 'react';
import Link from 'next/link';
import { Campo, ErrorAcceso } from '@/components/Acceso/Acceso';
import { useAuth } from '@/context/AuthContext';
import { borrarCuenta, cambiarContrasena, Cuenta, LARGO_MINIMO, leerCuenta } from '@/lib/cuenta';
import estilos from './MiCuenta.module.css';

export default function MiCuenta() {
  const [cuenta, setCuenta] = useState<Cuenta | null>(null);
  const [error, setError] = useState('');

  useEffect(() => {
    leerCuenta().then(setCuenta).catch((e: Error) => setError(e.message));
  }, []);

  return (
    <main className={estilos.pagina}>
      <h1>Mi cuenta</h1>
      <ErrorAcceso mensaje={error} />
      {cuenta && <p className={estilos.datos}><strong>{cuenta.nombre}</strong><br />{cuenta.email}</p>}
      <CambiarContrasena email={cuenta?.email ?? ''} />
      <BorrarCuenta />
      <p><Link href="/privacidad">Qué guardamos y para qué</Link></p>
    </main>
  );
}

/** Lo que comparten los dos formularios: no enviar dos veces y mostrar el error. */
function useEnvio(accion: () => Promise<void>) {
  const [error, setError] = useState('');
  const [enviando, setEnviando] = useState(false);
  async function enviar(e: FormEvent) {
    e.preventDefault();
    if (enviando) return;
    setError('');
    setEnviando(true);
    try {
      await accion();
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setEnviando(false);
    }
  }
  return { error, enviando, enviar };
}

function CambiarContrasena({ email }: { email: string }) {
  const [actual, setActual] = useState('');
  const [nueva, setNueva] = useState('');
  const [lista, setLista] = useState(false);
  const { error, enviando, enviar } = useEnvio(async () => {
    setLista(false);
    await cambiarContrasena(actual, nueva);
    setActual('');
    setNueva('');
    setLista(true);
  });

  return (
    <section className={estilos.seccion}>
      <h2>Cambiar la contraseña</h2>
      <p>Al cambiarla se cierra tu sesión en los demás dispositivos.</p>
      <form onSubmit={enviar}>
        <ErrorAcceso mensaje={error} />
        {lista && <p role="status" className={estilos.listo}>Contraseña cambiada.</p>}
        {/* Para que el administrador de contraseñas sepa qué cuenta actualizar */}
        <input type="text" autoComplete="username" value={email} readOnly hidden />
        <Campo nombre="Contraseña actual" tipo="password" completar="current-password" valor={actual} onCambio={setActual} />
        <Campo nombre="Contraseña nueva" tipo="password" completar="new-password" valor={nueva} onCambio={setNueva}
          minimo={LARGO_MINIMO} ayuda={`Al menos ${LARGO_MINIMO} caracteres. Puede ser una frase fácil de recordar.`} />
        <button type="submit" className="boton" disabled={enviando}>{enviando ? 'Cambiando…' : 'Cambiar contraseña'}</button>
      </form>
    </section>
  );
}

function BorrarCuenta() {
  const { olvidar } = useAuth();
  const [password, setPassword] = useState('');
  const { error, enviando, enviar } = useEnvio(async () => {
    await borrarCuenta(password);
    olvidar();
  });

  return (
    <details className={estilos.seccion}>
      <summary>Borrar mi cuenta</summary>
      <p>Se borran tu cuenta, tus materias y tus notas. No se puede deshacer.</p>
      <form onSubmit={enviar}>
        <ErrorAcceso mensaje={error} />
        <Campo nombre="Tu contraseña" tipo="password" completar="current-password" valor={password} onCambio={setPassword} />
        <button type="submit" className={estilos.borrar} disabled={enviando}>{enviando ? 'Borrando…' : 'Borrar mi cuenta para siempre'}</button>
      </form>
    </details>
  );
}
