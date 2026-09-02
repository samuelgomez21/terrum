import { useState, type FormEvent } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { Eye, EyeOff, ShieldCheck } from 'lucide-react';
import { resetPassword } from '../api/authApi';

export function ResetPasswordPage() {
  const [params] = useSearchParams();
  const token = params.get('token') ?? '';
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [message, setMessage] = useState('');
  const [ok, setOk] = useState(false);
  const [loading, setLoading] = useState(false);
  const [showPassword, setShowPassword] = useState(false);

  async function submit(e: FormEvent) {
    e.preventDefault();
    setLoading(true);
    try {
      await resetPassword(token, newPassword, confirmPassword);
      setOk(true);
      setMessage('Contraseña actualizada. Ya puedes iniciar sesión con verificación por correo.');
    } catch {
      setOk(false);
      setMessage('No fue posible actualizar la contraseña. Revisa el enlace y la política de seguridad.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="admin-login-shell compact">
      <form className="admin-login-card auth-flow-card" onSubmit={submit}>
        <div className="login-card-header"><ShieldCheck size={24} /><div><span className="eyebrow">Nueva contraseña</span><h1>Restablecer acceso</h1></div></div>
        <p>Usa una contraseña fuerte. Al cambiarla se invalidan las sesiones anteriores.</p>
        <label>Nueva contraseña
          <span className="password-field">
            <input type={showPassword ? 'text' : 'password'} value={newPassword} onChange={(e) => setNewPassword(e.target.value)} minLength={10} maxLength={80} required />
            <button type="button" className="password-toggle" onClick={() => setShowPassword((value) => !value)} aria-label={showPassword ? 'Ocultar contraseña' : 'Mostrar contraseña'}>
              {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
            </button>
          </span>
        </label>
        <label>Confirmación<input type={showPassword ? 'text' : 'password'} value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} minLength={10} maxLength={80} required /></label>
        <button type="submit" disabled={loading || !token}>{loading ? 'Guardando...' : 'Cambiar contraseña'}</button>
        {message && <p className={`admin-message ${ok ? 'success' : 'error'}`}>{message}</p>}
        <Link className="text-link" to="/admin/login">Ir al login seguro</Link>
      </form>
    </main>
  );
}
