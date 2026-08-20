import { useEffect, useState } from 'react';
import { getPublicProjects } from '../api/publicProjectsApi';
import { PublicProjectCard } from '../components/PublicProjectCard';
import { FeedbackState } from '../../shared/components/FeedbackState';
import type { ProjectSummary } from '../../shared/types/domain';

export function ProjectCatalogPage() {
  const [projects, setProjects] = useState<ProjectSummary[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let isMounted = true;

    getPublicProjects()
      .then((data) => {
        if (!isMounted) return;
        setProjects(data);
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
  }, []);

  return (
    <section className="catalog-page">
      <div className="page-heading">
        <span className="eyebrow">Catálogo Terrum</span>
        <h1>Explora proyectos campestres disponibles</h1>
        <p>
          Compara ubicación, precio desde, área y disponibilidad inicial. Si un proyecto te llama la atención, puedes escribir por WhatsApp para recibir orientación comercial.
        </p>
      </div>

      {isLoading && <FeedbackState title="Cargando proyectos" description="Consultando catálogo público." />}
      {!isLoading && error && <FeedbackState tone="error" title="No se pudo cargar el catálogo" description={error} />}
      {!isLoading && !error && projects.length === 0 && (
        <FeedbackState title="No hay proyectos publicados" description="Apenas existan proyectos activos, se mostrarán aquí." />
      )}
      {!isLoading && !error && projects.length > 0 && (
        <div className="catalog-results" aria-live="polite">
          <p className="result-count">{projects.length} proyecto{projects.length === 1 ? '' : 's'} encontrado{projects.length === 1 ? '' : 's'}.</p>
          <div className="public-project-grid catalog-grid">
            {projects.map((project) => <PublicProjectCard key={project.id} project={project} />)}
          </div>
        </div>
      )}
    </section>
  );
}
