'use client';

import { AuthProvider } from "@/context/AuthContext";
import ServerGate from "@/components/ServerGate/ServerGate";

export function Providers({ children }: { children: React.ReactNode }) {
  return (
    <AuthProvider>
      <ServerGate>{children}</ServerGate>
    </AuthProvider>
  );
}
