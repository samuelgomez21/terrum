import { useState, type FormEvent } from 'react';
import { createPublicLead } from '../api/publicLeadsApi';

type InterestFormProps = {
  projectId?: number;
  projectName?: string;
  lotId?: number;
  lotCode?: string;
  defaultMessage?: string;
  compact?: boolean;
  title?: string;
  submitLabel?: string;
};

const initialState = { fullName: '', phone: '', email: '', message: '' };

export function InterestForm({ projectId, projectName, lotId, lotCode, defaultMessage, compact = false, title = 'Quiero que me contacten', submitLabel = 'Quiero que me contacten' }: InterestFormProps) {
  const [form, setForm] = useState({ ...initialState, message: defaultMessage ?? '' });
  const [status, setStatus] = useState<'idle' | 'sending' | 'success' | 'error'>('idle');

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setStatus('sending');
    try {
      await createPublicLead({
        fullName: form.fullName,
        phone: form.phone,
        email: form.email || undefined,
        message: form.message || undefined,
        source: lotId ? 'PUBLIC_LOT' : projectId ? 'PUBLIC_PROJECT' : 'PUBLIC_CONTACT',
        projectId,
        lotId,
      });
      setForm({ ...initialState, message: defaultMessage ?? '' });
      setStatus('success');
    } catch {
      setStatus('error');
    }
  }

  return (
    <form className={`interest-form ${compact ? 'compact' : ''}`} onSubmit={handleSubmit}>
      <div>
        <span className="eyebrow">Interés comercial</span>
        <h2>{title}</h2>
        {(projectName || lotCode) && <p>{projectName}{lotCode ? ` · Lote ${lotCode}` : ''}</p>}
      </div>
      <label>Nombre *<input value={form.fullName} onChange={(event) => setForm({ ...form, fullName: event.target.value })} maxLength={160} required /></label>
      <label>WhatsApp / teléfono *<input value={form.phone} onChange={(event) => setForm({ ...form, phone: event.target.value })} maxLength={40} required /></label>
      <label>Correo<input value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} type="email" maxLength={160} /></label>
      <label>Mensaje<textarea value={form.message} onChange={(event) => setForm({ ...form, message: event.target.value })} maxLength={1000} /></label>
      <button className="primary-action" type="submit" disabled={status === 'sending'}>{status === 'sending' ? 'Enviando...' : submitLabel}</button>
      {status === 'success' && <p className="form-feedback success">Solicitud enviada. Terrum podrá contactarte pronto.</p>}
      {status === 'error' && <p className="form-feedback error">No se pudo enviar. Revisa los datos o intenta de nuevo.</p>}
    </form>
  );
}
