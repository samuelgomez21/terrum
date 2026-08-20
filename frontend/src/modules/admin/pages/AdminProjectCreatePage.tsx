/* eslint-disable react-refresh/only-export-components */
import { useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { createProject } from '../api/adminProjectsApi';
import { useAuth } from '../../shared/auth/authContext';
import type { CreateProjectPayload, LotStatus, ProjectStatus } from '../../shared/types/domain';

export const emptyProjectForm = { name: '', location: '', description: '', shortDescription: '', status: 'ACTIVE' as ProjectStatus, startingPrice: '', areaRange: '', featured: false, published: true, sortOrder: '0', mainImageUrl: '', metaTitle: '', metaDescription: '', lotCode: '', lotArea: '', lotPrice: '', lotStatus: 'AVAILABLE' as LotStatus };

export function AdminProjectCreatePage() {
  const { token, clearSession } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState(emptyProjectForm);
  const [message, setMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setIsSaving(true);
    try {
      const project = await createProject(token, buildPayload(form), clearSession);
      navigate(`/admin/proyectos/${project.id}`);
    } catch {
      setMessage('No fue posible crear el proyecto. Revisa los campos.');
    } finally {
      setIsSaving(false);
    }
  }

  return <ProjectForm title="Crear proyecto" form={form} setForm={setForm} message={message} isSaving={isSaving} onSubmit={handleSubmit} submitLabel="Crear proyecto" includeInitialLot />;
}

export function ProjectForm({ title, form, setForm, message, isSaving, onSubmit, submitLabel, includeInitialLot = false }: { title: string; form: typeof emptyProjectForm; setForm: React.Dispatch<React.SetStateAction<typeof emptyProjectForm>>; message: string; isSaving: boolean; onSubmit: (event: FormEvent<HTMLFormElement>) => void; submitLabel: string; includeInitialLot?: boolean }) {
  function update<Key extends keyof typeof emptyProjectForm>(field: Key, value: (typeof emptyProjectForm)[Key]) { setForm((current) => ({ ...current, [field]: value })); }
  return (
    <form className="admin-card project-form" onSubmit={onSubmit}>
      <div className="admin-card-header"><div><span className="eyebrow">Proyectos</span><h1>{title}</h1></div></div>
      {message && <p className="admin-message error">{message}</p>}
      <label>Nombre<input value={form.name} onChange={(e) => update('name', e.target.value)} required /></label>
      <label>Ubicación<input value={form.location} onChange={(e) => update('location', e.target.value)} required /></label>
      <label>Descripción<textarea value={form.description} onChange={(e) => update('description', e.target.value)} required /></label>
      <label>Descripción corta<textarea value={form.shortDescription} onChange={(e) => update('shortDescription', e.target.value)} maxLength={280} /></label>
      <div className="form-row"><label>Estado<select value={form.status} onChange={(e) => update('status', e.target.value as ProjectStatus)}><option value="ACTIVE">Activo</option><option value="PLANNED">Planeado</option><option value="SOLD_OUT">Vendido</option></select></label><label>Precio desde<input value={form.startingPrice} onChange={(e) => update('startingPrice', e.target.value)} type="number" min="1" required /></label></div>
      <label>Rango de área<input value={form.areaRange} onChange={(e) => update('areaRange', e.target.value)} required /></label>
      <div className="form-row"><label>Orden<input value={form.sortOrder} onChange={(e) => update('sortOrder', e.target.value)} type="number" min="0" /></label><label>Imagen principal temporal<input value={form.mainImageUrl} onChange={(e) => update('mainImageUrl', e.target.value)} type="url" /></label></div>
      <div className="form-row checkbox-row"><label><input checked={form.featured} onChange={(e) => update('featured', e.target.checked)} type="checkbox" /> Destacado</label><label><input checked={form.published} onChange={(e) => update('published', e.target.checked)} type="checkbox" /> Publicado</label></div>
      <label>Meta título<input value={form.metaTitle} onChange={(e) => update('metaTitle', e.target.value)} maxLength={180} /></label>
      <label>Meta descripción<textarea value={form.metaDescription} onChange={(e) => update('metaDescription', e.target.value)} maxLength={300} /></label>
      {includeInitialLot && <div className="lot-form-block"><strong>Lote inicial</strong><div className="form-row"><label>Código<input value={form.lotCode} onChange={(e) => update('lotCode', e.target.value)} required /></label><label>Estado<select value={form.lotStatus} onChange={(e) => update('lotStatus', e.target.value as LotStatus)}><option value="AVAILABLE">Disponible</option><option value="RESERVED">Reservado</option><option value="SOLD">Vendido</option></select></label></div><div className="form-row"><label>Área m²<input value={form.lotArea} onChange={(e) => update('lotArea', e.target.value)} type="number" min="1" required /></label><label>Precio<input value={form.lotPrice} onChange={(e) => update('lotPrice', e.target.value)} type="number" min="1" required /></label></div></div>}
      <button type="submit" disabled={isSaving}>{isSaving ? 'Guardando...' : submitLabel}</button>
    </form>
  );
}

export function projectToForm(project: { name: string; location: string; description: string; shortDescription: string | null; status: ProjectStatus; startingPrice: number; areaRange: string; featured: boolean; published?: boolean; sortOrder?: number; mainImageUrl: string | null; metaTitle?: string | null; metaDescription?: string | null }) {
  return { ...emptyProjectForm, name: project.name, location: project.location, description: project.description, shortDescription: project.shortDescription ?? '', status: project.status, startingPrice: String(project.startingPrice), areaRange: project.areaRange, featured: project.featured, published: project.published ?? true, sortOrder: String(project.sortOrder ?? 0), mainImageUrl: project.mainImageUrl ?? '', metaTitle: project.metaTitle ?? '', metaDescription: project.metaDescription ?? '' };
}

function buildPayload(form: typeof emptyProjectForm): CreateProjectPayload {
  return { name: form.name, location: form.location, description: form.description, shortDescription: form.shortDescription || undefined, status: form.status, startingPrice: Number(form.startingPrice), areaRange: form.areaRange, featured: form.featured, published: form.published, sortOrder: Number(form.sortOrder || 0), mainImageUrl: form.mainImageUrl || undefined, metaTitle: form.metaTitle || undefined, metaDescription: form.metaDescription || undefined, lots: [{ code: form.lotCode, areaSquareMeters: Number(form.lotArea), price: Number(form.lotPrice), status: form.lotStatus }] };
}

export type ProjectFormState = typeof emptyProjectForm;
