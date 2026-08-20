/* eslint-disable react-refresh/only-export-components */
import { useMemo, useState, type Dispatch, type FormEvent, type SetStateAction } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { CheckCircle2, Copy, FileText, ImagePlus, Layers3, Save, Trash2, Upload } from 'lucide-react';
import { createProject, uploadProjectMedia } from '../api/adminProjectsApi';
import { useAuth } from '../../shared/auth/authContext';
import type { CreateProjectPayload, LotStatus, ProjectMediaCollection, ProjectStatus, ProjectSummary } from '../../shared/types/domain';
import { formatCurrency, getLotStatusLabel } from '../../shared/utils/formatters';

type LotDraft = { id: string; code: string; areaSquareMeters: string; price: string; status: LotStatus; topography: string; commercialNote: string };
type ProjectFormState = typeof emptyProjectForm;
type FormStep = 'general' | 'lots' | 'media' | 'review';
type MediaKind = 'cover' | 'gallery' | 'plan';

const stepLabels: Array<{ key: FormStep; label: string; help: string }> = [
  { key: 'general', label: 'Información', help: 'Datos comerciales' },
  { key: 'lots', label: 'Lotes', help: 'Inventario inicial' },
  { key: 'media', label: 'Multimedia', help: 'Portada, galería y plano' },
  { key: 'review', label: 'Revisión', help: 'Resumen antes de guardar' },
];

const topographyOptions = ['Plana', 'Ondulada', 'Inclinada', 'Mixta'];

export const emptyProjectForm = {
  name: '',
  location: '',
  description: '',
  shortDescription: '',
  status: 'ACTIVE' as ProjectStatus,
  startingPrice: '',
  areaRange: '',
  featured: false,
  published: false,
  sortOrder: '0',
  mainImageUrl: '',
  metaTitle: '',
  metaDescription: '',
};

const newLot = (): LotDraft => ({
  id: crypto.randomUUID(),
  code: '',
  areaSquareMeters: '',
  price: '',
  status: 'AVAILABLE',
  topography: 'Plana',
  commercialNote: '',
});

export function AdminProjectCreatePage() {
  const { token, clearSession } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState<ProjectFormState>(emptyProjectForm);
  const [lots, setLots] = useState<LotDraft[]>([newLot()]);
  const [step, setStep] = useState<FormStep>('general');
  const [message, setMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);
  const [coverFile, setCoverFile] = useState<File | null>(null);
  const [galleryFiles, setGalleryFiles] = useState<File[]>([]);
  const [planFile, setPlanFile] = useState<File | null>(null);

  async function handleSubmit(event: FormEvent<HTMLFormElement>, publish = form.published) {
    event.preventDefault();
    setIsSaving(true);
    setMessage('');
    try {
      const project = await createProject(token, buildPayload(form, lots, publish), clearSession);
      await uploadPendingMedia(project.id, token, clearSession, coverFile, galleryFiles, planFile);
      navigate(`/admin/proyectos/${project.id}`);
    } catch {
      setMessage('No fue posible crear el proyecto. Revisa campos obligatorios, códigos de lote duplicados y formatos de archivo permitidos.');
    } finally {
      setIsSaving(false);
    }
  }

  return (
    <ProjectWorkspace
      mode="create"
      title="Crear proyecto"
      form={form}
      setForm={setForm}
      lots={lots}
      setLots={setLots}
      step={step}
      setStep={setStep}
      message={message}
      isSaving={isSaving}
      onSubmit={handleSubmit}
      coverFile={coverFile}
      setCoverFile={setCoverFile}
      galleryFiles={galleryFiles}
      setGalleryFiles={setGalleryFiles}
      planFile={planFile}
      setPlanFile={setPlanFile}
    />
  );
}

