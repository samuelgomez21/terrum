import { useEffect, useState, type FormEvent } from 'react';
import { Eye, EyeOff, ShieldCheck } from 'lucide-react';
import { changePassword, getMe } from '../api/authApi';
import { useAuth } from '../../shared/auth/authContext';
import type { MeResponse } from '../../shared/types/domain';
import { getRoleLabel } from '../../shared/utils/formatters';

export function MyAccountPage() {
  const { token, clearSession } = useAuth();
  const [me, setMe] = useState<MeResponse | null>(null);
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [message, setMessage] = useState('');
  const [loading, setLoading] = useState(false);
  const [showPassword, setShowPassword] = useState(false);

  useEffect(() => {
    getMe(token, clearSession).then(setMe).catch(() => setMessage('No se pudo cargar tu cuenta.'));
  }, [token, clearSession]);

  async function submit(e: FormEvent) {
    e.preventDefault();
    setLoading(true);
    try {
      await changePassword(token, currentPassword, newPassword, confirmPassword, clearSession);
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
      setMessage('Contraseña cambiada. Vuelve a iniciar sesión con tu nueva contraseña.');
      clearSession();
    } catch {
      setMessage('No fue posible cambiar la contraseña. Revisa la contraseña actual y la política.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <>
      <section className="admin-header">
        <div>
          <span className="eyebrow">Mi cuenta</span>
          <h1>Seguridad</h1>
          <p>Datos administrativos y cambio seguro de contraseña.</p>
        </div>
      </section>
      <section className="admin-grid">
        <div className="admin-card account-profile-card">
          <ShieldCheck size={24} />
          <h2>Perfil administrativo</h2>
          <p><strong>Nombre:</strong> {me?.fullName}</p>
          <p><strong>Correo:</strong> {me?.email}</p>
          <p><strong>Rol:</strong> {me ? getRoleLabel(me.role) : ''}</p>
          <p>El correo y el rol son de solo lectura para mantener trazabilidad.</p>
        </div>
        <form className="admin-card project-form" onSubmit={submit}>
          <div className="section-title">
            <span className="eyebrow">Credenciales</span>
            <h2>Cambiar contraseña</h2>
            <p>Al actualizarla se invalidan tus sesiones anteriores y deberás ingresar otra vez con 2FA.</p>
          </div>
          <label>Contraseña actual
            <span className="password-field">
              <input type={showPassword ? 'text' : 'password'} value={currentPassword} onChange={(e) => setCurrentPassword(e.target.value)} required />
              <button type="button" className="password-toggle" onClick={() => setShowPassword((value) => !value)} aria-label={showPassword ? 'Ocultar contraseña' : 'Mostrar contraseña'}>
                {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
              </button>
            </span>
          </label>
          <label>Nueva contraseña<input type={showPassword ? 'text' : 'password'} value={newPassword} onChange={(e) => setNewPassword(e.target.value)} minLength={10} maxLength={80} required /></label>
          <label>Confirmación<input type={showPassword ? 'text' : 'password'} value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} minLength={10} maxLength={80} required /></label>
          <button type="submit" disabled={loading}>{loading ? 'Guardando...' : 'Actualizar contraseña'}</button>
          {message && <p className={`admin-message ${message.includes('cambiada') ? 'success' : 'error'}`}>{message}</p>}
        </form>
      </section>
    </>
  );
}
