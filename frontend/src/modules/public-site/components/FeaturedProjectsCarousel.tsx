import { useEffect, useMemo, useState } from 'react';
import { ArrowRight, MessageCircle, MapPin } from 'lucide-react';
import { Link } from 'react-router-dom';
import type { ProjectSummary } from '../../shared/types/domain';
import { formatCurrency } from '../../shared/utils/formatters';
import { buildWhatsappUrl } from '../config/contactLinks';

type FeaturedProjectsCarouselProps = {
  projects: ProjectSummary[];
};

type FeaturedSlide = {
  id: string;
  name: string;
  location: string;
  description: string;
  priceLabel: string;
  areaLabel: string;
};

const fallbackSlides: FeaturedSlide[] = [
  {
    id: 'fallback-quindio',
    name: 'Lotes campestres en el Quindío',
    location: 'Eje cafetero, Colombia',
    description: 'Espacios para imaginar una inversión tranquila, rodeada de paisaje y con acompañamiento comercial claro.',
    priceLabel: 'Precio por confirmar',
    areaLabel: 'Áreas según proyecto',
  },
  {
    id: 'fallback-naturaleza',
    name: 'Inversión con paisaje y propósito',
    location: 'Zonas campestres seleccionadas',
    description: 'Una experiencia pensada para comparar opciones, resolver dudas y avanzar sin presión.',
    priceLabel: 'Desde catálogo Terrum',
    areaLabel: 'Lotes campestres',
  },
  {
    id: 'fallback-acompanamiento',
    name: 'Acompañamiento para decidir mejor',
    location: 'Atención comercial Terrum',
    description: 'Conoce ubicación, beneficios y disponibilidad antes de dar el siguiente paso.',
    priceLabel: 'Información guiada',
    areaLabel: 'Según disponibilidad',
  },
];

function toFeaturedSlide(project: ProjectSummary): FeaturedSlide {
  return {
    id: String(project.id),
    name: project.name,
    location: project.location,
    description: project.description || 'Proyecto campestre Terrum con información comercial para revisar ubicación, área y disponibilidad.',
    priceLabel: `Desde ${formatCurrency(project.startingPrice)}`,
    areaLabel: project.areaRange,
  };
}

export function FeaturedProjectsCarousel({ projects }: FeaturedProjectsCarouselProps) {
  const slides = useMemo(
    () => (projects.length > 0 ? projects.slice(0, 4).map(toFeaturedSlide) : fallbackSlides),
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

  const safeActiveIndex = activeIndex % slides.length;
  const activeSlide = slides[safeActiveIndex];
  const whatsappMessage = `Hola Terrum, quiero recibir información sobre ${activeSlide.name}.`;

  return (
    <section className="featured-carousel" aria-label="Proyectos destacados Terrum">
      <div className="carousel-copy">
        <span className="eyebrow">Inversión campestre</span>
        <h1>Encuentra un lote que también se sienta como plan de vida.</h1>
        <p>
          Terrum presenta proyectos campestres con una experiencia clara, visual y cercana para que puedas explorar antes de tomar una decisión.
        </p>
        <div className="hero-actions">
          <Link className="primary-action" to="/proyectos">
            Ver proyectos <ArrowRight size={18} aria-hidden="true" />
          </Link>
          <a className="secondary-action" href={buildWhatsappUrl(whatsappMessage)} target="_blank" rel="noreferrer">
            <MessageCircle size={18} aria-hidden="true" /> WhatsApp
          </a>
        </div>
      </div>

      <article className="carousel-panel" aria-live="polite">
        <div className="carousel-visual" role="img" aria-label={`Imagen referencial para ${activeSlide.name}`}>
          <div className="carousel-location-pill"><MapPin size={16} aria-hidden="true" /> {activeSlide.location}</div>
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
            <Link className="text-link" to="/proyectos">Ver más opciones</Link>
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