type WorkspaceProps = {
  mode: 'create' | 'edit';
  title: string;
  form: ProjectFormState;
  setForm: Dispatch<SetStateAction<ProjectFormState>>;
  lots: LotDraft[];
  setLots: Dispatch<SetStateAction<LotDraft[]>>;
  step: FormStep;
  setStep: (step: FormStep) => void;
  message: string;
  isSaving: boolean;
  onSubmit: (event: FormEvent<HTMLFormElement>, publish?: boolean) => void;
  project?: ProjectSummary | null;
  media?: ProjectMediaCollection | null;
  onUploadMedia?: (kind: MediaKind, file: File) => Promise<void>;
  onDeleteMedia?: (kind: MediaKind, documentId?: number) => Promise<void>;
  onDeleteExistingLot?: (lot: LotDraft) => Promise<void>;
  deletingLotId?: string | null;
  coverFile?: File | null;
  setCoverFile?: (file: File | null) => void;
  galleryFiles?: File[];
  setGalleryFiles?: (files: File[]) => void;
  planFile?: File | null;
  setPlanFile?: (file: File | null) => void;
};

export function ProjectWorkspace(props: WorkspaceProps) {
  const { mode, title, form, setForm, lots, setLots, step, setStep, message, isSaving, onSubmit } = props;

  function update<Key extends keyof ProjectFormState>(field: Key, value: ProjectFormState[Key]) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  return (
    <form className="project-workspace" onSubmit={(event) => onSubmit(event)}>
      <section className="admin-header admin-header-split">
        <div>
          <span className="eyebrow">Proyectos</span>
          <h1>{title}</h1>
          <p>Gestiona información comercial, múltiples lotes y multimedia real sin perder claridad.</p>
        </div>
        <div className="header-actions">
          <Link className="secondary-action" to="/admin/proyectos">Volver</Link>
          <button type="submit" disabled={isSaving}><Save size={17} /> {isSaving ? 'Guardando...' : 'Guardar'}</button>
        </div>
      </section>

      {message && <p className={`admin-message ${message.includes('correctamente') ? 'success' : 'error'}`}>{message}</p>}

      <nav className="admin-stepper" aria-label="Flujo para crear o editar proyecto">
        {stepLabels.map((item, index) => (
          <button key={item.key} className={step === item.key ? 'active' : ''} type="button" onClick={() => setStep(item.key)}>
            <span>{index + 1}</span>
            <strong>{item.label}</strong>
            <small>{item.help}</small>
          </button>
        ))}
      </nav>

      {step === 'general' && <GeneralStep form={form} update={update} />}
      {step === 'lots' && <LotsEditor mode={mode} lots={lots} setLots={setLots} onDeleteExistingLot={props.onDeleteExistingLot} deletingLotId={props.deletingLotId} />}
      {step === 'media' && <MediaEditor {...props} />}
      {step === 'review' && <ReviewStep form={form} lots={lots} media={props.media} coverFile={props.coverFile} galleryFiles={props.galleryFiles ?? []} planFile={props.planFile} onSubmit={onSubmit} isSaving={isSaving} mode={mode} />}
    </form>
  );
}

