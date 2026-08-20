import { useMemo, useState, type ReactNode } from 'react';
import type { UserRole } from '../types/domain';
import { isValidUserRole } from '../utils/formatters';
import { AuthContext, type AuthContextValue } from './authContext';

const TOKEN_KEY = 'terrum_access_token';
const ROLE_KEY = 'terrum_user_role';

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState(() => localStorage.getItem(TOKEN_KEY) ?? '');
  const [role, setRole] = useState<UserRole | ''>(() => {
    const savedRole = localStorage.getItem(ROLE_KEY) ?? '';
    return isValidUserRole(savedRole) ? savedRole : '';
  });

  const value = useMemo<AuthContextValue>(() => ({
    token,
    role,
    isAuthenticated: Boolean(token),
    saveSession(nextToken, nextRole) {
      localStorage.setItem(TOKEN_KEY, nextToken);
      setToken(nextToken);

      if (isValidUserRole(nextRole)) {
        localStorage.setItem(ROLE_KEY, nextRole);
        setRole(nextRole);
      } else {
        localStorage.removeItem(ROLE_KEY);
        setRole('');
      }
    },
    clearSession() {
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem(ROLE_KEY);
      setToken('');
      setRole('');
    },
  }), [role, token]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
