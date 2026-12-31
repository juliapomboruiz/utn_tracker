'use client';
import { createContext, useCallback, useContext, useEffect, useState, ReactNode } from 'react';
import { borrarConversacion } from '@/lib/conversacion';
import { pedir, SESION_VENCIDA } from '@/lib/api';
import { useRouter } from 'next/navigation';

interface AuthContextType {
  user: string | null;
  login: (nombre: string) => void;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextType>({} as AuthContextType);

/**
 * Acá no está el token: vive en una cookie que solo ven el navegador y el servidor.
 * Lo único que se guarda es el nombre, para mostrarlo en la cabecera.
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<string | null>(null);
  const router = useRouter();

  const olvidar = useCallback(() => {
    borrarConversacion();
    localStorage.removeItem('usuario');
    // Carga la página de nuevo, así no queda en memoria ningún dato de la cuenta. proxy.ts borra la cookie
    window.location.assign('/login?salir');
  }, []);

  useEffect(() => {
    setUser(localStorage.getItem('usuario'));
    // Las versiones anteriores guardaban el token en estos dos lugares
    localStorage.removeItem('token');
    document.cookie = 'token=; path=/; max-age=0';

    window.addEventListener(SESION_VENCIDA, olvidar);
    return () => window.removeEventListener(SESION_VENCIDA, olvidar);
  }, [olvidar]);

  const login = (nombre: string) => {
    borrarConversacion(); // si la sesión anterior venció, nunca se pasó por logout
    localStorage.setItem('usuario', nombre);
    setUser(nombre);
    router.push('/grilla');
  };

  const logout = async () => {
    // Anula la sesión en el servidor. Si no responde, igual se cierra en este navegador
    await pedir('/auth/logout', { method: 'POST' }).catch(() => null);
    olvidar();
  };

  return <AuthContext.Provider value={{ user, login, logout }}>{children}</AuthContext.Provider>;
}

export const useAuth = () => useContext(AuthContext);
