import { useEffect, useState, type FormEvent } from 'react';
import { Link, useParams } from 'react-router-dom';
import { getAdminProject, updateProject } from '../api/adminProjectsApi';
import { useAuth } from '../../shared/auth/authContext';
import { emptyProjectForm, ProjectForm, projectToForm, type ProjectFormState } from './AdminProjectCreatePage';

export function AdminProjectDetailPage() {
  const { id } = useParams<{ id: string }>();
  const { token, clearSession } = useAuth();
  const [form, setForm] = useState<ProjectFormState>(emptyProjectForm);
  const [isLoaded, setIsLoaded] = useState(false);
  const [slug, setSlug] = useState('');
  const [message, setMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  useEffect(() => {
    if (!id) return;
    getAdminProject(token, Number(id), clearSession).then((project) => { setForm(projectToForm(project)); setSlug(project.slug); setIsLoaded(true); }).catch(() => setMessage('No se pudo cargar el proyecto.'));
  }, [clearSession, id, token]);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!id) return;
    setIsSaving(true);
    try {
      await updateProject(token, Number(id), { name: form.name, location: form.location, description: form.description, shortDescription: form.shortDescription || undefined, startingPrice: Number(form.startingPrice), areaRange: form.areaRange, featured: form.featured, published: form.published, sortOrder: Number(form.sortOrder || 0), mainImageUrl: form.mainImageUrl || undefined, metaTitle: form.metaTitle || undefined, metaDescription: form.metaDescription || undefined }, clearSession);
      setMessage('Proyecto actualizado. El slug se conserva: ' + slug);
    } catch { setMessage('No fue posible actualizar el proyecto.'); } finally { setIsSaving(false); }
  }

  if (!isLoaded) return <p className="admin-message info">Cargando proyecto...</p>;
  return <><div className="admin-header"><div><span className="eyebrow">Slug público</span><h1>{slug}</h1></div><Link className="secondary-action" to={`/admin/proyectos/${id}/lotes`}>Administrar lotes</Link></div><ProjectForm title="Editar proyecto" form={form} setForm={setForm} message={message} isSaving={isSaving} onSubmit={handleSubmit} submitLabel="Guardar cambios" /></>;
}