function GeneralStep({ form, update }: { form: ProjectFormState; update: <Key extends keyof ProjectFormState>(field: Key, value: ProjectFormState[Key]) => void }) {
  return (
    <section className="admin-card project-form-section">
      <div className="section-title">
        <span className="eyebrow">Paso 1</span>
        <h2>Información del proyecto</h2>
        <p>Primero lo que el administrador necesita para vender y explicar el proyecto.</p>
      </div>
      <div className="form-row">
        <label>Nombre<input value={form.name} onChange={(event) => update('name', event.target.value)} required /></label>
        <label>Ubicación<input value={form.location} onChange={(event) => update('location', event.target.value)} required /></label>
      </div>
      <label>Descripción corta<textarea value={form.shortDescription} onChange={(event) => update('shortDescription', event.target.value)} maxLength={280} placeholder="Resumen comercial breve para cards y portada." /></label>
      <label>Descripción completa<textarea value={form.description} onChange={(event) => update('description', event.target.value)} required /></label>
      <div className="form-row">
        <label>Precio desde<input value={form.startingPrice} onChange={(event) => update('startingPrice', event.target.value)} type="number" min="1" required /></label>
        <label>Rango de área<input value={form.areaRange} onChange={(event) => update('areaRange', event.target.value)} placeholder="Ej: 1.200 m² a 2.500 m²" required /></label>
      </div>
      <div className="form-row">
        <label>Estado comercial<select value={form.status} onChange={(event) => update('status', event.target.value as ProjectStatus)}><option value="ACTIVE">Activo</option><option value="PLANNED">Planeado</option><option value="SOLD_OUT">Vendido</option></select></label>
        <label className="checkbox-field"><input checked={form.featured} onChange={(event) => update('featured', event.target.checked)} type="checkbox" /> Proyecto destacado</label>
      </div>
      <fieldset className="publish-toggle" aria-label="Estado de publicación">
        <button type="button" className={!form.published ? 'active' : ''} onClick={() => update('published', false)}>
          <strong>Borrador</strong><span>No visible para clientes.</span>
        </button>
        <button type="button" className={form.published ? 'active' : ''} onClick={() => update('published', true)}>
          <strong>Publicado</strong><span>Visible en Terrum.</span>
        </button>
      </fieldset>
      <details className="advanced-options">
        <summary>Opciones avanzadas</summary>
        <div className="form-row">
          <label>Orden<input value={form.sortOrder} onChange={(event) => update('sortOrder', event.target.value)} type="number" min="0" /></label>
          <label>Meta title<input value={form.metaTitle} onChange={(event) => update('metaTitle', event.target.value)} maxLength={180} /></label>
        </div>
        <label>Meta description<textarea value={form.metaDescription} onChange={(event) => update('metaDescription', event.target.value)} maxLength={240} /></label>
      </details>
    </section>
  );
}

function LotsEditor({ mode, lots, setLots, onDeleteExistingLot, deletingLotId }: { mode: 'create' | 'edit'; lots: LotDraft[]; setLots: Dispatch<SetStateAction<LotDraft[]>>; onDeleteExistingLot?: (lot: LotDraft) => Promise<void>; deletingLotId?: string | null }) {
  const duplicatedCodes = useMemo(() => findDuplicatedLotCodes(lots), [lots]);

  function updateLot(id: string, patch: Partial<LotDraft>) {
    setLots((current) => current.map((lot) => lot.id === id ? { ...lot, ...patch } : lot));
  }

  function removeLot(lot: LotDraft) {
    const isPersistedLot = Number(lot.id) > 0;
    if (mode === 'edit' && isPersistedLot && onDeleteExistingLot) {
      void onDeleteExistingLot(lot);
      return;
    }
    setLots((current) => current.filter((item) => item.id !== lot.id));
  }

  return (
    <section className="admin-card project-form-section">
      <div className="admin-card-header">
        <div><span className="eyebrow">Paso 2</span><h2>Lotes del proyecto</h2><p>Crea tantos lotes como necesite el proyecto. Luego puedes gestionarlos desde el módulo de lotes.</p></div>
        <button type="button" onClick={() => setLots((current) => [...current, newLot()])}><Layers3 size={17} /> Agregar lote</button>
      </div>
      <div className="lot-admin-table">
        {lots.map((lot, index) => {
          const codeKey = lot.code.trim().toLowerCase();
          return (
            <article key={lot.id} className={duplicatedCodes.has(codeKey) ? 'lot-row duplicated' : 'lot-row'}>
              <strong>Lote {index + 1}</strong>
              <label>Código<input value={lot.code} onChange={(event) => updateLot(lot.id, { code: event.target.value })} required /></label>
              <label>Área m²<input value={lot.areaSquareMeters} onChange={(event) => updateLot(lot.id, { areaSquareMeters: event.target.value })} type="number" min="1" required /></label>
              <label>Precio<input value={lot.price} onChange={(event) => updateLot(lot.id, { price: event.target.value })} type="number" min="1" required /></label>
              <label>Estado<select value={lot.status} onChange={(event) => updateLot(lot.id, { status: event.target.value as LotStatus })}><option value="AVAILABLE">Disponible</option><option value="RESERVED">Reservado</option><option value="SOLD">Vendido</option></select></label>
              <label>Topografía<select value={lot.topography} onChange={(event) => updateLot(lot.id, { topography: event.target.value })}>{topographyOptions.map((option) => <option key={option} value={option}>{option}</option>)}</select></label>
              <label className="lot-note">Observación comercial<input value={lot.commercialNote} onChange={(event) => updateLot(lot.id, { commercialNote: event.target.value })} maxLength={240} placeholder="Ej: Vista al bosque, cerca al acceso..." /></label>
              {duplicatedCodes.has(codeKey) && <p className="field-warning">Código repetido. Debe ser único dentro del proyecto.</p>}
              {mode === 'edit' && Number(lot.id) > 0 && <p className="field-warning">Este lote ya está guardado. Al eliminarlo aquí se borrará de la base de datos después de confirmar.</p>}
              <div className="button-row lot-row-actions">
                <button type="button" onClick={() => setLots((current) => [...current, { ...lot, id: crypto.randomUUID(), code: lot.code ? `${lot.code}-COPIA` : '' }])}><Copy size={15} /> Duplicar</button>
                <button type="button" disabled={(lots.length === 1 && Number(lot.id) <= 0) || deletingLotId === lot.id} onClick={() => removeLot(lot)}><Trash2 size={15} /> {deletingLotId === lot.id ? 'Eliminando...' : Number(lot.id) > 0 ? 'Eliminar guardado' : 'Quitar'}</button>
              </div>
            </article>
          );
        })}
      </div>
    </section>
  );
}

