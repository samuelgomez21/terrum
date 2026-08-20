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
        <h2>Enfoque</h2>
        <p>
          La marca está construyendo una presencia digital para mostrar proyectos reales, ordenar la información comercial y facilitar el contacto con personas interesadas.
        </p>
      </div>
    </section>
  );
}
