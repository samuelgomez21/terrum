import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, CalendarCheck, FileText, MapPin } from 'lucide-react';
import { getPublicProjectBySlug, getPublicProjectMedia } from '../api/publicProjectsApi';
import { buildWhatsappUrl, publicContactLinks } from '../config/contactLinks';
import { InterestForm } from '../components/InterestForm';
import { FeedbackState } from '../../shared/components/FeedbackState';
import { ApiError } from '../../shared/api/httpClient';
import type { ProjectMediaCollection, PublicProjectDetail } from '../../shared/types/domain';
import { formatCurrency, getProjectStatusLabel } from '../../shared/utils/formatters';
import { setPageMetadata } from '../../shared/utils/seo';
import { InstagramBrandIcon, WhatsAppBrandIcon } from '../../shared/components/SocialIcons';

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
        <div className="project-detail-copy">
          <span className="eyebrow">{project.featured ? 'Proyecto destacado' : 'Proyecto Terrum'}</span>
          <h1>{project.name}</h1>
          <p className="project-detail-location"><MapPin size={18} aria-hidden="true" /> {project.location}</p>
          <p>{project.shortDescription || 'Proyecto inmobiliario Terrum con información comercial disponible.'}</p>
          <div className="hero-actions">
            <a className="primary-action" href={buildWhatsappUrl(whatsappMessage)} target="_blank" rel="noreferrer">
              <WhatsAppBrandIcon size={18} /> Hablar por WhatsApp
            </a>
            <a className="secondary-action" href="#agendar-visita"><CalendarCheck size={18} aria-hidden="true" /> Quiero agendar una visita</a>
            <Link className="secondary-action" to={`/proyectos/${project.slug}/lotes`}>Ver lotes</Link>
            <a className="secondary-action subtle-social" href={publicContactLinks.instagramUrl} target="_blank" rel="noreferrer"><InstagramBrandIcon size={18} /> Instagram</a>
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
      {(gallery.length > 0 || plan) && <section className="content-card project-media-section"><span className="eyebrow">Multimedia real</span><h2>Galería y plano del proyecto</h2>{gallery.length > 0 && <div className="public-gallery-grid editorial-gallery">{gallery.map((image) => <a key={image.id} href={image.url} target="_blank" rel="noreferrer"><img src={image.url} alt={image.originalFilename ?? `Fotografía de ${project.name}`} loading="lazy" /></a>)}</div>}{plan && <div className="plan-viewer">{plan.fileKind === 'PDF' ? <a className="plan-document-public" href={plan.url} target="_blank" rel="noreferrer"><FileText size={24} /><span>Plano del proyecto</span><strong>Documento PDF · Ver plano</strong></a> : <a className="plan-image-link" href={plan.url} target="_blank" rel="noreferrer"><img src={plan.url} alt={`Plano de ${project.name}`} loading="lazy" /><span>Abrir plano en grande</span></a>}</div>}</section>}
      <section id="agendar-visita" className="content-card project-interest-card">
        <InterestForm projectId={project.id} projectName={project.name} defaultMessage={`Quiero información sobre ${project.name}.`} />
        <InterestForm projectId={project.id} projectName={project.name} defaultMessage={`Quiero agendar una visita para conocer ${project.name}.`} compact title="Quiero agendar una visita" submitLabel="Solicitar visita" />
      </section>
      <nav className="mobile-sticky-cta" aria-label="Acciones rápidas del proyecto">
        <Link to={`/proyectos/${project.slug}/lotes`}>Ver lotes</Link>
        <a href={buildWhatsappUrl(whatsappMessage)} target="_blank" rel="noreferrer"><WhatsAppBrandIcon size={17} /> WhatsApp</a>
      </nav>
    </article>
  );
}
