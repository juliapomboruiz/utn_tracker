'use client';
import { useState } from 'react';
import { useAuth } from '@/context/AuthContext';
import Link from 'next/link';
import { entrar } from '@/lib/cuenta';
import Acceso, { AvisoDemora, Campo, ErrorAcceso } from '@/components/Acceso/Acceso';

export default function LoginPage() {
  const { login } = useAuth();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (loading) return;
    setError('');
    setLoading(true);
    try {
      const sesion = await entrar(email, password);
      login(sesion.token, sesion.nombre);
    } catch (err) {
      setError((err as Error).message);
      setLoading(false);
    }
  };

  return (
    <Acceso titulo="Iniciá sesión">
      <form onSubmit={handleSubmit}>
        <ErrorAcceso mensaje={error} />
        <Campo nombre="Email" tipo="email" completar="email" valor={email} onCambio={setEmail} />
        <Campo nombre="Contraseña" tipo="password" completar="current-password" valor={password} onCambio={setPassword} />
        <button type="submit" className="boton" disabled={loading}>{loading ? 'Ingresando…' : 'Ingresar'}</button>
        {loading && <AvisoDemora />}
      </form>
      <p>¿Todavía no tenés cuenta? <Link href="/register">Creá una</Link></p>
    </Acceso>
  );
}
