import { Link } from 'react-router-dom';
import { ArrowRight, MapPin } from 'lucide-react';
import type { PublicProjectCard as PublicProjectCardData } from '../../shared/types/domain';
import { formatCurrency, getProjectStatusLabel } from '../../shared/utils/formatters';
import { FavoriteButton } from './PublicActions';
import { SocialContactAction } from './SocialContactAction';

type PublicProjectCardProps = {
  project: PublicProjectCardData;
};

export function PublicProjectCard({ project }: PublicProjectCardProps) {
  const whatsappMessage = `Hola, estoy interesado en el proyecto ${project.name}.`;
  const coverUrl = project.media?.cover?.url || project.mainImageUrl;

  return (
    <article className="public-project-card editorial-project-card">
      <div className="project-card-visual-wrap">
        {coverUrl ? (
          <img className="project-main-image" src={coverUrl} alt={`Imagen principal de ${project.name}`} loading="lazy" />
        ) : (
          <div className="project-visual-placeholder" role="img" aria-label={`Imagen pendiente del proyecto ${project.name}`}>
            <em>Terrum</em>
            <span>{project.location}</span>
            <strong>{project.name}</strong>
          </div>
        )}
      </div>
      <div className="project-card-body">
        <span className="project-card-meta-line">{getProjectStatusLabel(project.status)} · {project.availableLots} lote{project.availableLots === 1 ? '' : 's'} disponibles</span>
        <h3>{project.name}</h3>
        <span className="project-location-line"><MapPin size={15} aria-hidden="true" /> {project.location}</span>
        <dl className="project-facts compact">
          <div>
            <dt>Área</dt>
            <dd>{project.areaRange}</dd>
          </div>
          <div>
            <dt>Desde</dt>
            <dd>{formatCurrency(project.startingPrice)}</dd>
          </div>
        </dl>
        {project.shortDescription && <p>{project.shortDescription}</p>}
        <div className="project-card-actions">
          <Link className="primary-action card-primary-action" to={`/proyectos/${project.slug}`}>Ver proyecto <ArrowRight size={16} aria-hidden="true" /></Link>
          <FavoriteButton item={{ kind: 'project', slug: project.slug }} compact />
          <SocialContactAction kind="whatsapp" message={whatsappMessage} className="text-link whatsapp-text-link">WhatsApp</SocialContactAction>
        </div>
      </div>
    </article>
  );
}
