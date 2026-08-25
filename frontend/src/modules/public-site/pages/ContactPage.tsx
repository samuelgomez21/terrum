import { useEffect } from 'react';
import { Link } from 'react-router-dom';
import { CheckCircle2, MapPinned } from 'lucide-react';
import { setPageMetadata } from '../../shared/utils/seo';
import { InterestForm } from '../components/InterestForm';
import { SocialContactAction } from '../components/SocialContactAction';

export function ContactPage() {
  useEffect(() => {
    setPageMetadata('Contacto | Terrum', 'Canales de contacto comercial para proyectos campestres de Terrum.');
  }, []);

  return (
    <section className="simple-page contact-page editorial-contact-page">
      <div className="contact-editorial-column">
        <div className="page-heading contact-editorial-copy">
        <span className="eyebrow">Contacto Terrum</span>
        <h1>Hablemos de lo que estás buscando.</h1>
        <p>
          Cuéntanos qué tipo de lote, zona o presupuesto tienes en mente. Terrum te contactará con información comercial real.
        </p>
        <ul className="contact-value-list" aria-label="Cómo acompaña Terrum">
          <li><CheckCircle2 size={17} aria-hidden="true" /> Atención directa.</li>
          <li><CheckCircle2 size={17} aria-hidden="true" /> Inventario y disponibilidad real.</li>
          <li><CheckCircle2 size={17} aria-hidden="true" /> Acompañamiento para comparar opciones.</li>
        </ul>
        <Link className="text-link contact-catalog-link" to="/proyectos">Mirar catálogo antes de escribir</Link>
        </div>

        <div className="contact-channels-block">
          <span>Canales</span>
          <div className="contact-actions">
            <SocialContactAction kind="whatsapp" message="Hola Terrum, quiero información comercial sobre proyectos campestres." className="secondary-action contact-social-action">WhatsApp</SocialContactAction>
            <SocialContactAction kind="instagram" className="secondary-action contact-social-action">Instagram</SocialContactAction>
          </div>
        </div>

        <div className="contact-territory-card" aria-hidden="true">
          <MapPinned size={24} />
          <strong>Quindío / territorio campestre</strong>
          <span>Información real y conversación clara.</span>
        </div>
      </div>
      <div className="contact-form-column">
        <InterestForm defaultMessage="Quiero información comercial sobre proyectos campestres Terrum." />
      </div>
    </section>
  );
}
