import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, MapPin, MessageCircle } from 'lucide-react';
import { getPublicProjectBySlug } from '../api/publicProjectsApi';
import { buildWhatsappUrl } from '../config/contactLinks';
import { InterestForm } from '../components/InterestForm';
import { FeedbackState } from '../../shared/components/FeedbackState';
import { ApiError } from '../../shared/api/httpClient';
import type { PublicProjectDetail } from '../../shared/types/domain';
import { formatCurrency, getProjectStatusLabel } from '../../shared/utils/formatters';
import { setPageMetadata } from '../../shared/utils/seo';

export function ProjectDetailPage() {
  const { slug } = useParams<{ slug: string }>();
  const [project, setProject] = useState<PublicProjectDetail | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<'not-found' | 'general' | null>(null);

  useEffect(() => {
    if (!slug) return;
    let isMounted = true;

    getPublicProjectBySlug(slug)
      .then((data) => {
        if (!isMounted) return;
        setProject(data);
        setError(null);
        setPageMetadata(
          data.metaTitle || `${data.name} | Terrum Inversiones`,
          data.metaDescription || data.shortDescription,
        );
      })
      .catch((requestError: Error) => {
        if (!isMounted) return;
        setError(requestError instanceof ApiError && requestError.status === 404 ? 'not-found' : 'general');
      })
      .finally(() => {
        if (isMounted) setIsLoading(false);
      });

    return () => {
      isMounted = false;
    };
  }, [slug]);

  if (isLoading) {
    return <FeedbackState title="Cargando proyecto" description="Consultando la información pública del proyecto." />;
  }

  if (error === 'not-found') {
    return <FeedbackState tone="error" title="Proyecto no encontrado" description="El enlace no existe o el proyecto ya no está publicado." />;
  }

  if (error || !project) {
    return <FeedbackState tone="error" title="No se pudo cargar el proyecto" description="Intenta de nuevo o vuelve al catálogo público." />;
  }

  const whatsappMessage = `Hola Terrum, quiero recibir información sobre ${project.name}.`;

  return (
    <article className="project-detail-page">
      <Link className="text-link back-link" to="/proyectos"><ArrowLeft size={17} aria-hidden="true" /> Volver a proyectos</Link>

      <section className="project-detail-hero">
        {project.mainImageUrl ? (
          <img className="project-detail-image" src={project.mainImageUrl} alt={`Imagen principal de ${project.name}`} />
        ) : (
          <div className="project-detail-fallback" role="img" aria-label={`Imagen pendiente del proyecto ${project.name}`}>
            <span>{project.location}</span>
            <strong>{project.name}</strong>
          </div>
        )}
        <div className="project-detail-copy">
          <span className="eyebrow">{project.featured ? 'Proyecto destacado' : 'Proyecto Terrum'}</span>
          <h1>{project.name}</h1>
          <p className="project-detail-location"><MapPin size={18} aria-hidden="true" /> {project.location}</p>
          <p>{project.shortDescription || 'Proyecto inmobiliario Terrum con información comercial disponible.'}</p>
          <div className="hero-actions">
            <a className="primary-action" href={buildWhatsappUrl(whatsappMessage)} target="_blank" rel="noreferrer">
              <MessageCircle size={18} aria-hidden="true" /> Preguntar por WhatsApp
            </a>
            <Link className="secondary-action" to="/proyectos">Ver catálogo</Link>
            <Link className="secondary-action" to={`/proyectos/${project.slug}/lotes`}>Ver lotes</Link>
          </div>
        </div>
      </section>

      <section className="project-detail-info">
        <dl className="project-facts detail-facts">
          <div><dt>Estado</dt><dd>{getProjectStatusLabel(project.status)}</dd></div>
          <div><dt>Precio desde</dt><dd>{formatCurrency(project.startingPrice)}</dd></div>
          <div><dt>Área</dt><dd>{project.areaRange}</dd></div>
          <div><dt>Lotes disponibles</dt><dd>{project.availableLots}</dd></div>
        </dl>
        <div className="content-card project-description-card">
          <span className="eyebrow">Descripción</span>
          <h2>Información comercial del proyecto</h2>
          <p>{project.description}</p>
        </div>
      </section>
      <section className="content-card project-interest-card">
        <InterestForm projectId={project.id} projectName={project.name} defaultMessage={`Quiero información sobre ${project.name}.`} />
      </section>
    </article>
  );
}
