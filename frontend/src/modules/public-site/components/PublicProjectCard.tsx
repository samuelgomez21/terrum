import { Link } from 'react-router-dom';
import type { ProjectSummary } from '../../shared/types/domain';
import { formatCurrency, getProjectStatusLabel } from '../../shared/utils/formatters';
import { buildWhatsappUrl } from '../config/contactLinks';

type PublicProjectCardProps = {
  project: ProjectSummary;
};

export function PublicProjectCard({ project }: PublicProjectCardProps) {
  const whatsappMessage = `Hola Terrum, quiero recibir información sobre ${project.name}.`;

  return (
    <article className="public-project-card">
      <div className="project-visual-placeholder" role="img" aria-label={`Imagen pendiente del proyecto ${project.name}`}>
        <span>{project.location}</span>
        <strong>{project.name}</strong>
      </div>
      <div className="project-card-body">
        <div className="project-card-meta">
          <span>{getProjectStatusLabel(project.status)}</span>
          {typeof project.availableLots === 'number' && <strong>{project.availableLots} disponibles</strong>}
        </div>
        <h3>{project.name}</h3>
        <p>{project.description}</p>
        <dl className="project-facts compact">
          <div>
            <dt>Ubicación</dt>
            <dd>{project.location}</dd>
          </div>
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
          <Link className="text-link" to="/proyectos">Ver catálogo</Link>
          <a className="text-link whatsapp-text-link" href={buildWhatsappUrl(whatsappMessage)} target="_blank" rel="noreferrer">
            WhatsApp
          </a>
        </div>
      </div>
    </article>
  );
}
