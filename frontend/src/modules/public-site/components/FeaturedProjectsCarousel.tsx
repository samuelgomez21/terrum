import { useEffect, useMemo, useState } from 'react';
import { ArrowRight, Landmark, MapPin, Sprout } from 'lucide-react';
import { Link } from 'react-router-dom';
import type { PublicProjectCard } from '../../shared/types/domain';
import { formatCurrency } from '../../shared/utils/formatters';
import { buildWhatsappUrl, hasWhatsappContact } from '../config/contactLinks';
import { WhatsAppBrandIcon } from '../../shared/components/SocialIcons';

type FeaturedSlide = {
  id: string;
  name: string;
  location: string;
  description: string;
  priceLabel: string;
  areaLabel: string;
  availableLots: number;
  imageUrl: string | null;
  slug: string | null;
};

function toFeaturedSlide(project: PublicProjectCard): FeaturedSlide {
  return {
    id: String(project.id),
    name: project.name,
    location: project.location,
    description: project.shortDescription || 'Proyecto campestre Terrum con información comercial para revisar ubicación, área y disponibilidad.',
    priceLabel: `Desde ${formatCurrency(project.startingPrice)}`,
    areaLabel: project.areaRange,
    availableLots: project.availableLots,
    imageUrl: project.media?.cover?.url || project.mainImageUrl,
    slug: project.slug,
  };
}

export function FeaturedProjectsCarousel({ projects }: { projects: PublicProjectCard[] }) {
  const slides = useMemo(
    () => projects.slice().sort((a, b) => Number(b.featured) - Number(a.featured)).slice(0, 4).map(toFeaturedSlide),
    [projects],
  );
  const [activeIndex, setActiveIndex] = useState(0);

  useEffect(() => {
    if (slides.length <= 1) return undefined;

    const intervalId = window.setInterval(() => {
      setActiveIndex((current) => (current + 1) % slides.length);
    }, 6200);

    return () => window.clearInterval(intervalId);
  }, [slides.length]);

  if (slides.length === 0) {
    return (
      <section className="featured-carousel terrum-hero" aria-label="Proyectos destacados Terrum">
        <div className="carousel-copy">
          <span className="eyebrow">Territorio · inversión · calma</span>
          <h1>Proyectos campestres para invertir con criterio.</h1>
          <p>Terrum reúne oportunidades de tierra y paisaje con información clara, contacto directo y una experiencia pensada para decidir sin presión.</p>
          <div className="hero-actions">
            <Link className="primary-action" to="/proyectos">Ver catálogo <ArrowRight size={18} aria-hidden="true" /></Link>
            {hasWhatsappContact && <a className="secondary-action" href={buildWhatsappUrl('Hola Terrum, quiero asesoría para invertir en un lote campestre.')} target="_blank" rel="noopener noreferrer">
              <WhatsAppBrandIcon size={18} /> Hablar por WhatsApp
            </a>}
          </div>
        </div>
        <article className="carousel-panel empty-carousel-panel">
          <div className="carousel-visual premium-placeholder" role="img" aria-label="Paisaje campestre aspiracional Terrum">
            <div className="hero-floating-note">
              <span>Próximamente</span>
              <strong>Catálogo comercial activo</strong>
            </div>
          </div>
          <div className="carousel-card-copy">
            <span className="eyebrow">Sin proyectos ficticios</span>
            <h2>No hay destacados publicados todavía</h2>
            <p>Este espacio se activará automáticamente cuando el equipo marque proyectos como publicados.</p>
          </div>
        </article>
      </section>
    );
  }

  const safeActiveIndex = activeIndex % slides.length;
  const activeSlide = slides[safeActiveIndex];
  const whatsappMessage = `Hola Terrum, quiero recibir información sobre ${activeSlide.name}.`;

  return (
      <section className="featured-carousel terrum-hero" aria-label="Proyectos destacados Terrum">
        <div className="carousel-copy">
        <span className="eyebrow">Territorio · inversión · calma</span>
        <h1>Proyectos campestres para invertir con criterio.</h1>
        <p>
          Explora proyectos con ubicación, precio desde, área y disponibilidad. Si alguno encaja contigo, el equipo Terrum te orienta por WhatsApp de forma clara.
        </p>
        <ul className="hero-trust-row" aria-label="Razones para explorar Terrum">
          <li><Landmark size={16} aria-hidden="true" /> Enfoque inmobiliario</li>
          <li><Sprout size={16} aria-hidden="true" /> Vida campestre</li>
        </ul>
        <div className="hero-actions">
          <Link className="primary-action" to="/proyectos">
            Ver proyectos <ArrowRight size={18} aria-hidden="true" />
          </Link>
          {hasWhatsappContact && <a className="secondary-action" href={buildWhatsappUrl(whatsappMessage)} target="_blank" rel="noopener noreferrer">
            <WhatsAppBrandIcon size={18} /> Hablar por WhatsApp
          </a>}
        </div>
      </div>

      <article className="carousel-panel editorial-feature" aria-live="polite">
        <div className="carousel-visual" role="img" aria-label={`Imagen principal para ${activeSlide.name}`} style={activeSlide.imageUrl ? { backgroundImage: `linear-gradient(180deg, rgba(25, 31, 20, 0.05), rgba(25, 31, 20, 0.52)), url(${activeSlide.imageUrl})` } : undefined}>
          <span className="visual-kicker">Proyecto seleccionado</span>
          <div className="carousel-location-pill"><MapPin size={16} aria-hidden="true" /> {activeSlide.location}</div>
          <div className="hero-floating-note">
            <span>Desde</span>
            <strong>{activeSlide.priceLabel.replace('Desde ', '')}</strong>
          </div>
        </div>
        <div className="carousel-card-copy">
          <span className="eyebrow">Proyecto destacado</span>
          <h2>{activeSlide.name}</h2>
          <p>{activeSlide.description}</p>
          <dl className="carousel-facts">
            <div>
              <dt>Inversión</dt>
              <dd>{activeSlide.priceLabel}</dd>
            </div>
            <div>
              <dt>Área</dt>
              <dd>{activeSlide.areaLabel}</dd>
            </div>
            <div>
              <dt>Disponibilidad</dt>
              <dd>{activeSlide.availableLots} lote{activeSlide.availableLots === 1 ? '' : 's'}</dd>
            </div>
          </dl>
          <div className="carousel-actions">
            <Link className="text-link" to={activeSlide.slug ? `/proyectos/${activeSlide.slug}` : '/proyectos'}>Ver detalle</Link>
            {hasWhatsappContact && <a className="text-link whatsapp-text-link" href={buildWhatsappUrl(whatsappMessage)} target="_blank" rel="noopener noreferrer">
              Preguntar por WhatsApp
            </a>}
          </div>
        </div>
        <nav className="carousel-indicators" aria-label="Cambiar proyecto destacado">
          {slides.map((slide, index) => (
            <button
              key={slide.id}
              className={index === safeActiveIndex ? 'active' : ''}
              type="button"
              aria-label={`Ver ${slide.name}`}
              aria-current={index === safeActiveIndex}
              onClick={() => setActiveIndex(index)}
            />
          ))}
        </nav>
      </article>
    </section>
  );
}
