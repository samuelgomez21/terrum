import { useEffect, useState } from 'react';
import { ArrowRight, CheckCircle2, ShieldCheck, Sprout, MapPinned } from 'lucide-react';
import { Link } from 'react-router-dom';
import { getPublicProjects } from '../api/publicProjectsApi';
import { FeaturedProjectsCarousel } from '../components/FeaturedProjectsCarousel';
import { PublicProjectCard } from '../components/PublicProjectCard';
import { buildWhatsappUrl, publicContactLinks } from '../config/contactLinks';
import { FeedbackState } from '../../shared/components/FeedbackState';
import type { PublicProjectCard as PublicProjectCardData } from '../../shared/types/domain';
import { setPageMetadata } from '../../shared/utils/seo';
import { InstagramBrandIcon, WhatsAppBrandIcon } from '../../shared/components/SocialIcons';

const reasons = [
  { icon: MapPinned, title: 'Ubicación con intención', text: 'Proyectos campestres pensados para quienes buscan paisaje, acceso y una inversión con proyección.' },
  { icon: ShieldCheck, title: 'Claridad antes de avanzar', text: 'Precio desde, área, ubicación y disponibilidad visibles para comparar sin llamadas innecesarias.' },
  { icon: Sprout, title: 'Acompañamiento humano', text: 'Conversación comercial cercana para resolver dudas, entender opciones y avanzar con tranquilidad.' },
];

const investmentSignals = [
  'Proyectos publicados con información verificable en el catálogo.',
  'Contacto directo por WhatsApp para resolver dudas sin formularios largos.',
  'Una experiencia visual sobria para comparar oportunidades sin confusión.',
];

export function PublicHomePage() {
  const [projects, setProjects] = useState<PublicProjectCardData[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let isMounted = true;
    setPageMetadata('Terrum Inversiones | Proyectos campestres', 'Explora proyectos campestres de Terrum Inversiones con ubicación, precios desde, áreas y disponibilidad pública.');

    getPublicProjects({ page: 0, size: 3 })
      .then((data) => {
        if (!isMounted) return;
        setProjects(data.content);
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
        <p>Explora primero. Pregunta después. Sin registro obligatorio, sin promesas inventadas y con información comercial visible desde el inicio.</p>
        <div>
          <a className="secondary-action" href={buildWhatsappUrl('Hola Terrum, quiero conocer proyectos campestres disponibles.')} target="_blank" rel="noreferrer">
            <WhatsAppBrandIcon size={18} /> WhatsApp
          </a>
          <a className="secondary-action" href={publicContactLinks.instagramUrl} target="_blank" rel="noreferrer">
            <InstagramBrandIcon size={18} /> Instagram
          </a>
        </div>
      </section>

      <section className="section-block featured-editorial-section" aria-labelledby="featured-projects-title">
        <div className="section-heading compact-heading">
          <span className="eyebrow">Proyectos destacados</span>
          <h2 id="featured-projects-title">Proyectos para mirar como se mira una inversión: con contexto.</h2>
          <p>Compara ubicación, área, precio desde y disponibilidad antes de hablar con el equipo.</p>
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

      <section className="territory-strip" aria-label="Identidad Terrum">
        <span>Territorio</span>
        <span>Parcelas</span>
        <span>Paisaje</span>
        <span>Patrimonio</span>
      </section>

      <section className="commercial-proof-section" aria-labelledby="commercial-proof-title">
        <div className="section-heading compact-heading">
          <span className="eyebrow">Decisión con confianza</span>
          <h2 id="commercial-proof-title">Invertir en tierra no debería sentirse improvisado.</h2>
          <p>Terrum organiza la información comercial para que entiendas qué estás mirando, qué puedes preguntar y cómo avanzar si una opción te interesa.</p>
        </div>
        <div className="signal-list">
          {investmentSignals.map((signal) => (
            <article key={signal}>
              <CheckCircle2 size={19} aria-hidden="true" />
              <p>{signal}</p>
            </article>
          ))}
        </div>
      </section>

      <section className="reasons-section" aria-labelledby="reasons-title">
        <div>
          <span className="eyebrow">Por qué Terrum</span>
          <h2 id="reasons-title">Una decisión inmobiliaria importante no debería sentirse improvisada.</h2>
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
        <h2>Si estás pensando invertir, empieza por ver las oportunidades disponibles.</h2>
        <p>Explora el catálogo, compara lo básico y habla con Terrum cuando quieras validar si un proyecto encaja contigo.</p>
        <div className="hero-actions centered-actions">
          <Link className="primary-action" to="/proyectos">Explorar proyectos <ArrowRight size={18} aria-hidden="true" /></Link>
          <a className="secondary-action" href={buildWhatsappUrl('Hola Terrum, quiero asesoría para elegir un lote campestre.')} target="_blank" rel="noreferrer">
            <WhatsAppBrandIcon size={18} /> Hablar por WhatsApp
          </a>
        </div>
      </section>
    </>
  );
}
