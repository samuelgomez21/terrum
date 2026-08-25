import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Trash2, Plus, Search } from 'lucide-react';
import { ApiError } from '../../shared/api/httpClient';
import { deleteProject, getAdminProjects } from '../api/adminProjectsApi';
import { useAuth } from '../../shared/auth/authContext';
import type { PageResponse, ProjectStatus, ProjectSummary } from '../../shared/types/domain';
import { formatCurrency, getProjectStatusLabel } from '../../shared/utils/formatters';

export function AdminProjectsPage() {
  const { token, role, clearSession } = useAuth();
  const [projectsPage, setProjectsPage] = useState<PageResponse<ProjectSummary> | null>(null);
  const [projectSearch, setProjectSearch] = useState('');
  const [projectStatus, setProjectStatus] = useState<ProjectStatus | ''>('');
  const [message, setMessage] = useState('');
  const [projectToDelete, setProjectToDelete] = useState<ProjectSummary | null>(null);
  const [isDeleting, setIsDeleting] = useState(false);

  useEffect(() => {
    loadProjects(0);
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  async function loadProjects(page = projectsPage?.page ?? 0) {
    try {
      setProjectsPage(await getAdminProjects(token, { search: projectSearch, status: projectStatus, page, size: 8 }, clearSession));
      setMessage('');
    } catch {
      setMessage('No se pudieron cargar los proyectos administrativos.');
    }
  }

  const projects = projectsPage?.content ?? [];
  const canDeleteProjects = role === 'SUPER_ADMIN';

  async function confirmDeleteProject() {
    if (!projectToDelete) return;

    try {
      setIsDeleting(true);
      await deleteProject(token, projectToDelete.id, clearSession);
      setProjectToDelete(null);
      setMessage(`Proyecto "${projectToDelete.name}" eliminado correctamente.`);
      await loadProjects(projectsPage?.page ?? 0);
    } catch (error) {
      if (error instanceof ApiError && error.status === 409) {
        setMessage('Este proyecto no puede eliminarse porque tiene contactos asociados.');
      } else if (error instanceof ApiError && error.status === 403) {
        setMessage('No tienes permisos para eliminar proyectos.');
      } else {
        setMessage('No se pudo eliminar el proyecto. Intenta nuevamente.');
      }
    } finally {
      setIsDeleting(false);
    }
  }

  return (
    <>
      <section className="admin-header">
        <div><span className="eyebrow">Catálogo</span><h1>Gestión de proyectos</h1><p>Crea, edita y consulta proyectos comerciales Terrum.</p></div>
        <Link className="primary-action" to="/admin/proyectos/nuevo"><Plus size={16} /> Nuevo proyecto</Link>
      </section>
      {message && <p className="admin-message error">{message}</p>}
      <section className="admin-card">
        <div className="admin-card-header">
          <div><span className="eyebrow">Proyectos</span><h2>Listado administrativo</h2></div>
          <button type="button" onClick={() => loadProjects(0)}><Search size={17} /> Buscar</button>
        </div>
        <div className="filter-row">
          <label><span>Buscar</span><input value={projectSearch} onChange={(event) => setProjectSearch(event.target.value)} placeholder="Nombre o ubicación" /></label>
          <label><span>Estado</span><select value={projectStatus} onChange={(event) => setProjectStatus(event.target.value as ProjectStatus | '')}><option value="">Todos</option><option value="ACTIVE">Activos</option><option value="PLANNED">Planeados</option><option value="SOLD_OUT">Vendidos</option></select></label>
        </div>
        <div className="admin-project-list">
          {projects.map((project) => (
            <article className="admin-project-item" key={project.id}>
              <div><strong>{project.name}</strong><span>{project.location}</span><span className={project.published ? 'status-ok' : 'status-off'}>{project.published ? 'Publicado' : 'Borrador'}</span>{project.featured && <span className="featured-pill">Destacado</span>}</div>
              <dl><div><dt>Estado</dt><dd>{getProjectStatusLabel(project.status)}</dd></div><div><dt>Lotes</dt><dd>{project.availableLots} disponibles</dd></div><div><dt>Desde</dt><dd>{formatCurrency(project.startingPrice)}</dd></div></dl>
              <div className="button-row">
                <Link to={`/admin/proyectos/${project.id}`}>Editar</Link>
                <Link to={`/admin/proyectos/${project.id}/lotes`}>Lotes</Link>
                {project.published && <Link to={`/proyectos/${project.slug}`}>Ver público</Link>}
                {canDeleteProjects && <button className="danger-action" type="button" onClick={() => setProjectToDelete(project)}><Trash2 size={15} /> Eliminar proyecto</button>}
              </div>
            </article>
          ))}
          {projects.length === 0 && <p className="empty-state">No hay proyectos que coincidan con los filtros.</p>}
        </div>
        <div className="pagination-row">
          <button type="button" disabled={!projectsPage || projectsPage.page === 0} onClick={() => loadProjects((projectsPage?.page ?? 1) - 1)}>Anterior</button>
          <span>Página {(projectsPage?.page ?? 0) + 1} de {Math.max(projectsPage?.totalPages ?? 1, 1)}</span>
          <button type="button" disabled={!projectsPage || projectsPage.page + 1 >= projectsPage.totalPages} onClick={() => loadProjects((projectsPage?.page ?? 0) + 1)}>Siguiente</button>
        </div>
      </section>
      {projectToDelete && (
        <div className="admin-modal-backdrop" role="presentation">
          <section className="admin-modal" role="dialog" aria-modal="true" aria-labelledby="delete-project-title">
            <span className="eyebrow">Acción definitiva</span>
            <h2 id="delete-project-title">Eliminar proyecto</h2>
            <p>Vas a eliminar definitivamente el proyecto <strong>{projectToDelete.name}</strong>.</p>
            <p>También se eliminarán sus lotes y archivos asociados si no tiene contactos comerciales. Esta acción no se puede deshacer.</p>
            <div className="button-row modal-actions">
              <button type="button" className="secondary-action" onClick={() => setProjectToDelete(null)} disabled={isDeleting}>Cancelar</button>
              <button type="button" className="danger-action" onClick={confirmDeleteProject} disabled={isDeleting}>{isDeleting ? 'Eliminando...' : 'Sí, eliminar definitivamente'}</button>
            </div>
          </section>
        </div>
      )}
    </>
  );
}
