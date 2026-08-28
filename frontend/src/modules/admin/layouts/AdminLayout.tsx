import { Outlet, useNavigate } from 'react-router-dom';
import { useEffect, useState } from 'react';
import { AdminSidebar } from '../components/AdminSidebar';
import { AdminTopbar } from '../components/AdminTopbar';
import { useAuth } from '../../shared/auth/authContext';
import { setPageMetadata } from '../../shared/utils/seo';
import { logout } from '../api/authApi';

export function AdminLayout() {
  const [darkMode, setDarkMode] = useState(() => localStorage.getItem('terrum_theme') === 'dark');
  const { clearSession } = useAuth();
  const navigate = useNavigate();

  useEffect(() => {
    setPageMetadata('Terrum | Administración', 'Panel administrativo de Terrum.');
  }, []);

  useEffect(() => {
    localStorage.setItem('terrum_theme', darkMode ? 'dark' : 'light');
  }, [darkMode]);

  async function handleLogout() {
    try {
      await logout(clearSession);
    } catch {
      // Si la sesión ya no existe, el frontend queda anónimo igual.
    }
    clearSession();
    navigate('/admin/login', { replace: true });
  }

  return (
    <main className={`admin-shell ${darkMode ? 'theme-dark' : ''}`}>
      <AdminSidebar />
      <section className="admin-content">
        <AdminTopbar darkMode={darkMode} onToggleTheme={() => setDarkMode((current) => !current)} onLogout={handleLogout} />
        <Outlet />
      </section>
    </main>
  );
}