function MediaEditor({ mode, project, media, onUploadMedia, onDeleteMedia, coverFile, setCoverFile, galleryFiles = [], setGalleryFiles, planFile, setPlanFile }: WorkspaceProps) {
  const currentCover = media?.cover?.url || project?.mainImageUrl;

  function selectFiles(files: FileList | null) {
    const selectedFiles = Array.from(files ?? []);
    if (selectedFiles.length === 0) return;
    if (mode === 'edit' && onUploadMedia) selectedFiles.forEach((file) => void onUploadMedia('gallery', file));
    else setGalleryFiles?.([...galleryFiles, ...selectedFiles]);
  }

  return (
    <section className="admin-card project-form-section">
      <div className="section-title">
        <span className="eyebrow">Paso 3</span>
        <h2>Multimedia del proyecto</h2>
        <p>Sube imágenes reales y plano. No se muestran claves internas de almacenamiento.</p>
      </div>
      <div className="media-admin-grid">
        <MediaUploadCard
          title="Portada del proyecto"
          description="JPG · PNG · WEBP. Será la imagen principal en home, catálogo y detalle."
          accept="image/jpeg,image/png,image/webp"
          currentUrl={currentCover}
          pendingFile={coverFile}
          onSelect={(file) => mode === 'edit' && onUploadMedia ? void onUploadMedia('cover', file) : setCoverFile?.(file)}
          onDelete={media?.cover && onDeleteMedia ? () => void onDeleteMedia('cover', media.cover?.id) : undefined}
        />

        <div className="media-upload-card gallery-card">
          <div className="media-card-heading"><ImagePlus size={20} /><div><h3>Galería del proyecto</h3><p>Agrega varias fotografías reales para el detalle público.</p></div></div>
          <label className="file-button"><Upload size={16} /> Agregar fotografías<input type="file" multiple accept="image/jpeg,image/png,image/webp" onChange={(event) => selectFiles(event.target.files)} /></label>
          {galleryFiles.length > 0 && <small>Pendientes: {galleryFiles.map((file) => file.name).join(', ')}</small>}
          <div className="media-preview-list">
            {media?.gallery.map((item) => (
              <div key={item.id} className="media-thumb">
                <img src={item.url} alt={item.originalFilename ?? 'Imagen de galería'} loading="lazy" />
                <button type="button" onClick={() => void onDeleteMedia?.('gallery', item.id)}>Eliminar</button>
              </div>
            ))}
          </div>
          {mode === 'create' && galleryFiles.length === 0 && <p className="empty-state">Las fotos quedarán listas para subir al guardar el proyecto.</p>}
        </div>

        <MediaUploadCard
          title="Plano del proyecto"
          description="JPG · JPEG · PNG · WEBP · PDF. Si es PDF se mostrará como documento."
          accept="image/jpeg,image/png,image/webp,application/pdf"
          currentUrl={media?.plan?.url}
          pendingFile={planFile}
          isPdf={media?.plan?.fileKind === 'PDF' || planFile?.type === 'application/pdf'}
          onSelect={(file) => mode === 'edit' && onUploadMedia ? void onUploadMedia('plan', file) : setPlanFile?.(file)}
          onDelete={media?.plan && onDeleteMedia ? () => void onDeleteMedia('plan', media.plan?.id) : undefined}
        />
      </div>
    </section>
  );
}

