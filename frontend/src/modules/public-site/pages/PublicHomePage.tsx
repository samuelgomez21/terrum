import { useEffect, useState } from 'react';
import { ArrowRight, CheckCircle2, MapPin, ShieldCheck, Sprout, MapPinned } from 'lucide-react';
import { Link } from 'react-router-dom';
import { getPublicProjects } from '../api/publicProjectsApi';
import { PublicProjectCard } from '../components/PublicProjectCard';
import { TerrumConcierge } from '../components/TerrumConcierge';
import { FeedbackState } from '../../shared/components/FeedbackState';
import type { PublicProjectCard as PublicProjectCardData } from '../../shared/types/domain';
import { setPageMetadata } from '../../shared/utils/seo';
import { SocialContactAction } from '../components/SocialContactAction';

const reasons = [
  { icon: MapPinned, title: 'Ubicación con intención', text: 'Proyectos campestres pensados para quienes buscan paisaje, acceso y una inversión con proyección.' },
  { icon: ShieldCheck, title: 'Claridad antes de avanzar', text: 'Precio desde, área, ubicación y disponibilidad visibles para comparar sin llamadas innecesarias.' },
  { icon: Sprout, title: 'Acompañamiento humano', text: 'Conversación comercial cercana para resolver dudas, entender opciones y avanzar con tranquilidad.' },
];

const investmentSignals = [
  'Proyectos publicados con información verificable en el catálogo.',
  'Contacto directo por WhatsApp cuando el canal esté configurado.',
  'Una experiencia visual sobria para comparar oportunidades sin confusión.',
];

const searchStages = [
  { title: 'Cuéntanos', text: 'Escribe como hablarías con un asesor: zona, área, presupuesto o preferencia de terreno.' },
  { title: 'Terrum filtra', text: 'El Concierge interpreta criterios y consulta únicamente inventario publicado.' },
  { title: 'Tú decides', text: 'Comparas información clara y avanzas solo si una oportunidad tiene sentido.' },
];

export function PublicHomePage() {
  const [projects, setProjects] = useState<PublicProjectCardData[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let isMounted = true;
    setPageMetadata('Terrum | Inversiones', 'Explora proyectos y lotes campestres de Terrum con ubicación, precios desde, áreas y disponibilidad pública.');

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
      <section className="home-territory-hero" aria-labelledby="signature-home-title">
        <div className="home-hero-copy">
          <span className="eyebrow">Terrum · Quindío</span>
          <h1 id="signature-home-title">Tierra campestre elegida con contexto.</h1>
          <p>Busca lotes y proyectos reales de Terrum con una lectura clara de zona, área, presupuesto y topografía.</p>
          <ul className="hero-trust-row" aria-label="Información visible en Terrum">
            <li><CheckCircle2 size={16} aria-hidden="true" /> Inventario real</li>
            <li><CheckCircle2 size={16} aria-hidden="true" /> Criterios claros</li>
            <li><CheckCircle2 size={16} aria-hidden="true" /> Acompañamiento comercial</li>
          </ul>
          <div className="home-editorial-note">
            <span>Lectura territorial</span>
            <p>Zona, acceso, área, presupuesto y topografía se vuelven criterios de búsqueda, no ruido comercial.</p>
          </div>
        </div>

        <div className="home-territory-visual">
          {projects[0]?.mainImageUrl || projects[0]?.media?.cover?.url ? (
            <img src={projects[0].media?.cover?.url || projects[0].mainImageUrl || ''} alt={`Proyecto destacado ${projects[0].name}`} loading="eager" />
          ) : <div className="territory-visual-fallback" role="img" aria-label="Composición territorial Terrum"><span>Quindío / Eje Cafetero</span><strong>Parcelas, montaña y patrimonio</strong></div>}
          <div className="territory-map-lines" aria-hidden="true" />
          <article className="signature-visual-card">
            <span><MapPin size={15} aria-hidden="true" /> Territorio</span>
            <strong>{projects[0]?.location || 'Inventario real Terrum'}</strong>
            <p>{projects[0] ? `${projects[0].availableLots} lote${projects[0].availableLots === 1 ? '' : 's'} disponible${projects[0].availableLots === 1 ? '' : 's'} en proyecto publicado.` : 'Catálogo preparado para inventario real, sin propiedades ficticias.'}</p>
          </article>
        </div>

        <div className="home-hero-index" aria-hidden="true">
          <span>Armenia</span>
          <span>Quimbaya</span>
          <span>Montenegro</span>
          <span>Circasia</span>
        </div>

        <div id="terrum-concierge" className="home-finder-slot">
          <TerrumConcierge />
        </div>
      </section>

      <section className="quick-contact-strip" aria-label="Canales rápidos de Terrum">
        <p>Explora primero. Pregunta después. Sin inventario ficticio.</p>
        <div>
          <SocialContactAction kind="whatsapp" message="Hola Terrum, quiero conocer proyectos campestres disponibles." />
          <SocialContactAction kind="instagram">Instagram</SocialContactAction>
        </div>
      </section>

      <section className="opportunity-section" aria-labelledby="featured-projects-title">
        <div className="opportunity-heading">
          <div>
          <span className="eyebrow">Explora oportunidades</span>
          <h2 id="featured-projects-title">Catálogo real, sin relleno.</h2>
          </div>
          <Link className="text-link" to="/proyectos">Ir al catálogo <ArrowRight size={16} /></Link>
        </div>

        {isLoading && <FeedbackState title="Cargando proyectos" description="Estamos consultando la disponibilidad actual." />}
        {!isLoading && error && <FeedbackState tone="error" title="No se pudo cargar el catálogo" description={error} />}
        {!isLoading && !error && projects.length === 0 && (
          <div className="editorial-empty-state">
            <div>
              <span className="eyebrow">Sin inventario ficticio</span>
              <h3>Aún no hay proyectos publicados.</h3>
              <p>Cuando el equipo publique proyectos reales, esta vitrina mostrará fotografía, ubicación, área, precio y disponibilidad.</p>
            </div>
            <div className="empty-territory-graphic" aria-hidden="true"><span>Terrum</span></div>
          </div>
        )}
        {!isLoading && !error && projects.length > 0 && (
          <div className="public-project-grid home-opportunity-grid">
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

      <section className="search-story-section" aria-labelledby="search-story-title">
        <div className="process-heading">
          <span className="eyebrow">Búsqueda asistida</span>
          <h2 id="search-story-title">Menos anuncios sueltos. Más criterio.</h2>
        </div>
        <div className="search-stage-list">
          {searchStages.map((stage, index) => (
            <article key={stage.title}>
              <span>{String(index + 1).padStart(2, '0')}</span>
              <h3>{stage.title}</h3>
              <p>{stage.text}</p>
            </article>
          ))}
        </div>
      </section>

      <section className="reasons-section" aria-labelledby="reasons-title">
        <div>
          <span className="eyebrow">Por qué Terrum</span>
          <h2 id="reasons-title">Una decisión inmobiliaria importante necesita paisaje, datos y acompañamiento.</h2>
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
        <h2>Si estás pensando invertir, empieza por encontrar qué encaja contigo.</h2>
        <p>Explora el catálogo, compara lo básico y habla con Terrum cuando quieras validar si un proyecto tiene sentido para tu búsqueda.</p>
        <div className="hero-actions centered-actions">
          <Link className="primary-action" to="/proyectos">Explorar proyectos <ArrowRight size={18} aria-hidden="true" /></Link>
          <SocialContactAction kind="whatsapp" message="Hola Terrum, quiero asesoría para elegir un lote campestre." />
        </div>
      </section>
    </>
  );
}
