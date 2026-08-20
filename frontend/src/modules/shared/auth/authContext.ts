import { createContext, useContext } from 'react';
import type { UserRole } from '../types/domain';

export type AuthContextValue = {
  token: string;
  role: UserRole | '';
  isAuthenticated: boolean;
  saveSession: (token: string, role: string) => void;
  clearSession: () => void;
};

export const AuthContext = createContext<AuthContextValue | null>(null);

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth debe usarse dentro de AuthProvider.');
  }
  return context;
}
