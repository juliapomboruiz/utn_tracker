'use client';
import { useState } from 'react';
import { useAuth } from '@/context/AuthContext';
import Link from 'next/link';
import { API_BASE } from '@/lib/api';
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
      const res = await fetch(`${API_BASE}/api/auth/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, password }),
      });
      if (!res.ok) throw new Error('Credenciales incorrectas');
      const data = await res.json();
      login(data.token, data.nombre);
    } catch (err) {
      setError('Email o contraseña incorrectos');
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
