import { useEffect, useMemo, useState } from 'react';
import { ArrowRight, Landmark, MessageCircle, MapPin, Sprout } from 'lucide-react';
import { Link } from 'react-router-dom';
import type { PublicProjectCard } from '../../shared/types/domain';
import { formatCurrency } from '../../shared/utils/formatters';
import { buildWhatsappUrl } from '../config/contactLinks';

type FeaturedSlide = {
  id: string;
  name: string;
  location: string;
  description: string;
  priceLabel: string;
  areaLabel: string;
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
    imageUrl: project.mainImageUrl,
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
      <section className="featured-carousel" aria-label="Proyectos destacados Terrum">
        <div className="carousel-copy">
          <span className="eyebrow">Inversión campestre seria</span>
          <h1>Lotes campestres para invertir con visión y tranquilidad.</h1>
          <p>Explora oportunidades inmobiliarias con información clara, acompañamiento cercano y una experiencia pensada para decidir sin presión.</p>
          <div className="hero-actions">
            <Link className="primary-action" to="/proyectos">Ver catálogo <ArrowRight size={18} aria-hidden="true" /></Link>
            <a className="secondary-action" href={buildWhatsappUrl('Hola Terrum, quiero asesoría para invertir en un lote campestre.')} target="_blank" rel="noreferrer">
              <MessageCircle size={18} aria-hidden="true" /> Hablar por WhatsApp
            </a>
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
    <section className="featured-carousel" aria-label="Proyectos destacados Terrum">
      <div className="carousel-copy">
        <span className="eyebrow">Inversión campestre seria</span>
        <h1>Lotes campestres para invertir con visión y tranquilidad.</h1>
        <p>
          Mira proyectos con precio desde, ubicación y disponibilidad. Si alguno encaja contigo, el equipo Terrum te orienta por WhatsApp de forma clara y sin presión.
        </p>
        <div className="hero-trust-row" aria-label="Razones para explorar Terrum">
          <span><Landmark size={16} aria-hidden="true" /> Enfoque inmobiliario</span>
          <span><Sprout size={16} aria-hidden="true" /> Vida campestre</span>
        </div>
        <div className="hero-actions">
          <Link className="primary-action" to="/proyectos">
            Ver proyectos <ArrowRight size={18} aria-hidden="true" />
          </Link>
          <a className="secondary-action" href={buildWhatsappUrl(whatsappMessage)} target="_blank" rel="noreferrer">
            <MessageCircle size={18} aria-hidden="true" /> Hablar por WhatsApp
          </a>
        </div>
      </div>

      <article className="carousel-panel" aria-live="polite">
        <div className="carousel-visual" role="img" aria-label={`Imagen principal para ${activeSlide.name}`} style={activeSlide.imageUrl ? { backgroundImage: `linear-gradient(180deg, rgba(27, 36, 22, 0.02), rgba(27, 36, 22, 0.66)), url(${activeSlide.imageUrl})` } : undefined}>
          <span className="visual-kicker">Oportunidad Terrum</span>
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
          </dl>
          <div className="carousel-actions">
            <Link className="text-link" to={activeSlide.slug ? `/proyectos/${activeSlide.slug}` : '/proyectos'}>Ver detalle</Link>
            <a className="text-link whatsapp-text-link" href={buildWhatsappUrl(whatsappMessage)} target="_blank" rel="noreferrer">
              Preguntar por WhatsApp
            </a>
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