function MediaUploadCard({ title, description, accept, currentUrl, pendingFile, isPdf, onSelect, onDelete }: { title: string; description: string; accept: string; currentUrl?: string | null; pendingFile?: File | null; isPdf?: boolean; onSelect: (file: File) => void; onDelete?: () => void }) {
  const pendingPreview = pendingFile && pendingFile.type.startsWith('image/') ? URL.createObjectURL(pendingFile) : null;
  const previewUrl = pendingPreview || currentUrl;

  return (
    <div className="media-upload-card">
      <div className="media-card-heading"><ImagePlus size={20} /><div><h3>{title}</h3><p>{description}</p></div></div>
      {previewUrl && !isPdf && <img className="media-main-preview" src={previewUrl} alt={title} loading="lazy" />}
      {(currentUrl || pendingFile) && isPdf && <a className="plan-document-card" href={currentUrl ?? '#'} target="_blank" rel="noreferrer"><FileText size={22} /><span>Plano del proyecto — PDF</span><strong>Ver plano PDF</strong></a>}
      {pendingFile && <small>Pendiente: {pendingFile.name}</small>}
      <label className="file-button"><Upload size={16} /> Seleccionar archivo<input type="file" accept={accept} onChange={(event) => { const file = event.target.files?.[0]; if (file) onSelect(file); }} /></label>
      {onDelete && <button className="danger-action" type="button" onClick={onDelete}>Eliminar actual</button>}
    </div>
  );
}

function ReviewStep({ form, lots, media, coverFile, galleryFiles, planFile, onSubmit, isSaving, mode }: { form: ProjectFormState; lots: LotDraft[]; media?: ProjectMediaCollection | null; coverFile?: File | null; galleryFiles: File[]; planFile?: File | null; onSubmit: (event: FormEvent<HTMLFormElement>, publish?: boolean) => void; isSaving: boolean; mode: 'create' | 'edit' }) {
  const galleryCount = (media?.gallery.length ?? 0) + galleryFiles.length;
  const hasCover = Boolean(media?.cover || coverFile);
  const hasPlan = Boolean(media?.plan || planFile);

  return (
    <section className="admin-card review-panel">
      <span className="eyebrow">Paso 4</span>
      <h2>Revisión del proyecto</h2>
      <div className="review-grid">
        <div><strong>{form.name || 'Nombre pendiente'}</strong><span>{form.location || 'Ubicación pendiente'}</span><span className={form.published ? 'status-ok' : 'status-off'}>{form.published ? 'Publicado · visible en Terrum' : 'Borrador · no visible para clientes'}</span></div>
        <div><strong>{form.startingPrice ? formatCurrency(Number(form.startingPrice)) : '$0'}</strong><span>precio desde</span></div>
        <div><strong>{form.areaRange || 'Área pendiente'}</strong><span>rango de área</span></div>
        <div><strong>{lots.length}</strong><span>lotes configurados</span></div>
        <div><strong>{hasCover ? 'Lista' : 'Pendiente'}</strong><span>portada</span></div>
        <div><strong>{galleryCount}</strong><span>fotografías</span></div>
        <div><strong>{hasPlan ? 'Cargado' : 'Pendiente'}</strong><span>plano imagen/PDF</span></div>
      </div>
      <div className="lot-review-list">{lots.map((lot) => <span key={lot.id}>{lot.code || 'Sin código'} · {lot.areaSquareMeters || 0} m² · {lot.topography || 'Topografía pendiente'} · {getLotStatusLabel(lot.status)}</span>)}</div>
      <div className="button-row">
        <button type="button" disabled={isSaving} onClick={(event) => onSubmit(event as unknown as FormEvent<HTMLFormElement>, false)}><Save size={17} /> Guardar borrador</button>
        <button type="button" disabled={isSaving} onClick={(event) => onSubmit(event as unknown as FormEvent<HTMLFormElement>, true)}><CheckCircle2 size={17} /> {mode === 'create' ? 'Guardar publicado' : 'Actualizar publicado'}</button>
      </div>
    </section>
  );
}

