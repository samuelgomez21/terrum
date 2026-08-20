import { useEffect, useState } from 'react';
import { ArrowRight, Camera, MessageCircle, ShieldCheck, Sprout, MapPinned } from 'lucide-react';
import { Link } from 'react-router-dom';
import { getPublicProjects } from '../api/publicProjectsApi';
import { FeaturedProjectsCarousel } from '../components/FeaturedProjectsCarousel';
import { PublicProjectCard } from '../components/PublicProjectCard';
import { buildWhatsappUrl, publicContactLinks } from '../config/contactLinks';
import { FeedbackState } from '../../shared/components/FeedbackState';
import type { ProjectSummary } from '../../shared/types/domain';

const reasons = [
  { icon: MapPinned, title: 'Ubicación con sentido', text: 'Proyectos campestres pensados para quienes valoran paisaje, acceso y proyección.' },
  { icon: ShieldCheck, title: 'Información clara', text: 'Datos visibles de precio desde, área, ubicación y disponibilidad para comparar con calma.' },
  { icon: Sprout, title: 'Acompañamiento cercano', text: 'Un proceso comercial sin presión, enfocado en resolver dudas reales antes de invertir.' },
];

export function PublicHomePage() {
  const [projects, setProjects] = useState<ProjectSummary[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let isMounted = true;

    getPublicProjects()
      .then((data) => {
        if (!isMounted) return;
        setProjects(data.slice(0, 3));
        setError(null);
      })
      .catch(() => {
        if (!isMounted) return;
        setError('No fue posible cargar los proyectos en este momento.');
      })
      .finally(() => {
        if (isMounted) setIsLoading(false);
      });

    return () => {
      isMounted = false;
    };
  }, []);

  return (
    <>
      <FeaturedProjectsCarousel projects={projects} />

      <section className="quick-contact-strip" aria-label="Canales rápidos de Terrum">
        <p>¿Vienes de Instagram? Mira opciones, guarda las que te gusten y escríbenos cuando quieras resolver dudas.</p>
        <div>
          <a className="secondary-action" href={buildWhatsappUrl('Hola Terrum, quiero conocer proyectos campestres disponibles.')} target="_blank" rel="noreferrer">
            <MessageCircle size={18} aria-hidden="true" /> WhatsApp
          </a>
          <a className="secondary-action" href={publicContactLinks.instagramUrl} target="_blank" rel="noreferrer">
            <Camera size={18} aria-hidden="true" /> Instagram
          </a>
        </div>
      </section>

      <section className="section-block" aria-labelledby="featured-projects-title">
        <div className="section-heading compact-heading">
          <span className="eyebrow">Proyectos destacados</span>
          <h2 id="featured-projects-title">Opciones para empezar a imaginar tu inversión</h2>
          <p>Una vista inicial del catálogo público para comparar ubicación, área y precio desde.</p>
        </div>

        {isLoading && <FeedbackState title="Cargando proyectos" description="Estamos consultando la disponibilidad actual." />}
        {!isLoading && error && <FeedbackState tone="error" title="No se pudo cargar el catálogo" description={error} />}
        {!isLoading && !error && projects.length === 0 && (
          <FeedbackState title="Aún no hay proyectos publicados" description="Cuando el equipo agregue proyectos, aparecerán en esta sección." />
        )}
        {!isLoading && !error && projects.length > 0 && (
          <div className="public-project-grid">
            {projects.map((project) => <PublicProjectCard key={project.id} project={project} />)}
          </div>
        )}
      </section>

      <section className="reasons-section" aria-labelledby="reasons-title">
        <div>
          <span className="eyebrow">Por qué Terrum</span>
          <h2 id="reasons-title">Una decisión inmobiliaria debe sentirse clara y bien acompañada.</h2>
        </div>
        <div className="reason-list">
          {reasons.map((reason) => {
            const Icon = reason.icon;
            return (
              <article key={reason.title}>
                <Icon size={22} aria-hidden="true" />
                <h3>{reason.title}</h3>
                <p>{reason.text}</p>
              </article>
            );
          })}
        </div>
      </section>

      <section className="final-cta">
        <span className="eyebrow">Siguiente paso</span>
        <h2>Explora con calma. Si algo te gusta, Terrum te acompaña por WhatsApp.</h2>
        <p>Sin formularios largos por ahora: mira el catálogo, revisa la ubicación y conversa con el equipo comercial.</p>
        <div className="hero-actions centered-actions">
          <Link className="primary-action" to="/proyectos">Explorar proyectos <ArrowRight size={18} aria-hidden="true" /></Link>
          <a className="secondary-action" href={buildWhatsappUrl('Hola Terrum, quiero asesoría para elegir un lote campestre.')} target="_blank" rel="noreferrer">
            <MessageCircle size={18} aria-hidden="true" /> Hablar por WhatsApp
          </a>
        </div>
      </section>
    </>
  );
}
