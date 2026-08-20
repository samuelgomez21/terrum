import { useEffect, useState, type FormEvent } from 'react';
import { Plus, Search } from 'lucide-react';
import { createProject, getAdminProjects } from '../api/adminProjectsApi';
import { useAuth } from '../../shared/auth/authContext';
import type { CreateProjectPayload, LotStatus, PageResponse, ProjectStatus, ProjectSummary } from '../../shared/types/domain';
import { formatCurrency, getProjectStatusLabel } from '../../shared/utils/formatters';

const projectInitialForm = {
  name: '',
  location: '',
  description: '',
  shortDescription: '',
  status: 'ACTIVE' as ProjectStatus,
  startingPrice: '',
  areaRange: '',
  featured: false,
  published: true,
  sortOrder: '0',
  mainImageUrl: '',
  metaTitle: '',
  metaDescription: '',
  lotCode: '',
  lotArea: '',
  lotPrice: '',
  lotStatus: 'AVAILABLE' as LotStatus,
};

type ProjectFormState = typeof projectInitialForm;

export function AdminProjectsPage() {
  const { token, clearSession } = useAuth();
  const [projectsPage, setProjectsPage] = useState<PageResponse<ProjectSummary> | null>(null);
  const [projectForm, setProjectForm] = useState<ProjectFormState>(projectInitialForm);
  const [projectSearch, setProjectSearch] = useState('');
  const [projectStatus, setProjectStatus] = useState<ProjectStatus | ''>('');
  const [projectPageNumber, setProjectPageNumber] = useState(0);
  const [isLoading, setIsLoading] = useState(false);
  const [message, setMessage] = useState('');
  const [messageType, setMessageType] = useState<'success' | 'error' | 'info'>('info');

  useEffect(() => {
    let isMounted = true;

    getAdminProjects(token, { page: 0, size: 8 }, clearSession)
      .then((data) => {
        if (!isMounted) return;
        setProjectsPage(data);
        setProjectPageNumber(data.page);
      })
      .catch(() => {
        if (!isMounted) return;
        setMessageType('error');
        setMessage('No se pudieron cargar los proyectos administrativos.');
      });

    return () => {
      isMounted = false;
    };
  }, [clearSession, token]);

  async function loadProjects(page = projectPageNumber) {
    try {
      const data = await getAdminProjects(token, { search: projectSearch, status: projectStatus, page, size: 8 }, clearSession);
      setProjectsPage(data);
      setProjectPageNumber(data.page);
    } catch {
      showMessage('error', 'No se pudieron cargar los proyectos administrativos.');
    }
  }

  async function handleCreateProject(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setIsLoading(true);
    showMessage('info', 'Creando proyecto...');

    try {
      await createProject(token, buildProjectPayload(projectForm), clearSession);
      setProjectForm(projectInitialForm);
      await loadProjects(0);
      showMessage('success', 'Proyecto publicado correctamente.');
    } catch {
      showMessage('error', 'No fue posible crear el proyecto. Revisa los campos.');
    } finally {
      setIsLoading(false);
    }
  }

  function showMessage(type: 'success' | 'error' | 'info', text: string) {
    setMessageType(type);
    setMessage(text);
  }

  const projects = projectsPage?.content ?? [];

  return (
    <>
      <section className="admin-header">
        <div><span className="eyebrow">Catálogo</span><h1>Gestión de proyectos y lotes</h1><p>Publica proyectos, controla lotes y alimenta el catálogo público.</p></div>
      </section>
      {message && <p className={`admin-message ${messageType}`}>{message}</p>}
      <section className="admin-grid">
        <div className="admin-card">
          <div className="admin-card-header">
            <div><span className="eyebrow">Proyectos</span><h2>Proyectos publicados</h2></div>
            <button type="button" onClick={() => loadProjects(0)}><Search size={17} /> Buscar</button>
          </div>
          <div className="filter-row">
            <label><span>Buscar</span><input value={projectSearch} onChange={(event) => setProjectSearch(event.target.value)} placeholder="Nombre o ubicación" /></label>
            <label><span>Estado</span><select value={projectStatus} onChange={(event) => setProjectStatus(event.target.value as ProjectStatus | '')}><option value="">Todos</option><option value="ACTIVE">Activos</option><option value="PLANNED">Planeados</option><option value="SOLD_OUT">Vendidos</option></select></label>
          </div>
          <div className="admin-project-list">
            {projects.map((project) => (
              <article className="admin-project-item" key={project.id}>
                <div><strong>{project.name}</strong><span>{project.location} · {project.published ? 'Publicado' : 'No publicado'}</span></div>
                <dl><div><dt>Estado</dt><dd>{getProjectStatusLabel(project.status)}</dd></div><div><dt>Lotes</dt><dd>{project.availableLots} disponibles</dd></div><div><dt>Desde</dt><dd>{formatCurrency(project.startingPrice)}</dd></div></dl>
              </article>
            ))}
            {projects.length === 0 && <p className="empty-state">No hay proyectos que coincidan con los filtros.</p>}
          </div>
          <div className="pagination-row">
            <button type="button" disabled={!projectsPage || projectsPage.page === 0} onClick={() => loadProjects((projectsPage?.page ?? 1) - 1)}>Anterior</button>
            <span>Página {(projectsPage?.page ?? 0) + 1} de {Math.max(projectsPage?.totalPages ?? 1, 1)}</span>
            <button type="button" disabled={!projectsPage || projectsPage.page + 1 >= projectsPage.totalPages} onClick={() => loadProjects((projectsPage?.page ?? 0) + 1)}>Siguiente</button>
          </div>
        </div>

        <form className="admin-card project-form" onSubmit={handleCreateProject}>
          <div className="admin-card-header"><div><span className="eyebrow">Nuevo registro</span><h2>Crear proyecto</h2></div><Plus size={24} /></div>
          <ProjectInputs form={projectForm} setForm={setProjectForm} />
          <button type="submit" disabled={isLoading}>{isLoading ? 'Guardando...' : 'Publicar proyecto'}</button>
        </form>
      </section>
    </>
  );
}

