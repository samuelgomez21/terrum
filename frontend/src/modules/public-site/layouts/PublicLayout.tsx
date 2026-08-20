import { useState } from 'react';
import { Link, NavLink, Outlet } from 'react-router-dom';
import { Camera, Menu, MessageCircle, X } from 'lucide-react';
import { buildWhatsappUrl, publicContactLinks } from '../config/contactLinks';
import { TerrumBrand } from '../../shared/components/TerrumBrand';

const navItems = [
  { to: '/', label: 'Inicio' },
  { to: '/proyectos', label: 'Proyectos' },
  { to: '/nosotros', label: 'Nosotros' },
  { to: '/contacto', label: 'Contacto' },
];

export function PublicLayout() {
  const [isMenuOpen, setIsMenuOpen] = useState(false);

  return (
    <div className="public-shell">
      <header className="public-header">
        <Link className="brand" to="/" aria-label="Terrum Inversiones inicio" onClick={() => setIsMenuOpen(false)}>
          <TerrumBrand context="public-header" />
        </Link>

        <button
          className="mobile-menu-button"
          type="button"
          aria-expanded={isMenuOpen}
          aria-controls="public-navigation"
          onClick={() => setIsMenuOpen((current) => !current)}
        >
          {isMenuOpen ? <X size={20} /> : <Menu size={20} />}
          <span>Menú</span>
        </button>

        <nav className={`public-nav ${isMenuOpen ? 'open' : ''}`} id="public-navigation" aria-label="Navegación pública">
          {navItems.map((item) => (
            <NavLink key={item.to} to={item.to} onClick={() => setIsMenuOpen(false)}>
              {item.label}
            </NavLink>
          ))}
          <NavLink className="admin-access-link" to="/admin/login" onClick={() => setIsMenuOpen(false)}>
            Acceso equipo
          </NavLink>
        </nav>
      </header>

      <main className="public-main">
        <Outlet />
      </main>

      <footer className="public-footer">
        <div className="footer-brand-block">
          <TerrumBrand context="public-footer" />
          <p>Proyectos y lotes campestres para invertir con más calma, claridad y acompañamiento.</p>
        </div>
        <nav className="footer-links" aria-label="Enlaces secundarios">
          <Link to="/proyectos">Ver proyectos</Link>
          <Link to="/contacto">Contacto</Link>
          <a href={buildWhatsappUrl('Hola Terrum, quiero información sobre proyectos campestres.')} target="_blank" rel="noreferrer">WhatsApp</a>
          <a href={publicContactLinks.instagramUrl} target="_blank" rel="noreferrer">Instagram</a>
          <Link to="/admin/login">Acceso equipo</Link>
        </nav>
      </footer>

      <aside className="floating-contact-actions" aria-label="Accesos rápidos de contacto">
        <a href={publicContactLinks.instagramUrl} target="_blank" rel="noreferrer" aria-label={`Abrir Instagram ${publicContactLinks.instagramLabel}`}>
          <Camera size={19} aria-hidden="true" />
        </a>
        <a className="floating-whatsapp" href={buildWhatsappUrl('Hola Terrum, quiero conocer proyectos campestres.')} target="_blank" rel="noreferrer" aria-label="Hablar con Terrum por WhatsApp">
          <MessageCircle size={21} aria-hidden="true" />
        </a>
      </aside>
    </div>
  );
}