export function projectToForm(project: ProjectSummary): ProjectFormState {
  return { ...emptyProjectForm, name: project.name, location: project.location, description: project.description, shortDescription: project.shortDescription ?? '', status: project.status, startingPrice: String(project.startingPrice), areaRange: project.areaRange, featured: project.featured, published: project.published ?? true, sortOrder: String(project.sortOrder ?? 0), mainImageUrl: project.mainImageUrl ?? '', metaTitle: project.metaTitle ?? '', metaDescription: project.metaDescription ?? '' };
}

export function projectLotsToDrafts(project: ProjectSummary): LotDraft[] {
  return project.lots.length > 0 ? project.lots.map((lot) => ({ id: String(lot.id), code: lot.code, areaSquareMeters: String(lot.areaSquareMeters), price: String(lot.price), status: lot.status, topography: lot.topography ?? 'Plana', commercialNote: lot.commercialNote ?? '' })) : [newLot()];
}

export function buildPayload(form: ProjectFormState, lots: LotDraft[], published = form.published): CreateProjectPayload {
  return { name: form.name.trim(), location: form.location.trim(), description: form.description.trim(), shortDescription: form.shortDescription.trim() || undefined, status: form.status, startingPrice: Number(form.startingPrice), areaRange: form.areaRange.trim(), featured: form.featured, published, sortOrder: Number(form.sortOrder || 0), mainImageUrl: form.mainImageUrl || undefined, metaTitle: form.metaTitle.trim() || undefined, metaDescription: form.metaDescription.trim() || undefined, lots: lots.map((lot) => ({ code: lot.code.trim(), areaSquareMeters: Number(lot.areaSquareMeters), price: Number(lot.price), status: lot.status, topography: lot.topography || undefined, commercialNote: lot.commercialNote.trim() || undefined })) };
}

function findDuplicatedLotCodes(lots: LotDraft[]) {
  const seen = new Set<string>();
  const duplicated = new Set<string>();
  lots.forEach((lot) => {
    const code = lot.code.trim().toLowerCase();
    if (!code) return;
    if (seen.has(code)) duplicated.add(code);
    seen.add(code);
  });
  return duplicated;
}

async function uploadPendingMedia(projectId: number, token: string, onUnauthorized: () => void, cover: File | null, gallery: File[], plan: File | null) {
  if (cover) await uploadProjectMedia(token, projectId, 'cover', cover, onUnauthorized);
  for (const file of gallery) await uploadProjectMedia(token, projectId, 'gallery', file, onUnauthorized);
  if (plan) await uploadProjectMedia(token, projectId, 'plan', plan, onUnauthorized);
}

export type { FormStep, LotDraft, MediaKind, ProjectFormState };
