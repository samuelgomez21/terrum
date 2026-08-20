import { useEffect } from 'react';
import { Link } from 'react-router-dom';
import { MessageCircle } from 'lucide-react';
import { buildWhatsappUrl, publicContactLinks } from '../config/contactLinks';
import { setPageMetadata } from '../../shared/utils/seo';
import { InterestForm } from '../components/InterestForm';
import { InstagramBrandIcon } from '../../shared/components/SocialIcons';

export function ContactPage() {
  useEffect(() => {
    setPageMetadata('Contacto | Terrum Inversiones', 'Canales de contacto comercial para proyectos campestres de Terrum Inversiones.');
  }, []);

  return (
    <section className="simple-page contact-page">
      <div className="page-heading">
        <span className="eyebrow">Contacto</span>
        <h1>Hablemos del proyecto que tienes en mente.</h1>
        <p>
          Déjanos tus datos y el equipo comercial de Terrum podrá contactarte sin necesidad de crear una cuenta.
        </p>
      </div>
      <div className="info-panel">
        <span className="eyebrow">Canales directos</span>
        <h2>Información comercial clara, sin pasos innecesarios.</h2>
        <p>Escríbenos para revisar disponibilidad, resolver dudas de ubicación, precio desde o coordinar una visita según el proyecto que te interese.</p>
        <div className="contact-actions">
          <a className="primary-action" href={buildWhatsappUrl('Hola Terrum, quiero información comercial sobre proyectos campestres.')} target="_blank" rel="noreferrer">
            <MessageCircle size={18} aria-hidden="true" /> WhatsApp
          </a>
          <a className="secondary-action" href={publicContactLinks.instagramUrl} target="_blank" rel="noreferrer">
            <InstagramBrandIcon size={18} /> Instagram
          </a>
          <Link className="secondary-action" to="/proyectos">Ver proyectos disponibles</Link>
        </div>
      </div>
      <InterestForm defaultMessage="Quiero información comercial sobre proyectos campestres Terrum." />
    </section>
  );
}
