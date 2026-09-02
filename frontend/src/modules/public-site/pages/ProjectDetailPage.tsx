import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, ArrowRight, CalendarCheck, FileText, MapPin } from 'lucide-react';
import { getPublicProjectBySlug, getPublicProjectMedia } from '../api/publicProjectsApi';
import { FavoriteButton, ShareButton } from '../components/PublicActions';
import { SocialContactAction } from '../components/SocialContactAction';
import { rememberProject } from '../utils/publicPreferences';
import { InterestForm } from '../components/InterestForm';
import { FeedbackState } from '../../shared/components/FeedbackState';
import { ApiError } from '../../shared/api/httpClient';
import type { ProjectMediaCollection, PublicProjectDetail } from '../../shared/types/domain';
import { formatCurrency, getProjectStatusLabel } from '../../shared/utils/formatters';
import { setPageMetadata } from '../../shared/utils/seo';

export function ProjectDetailPage() {
  const { slug } = useParams<{ slug: string }>();
  const [project, setProject] = useState<PublicProjectDetail | null>(null);
  const [media, setMedia] = useState<ProjectMediaCollection | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<'not-found' | 'general' | null>(null);

  useEffect(() => {
    if (!slug) return;
    let isMounted = true;

    Promise.all([getPublicProjectBySlug(slug), getPublicProjectMedia(slug).catch(() => null)])
      .then(([data, mediaData]) => {
        if (!isMounted) return;
        setProject(data);
        setMedia(mediaData ?? data.media ?? null);
        setError(null);
        setPageMetadata(
          data.metaTitle || `${data.name} | Terrum`,
          data.metaDescription || data.shortDescription,
        );
        rememberProject(data);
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

  const whatsappMessage = `Hola, estoy interesado en el proyecto ${project.name}.`;
  const projectMedia = media ?? project.media;
  const coverUrl = projectMedia?.cover?.url || project.mainImageUrl;
  const gallery = projectMedia?.gallery ?? [];
  const plan = projectMedia?.plan;
  const showcaseImages = [
    ...(coverUrl ? [{ id: 'cover', url: coverUrl, alt: `Portada de ${project.name}` }] : []),
    ...gallery.slice(0, 4).map((image) => ({ id: String(image.id), url: image.url, alt: image.originalFilename ?? `Fotografía de ${project.name}` })),
  ];

  return (
    <article className="project-detail-page">
      <Link className="text-link back-link" to="/proyectos"><ArrowLeft size={17} aria-hidden="true" /> Volver a proyectos</Link>

      <section className="project-detail-hero detail-editorial-hero">
        <section className="project-media-showcase" aria-label={`Galería principal de ${project.name}`}>
          {showcaseImages.length > 0 ? (
            showcaseImages.map((image, index) => (
              <a key={image.id} className={index === 0 ? 'showcase-main' : 'showcase-thumb'} href={image.url} target="_blank" rel="noreferrer">
                <img src={image.url} alt={image.alt} loading={index === 0 ? 'eager' : 'lazy'} />
              </a>
            ))
          ) : (
            <div className="project-detail-fallback" role="img" aria-label={`Imagen pendiente del proyecto ${project.name}`}>
              <span>{project.location}</span>
              <strong>{project.name}</strong>
            </div>
          )}
          {gallery.length > 0 && <span className="gallery-counter">{gallery.length + (coverUrl ? 1 : 0)} foto{gallery.length + (coverUrl ? 1 : 0) === 1 ? '' : 's'}</span>}
        </section>
        <aside className="project-detail-copy commercial-summary-panel" aria-label="Resumen comercial del proyecto">
          <span className="eyebrow">{project.featured ? 'Proyecto destacado' : 'Proyecto Terrum'}</span>
          <h1>{project.name}</h1>
          <p className="project-detail-location"><MapPin size={18} aria-hidden="true" /> {project.location}</p>
          {project.shortDescription && <p className="project-detail-summary">{project.shortDescription}</p>}
          <dl className="commercial-facts">
            <div><dt>Desde</dt><dd>{formatCurrency(project.startingPrice)}</dd></div>
            <div><dt>Áreas</dt><dd>{project.areaRange}</dd></div>
            <div><dt>Estado</dt><dd>{getProjectStatusLabel(project.status)}</dd></div>
            <div><dt>Disponibilidad</dt><dd>{project.availableLots} lote{project.availableLots === 1 ? '' : 's'}</dd></div>
          </dl>
          <div className="detail-action-rail">
            <span>Galería primero. Datos compactos. Contacto cuando tenga sentido.</span>
          </div>
          <div className="hero-actions project-detail-actions">
            <a className="primary-action" href="#agendar-visita"><CalendarCheck size={18} aria-hidden="true" /> Solicitar visita</a>
            <SocialContactAction kind="whatsapp" message={whatsappMessage} className="primary-action">WhatsApp</SocialContactAction>
            <Link className="secondary-action" to={`/proyectos/${project.slug}/lotes`}>Ver lotes</Link>
            <FavoriteButton item={{ kind: 'project', slug: project.slug }} />
            <ShareButton title={`${project.name} | Terrum`} text={project.shortDescription ?? `Proyecto Terrum en ${project.location}`} />
            <SocialContactAction kind="instagram" className="secondary-action subtle-social">Instagram</SocialContactAction>
          </div>
        </aside>
      </section>

      <section className="project-detail-info">
        <div className="content-card project-description-card">
          <span className="eyebrow">Descripción</span>
          <h2>Información comercial del proyecto</h2>
          <p>{project.description}</p>
        </div>
      </section>
      <section className="project-lots-preview-band">
        <div>
          <span className="eyebrow">Lotes</span>
          <h2>Compara códigos, áreas y precios disponibles.</h2>
        </div>
        <Link className="primary-action" to={`/proyectos/${project.slug}/lotes`}>Ver lotes del proyecto <ArrowRight size={16} aria-hidden="true" /></Link>
      </section>
      {(gallery.length > 0 || plan) && <section className="content-card project-media-section"><span className="eyebrow">Multimedia real</span><h2>Galería y plano del proyecto</h2>{gallery.length > 0 && <div className="public-gallery-grid editorial-gallery">{gallery.map((image) => <a key={image.id} href={image.url} target="_blank" rel="noreferrer"><img src={image.url} alt={image.originalFilename ?? `Fotografía de ${project.name}`} loading="lazy" /></a>)}</div>}{plan && <div className="plan-viewer">{plan.fileKind === 'PDF' ? <a className="plan-document-public" href={plan.url} target="_blank" rel="noreferrer"><FileText size={24} /><span>Plano del proyecto</span><strong>Documento PDF · Ver plano</strong></a> : <a className="plan-image-link" href={plan.url} target="_blank" rel="noreferrer"><img src={plan.url} alt={`Plano de ${project.name}`} loading="lazy" /><span>Abrir plano en grande</span></a>}</div>}</section>}
      <section id="agendar-visita" className="content-card project-interest-card">
        <InterestForm projectId={project.id} projectName={project.name} defaultMessage={`Quiero información sobre ${project.name}.`} />
        <InterestForm projectId={project.id} projectName={project.name} defaultMessage={`Quiero agendar una visita para conocer ${project.name}.`} compact title="Quiero agendar una visita" submitLabel="Solicitar visita" />
      </section>
      <nav className="mobile-sticky-cta" aria-label="Acciones rápidas del proyecto">
        <a href="#agendar-visita">Solicitar visita</a>
        <SocialContactAction kind="whatsapp" message={whatsappMessage} className="mobile-sticky-link">WhatsApp</SocialContactAction>
      </nav>
    </article>
  );
}
