import { useEffect } from 'react';
import { Link } from 'react-router-dom';
import { Camera, MessageCircle } from 'lucide-react';
import { buildWhatsappUrl, publicContactLinks } from '../config/contactLinks';
import { setPageMetadata } from '../../shared/utils/seo';
import { InterestForm } from '../components/InterestForm';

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
        <h2>Información comercial</h2>
        <p>Los enlaces actuales son temporales y quedan listos para reemplazar por los canales oficiales de Terrum.</p>
        <div className="contact-actions">
          <a className="primary-action" href={buildWhatsappUrl('Hola Terrum, quiero información comercial sobre proyectos campestres.')} target="_blank" rel="noreferrer">
            <MessageCircle size={18} aria-hidden="true" /> WhatsApp
          </a>
          <a className="secondary-action" href={publicContactLinks.instagramUrl} target="_blank" rel="noreferrer">
            <Camera size={18} aria-hidden="true" /> Instagram
          </a>
          <Link className="secondary-action" to="/proyectos">Ver proyectos disponibles</Link>
        </div>
      </div>
      <InterestForm defaultMessage="Quiero información comercial sobre proyectos campestres Terrum." />
    </section>
  );
}
