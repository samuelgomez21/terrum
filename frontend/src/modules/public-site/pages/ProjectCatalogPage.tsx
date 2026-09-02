import { useEffect, useState, type FormEvent } from 'react';
import { Search } from 'lucide-react';
import { useSearchParams } from 'react-router-dom';
import { getPublicProjects } from '../api/publicProjectsApi';
import { PublicProjectCard } from '../components/PublicProjectCard';
import { SocialContactAction } from '../components/SocialContactAction';
import { FeedbackState } from '../../shared/components/FeedbackState';
import { setPageMetadata } from '../../shared/utils/seo';
import type { PageResponse, ProjectStatus, PublicProjectCard as PublicProjectCardData } from '../../shared/types/domain';

const pageSize = 12;

export function ProjectCatalogPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const [projectsPage, setProjectsPage] = useState<PageResponse<PublicProjectCardData> | null>(null);
  const [searchInput, setSearchInput] = useState(searchParams.get('search') ?? '');
  const [locationInput, setLocationInput] = useState(searchParams.get('location') ?? '');
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const page = Number(searchParams.get('page') ?? 0);
  const search = searchParams.get('search') ?? '';
  const location = searchParams.get('location') ?? '';
  const status = (searchParams.get('status') ?? '') as ProjectStatus | '';
  const featured = searchParams.get('featured') === 'true' ? true : '';

  useEffect(() => {
    setPageMetadata('Proyectos | Terrum', 'Catálogo público de proyectos inmobiliarios de Terrum con filtros, precios desde, áreas y disponibilidad.');
  }, []);

  useEffect(() => {
    let isMounted = true;

    getPublicProjects({ search, location, status, featured, page, size: pageSize })
      .then((data) => {
        if (!isMounted) return;
        setProjectsPage(data);
        setError(null);
      })
      .catch(() => {
        if (!isMounted) return;
        setError('Revisa que el backend esté levantado para consultar proyectos reales.');
      })
      .finally(() => {
        if (isMounted) setIsLoading(false);
      });

    return () => {
      isMounted = false;
    };
  }, [featured, location, page, search, status]);

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    updateParams({ search: searchInput.trim(), location: locationInput.trim(), page: '0' });
  }

  function updateParams(values: Record<string, string>) {
    const params = new URLSearchParams(searchParams);
    Object.entries(values).forEach(([key, value]) => {
      if (value) params.set(key, value);
      else params.delete(key);
    });
    if (params.toString() !== searchParams.toString()) {
      setIsLoading(true);
    }
    setSearchParams(params);
  }

  function clearFilters() {
    setSearchInput('');
    setLocationInput('');
    if (searchParams.toString()) {
      setIsLoading(true);
    }
    setSearchParams(new URLSearchParams());
  }

  const projects = projectsPage?.content ?? [];
  const activeFiltersCount = [search, location, status, featured === true ? 'featured' : ''].filter(Boolean).length;

  return (
    <section className="catalog-page editorial-catalog-page">
      <div className="page-heading catalog-editorial-hero">
        <span className="eyebrow">Catálogo Terrum</span>
        <h1>Oportunidades campestres organizadas como inversión, no como listado.</h1>
        <p>
          Filtra proyectos, compara precio desde, área y disponibilidad. Cuando uno te haga sentido, escríbenos por WhatsApp y te orientamos sin presión.
        </p>
        <div className="catalog-heading-actions">
          <SocialContactAction kind="whatsapp" message="Hola Terrum, quiero ayuda para elegir un proyecto campestre." className="primary-action">Asesoría por WhatsApp</SocialContactAction>
          <span>Catálogo público con información comercial actualizada.</span>
        </div>
      </div>

      <form className="catalog-filters editorial-filter-bar" onSubmit={handleSubmit}>
        <div className="catalog-filters-title">
          <span><Search size={18} aria-hidden="true" /></span>
          <div>
            <strong>Herramientas de exploración</strong>
            <small>{activeFiltersCount > 0 ? `${activeFiltersCount} filtro${activeFiltersCount === 1 ? '' : 's'} activo${activeFiltersCount === 1 ? '' : 's'}` : 'Busca, ordena visualmente y compara sin ruido.'}</small>
          </div>
        </div>
        <label>
          <span>Buscar</span>
          <input value={searchInput} onChange={(event) => setSearchInput(event.target.value)} placeholder="Nombre o descripción" />
        </label>
        <label>
          <span>Ubicación</span>
          <input value={locationInput} onChange={(event) => setLocationInput(event.target.value)} placeholder="Ej: Quindio" />
        </label>
        <label>
          <span>Estado</span>
          <select value={status} onChange={(event) => updateParams({ status: event.target.value, page: '0' })}>
            <option value="">Todos</option>
            <option value="ACTIVE">Activos</option>
            <option value="PLANNED">Planeados</option>
            <option value="SOLD_OUT">Vendidos</option>
          </select>
        </label>
        <label>
          <span>Destacados</span>
          <select value={featured === true ? 'true' : ''} onChange={(event) => updateParams({ featured: event.target.value, page: '0' })}>
            <option value="">Todos</option>
            <option value="true">Solo destacados</option>
          </select>
        </label>
        <div className="catalog-filter-actions">
          <button className="primary-action" type="submit">Aplicar filtros</button>
          <button className="secondary-action" type="button" onClick={clearFilters}>Limpiar</button>
        </div>
      </form>

      {isLoading && <FeedbackState title="Cargando proyectos" description="Consultando catálogo público." />}
      {!isLoading && error && <FeedbackState tone="error" title="No se pudo cargar el catálogo" description={error} />}
      {!isLoading && !error && projects.length === 0 && (
        <div className="catalog-empty-editorial">
          <span className="eyebrow">Inventario real Terrum</span>
          <h2>No hay proyectos publicados todavía.</h2>
          <p>La vitrina queda lista para recibir fotografías, ubicación, precio desde, área y disponibilidad real cuando el equipo publique el catálogo.</p>
        </div>
      )}
      {!isLoading && !error && projects.length > 0 && (
        <div className="catalog-results" aria-live="polite">
          <p className="result-count">{projectsPage?.totalElements ?? 0} proyecto{projectsPage?.totalElements === 1 ? '' : 's'} encontrado{projectsPage?.totalElements === 1 ? '' : 's'}.</p>
          <div className="public-project-grid catalog-grid editorial-catalog-grid">
            {projects.map((project) => <PublicProjectCard key={project.id} project={project} />)}
          </div>
          <div className="catalog-pagination">
            <button type="button" disabled={!projectsPage || projectsPage.page === 0} onClick={() => updateParams({ page: String((projectsPage?.page ?? 1) - 1) })}>Anterior</button>
            <span>Página {(projectsPage?.page ?? 0) + 1} de {Math.max(projectsPage?.totalPages ?? 1, 1)}</span>
            <button type="button" disabled={!projectsPage || projectsPage.page + 1 >= projectsPage.totalPages} onClick={() => updateParams({ page: String((projectsPage?.page ?? 0) + 1) })}>Siguiente</button>
          </div>
        </div>
      )}
    </section>
  );
}
