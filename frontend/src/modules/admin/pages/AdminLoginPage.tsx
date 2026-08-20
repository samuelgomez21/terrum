import { useEffect, useState, type FormEvent } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { LockKeyhole } from 'lucide-react';
import { login } from '../api/authApi';
import { useAuth } from '../../shared/auth/authContext';
import { TerrumBrand } from '../../shared/components/TerrumBrand';
import { setPageMetadata } from '../../shared/utils/seo';

type LocationState = {
  from?: { pathname?: string };
};

export function AdminLoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [message, setMessage] = useState('');
  const { isAuthenticated, saveSession } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const state = location.state as LocationState | null;

  useEffect(() => {
    setPageMetadata('Acceso administrativo | Terrum Inversiones', 'Ingreso seguro para el equipo administrativo de Terrum Inversiones.');
  }, []);

  if (isAuthenticated) {
    return <Navigate to="/admin" replace />;
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setIsLoading(true);
    setMessage('Validando acceso...');

    try {
      const response = await login(email, password);
      saveSession(response.accessToken, response.role);
      navigate(state?.from?.pathname ?? '/admin', { replace: true });
    } catch {
      setMessage('Credenciales inválidas. Revisa el correo y la contraseña.');
    } finally {
      setIsLoading(false);
    }
  }

  return (
    <main className="admin-login-shell">
      <section className="admin-login-panel">
        <div className="login-intro">
          <TerrumBrand context="admin-login" />
          <span className="eyebrow">Acceso administrativo</span>
          <h1>Panel interno Terrum Inversiones</h1>
          <p>Ingreso exclusivo para el equipo autorizado. El backend valida credenciales, JWT y permisos.</p>
        </div>
        <form className="admin-login-card" onSubmit={handleSubmit}>
          <div className="login-card-header">
            <LockKeyhole size={24} />
            <div>
              <h2>Iniciar sesión</h2>
              <p>Usa tu correo y contraseña asignados.</p>
            </div>
          </div>
          <label>
            Correo
            <input value={email} onChange={(event) => setEmail(event.target.value)} type="email" autoComplete="email" required />
          </label>
          <label>
            Contraseña
            <input value={password} onChange={(event) => setPassword(event.target.value)} type="password" autoComplete="current-password" required />
          </label>
          <button type="submit" disabled={isLoading}>{isLoading ? 'Ingresando...' : 'Entrar al panel'}</button>
          {message && <p className={`admin-message ${message.includes('inválidas') ? 'error' : 'info'}`}>{message}</p>}
        </form>
      </section>
    </main>
  );
}
