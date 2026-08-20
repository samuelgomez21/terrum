import { Link } from 'react-router-dom';
import { ArrowRight, MapPin } from 'lucide-react';
import type { PublicProjectCard as PublicProjectCardData } from '../../shared/types/domain';
import { formatCurrency, getProjectStatusLabel } from '../../shared/utils/formatters';
import { buildWhatsappUrl } from '../config/contactLinks';
import { WhatsAppBrandIcon } from '../../shared/components/SocialIcons';

type PublicProjectCardProps = {
  project: PublicProjectCardData;
};

export function PublicProjectCard({ project }: PublicProjectCardProps) {
  const whatsappMessage = `Hola Terrum, quiero recibir información sobre ${project.name}.`;
  const coverUrl = project.media?.cover?.url || project.mainImageUrl;

  return (
    <article className="public-project-card">
      {coverUrl ? (
        <img className="project-main-image" src={coverUrl} alt={`Imagen principal de ${project.name}`} loading="lazy" />
      ) : (
        <div className="project-visual-placeholder" role="img" aria-label={`Imagen pendiente del proyecto ${project.name}`}>
          <em>Terrum</em>
          <span>{project.location}</span>
          <strong>{project.name}</strong>
        </div>
      )}
      <div className="project-card-body">
        <div className="project-card-meta">
          <span>{getProjectStatusLabel(project.status)}</span>
          <strong>{project.availableLots} lote{project.availableLots === 1 ? '' : 's'} disponibles</strong>
        </div>
        <h3>{project.name}</h3>
        <p>{project.shortDescription || 'Proyecto Terrum con información comercial disponible para revisar.'}</p>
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
        <div className="project-card-actions">
          <Link className="text-link" to={`/proyectos/${project.slug}`}>Ver detalle <ArrowRight size={16} aria-hidden="true" /></Link>
          <a className="text-link whatsapp-text-link" href={buildWhatsappUrl(whatsappMessage)} target="_blank" rel="noreferrer">
            <WhatsAppBrandIcon size={16} /> WhatsApp
          </a>
        </div>
      </div>
    </article>
  );
}
