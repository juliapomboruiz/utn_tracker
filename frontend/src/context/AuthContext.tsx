'use client';
import { createContext, useCallback, useContext, useEffect, ReactNode } from 'react';
import { borrarConversacion } from '@/lib/conversacion';
import { pedir, SESION_VENCIDA } from '@/lib/api';
import { useRouter } from 'next/navigation';

interface AuthContextType {
  login: () => void;
  logout: () => Promise<void>;
  olvidar: () => void;
}

const AuthContext = createContext<AuthContextType>({} as AuthContextType);

/** Acá no hay token ni datos de la persona: la sesión es una cookie que solo ven el navegador y el servidor. */
export function AuthProvider({ children }: { children: ReactNode }) {
  const router = useRouter();

  /** Deja este navegador sin rastros de la cuenta. */
  const olvidar = useCallback(() => {
    borrarConversacion();
    // Carga la página de nuevo, así no queda en memoria ningún dato de la cuenta. proxy.ts borra la cookie
    window.location.assign('/login?salir');
  }, []);

  useEffect(() => {
    // Las versiones anteriores guardaban el nombre y el token
    localStorage.removeItem('usuario');
    localStorage.removeItem('token');
    document.cookie = 'token=; path=/; max-age=0';

    window.addEventListener(SESION_VENCIDA, olvidar);
    return () => window.removeEventListener(SESION_VENCIDA, olvidar);
  }, [olvidar]);

  const login = () => {
    borrarConversacion(); // si la sesión anterior venció, nunca se pasó por logout
    router.push('/grilla');
  };

  const logout = async () => {
    // Anula la sesión en el servidor. Si no responde, igual se cierra en este navegador
    await pedir('/auth/logout', { method: 'POST' }).catch(() => null);
    olvidar();
  };

  return <AuthContext.Provider value={{ login, logout, olvidar }}>{children}</AuthContext.Provider>;
}

export const useAuth = () => useContext(AuthContext);