function ProjectInputs({ form, setForm }: { form: ProjectFormState; setForm: React.Dispatch<React.SetStateAction<ProjectFormState>> }) {
  function update<Key extends keyof ProjectFormState>(field: Key, value: ProjectFormState[Key]) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  return (
    <>
      <label>Nombre del proyecto<input value={form.name} onChange={(event) => update('name', event.target.value)} required /></label>
      <label>Ubicación<input value={form.location} onChange={(event) => update('location', event.target.value)} required /></label>
      <label>Descripción<textarea value={form.description} onChange={(event) => update('description', event.target.value)} required /></label>
      <label>Descripción corta<textarea value={form.shortDescription} onChange={(event) => update('shortDescription', event.target.value)} maxLength={280} placeholder="Resumen comercial para cards y SEO" /></label>
      <div className="form-row">
        <label>Estado<select value={form.status} onChange={(event) => update('status', event.target.value as ProjectStatus)}><option value="ACTIVE">Activo</option><option value="PLANNED">Planeado</option><option value="SOLD_OUT">Vendido</option></select></label>
        <label>Precio desde<input value={form.startingPrice} onChange={(event) => update('startingPrice', event.target.value)} type="number" min="1" required /></label>
      </div>
      <label>Rango de área<input value={form.areaRange} onChange={(event) => update('areaRange', event.target.value)} placeholder="1000 m2 - 1800 m2" required /></label>
      <div className="form-row">
        <label>Orden<input value={form.sortOrder} onChange={(event) => update('sortOrder', event.target.value)} type="number" min="0" /></label>
        <label>Imagen principal temporal<input value={form.mainImageUrl} onChange={(event) => update('mainImageUrl', event.target.value)} type="url" placeholder="https://..." /></label>
      </div>
      <div className="form-row checkbox-row">
        <label><input checked={form.featured} onChange={(event) => update('featured', event.target.checked)} type="checkbox" /> Destacado</label>
        <label><input checked={form.published} onChange={(event) => update('published', event.target.checked)} type="checkbox" /> Publicado</label>
      </div>
      <label>Meta título<input value={form.metaTitle} onChange={(event) => update('metaTitle', event.target.value)} maxLength={180} /></label>
      <label>Meta descripción<textarea value={form.metaDescription} onChange={(event) => update('metaDescription', event.target.value)} maxLength={300} /></label>
      <div className="lot-form-block">
        <strong>Lote inicial</strong>
        <div className="form-row">
          <label>Código<input value={form.lotCode} onChange={(event) => update('lotCode', event.target.value)} required /></label>
          <label>Estado<select value={form.lotStatus} onChange={(event) => update('lotStatus', event.target.value as LotStatus)}><option value="AVAILABLE">Disponible</option><option value="RESERVED">Reservado</option><option value="SOLD">Vendido</option></select></label>
        </div>
        <div className="form-row">
          <label>Área m2<input value={form.lotArea} onChange={(event) => update('lotArea', event.target.value)} type="number" min="1" required /></label>
          <label>Precio<input value={form.lotPrice} onChange={(event) => update('lotPrice', event.target.value)} type="number" min="1" required /></label>
        </div>
      </div>
    </>
  );
}

function buildProjectPayload(form: ProjectFormState): CreateProjectPayload {
  return {
    name: form.name,
    location: form.location,
    description: form.description,
    shortDescription: form.shortDescription || undefined,
    status: form.status,
    startingPrice: Number(form.startingPrice),
    areaRange: form.areaRange,
    featured: form.featured,
    published: form.published,
    sortOrder: Number(form.sortOrder || 0),
    mainImageUrl: form.mainImageUrl || undefined,
    metaTitle: form.metaTitle || undefined,
    metaDescription: form.metaDescription || undefined,
    lots: [{ code: form.lotCode, areaSquareMeters: Number(form.lotArea), price: Number(form.lotPrice), status: form.lotStatus }],
  };
}
