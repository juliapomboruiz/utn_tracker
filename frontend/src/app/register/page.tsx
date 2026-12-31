'use client';
import { useState } from 'react';
import { useAuth } from '@/context/AuthContext';
import Link from 'next/link';
import { LARGO_MINIMO, registrar } from '@/lib/cuenta';
import Acceso, { AvisoDemora, Campo, ErrorAcceso } from '@/components/Acceso/Acceso';

export default function RegisterPage() {
  const { login } = useAuth();
  const [nombre, setNombre] = useState('');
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
      await registrar(nombre, email, password);
      login();
    } catch (err) {
      setError((err as Error).message);
      setLoading(false);
    }
  };

  return (
    <Acceso titulo="Creá tu cuenta">
      <form onSubmit={handleSubmit}>
        <ErrorAcceso mensaje={error} />
        <Campo nombre="Nombre" tipo="text" completar="name" valor={nombre} onCambio={setNombre} />
        <Campo nombre="Email" tipo="email" completar="email" valor={email} onCambio={setEmail} />
        <Campo nombre="Contraseña" tipo="password" completar="new-password" valor={password} onCambio={setPassword}
          minimo={LARGO_MINIMO} ayuda={`Al menos ${LARGO_MINIMO} caracteres. Puede ser una frase fácil de recordar.`} />
        <button type="submit" className="boton" disabled={loading}>{loading ? 'Creando la cuenta…' : 'Crear cuenta'}</button>
        {loading && <AvisoDemora />}
      </form>
      <p>Qué guardamos y para qué: <Link href="/privacidad">privacidad</Link></p>
      <p>¿Ya tenés cuenta? <Link href="/login">Iniciá sesión</Link></p>
    </Acceso>
  );
}
