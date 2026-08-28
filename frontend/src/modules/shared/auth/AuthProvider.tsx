import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react';
import type { UserRole } from '../types/domain';
import { getMe } from '../../admin/api/authApi';
import { AuthContext, type AuthContextValue } from './authContext';

const TOKEN_KEY = 'terrum_access_token';
const ROLE_KEY = 'terrum_user_role';

export function AuthProvider({ children }: { children: ReactNode }) {
  const [role, setRole] = useState<UserRole | ''>('');
  const [isHydrating, setIsHydrating] = useState(true);

  const clearLegacyAuthStorage = useCallback(() => {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(ROLE_KEY);
  }, []);

  const clearSession = useCallback(() => {
    clearLegacyAuthStorage();
    setRole('');
  }, [clearLegacyAuthStorage]);

  const refreshSession = useCallback(async () => {
    const me = await getMe(clearSession);
    setRole(me.role);
  }, [clearSession]);

  useEffect(() => {
    clearLegacyAuthStorage();
    // Hydration depende de la cookie HttpOnly; se resuelve async contra /admin/me.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    void refreshSession()
      .catch(() => setRole(''))
      .finally(() => setIsHydrating(false));
  }, [clearLegacyAuthStorage, refreshSession]);

  const value = useMemo<AuthContextValue>(() => ({
    role,
    isAuthenticated: Boolean(role),
    isHydrating,
    refreshSession,
    clearSession,
  }), [clearSession, isHydrating, refreshSession, role]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
