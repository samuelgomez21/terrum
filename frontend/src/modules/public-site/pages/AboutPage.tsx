import { useEffect } from 'react';
import { setPageMetadata } from '../../shared/utils/seo';

export function AboutPage() {
  useEffect(() => {
    setPageMetadata('Nosotros | Terrum Inversiones', 'Conoce el enfoque comercial e inmobiliario de Terrum Inversiones.');
  }, []);

  return (
    <section className="simple-page about-page">
      <div className="page-heading">
        <span className="eyebrow">Nosotros</span>
        <h1>Terrum acompaña decisiones inmobiliarias campestres.</h1>
        <p>
          Terrum presenta proyectos y lotes campestres con una experiencia clara, sobria y enfocada en información útil para tomar mejores decisiones.
        </p>
      </div>
      <div className="content-card">
        <span className="eyebrow">Enfoque</span>
        <h2>Enfoque</h2>
        <p>
          La marca está construyendo una presencia digital para mostrar proyectos reales, ordenar la información comercial y facilitar el contacto con personas interesadas.
        </p>
      </div>
      <section className="commercial-proof-section about-principles" aria-label="Principios Terrum">
        <div className="section-heading compact-heading">
          <span className="eyebrow">Criterio Terrum</span>
          <h2>Menos ruido, más información útil para decidir.</h2>
          <p>La experiencia está pensada para que cada proyecto se entienda desde lo esencial: ubicación, área, precio, disponibilidad y siguiente paso comercial.</p>
        </div>
        <div className="signal-list">
          <article><p>Presentación sobria de oportunidades campestres.</p></article>
          <article><p>Contacto directo con el equipo comercial cuando el interés es real.</p></article>
          <article><p>Información organizada para comparar sin saturación visual.</p></article>
        </div>
      </section>
    </section>
  );
}
