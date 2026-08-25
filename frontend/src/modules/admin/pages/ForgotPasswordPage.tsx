import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { MailCheck } from 'lucide-react';
import { forgotPassword } from '../api/authApi';

export function ForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const [message, setMessage] = useState('');
  const [loading, setLoading] = useState(false);

  async function submit(e: FormEvent) {
    e.preventDefault();
    setLoading(true);
    try {
      await forgotPassword(email);
      setMessage('Si el correo pertenece a una cuenta activa, enviaremos instrucciones de recuperación.');
    } catch {
      setMessage('Si el correo pertenece a una cuenta activa, enviaremos instrucciones de recuperación.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="admin-login-shell compact">
      <form className="admin-login-card auth-flow-card" onSubmit={submit}>
        <div className="login-card-header"><MailCheck size={24} /><div><span className="eyebrow">Recuperación Terrum</span><h1>Restaurar acceso</h1></div></div>
        <p>Escribe tu correo administrativo. Por seguridad, la respuesta será genérica.</p>
        <label>Correo administrativo<input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required maxLength={180} /></label>
        <button type="submit" disabled={loading}>{loading ? 'Enviando...' : 'Enviar instrucciones'}</button>
        {message && <p className="admin-message info">{message}</p>}
        <Link className="text-link" to="/admin/login">Volver al login seguro</Link>
      </form>
    </main>
  );
}
