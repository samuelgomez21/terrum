import { useEffect, useState, type FormEvent } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { ArrowLeft, Eye, EyeOff, KeyRound, LockKeyhole, Mail, ShieldCheck } from 'lucide-react';
import { login, resendTwoFactor, verifyTwoFactor } from '../api/authApi';
import { useAuth } from '../../shared/auth/authContext';
import { TerrumBrand } from '../../shared/components/TerrumBrand';
import { setPageMetadata } from '../../shared/utils/seo';

type LocationState = { from?: { pathname?: string } };

export function AdminLoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [code, setCode] = useState('');
  const [challengeId, setChallengeId] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(false);
  const [showPassword, setShowPassword] = useState(false);
  const [message, setMessage] = useState('');
  const { isAuthenticated, saveSession } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const state = location.state as LocationState | null;

  useEffect(() => { setPageMetadata('Acceso | Terrum', 'Ingreso seguro para el equipo Terrum.'); }, []);
  if (isAuthenticated) return <Navigate to="/admin" replace />;

  async function handlePasswordStep(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setIsLoading(true);
    setMessage('Validando acceso seguro...');
    try {
      const response = await login(email, password);
      if (response.requiresTwoFactor && response.challengeId) {
        setChallengeId(response.challengeId);
        setMessage('Te enviamos un código de verificación al correo registrado.');
      } else if (response.accessToken && response.role) {
        saveSession(response.accessToken, response.role);
        navigate(state?.from?.pathname ?? '/admin', { replace: true });
      }
    } catch {
      setMessage('No fue posible validar el acceso. Revisa los datos o espera unos minutos.');
    } finally {
      setIsLoading(false);
    }
  }

  async function handleCodeStep(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!challengeId) return;
    setIsLoading(true);
    setMessage('Confirmando identidad...');
    try {
      const response = await verifyTwoFactor(challengeId, code);
      if (!response.accessToken || !response.role) throw new Error('missing-token');
      saveSession(response.accessToken, response.role);
      navigate(state?.from?.pathname ?? '/admin', { replace: true });
    } catch {
      setMessage('El código no es válido o ya expiró. Solicita uno nuevo si lo necesitas.');
    } finally {
      setIsLoading(false);
    }
  }

  async function handleResend() {
    if (!challengeId) return;
    setIsLoading(true);
    try {
      await resendTwoFactor(challengeId);
      setMessage('Si la verificación sigue vigente, enviamos un nuevo código.');
    } catch {
      setMessage('Por seguridad debes esperar un momento antes de reenviar.');
    } finally {
      setIsLoading(false);
    }
  }

  return (
    <main className="admin-login-shell">
      <section className="admin-login-panel">
        <div className="login-intro">
          <TerrumBrand context="admin-login" />
          <Link className="login-public-return" to="/"><ArrowLeft size={16} /> Volver a Terrum</Link>
          <span className="eyebrow">Acceso administrativo seguro</span>
          <h1>Gestión privada Terrum</h1>
          <p>Un ingreso sobrio y protegido para administrar proyectos, clientes y oportunidades inmobiliarias del eje cafetero.</p>
          <div className="login-trust-card">
            <ShieldCheck size={18} />
            <span>Contraseña, verificación por correo y sesiones protegidas.</span>
          </div>
        </div>
        {!challengeId ? (
          <form className="admin-login-card" onSubmit={handlePasswordStep}>
            <div className="login-card-header"><LockKeyhole size={24} /><div><h2>Bienvenido de nuevo</h2><p>Ingresa con tu cuenta administrativa Terrum.</p></div></div>
            <label>Correo administrativo<input value={email} onChange={(e) => setEmail(e.target.value)} type="email" autoComplete="email" maxLength={180} required /></label>
            <label>Contraseña
              <span className="password-field">
                <input value={password} onChange={(e) => setPassword(e.target.value)} type={showPassword ? 'text' : 'password'} autoComplete="current-password" maxLength={80} required />
                <button type="button" className="password-toggle" onClick={() => setShowPassword((value) => !value)} aria-label={showPassword ? 'Ocultar contraseña' : 'Mostrar contraseña'}>
                  {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                </button>
              </span>
            </label>
            <button type="submit" disabled={isLoading}>{isLoading ? 'Validando...' : 'Continuar con seguridad'}</button>
            <Link className="text-link" to="/admin/forgot-password">¿Olvidaste tu contraseña?</Link>
            {message && <p className={`admin-message ${message.includes('No fue') ? 'error' : 'info'}`}>{message}</p>}
          </form>
        ) : (
          <form className="admin-login-card" onSubmit={handleCodeStep}>
            <div className="login-card-header"><KeyRound size={24} /><div><h2>Confirma tu identidad</h2><p>Usa el código temporal que enviamos al correo registrado.</p></div></div>
            <label>Código de verificación<input className="code-input" value={code} onChange={(e) => setCode(e.target.value.replace(/\D/g, '').slice(0, 6))} inputMode="numeric" autoComplete="one-time-code" required /></label>
            <button type="submit" disabled={isLoading || code.length < 6}>{isLoading ? 'Verificando...' : 'Entrar al panel'}</button>
            <button type="button" className="secondary-action" onClick={handleResend} disabled={isLoading}><Mail size={16} /> Reenviar código</button>
            {message && <p className={`admin-message ${message.includes('no es válido') ? 'error' : 'info'}`}>{message}</p>}
          </form>
        )}
      </section>
    </main>
  );
}
