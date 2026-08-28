import { useEffect, useState, type FormEvent } from 'react';
import { useParams } from 'react-router-dom';
import { createLot, deleteLot, deleteProjectCover, deleteProjectMedia, deleteProjectPlan, getAdminProject, getProjectMedia, updateLot, updateProject, uploadProjectMedia } from '../api/adminProjectsApi';
import { useAuth } from '../../shared/auth/authContext';
import { emptyProjectForm, ProjectWorkspace, projectLotsToDrafts, projectToForm, type FormStep, type LotDraft, type MediaKind, type ProjectFormState } from './AdminProjectCreatePage';
import type { ProjectMediaCollection, ProjectSummary } from '../../shared/types/domain';

export function AdminProjectDetailPage() {
  const { id } = useParams<{ id: string }>();
  const projectId = Number(id);
  const { clearSession } = useAuth();
  const [form, setForm] = useState<ProjectFormState>(emptyProjectForm);
  const [lots, setLots] = useState<LotDraft[]>([]);
  const [project, setProject] = useState<ProjectSummary | null>(null);
  const [media, setMedia] = useState<ProjectMediaCollection | null>(null);
  const [step, setStep] = useState<FormStep>('general');
  const [message, setMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);
  const [deletingLotId, setDeletingLotId] = useState<string | null>(null);

  useEffect(() => { void loadProject(); }, [projectId]); // eslint-disable-line react-hooks/exhaustive-deps

  async function loadProject() {
    if (!projectId) return;
    try {
      const [projectData, mediaData] = await Promise.all([getAdminProject(projectId, clearSession), getProjectMedia(projectId, clearSession)]);
      setProject(projectData);
      setForm(projectToForm(projectData));
      setLots(projectLotsToDrafts(projectData));
      setMedia(mediaData);
    } catch {
      setMessage('No se pudo cargar el proyecto.');
    }
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>, publish = form.published) {
    event.preventDefault();
    if (!projectId) return;
    setIsSaving(true);
    try {
      await updateProject(projectId, { name: form.name, location: form.location, description: form.description, shortDescription: form.shortDescription || undefined, status: form.status, startingPrice: Number(form.startingPrice), areaRange: form.areaRange, featured: form.featured, published: publish, sortOrder: Number(form.sortOrder || 0), mainImageUrl: form.mainImageUrl || undefined, metaTitle: form.metaTitle || undefined, metaDescription: form.metaDescription || undefined }, clearSession);
      for (const lot of lots) {
        const payload = { code: lot.code, areaSquareMeters: Number(lot.areaSquareMeters), price: Number(lot.price), status: lot.status, topography: lot.topography || undefined, commercialNote: lot.commercialNote || undefined };
        if (Number(lot.id) > 0) await updateLot(Number(lot.id), payload, clearSession);
        else await createLot(projectId, payload, clearSession);
      }
      setMessage('Proyecto actualizado correctamente.');
      await loadProject();
    } catch {
      setMessage('No fue posible actualizar el proyecto. Revisa campos y códigos duplicados.');
    } finally {
      setIsSaving(false);
    }
  }

  async function handleUploadMedia(kind: MediaKind, file: File) {
    await uploadProjectMedia(projectId, kind, file, clearSession);
    setMedia(await getProjectMedia(projectId, clearSession));
  }

  async function handleDeleteMedia(kind: MediaKind, documentId?: number) {
    if (kind === 'cover') await deleteProjectCover(projectId, clearSession);
    else if (kind === 'plan') await deleteProjectPlan(projectId, clearSession);
    else if (documentId) await deleteProjectMedia(projectId, documentId, clearSession);
    setMedia(await getProjectMedia(projectId, clearSession));
  }

  async function handleDeleteExistingLot(lot: LotDraft) {
    if (!projectId || Number(lot.id) <= 0) return;
    const confirmed = window.confirm(`¿Eliminar el lote ${lot.code || 'seleccionado'}? Esta acción sí elimina el lote guardado en la base de datos.`);
    if (!confirmed) return;
    setDeletingLotId(lot.id);
    setMessage('');
    try {
      await deleteLot(Number(lot.id), clearSession);
      setMessage('Lote eliminado correctamente.');
      await loadProject();
    } catch {
      setMessage('No fue posible eliminar el lote. Intenta nuevamente.');
    } finally {
      setDeletingLotId(null);
    }
  }

  if (!project && !message) return <p className="admin-message info">Cargando proyecto...</p>;

  return <ProjectWorkspace mode="edit" title={project ? `Editar ${project.name}` : 'Editar proyecto'} form={form} setForm={setForm} lots={lots} setLots={setLots} step={step} setStep={setStep} message={message} isSaving={isSaving} onSubmit={handleSubmit} project={project} media={media} onUploadMedia={handleUploadMedia} onDeleteMedia={handleDeleteMedia} onDeleteExistingLot={handleDeleteExistingLot} deletingLotId={deletingLotId} />;
}
