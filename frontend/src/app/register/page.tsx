'use client';
import { useState } from 'react';
import { useAuth } from '@/context/AuthContext';
import Link from 'next/link';
import { API_BASE } from '@/lib/api';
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
      const res = await fetch(`${API_BASE}/api/auth/register`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ nombre, email, password }),
      });
      if (!res.ok) {
        const text = await res.text();
        throw new Error(text || 'No se pudo crear la cuenta. Probá de nuevo.');
      }
      const data = await res.json();
      login(data.token, data.nombre);
    } catch (err: any) {
      setError(err.message || 'No se pudo crear la cuenta. Probá de nuevo.');
      setLoading(false);
    }
  };

  return (
    <Acceso titulo="Creá tu cuenta">
      <form onSubmit={handleSubmit}>
        <ErrorAcceso mensaje={error} />
        <Campo nombre="Nombre" tipo="text" completar="name" valor={nombre} onCambio={setNombre} />
        <Campo nombre="Email" tipo="email" completar="email" valor={email} onCambio={setEmail} />
        <Campo nombre="Contraseña" tipo="password" completar="new-password" valor={password} onCambio={setPassword} />
        <button type="submit" className="boton" disabled={loading}>{loading ? 'Creando la cuenta…' : 'Crear cuenta'}</button>
        {loading && <AvisoDemora />}
      </form>
      <p>¿Ya tenés cuenta? <Link href="/login">Iniciá sesión</Link></p>
    </Acceso>
  );
}
